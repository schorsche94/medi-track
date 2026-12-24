"""Reconcile the local bot's Keycloak configuration without replacing the realm."""

import json
import os
import sys
import time
from pathlib import Path
from urllib.error import HTTPError, URLError
from urllib.parse import quote, urlencode
from urllib.request import Request, urlopen


BASE_URL = os.environ.get("KEYCLOAK_URL", "http://keycloak:8080").rstrip("/")


def request(method, path, data=None, token=None, form=False):
    headers = {}
    if token:
        headers["Authorization"] = f"Bearer {token}"
    if data is not None:
        headers["Content-Type"] = (
            "application/x-www-form-urlencoded" if form else "application/json"
        )
        data = (urlencode(data) if form else json.dumps(data)).encode()
    with urlopen(Request(BASE_URL + path, data, headers, method=method), timeout=10) as response:
        body = response.read()
        return json.loads(body) if body else None


def admin_token():
    for attempt in range(90):
        try:
            return request("POST", "/realms/master/protocol/openid-connect/token", {
                "grant_type": "password",
                "client_id": "admin-cli",
                "username": os.environ["KEYCLOAK_ADMIN_USERNAME"],
                "password": os.environ["KEYCLOAK_ADMIN_PASSWORD"],
            }, form=True)["access_token"]
        except HTTPError as error:
            if error.code not in (404, 502, 503, 504):
                raise RuntimeError(
                    f"Keycloak admin login failed (HTTP {error.code}); check "
                    "KEYCLOAK_ADMIN_USERNAME and KEYCLOAK_ADMIN_PASSWORD against "
                    "the existing master realm admin account."
                ) from None
        except (URLError, TimeoutError):
            pass
        if attempt < 89:
            time.sleep(2)
    raise RuntimeError("Keycloak did not become ready for configuration")


def resolve(value):
    if isinstance(value, dict):
        return {key: resolve(item) for key, item in value.items()}
    if isinstance(value, list):
        return [resolve(item) for item in value]
    if isinstance(value, str) and value.startswith("${") and value.endswith("}"):
        return os.environ[value[2:-1]]
    return value


def configure(config, token):
    def api(method, path, data=None):
        return request(method, path, data, token)

    realm_path = "/admin/realms/" + quote(config["realm"], safe="")
    try:
        api("GET", realm_path)
    except HTTPError as error:
        if error.code != 404:
            raise
        api("POST", "/admin/realms", {
            key: value for key, value in config.items()
            if key not in ("clients", "clientScopes")
        })

    # Only enable an existing realm; preserve its users and other realm settings.
    api("PUT", realm_path, {"enabled": True})
    scope_ids = {}
    for desired_scope in config["clientScopes"]:
        scope = {key: value for key, value in desired_scope.items() if key != "protocolMappers"}
        scopes_path = realm_path + "/client-scopes"
        existing = next((item for item in api("GET", scopes_path)
                         if item["name"] == scope["name"]), None)
        if existing is None:
            api("POST", scopes_path, scope)
            existing = next(item for item in api("GET", scopes_path)
                            if item["name"] == scope["name"])
        scope_path = scopes_path + "/" + quote(existing["id"], safe="")
        scope["attributes"] = {**existing.get("attributes", {}), **scope.get("attributes", {})}
        api("PUT", scope_path, scope)
        scope_ids[scope["name"]] = existing["id"]
        mappers_path = scope_path + "/protocol-mappers/models"
        for mapper in desired_scope.get("protocolMappers", []):
            current = next((item for item in api("GET", mappers_path)
                            if item["name"] == mapper["name"]), None)
            if current:
                api("PUT", mappers_path + "/" + quote(current["id"], safe=""),
                    {**mapper, "id": current["id"]})
            else:
                api("POST", mappers_path, mapper)

    for desired_client in config["clients"]:
        clients_path = realm_path + "/clients"
        query = "?" + urlencode({"clientId": desired_client["clientId"]})
        matches = api("GET", clients_path + query)
        # Scope associations are managed separately, preserving other associations.
        client = {key: value for key, value in desired_client.items()
                  if key not in ("defaultClientScopes", "optionalClientScopes")}
        if not matches:
            api("POST", clients_path, client)
            matches = api("GET", clients_path + query)
        client_path = clients_path + "/" + quote(matches[0]["id"], safe="")
        api("PUT", client_path, client)
        for name in desired_client["defaultClientScopes"]:
            api("PUT", client_path + "/default-client-scopes/" + quote(scope_ids[name], safe=""))
    print("Keycloak realm, bot client, secret, scopes and audience configured.", flush=True)


def main():
    config = resolve(json.loads(Path(__file__).with_name("medi-track-realm.json").read_text()))
    configure(config, admin_token())


if __name__ == "__main__":
    try:
        main()
    except HTTPError as error:
        # Never print response bodies or request data, which may contain secrets.
        sys.exit(f"Keycloak configuration failed: HTTP {error.code} ({error.reason})")
    except (RuntimeError, URLError, TimeoutError, KeyError) as error:
        sys.exit(f"Keycloak configuration failed: {error}")
