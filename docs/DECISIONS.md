# Decisions

## v0.1 · Foundation

| Choice | Reason |
| --- | --- |
| One Java 17 / Spring Boot 3.5 application, Maven and packages by feature | Each request stays in one process. A reviewer can follow one feature without looking through unrelated controllers. |
| Plain Java, constructor injection and record DTOs | No generated application code or extra IDE plugins. |
| MySQL, Flyway migrations and Hibernate validation | The schema is explicit. Startup catches mapping mistakes. H2 in MySQL mode runs the same migrations in tests. |
| Close persistence at the service boundary and batch associated reads in groups of 32 | Controllers receive DTOs. Listing invoices need not fetch items one invoice at a time. |
| A shared clock in Asia/Kolkata and UTC timestamps | The seller's business date should not change with the server's timezone. |
| Environment variables, loopback binding, no Git remote | Keep credentials outside the project and the first draft private. No automatic publication. |
| Reject unknown fields and fractional integers | Catch typos and prevent silently truncating quantities. |
| Small commits with local tags | Each feature is reviewable from a known baseline. The local author is TaxEase Draft, independent of personal Git settings. |

## v0.2 · Input and errors

- Every error has timestamp, status, error, message and path. MVC exceptions keep their HTTP status and headers. Unexpected exceptions get a generic response.
- Return a single field error in a predictable order. Never reflect passwords or an entire rejected input.
- Validate the same uppercase state codes at signup and on invoices. Use one spelling per place so an alias cannot change the GST split. The list in StateCode is an application convention for this exercise.

## v0.3 · Accounts

- Store email in lowercase with a unique database constraint. A duplicate returns 409 even if two signup requests arrive together.
- Use BCrypt and a 72-byte UTF-8 limit. Never serialize the password hash. The public profile is a separate DTO.
- Lock one user row while checking a password. Persist failed attempts even when the service responds with 401. A success resets the count. Five consecutive failures lock the account for 15 minutes and subsequent attempts return 423.
- Use Spring Security's resource server with HS256, a private secret of at least 32 bytes and 30-minute bearer tokens. Verify the signature, issuer, subject, expiry and token ID. Only signup and login are public.
- Store the revoked ID until token expiry. Remove expired entries during logout. This adds one database check per authenticated request, which makes logout immediate without HTTP sessions.
