# Maven Workflows

TaxEase includes the Maven Wrapper (`mvnw` / `mvnw.cmd`), so Maven does not need to be installed globally.

## Run all tests (in-memory H2)
```powershell
.\mvnw.cmd test
```

## Run a specific test class
```powershell
.\mvnw.cmd "-Dtest=InvoiceCalculatorTest,TaxCalculatorTest" test
```

## Build the executable JAR
```powershell
.\mvnw.cmd clean package -DskipTests
```

The JAR is written to `target/taxease-1.0.0-SNAPSHOT.jar`.
