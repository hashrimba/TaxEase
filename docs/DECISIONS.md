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
