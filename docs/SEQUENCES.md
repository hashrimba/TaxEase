# Request Sequences

[Home](../README.md) · [Architecture](ARCHITECTURE.md) · [API Guide](API.md) · [Diagrams](diagrams/README.md)

## Login and Lockout

[SVG preview](diagrams/sequence-login.svg) · [Excalidraw source](diagrams/sequence-login.excalidraw)

```mermaid
sequenceDiagram
    actor Client
    participant C as AuthController
    participant S as AuthService
    participant DB as MySQL
    Client->>C: POST /api/auth/login
    C->>S: login(request)
    Note over S: Resilience4j @RateLimiter("login") -> 429 if exceeded
    S->>DB: SELECT user FOR UPDATE
    alt Account locked
        S-->>Client: 423 Locked
    else Bad password or unknown email
        S->>DB: increment failed_attempts (lock 15m on 5th)
        S-->>Client: 401 Invalid email or password
    else Valid credentials
        S->>DB: clear failures & save hashed refresh token
        S-->>Client: 200 LoginResponse (accessToken + refreshToken)
    end
```

## Bearer Validation and Logout

[SVG preview](diagrams/sequence-logout.svg) · [Excalidraw source](diagrams/sequence-logout.excalidraw)

```mermaid
sequenceDiagram
    actor Client
    participant Sec as SecurityFilterChain
    participant Val as RevokedTokenValidator
    participant C as AuthController
    participant DB as MySQL
    Client->>Sec: POST /api/auth/logout (Bearer JWT)
    Sec->>Val: check signature, exp, iss, and jti not in revoked_tokens
    Val-->>Sec: Valid -> UserAuthenticationToken(userId)
    Sec->>C: logout(authentication)
    C->>DB: insert jti into revoked_tokens & invalidate paired refresh token
    C-->>Client: 204 No Content
```

## Refresh Rotation

[SVG preview](diagrams/sequence-refresh.svg) · [Excalidraw source](diagrams/sequence-refresh.excalidraw)

```mermaid
sequenceDiagram
    actor Client
    participant C as AuthController
    participant S as AuthService
    participant DB as MySQL
    Client->>C: POST /api/auth/refresh (Bearer JWT + refreshToken)
    C->>S: refresh(userId, jwt, request)
    S->>DB: SELECT refresh_tokens WHERE token_hash=? FOR UPDATE
    alt Missing, expired, used, or mismatched access_id/user_id
        S-->>Client: 401 Invalid refresh token
    else Valid pair
        S->>DB: mark prior row used, revoke old jti, save new pair
        S-->>Client: 200 new LoginResponse
    end
```

## Invoice Creation and Rollback

[SVG preview](diagrams/sequence-invoice.svg) · [Excalidraw source](diagrams/sequence-invoice.excalidraw)

```mermaid
sequenceDiagram
    actor Seller
    participant C as InvoiceController
    participant S as InvoiceService
    participant Calc as InvoiceCalculator
    participant DB as MySQL
    Seller->>C: POST /api/invoices
    C->>S: create(userId, request)
    S->>DB: lock seller row (FOR UPDATE)
    S->>Calc: calculate(sellerState, customerState, items)
    S->>DB: allocate INV-FY-NNNN from invoice_counters & save invoice
    S-->>Seller: 201 Created (DRAFT)
```

## Editing and Issuing a Draft

[SVG preview](diagrams/sequence-edit.svg) · [Excalidraw source](diagrams/sequence-edit.excalidraw)

```mermaid
sequenceDiagram
    actor Seller
    participant C as InvoiceController
    participant S as InvoiceService
    participant DB as MySQL
    Seller->>C: PUT /api/invoices/{id} or PATCH /status
    C->>S: update / updateStatus(userId, id)
    S->>DB: findByIdAndOwnerId(id, userId)
    alt Not found or owned by another user
        S-->>Seller: 404 Not Found
    else Edit attempted on non-DRAFT
        S-->>Seller: 409 Conflict
    else Valid transition/edit
        S->>DB: save updated invoice/status
        S-->>Seller: 200 OK
    end
```

## Monthly Sales

[SVG preview](diagrams/sequence-month.svg) · [Excalidraw source](diagrams/sequence-month.excalidraw)

```mermaid
sequenceDiagram
    actor Seller
    participant C as InvoiceController
    participant DB as MySQL
    Seller->>C: GET /api/invoices/summary?month=2026-04
    C->>DB: aggregate ISSUED + PAID headers for owner in month
    C-->>Seller: 200 MonthlySummaryResponse
```

## Annual Tax and History

[SVG preview](diagrams/sequence-tax.svg) · [Excalidraw source](diagrams/sequence-tax.excalidraw)

```mermaid
sequenceDiagram
    actor User
    participant C as TaxController
    participant S as TaxService
    participant Calc as TaxCalculator
    participant DB as MySQL
    User->>C: POST /api/tax/calculate
    C->>S: calculate(userId, request)
    S->>Calc: calculate(grossSalary, otherIncome)
    S->>DB: save tax_calculations + 7 tax_calculation_slabs
    S-->>User: 201 Created (TaxResponse)
```
