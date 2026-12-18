# Java Class Diagrams

[Home](../README.md) · [Architecture](ARCHITECTURE.md) · [Data Model](DATA-MODEL.md) · [Sequences](SEQUENCES.md)

Each module follows the same layered layout: `controller` -> `service` -> `repository` / `entity`, with `dto` records at the boundary. Pure calculators (`InvoiceCalculator`, `TaxCalculator`) have zero persistence dependencies.

## Accounts and Session State

```mermaid
classDiagram
    direction TB
    class AuthController {
        +signup()
        +login()
        +refresh()
        +logout()
    }
    class UserController {
        +me() UserResponse
    }
    class AuthService {
        +signup() UserResponse
        +login() LoginResponse
        +refresh() LoginResponse
        +logout() void
        +profile() UserResponse
    }
    class UserRepository {
        <<interface>>
        +findByEmailForUpdate()
        +findByIdForUpdate()
    }
    class RefreshTokenRepository {
        <<interface>>
        +findByTokenHashForUpdate()
        +invalidatePair()
    }
    class RevokedTokenRepository {
        <<interface>>
        +deleteByExpiresAtBefore()
    }
    class User {
        -int failedAttempts
        -Instant lockedUntil
        +recordFailedAttempt()
        +clearLoginFailures()
    }
    class RefreshToken {
        -String tokenHash
        -String accessId
        -Long userId
        +isUsableAt() boolean
        +markUsed()
    }
    class RevokedToken {
        -String jti
        -Instant expiresAt
    }
    AuthController --> AuthService
    UserController --> AuthService
    AuthService --> UserRepository
    AuthService --> RefreshTokenRepository
    AuthService --> RevokedTokenRepository
    UserRepository ..> User
    RefreshTokenRepository ..> RefreshToken
    RevokedTokenRepository ..> RevokedToken
```

`AuthService.login` is guarded by Resilience4j `@RateLimiter(name = "login")` (`429` above 60 calls/min) and locks the `User` row to record consecutive failures (`423` for 15 min after 5 failures).

## How a JWT Becomes the Controller Principal

```mermaid
classDiagram
    direction TB
    class SecurityConfiguration {
        -authenticationFrom(Jwt jwt) UserAuthenticationToken
    }
    class UserAuthenticationToken {
        -Long userId
        -Jwt jwt
        +getPrincipal() Object
        +getCredentials() Object
    }
    class RevokedTokenValidator {
        +validate(Jwt token)
    }
    AbstractAuthenticationToken <|-- UserAuthenticationToken
    SecurityConfiguration ..> UserAuthenticationToken : creates
    JwtConfiguration ..> RevokedTokenValidator : registers
    RevokedTokenValidator --> RevokedTokenRepository : checks jti
```

## GST Input, Calculation and Persistence

```mermaid
classDiagram
    direction TB
    class InvoiceController {
        +create()
        +list()
        +get()
        +update()
        +delete()
        +updateStatus()
        +summary()
    }
    class InvoiceService {
        +create() InvoiceResponse
        +get() InvoiceResponse
        +update() InvoiceResponse
        +delete() void
        +updateStatus() InvoiceResponse
        +summary() MonthlySummaryResponse
    }
    class InvoiceCalculator {
        +calculate() Calculation
        -validateGstRate()
    }
    class InvoiceRepository {
        <<interface>>
    }
    class InvoiceCounterRepository {
        <<interface>>
    }
    InvoiceController --> InvoiceService
    InvoiceService --> InvoiceCalculator
    InvoiceService --> InvoiceRepository
    InvoiceService --> InvoiceCounterRepository
```

## Annual Tax and History

```mermaid
classDiagram
    direction TB
    class TaxController {
        +calculate() TaxResponse
        +history() List~TaxResponse~
    }
    class TaxService {
        +calculate() TaxResponse
        +history() List~TaxResponse~
    }
    class TaxCalculator {
        +calculate() TaxResult
        -calculateSlabs() List~SlabResult~
    }
    class TaxCalculationRepository {
        <<interface>>
        +findByOwnerIdOrderByCalculatedAtDesc()
    }
    TaxController --> TaxService
    TaxService --> TaxCalculator
    TaxService --> TaxCalculationRepository
```
