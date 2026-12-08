# Reproducer: no warning for an enforced Content-Security-Policy header

`warn` mode, and `strict` mode in development mode, say nothing when the
response already has an enforced `Content-Security-Policy` header. The same
setup then fails with `strict` in production mode.

`ExistingCspHeaderFilter` sets `Content-Security-Policy: frame-ancestors 'self'`
on every response, like an application filter would. Two properties choose the
case:

- `vaadin.content-security-policy`: `warn` (default) or `strict`
- `repro.existing-header`: `enforced` (default), `report-only` or `none`

Vaadin 25.4.0-rc3, Spring Boot.

## Production mode

```
./mvnw package -DskipTests
java -jar target/spring-skeleton-1.0-SNAPSHOT.jar --vaadin.content-security-policy=warn
curl -sI http://localhost:8080/ | grep -i -e '^HTTP' -e content-security
```

Change the arguments for the other cases. Results:

| Mode | Existing header | Response | Log |
|---|---|---|---|
| `warn` | enforced | 200, both headers | nothing |
| `strict` | enforced | **500** | `IllegalStateException: The response already has a Content-Security-Policy header, but the 'contentSecurityPolicy=strict' setting requires Vaadin to send its own policy. …` |
| `strict` | none | 200, Vaadin's enforced header | nothing |
| `warn` | report-only | 200, only the app's report-only header | WARN `The response already has a Content-Security-Policy-Report-Only header, so Vaadin does not send its report-only policy …` |

## Development mode

```
./mvnw spring-boot:run -Dspring-boot.run.arguments="--vaadin.content-security-policy=strict"
curl -sI http://localhost:8080/ | grep -i -e '^HTTP' -e content-security
```

| Mode | Existing header | Response | Log |
|---|---|---|---|
| `warn` | enforced | 200, both headers | nothing |
| `strict` | enforced | 200, both headers | nothing |

## Expected

In the cases that log nothing today (`warn`, and `strict` in development mode,
with an enforced header), Vaadin logs a warning once that `strict` in
production mode will refuse the page because of this header, like the warning
for an existing report-only header in the last production row.
