# Medi Track

Medi Track contains two separately started Spring Boot services in one repository: an HTTP API and a Telegram bot. The bot calls the API over HTTP with a Keycloak access token. PostgreSQL stores users, medications, and schedules; MongoDB stores daily medication intakes; Kafka delivers due reminders from the API to the bot.

## Features

- Register a Telegram user with `/start` and open the medication menu.
- Add, view, edit, and delete medications. A medication includes its name, active substance, strength, form, category, and personal instructions.
- Create, view, and delete medication schedules with treatment dates, dose times and amounts, interval, pause, intake instructions, and status.
- View today's doses and mark each dose as taken or skipped.
- Send Telegram reminders for scheduled doses.
- Hide the reply keyboard after saving a medication schedule.

Medication forms and categories are loaded by Flyway. The migration currently does not add sample medications, so add a medication in the bot to get started.

## Technology

- Java 21 and Spring Boot
- Telegram Bots long polling
- PostgreSQL with Spring Data JPA and Flyway
- MongoDB for intake records
- Kafka for reminder delivery
- Keycloak for OAuth 2.0 / OpenID Connect token issuance
- Docker Compose for local infrastructure or the full application stack

## Requirements

- Java 21 and Maven 3.9+ to run the app from your machine
- Docker Compose
- A Telegram bot token created through [BotFather](https://t.me/BotFather)
- A Keycloak admin password for the local development container

## Configuration

Create a `.env` file in the project root. It is ignored by Git; keep your bot token and database password private.

```properties
TELEGRAM_BOT_TOKEN=your-telegram-bot-token
DB_NAME=medication
DB_USER=medi_user
DB_PASSWORD=choose-a-local-password
AUTH_ISSUER_URI=http://localhost:8180/realms/medi-track
AUTH_AUDIENCE=medi-track-api
KEYCLOAK_ADMIN_USERNAME=admin
KEYCLOAK_ADMIN_PASSWORD=choose-a-local-admin-password
BOT_OAUTH_CLIENT_ID=medi-track-bot
BOT_OAUTH_CLIENT_SECRET=choose-a-long-random-client-secret
```

### API authentication

The `/v1/**` endpoints require an OAuth 2.0 access token. The application acts as a JWT resource server and validates the token signature, issuer, and audience. In Docker Compose, the defaults are `http://localhost:8180/realms/medi-track` and `medi-track-api`. The API container reads Keycloak's signing keys through the internal Compose address while validating the public issuer in the token.

### Automatic local Keycloak setup

Keycloak imports `keycloak/medi-track-realm.json` on first startup. The `keycloak-setup` service then waits for Keycloak, signs in to the master realm using `KEYCLOAK_ADMIN_USERNAME` and `KEYCLOAK_ADMIN_PASSWORD`, and applies the same configuration through the Admin API. It works when `medi-track` already exists: missing scopes, the audience mapper, and the bot client are created; existing managed settings and the client secret are updated. Users, other clients, and unrelated realm settings are preserved. The API and bot wait for successful setup before starting.

The confidential OpenID Connect client uses `BOT_OAUTH_CLIENT_ID` (default `medi-track-bot`) and `BOT_OAUTH_CLIENT_SECRET` from `.env`. Client authentication and service accounts are enabled; standard flow, implicit flow, and direct access grants are disabled. The default scopes are `medi-track.read`, `medi-track.write`, and `medi-track-api`; the audience mapper adds `AUTH_AUDIENCE` (default `medi-track-api`) to access tokens. No secret is stored in the realm JSON.

Start the stack normally with `docker compose up -d --build`. To reapply configuration to a running stack, including after changing the client secret, recreate the setup service and bot:

```bash
docker compose up -d --force-recreate keycloak-setup bot
```

Setup is safe to repeat and does not delete the realm or database volumes. A plain `docker compose restart keycloak` does not run the separate setup service; use the command above to reapply configuration. If setup fails, inspect `docker compose logs keycloak-setup`. For an existing Keycloak database, the admin credentials must match the existing master realm admin account; changing the bootstrap environment variables does not reset its password.

Keycloak is available at `http://localhost:8180`; sign in to the Admin Console using the admin credentials from `.env`.

The Telegram bot sends HTTP requests to the `/v1/**` API through `BotApiClient`. It requests a Keycloak access token with `client_credentials`, caches it until shortly before expiry, and adds it as a bearer token. Configure `BOT_OAUTH_CLIENT_ID` and `BOT_OAUTH_CLIENT_SECRET` in `.env`; Compose uses the internal Keycloak address for token requests. The API base URL defaults to `http://localhost:8080` for the current single-container setup and can be changed with `BOT_API_BASE_URL` when the bot and API run as separate services. Read requests require `medi-track.read`; create, update, and delete requests require `medi-track.write`.

Give each additional service its own Keycloak client and only the scopes it needs. For manual API calls, send the resulting access token as a bearer token:

```http
Authorization: Bearer <access-token>
```

You can request a token manually to check the setup. Use the client secret configured in `.env`:

```powershell
curl.exe -X POST "http://localhost:8180/realms/medi-track/protocol/openid-connect/token" `
  -H "Content-Type: application/x-www-form-urlencoded" `
  --data-urlencode "grant_type=client_credentials" `
  --data-urlencode "client_id=medi-track-bot" `
  --data-urlencode "client_secret=<client-secret>" `
  --data-urlencode "scope=medi-track.read medi-track.write"
```

Then call an API endpoint with the returned `access_token`:

```powershell
curl.exe "http://localhost:8080/v1/medication?chatId=123456" `
  -H "Authorization: Bearer <access-token>"
```

Tokens must be signed by the configured issuer, contain the configured API audience, and have the required OAuth scope. The API returns `401` for missing or invalid tokens and `403` when a valid token lacks a required scope. Keep client secrets in environment variables or a secret manager; do not commit them to source control or application properties.

This scope is for trusted machine clients. A future user-facing app needs a user login flow and user-specific authorization. It must use the authenticated user's identity from the token rather than trusting a `chatId` supplied by the caller. The current API uses `chatId` to scope bot operations and should only be reachable by clients trusted to act for Telegram users.

The default local application settings use PostgreSQL at `localhost:5438` with database `medication`, user `medi_user`, and password `medi_pwd`. MongoDB uses `localhost:27017` and the `DB_USER` and `DB_PASSWORD` values from `.env` (defaulting to `medi_user` and `medi_pwd`). Kafka is expected at `localhost:9092`.

For a local run, either use those database credentials or override the Spring connection settings with environment variables such as `SPRING_DATASOURCE_URL`, `SPRING_DATASOURCE_USERNAME`, and `SPRING_DATASOURCE_PASSWORD`. The Docker Compose app uses the `docker` Spring profile and connects to the services by their Compose hostnames.

## Run with Docker Compose

The Compose stack builds one image and starts it as two separate processes: `api` serves HTTP and owns database access; `bot` runs Telegram long polling, calls the API, and consumes reminder events from Kafka. Set `TELEGRAM_BOT_TOKEN`, `BOT_OAUTH_CLIENT_SECRET`, and `KEYCLOAK_ADMIN_PASSWORD` in `.env` before starting:

```bash
docker compose up --build -d
```

Useful local endpoints:

| Service | Address |
| --- | --- |
| API | `http://localhost:8080` |
| Keycloak Admin Console | `http://localhost:8180` |
| PostgreSQL | `localhost:5438` |
| MongoDB | `localhost:27017` |
| Kafka | `localhost:9092` |
| Kafka UI | `http://localhost:8081` |

View service logs with `docker compose logs -f api bot`. Stop the services with `docker compose down`. Named volumes retain database and Kafka data; add `-v` to `down` only if you intend to delete that data.

## Run the API from your machine

Start PostgreSQL, MongoDB, and Kafka from Compose:

```bash
docker compose up -d postgres_db mongodb kafka
```

Then start the API Spring Boot application in the default profile. The Telegram bot remains a separate Compose service:

```bash
./mvnw spring-boot:run
```

On Windows, use:

```powershell
./mvnw.cmd spring-boot:run
```

Flyway applies the PostgreSQL migrations on API startup.

## Use the Telegram bot

Open a conversation with `@medi_track_bot` and send `/start`. Choose **Medication menu** to add or list medications. From a medication card, choose **Schedule medication** and follow the prompts.

For a schedule, enter a positive treatment duration in days or `-` to provide an end date instead. Enter a start date in `YYYY-MM-DD` format; it can be today or a future date. When duration is supplied, the end date is calculated inclusively from the start date. Otherwise, provide an end date after the start date. Enter scheduled doses as a JSON array of `time` and `dosage` objects, for example:

```json
[
  {"time": "08:00", "dosage": "1 tablet"},
  {"time": "20:00", "dosage": "500 mg"}
]
```

The dose times use 24-hour `HH:mm` format. The bot checks that the dose value is a JSON array; each entry should include a valid time and a dose description. Use `-` at optional prompts to keep the current value while editing or to skip it when creating a schedule. Choose an `ACTIVE` schedule to receive reminders. After a schedule is saved, the bot hides the reply keyboard.

You can open today's dose list from the main menu or send `/show_today_medication_list`. Each dose can be marked **Medication taken** or **Medication skipped**.

## Scheduling and reminders

At startup, and every day at midnight in `Europe/Chisinau`, the API prepares that day's intake records. If it is 23:50 or later when the API starts, it also prepares the next day's records. Active schedules that cover the date are used to create the intake records.

Every minute, the API publishes due pending intakes to the Kafka topic `medication-events`. The bot consumes that topic and sends a Telegram reminder with the medication, dose, scheduled time, and any schedule instructions. Schedule times are interpreted in `Europe/Chisinau`; the today's list displays its scheduled timestamps in UTC.

## Build and tests

Package the application:

```bash
./mvnw package
```

On Windows:

```powershell
./mvnw.cmd package
```

Run the test suite with `./mvnw test` or `./mvnw.cmd test` on Windows. The current test suite includes an application context startup test.

## Project layout

- `src/main/java/.../telegram_bot` — Telegram update handling, menus, and conversation flows.
- `src/main/java/.../service` — medication, schedule, intake, and daily schedule logic.
- `src/main/java/.../domain` — PostgreSQL entities and repositories, domain models, and MongoDB documents.
- `src/main/java/.../schedule` — daily schedule preparation and due-intake dispatch jobs.
- `src/main/java/.../kafka` — reminder event producer and Telegram reminder consumer.
- `src/main/resources/db/migration` — Flyway schema and reference data migrations.
- `src/main/resources/application*.properties` — default and Docker-profile configuration.
- `docker-compose.yaml` and `Dockerfile` — local services and containerized application.
