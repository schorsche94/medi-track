import copy
import json
import unittest
from pathlib import Path
from unittest.mock import patch
from urllib.error import HTTPError
from urllib.parse import parse_qs, urlsplit

import setup


class AdminAPI:
    """In-memory Admin API for checking reconciliation and preservation of state."""

    def __init__(self, realm=None):
        self.realm = realm
        self.collections = {"client-scopes": [], "clients": []}
        self.mappers = {}
        self.defaults = {}

    def __call__(self, method, path, data=None, token=None):
        parts = urlsplit(path)
        segments = parts.path.strip("/").split("/")
        if segments == ["admin", "realms"]:
            assert method == "POST" and self.realm is None
            self.realm = copy.deepcopy(data)
            return
        if len(segments) == 3:
            if self.realm is None:
                raise HTTPError(path, 404, "Not Found", {}, None)
            if method == "PUT":
                self.realm.update(copy.deepcopy(data))
            return copy.deepcopy(self.realm)
        collection = self.collections[segments[3]]
        if len(segments) == 4:
            if method == "POST":
                collection.append({**copy.deepcopy(data), "id": str(len(collection) + 1)})
                return
            client_id = parse_qs(parts.query).get("clientId", [None])[0]
            return copy.deepcopy([item for item in collection
                                  if client_id is None or item["clientId"] == client_id])
        item = next(item for item in collection if item["id"] == segments[4])
        if len(segments) == 5:
            assert method == "PUT"
            item.update(copy.deepcopy(data))
        elif segments[5] == "default-client-scopes":
            assert method == "PUT"
            self.defaults.setdefault(item["id"], set()).add(segments[6])
        elif segments[5:] == ["protocol-mappers", "models"]:
            mappers = self.mappers.setdefault(item["id"], [])
            if method == "GET":
                return copy.deepcopy(mappers)
            mappers.append({**copy.deepcopy(data), "id": str(len(mappers) + 1)})
        else:
            mapper = next(mapper for mapper in self.mappers[item["id"]]
                          if mapper["id"] == segments[-1])
            mapper.update(copy.deepcopy(data))


class SetupTests(unittest.TestCase):
    def setUp(self):
        with patch.dict(setup.os.environ, {
            "BOT_OAUTH_CLIENT_ID": "medi-track-bot",
            "BOT_OAUTH_CLIENT_SECRET": 'secret-with-"quotes"-and-\\slashes',
            "AUTH_AUDIENCE": "custom-api",
        }):
            self.config = setup.resolve(json.loads(
                Path(__file__).with_name("medi-track-realm.json").read_text()))

    def configure(self, api):
        with patch.object(setup, "request", api):
            setup.configure(copy.deepcopy(self.config), "admin-token")

    def test_fresh_realm_and_repeat_do_not_duplicate_resources(self):
        api = AdminAPI()
        self.configure(api)
        self.configure(api)
        self.assertEqual(api.realm["realm"], "medi-track")
        self.assertEqual(len(api.collections["client-scopes"]), 3)
        self.assertEqual(len(api.collections["clients"]), 1)
        client = api.collections["clients"][0]
        self.assertEqual(client["secret"], self.config["clients"][0]["secret"])
        self.assertTrue(client["serviceAccountsEnabled"])
        self.assertFalse(client["standardFlowEnabled"])
        self.assertEqual(len(api.defaults[client["id"]]), 3)
        mapper, = api.mappers["3"]
        self.assertEqual(mapper["config"]["included.custom.audience"], "custom-api")

    def test_existing_realm_preserves_unrelated_state_and_updates_managed_settings(self):
        api = AdminAPI({"realm": "medi-track", "enabled": False, "displayName": "Keep me"})
        self.configure(api)
        api.collections["clients"].append({"id": "other", "clientId": "another-app"})
        api.collections["clients"][0]["secret"] = "old-secret"
        api.collections["client-scopes"][0]["attributes"]["custom"] = "keep"
        api.mappers["3"][0]["config"]["included.custom.audience"] = "old-api"
        api.defaults["1"].add("unrelated-scope")
        self.configure(api)
        self.assertEqual(api.realm["displayName"], "Keep me")
        self.assertTrue(api.realm["enabled"])
        self.assertEqual(len(api.collections["clients"]), 2)
        self.assertEqual(api.collections["clients"][0]["secret"], self.config["clients"][0]["secret"])
        self.assertEqual(api.collections["client-scopes"][0]["attributes"]["custom"], "keep")
        self.assertIn("unrelated-scope", api.defaults["1"])
        self.assertEqual(len(api.mappers["3"]), 1)
        self.assertEqual(api.mappers["3"][0]["config"]["included.custom.audience"], "custom-api")

    def test_admin_credentials_failure_stops_without_retry(self):
        error = HTTPError("http://keycloak/token", 401, "Unauthorized", {}, None)
        with patch.dict(setup.os.environ, {"KEYCLOAK_ADMIN_USERNAME": "admin",
                                          "KEYCLOAK_ADMIN_PASSWORD": "wrong"}), \
                patch.object(setup, "request", side_effect=error), \
                patch.object(setup.time, "sleep") as sleep:
            with self.assertRaisesRegex(RuntimeError, "admin login failed"):
                setup.admin_token()
            sleep.assert_not_called()


if __name__ == "__main__":
    unittest.main()
