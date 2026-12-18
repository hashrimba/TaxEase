# How TaxEase works

A single Spring Boot application has three features. Each owns its controllers, services, entities, repositories and DTOs. The `common` package contains the state-code constraint, error handling and OpenAPI settings.

![Request flow from Postman through security and JPA to MySQL](architecture.png)

Open [the editable drawing](TaxEase.excalidraw) in Excalidraw. The four Mermaid diagrams below use standard Markdown fences. They can be edited in this file.

## 1. How a request gets through

```mermaid
flowchart TD
    C[Client] --> F{Signup or login?}
    F -- Yes --> A[Account controller]
    F -- No --> J{Signed, unexpired and active JWT?}
    J -- No --> E[401 JSON error]
    J -- Yes --> U[Authenticated user ID]
    U --> R[Controller and request validation]
    A --> S[Feature service]
    R --> S
    S --> B[Business rules and calculators]
    S --> D[Spring Data repositories]
    D --> M[(MySQL)]
    S --> O[Response DTO]
```

Spring Security derives the user ID from the token. Clients never supply an owner ID. For example, the invoice query checks both the invoice ID and user ID. Either a missing invoice or a different owner produces the same 404.

## 2. How two requests avoid the same number

```mermaid
sequenceDiagram
    actor Seller
    participant API as InvoiceController
    participant S as InvoiceService
    participant DB as MySQL
    Seller->>API: POST /api/invoices
    API->>S: create(userId, validated request)
    S->>DB: Lock seller row for this transaction
    S->>DB: Read or create counter for owner and financial year
    S->>S: Allocate number and calculate GST by item
    S->>DB: Save next sequence, invoice and items
    DB-->>S: Commit and release lock
    S-->>API: Invoice response with item IDs
    API-->>Seller: 201 Created
```

The seller already exists even for a first invoice. A second request for that seller waits for the first transaction. A failure rolls back the number and the invoice together. Another seller has a separate counter.

## 3. When an invoice can change

```mermaid
stateDiagram-v2
    [*] --> DRAFT
    DRAFT --> DRAFT: Edit within financial year
    DRAFT --> [*]: Delete
    DRAFT --> ISSUED: Issue
    ISSUED --> PAID: Record payment
    ISSUED --> CANCELLED: Cancel
```

Only issued and paid invoices contribute to monthly sales. A cancellation removes the invoice from its original month's summary. Deleting a draft keeps its old number reserved.

## 4. What the database remembers

```mermaid
erDiagram
    APP_USERS ||--o{ INVOICES : owns
    APP_USERS ||--o{ INVOICE_COUNTERS : allocates
    INVOICES ||--|{ INVOICE_ITEMS : contains
    APP_USERS ||--o{ TAX_CALCULATIONS : saves
    TAX_CALCULATIONS ||--|{ TAX_CALCULATION_SLABS : records
    APP_USERS ||--o{ REFRESH_TOKENS : receives
    REVOKED_TOKENS {
        string jti PK
        datetime expires_at
    }
    INVOICE_COUNTERS {
        bigint owner_id FK
        string financial_year
        int next_sequence
    }
```

A revoked JWT ID needs only an expiry time. The refresh row contains a digest and the ID of its paired access token. Tax history stores each slab's inputs and result, so a future change to the calculator leaves previous responses intact.

## Where to start reading

| Question | First class to open | Follow it to |
| --- | --- | --- |
| What verifies a token? | `SecurityConfiguration` | `JwtConfiguration` and `RevokedTokenValidator` |
| What happens after a bad password? | `AuthService.login` | `User.recordFailedAttempt` |
| Where does the final rupee come from? | `InvoiceService.create` | `InvoiceCalculator.calculate` |
| How do the tax bands work? | `TaxService.calculate` | `TaxCalculator.calculateSlabs` |
| What does a client see when input is wrong? | `ApiExceptionHandler` | `ApiError` |
