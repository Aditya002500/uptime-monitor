# Uptime Monitor

A Java 21 and Spring Boot application that checks websites and TCP endpoints, records incidents and sends email when a service goes down or recovers. One application serves the REST API and the dashboard.

Based on [Ruchin Patel's uptime monitor](https://github.com/Ruchin25/uptime-monitor). The original demo assets in docs predate authentication and analytics.

## Run locally

With JDK 21 installed, run `./mvnw spring-boot:run` (Windows `mvnw.cmd spring-boot:run`). Open [the dashboard](http://127.0.0.1:8080), create an account and add an HTTP monitor for `http://127.0.0.1:8080/actuator/health`. The local profile stores H2 data in `./data/uptime.mv.db`.

For PostgreSQL 16, use `docker compose up --build`. Flyway manages the schema. Use `docker compose down` to stop and preserve data. Set DB_PASSWORD before first startup to override the local demo password. The database port stays internal to Compose.

Existing monitors from before authentication stay unassigned and paused. After registering, an administrator can assign specific records with a database update such as `UPDATE monitors SET owner_email = 'owner@example.org' WHERE id = 1 AND owner_email IS NULL;`. Back up existing data first.

## Demonstrate an outage

1. For the local Java profile, start a disposable server in an empty directory with `python3 -m http.server 9000 --bind 127.0.0.1`.
2. Add `http://127.0.0.1:9000/` with a five-second interval. Wait for UP.
3. Stop the disposable server. Check twice and open History. There should be one open incident.
4. Restart the disposable server. Check again to see the resolved incident, uptime and response times.

Eight worker threads run scheduled checks. A one-second scheduler skips monitors already queued or running. Network requests occur outside database transactions. A short row lock serializes incident updates. HTTP checks compare the exact status code without following redirects.

## Authentication and deployment limits

Passwords use BCrypt (10 characters minimum, 72 UTF-8 bytes maximum). Spring Security validates one-hour JWTs. The dashboard keeps the token in session storage. Sign-out clears it locally. A fresh signing key is generated on each restart unless JWT_SECRET contains a Base64-encoded random key of at least 32 bytes.

Keep this demo on loopback. Registration is open and email addresses are unverified. By default users can monitor any reachable host. Set MONITOR_HOSTS to a comma-separated list of trusted exact hostnames for new monitors. Before sharing with untrusted users, restrict outbound traffic at the network layer, enforce registration and request limits, verify addresses and use TLS. History is retained until monitor deletion.

## Optional email

Without SMTP configuration, state changes are logged. To enable JavaMailSender, export these variables before starting the app or Compose. Supply credentials privately.

```sh
export SPRING_MAIL_HOST=smtp.example.org
export SPRING_MAIL_PORT=587
export SPRING_MAIL_USERNAME=sender@example.org
export MAIL_FROM=sender@example.org
export SPRING_MAIL_PROPERTIES_MAIL_SMTP_AUTH=true
export SPRING_MAIL_PROPERTIES_MAIL_SMTP_STARTTLS_ENABLE=true
export SPRING_MAIL_PROPERTIES_MAIL_SMTP_STARTTLS_REQUIRED=true
# Set SPRING_MAIL_PASSWORD in the environment.
```

The first failed check opens an incident. Further failures produce no additional email until recovery. Delivery is best effort after commit. Failed sends are logged without retries.

## REST API

POST JSON with email and password to `/api/auth/register` or `/api/auth/login`. Use the returned token for authenticated requests.

```sh
curl http://127.0.0.1:8080/api/monitors \
  -H "Authorization: Bearer $TOKEN" -H 'Content-Type: application/json' \
  -d '{"name":"Example","type":"HTTP","target":"https://example.com","intervalSeconds":60}'
```

TCP targets use host:port. Intervals range from 5 to 86400 seconds and timeouts from 100 to 30000 ms. Defaults are 60 seconds, 5000 ms and HTTP 200.

| Method | Path | Result |
|---|---|---|
| GET, POST | /api/monitors | List or create |
| GET, DELETE | /api/monitors/{id} | Fetch or delete with history |
| PATCH | /api/monitors/{id}/enabled?value=false | Pause scheduled checks |
| POST | /api/monitors/{id}/check | Run immediately |
| GET | /api/status | Latest status for each owned monitor |
| GET | /api/monitors/{id}/analytics | All-time successful checks divided by all checks, average milliseconds including failures and count |
| GET | /api/monitors/{id}/history?page=0 | Newest first, 50 results per page |
| GET | /api/monitors/{id}/incidents | Latest 100 incidents, open or resolved |
| GET | /actuator/health | Public application health |
| GET | /actuator/prometheus | Application metrics with bearer token |

## Tests

Run `./mvnw clean verify`. JUnit exercises HTTP and TCP probes against local servers. The Spring integration test uses H2, MockMvc and a mocked mail sender to verify authentication, account isolation, incident transitions, analytics and deletion.
