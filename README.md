# EventPlanner

**Portfolio:** [Zuberisalehe](https://zuberisalehe.github.io/my-website/) · [GitHub profile](https://github.com/zuberisalehe)


EventPlanner is a Java 17 / Spring Boot web app for planning Tanzanian events, tracking budgets, managing guests, and collecting RSVPs. The application defaults to demo-safe notification mode; external messaging and Google Calendar integrations are optional.

## Requirements

- JDK 17
- Maven 3.9+
- MySQL 8 or compatible TiDB instance for local application runs

Tests use the in-memory H2 database and do not require MySQL or provider credentials.

## Run locally

For a local preview without MySQL, use the H2 profile:

```powershell
mvn spring-boot:run -Dspring-boot.run.profiles=h2
```

The H2 database is in memory and is reset whenever the application stops.

For MySQL:

1. Create a database named `eventplanner` and a database user.
2. Set `DB_USER` and `DB_PASSWORD` for that database. The default JDBC URL is `jdbc:mysql://localhost:3306/eventplanner`.
3. Configure `JWT_SECRET` to a random secret of at least 64 characters. Do not use the development fallback outside local development.
4. Run:

   ```powershell
   mvn spring-boot:run
   ```

5. Open `http://localhost:8080`. Flyway applies `src/main/resources/db/migration` on startup.

Run the test suite with:

```powershell
mvn test
```

## Configuration

Configuration is supplied through environment variables; never commit credentials. Copy `.env.example` as a reference and set the variables in your shell or hosting platform.

| Variable | Purpose | Default |
| --- | --- | --- |
| `DB_URL` | JDBC URL (production profile) | Required with `prod` profile |
| `DB_USER`, `DB_PASSWORD` | Database credentials | `eventplanner` in local profile |
| `APP_BASE_URL` | Public application URL used in guest/reset links; include a deployed context path such as `/fet` | `http://localhost:8080` |
| `JWT_SECRET` | JWT signing secret | Development-only placeholder |
| `NOTIFICATIONS_MODE` | `mock` or `live` | `mock` |
| `MAIL_HOST`, `MAIL_PORT`, `MAIL_USER`, `MAIL_APP_PASSWORD`, `MAIL_FROM` | SMTP settings | Gmail SMTP host, port 587 |
| `AT_USERNAME`, `AT_API_KEY`, `AT_BASE_URL`, `AT_SENDER_ID` | Africa's Talking SMS settings | Sandbox username and sandbox URL |
| `WA_API_URL`, `WA_API_VERSION`, `WA_PHONE_NUMBER_ID`, `WA_ACCESS_TOKEN` | WhatsApp Cloud API settings | Graph API URL / v21.0; credentials unset |
| `WA_TEMPLATE_NAME`, `WA_TEMPLATE_LANG` | Approved WhatsApp template and locale | `event_invitation`, `sw` |
| `GOOGLE_CALENDAR_ENABLED`, `GOOGLE_CALENDAR_API_URL` | Enable Google Calendar API sync | `false`, Google Calendar v3 |
| `RATE_LIMIT_RPM` | Requests per minute per IP on public/auth routes | `30` |

Set `APP_BASE_URL` to the public address guests can open before sending invitations (for example, `https://example.com/fet` when deployed under `/fet`). Set `NOTIFICATIONS_MODE=live` only after configuring SMTP and the provider credentials for the channels you intend to use. The H2 profile can use `NOTIFICATIONS_MODE=live` for local email checks; otherwise it stays in mock mode. Each channel reports an unavailable/unconfigured result rather than claiming delivery; reminder responses include the personal RSVP URL as a manual fallback. SMS uses the Africa's Talking sandbox by default. Production SMS may require an approved Tanzanian sender ID and paid account.

Google Calendar sync requires an OAuth access token with calendar event write scope. The authenticated API accepts that token only for the request:

```http
POST /api/events/{eventId}/calendar
Authorization: Bearer <event-planner-token>
X-Google-Access-Token: <google-oauth-access-token>
```

When Google sync is disabled, no access token is supplied, or the provider is unavailable, the response points to the authenticated `.ics` download instead. The app does not persist Google access tokens.

## Deployment notes

- Activate the `prod` profile and configure `DB_URL`, `DB_USER`, `DB_PASSWORD`, `JWT_SECRET`, `APP_BASE_URL`, and required provider variables in the hosting secret store.
- Use HTTPS and a managed MySQL/TiDB database with TLS enabled. Configure the database allowlist and backups before launch.
- Keep `NOTIFICATIONS_MODE=mock` for demos; switch to `live` after verifying provider credentials, sender registration, templates, and pricing in the target region.
- Configure SMTP credentials and deliverability (SPF/DKIM) before relying on password reset email.
- Enable Google Calendar only after the OAuth client, consent screen, and calendar event scope are configured.
- Expose only the configured Actuator health/info endpoints; do not expose secrets or management endpoints publicly.
- Apply Flyway migrations at startup and retain database backups before deploying migration changes.

## Project references

- [Product requirements](./Event%20Planner%20PRD.html)
- [API collection](./docs/EventPlanner-Week3.postman_collection.json) (includes task and admin endpoints; use an ADMIN token for administration requests)
- [Manual test checklist](./docs/manual-testing-checklist.md)
