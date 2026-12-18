# Data Model

[Home](../README.md) · [Architecture](ARCHITECTURE.md) · [Java Classes](CLASSES.md) · [Flyway Migrations](../src/main/resources/db/migration)

Flyway manages all schema creation and migrations (`V1`–`V4`) automatically at startup, and Hibernate validates the entities against the schema.

![Entity relationships across the 8 TaxEase tables](diagrams/erd.svg)

[Open full size](diagrams/erd.svg) · [Excalidraw source](diagrams/erd.excalidraw)

## Schema

```mermaid
erDiagram
    app_users ||--o{ refresh_tokens : authenticates
    app_users ||--o{ invoice_counters : allocates
    app_users ||--o{ invoices : owns
    invoices ||--|{ invoice_items : contains
    app_users ||--o{ tax_calculations : saves
    tax_calculations ||--|{ tax_calculation_slabs : records

    app_users {
        BIGINT id PK
        VARCHAR(50) full_name
        VARCHAR(254) email UK
        VARCHAR(100) password_hash
        VARCHAR(2) state_code
        INT failed_attempts
        TIMESTAMP locked_until "nullable"
    }
    refresh_tokens {
        BIGINT id PK
        VARCHAR(64) token_hash UK
        VARCHAR(36) access_id UK
        BIGINT user_id FK
        TIMESTAMP expires_at
        TIMESTAMP used_at "nullable"
    }
    revoked_tokens {
        VARCHAR(36) jti PK
        TIMESTAMP expires_at
    }
    invoice_counters {
        BIGINT id PK
        BIGINT owner_id FK
        VARCHAR(7) financial_year
        INT next_sequence
    }
    invoices {
        BIGINT id PK
        BIGINT owner_id FK
        VARCHAR(20) invoice_number
        VARCHAR(2) seller_state_code
        VARCHAR(100) customer_name
        VARCHAR(2) customer_state_code
        DATE invoice_date
        VARCHAR(12) status
        DECIMAL sub_total "19,2"
        DECIMAL total_cgst "19,2"
        DECIMAL total_sgst "19,2"
        DECIMAL total_igst "19,2"
        DECIMAL grand_total "19,2"
        DECIMAL round_off "19,2"
    }
    invoice_items {
        BIGINT id PK
        BIGINT invoice_id FK
        INT sort_order
        VARCHAR(250) description
        INT quantity
        DECIMAL unit_price "19,2"
        DECIMAL gst_rate "5,2"
        DECIMAL discount_percent "5,2"
        DECIMAL line_amount "19,2"
        DECIMAL discount_amount "19,2"
        DECIMAL taxable_value "19,2"
        DECIMAL gst_amount "19,2"
        DECIMAL cgst "19,2"
        DECIMAL sgst "19,2"
        DECIMAL igst "19,2"
    }
    tax_calculations {
        BIGINT id PK
        BIGINT owner_id FK
        VARCHAR(7) financial_year
        DECIMAL gross_salary "19,2"
        DECIMAL other_income "19,2"
        DECIMAL total_income "19,2"
        DECIMAL taxable_income "19,2"
        DECIMAL slab_tax "19,2"
        DECIMAL rebate "19,2"
        DECIMAL tax_after_rebate "19,2"
        DECIMAL cess "19,2"
        DECIMAL total_tax "19,2"
        DECIMAL monthly_tds "19,2"
        DECIMAL effective_tax_rate "9,2"
        TIMESTAMP calculated_at
    }
    tax_calculation_slabs {
        BIGINT id PK
        BIGINT calculation_id FK
        INT slab_order
        DECIMAL from_income "19,2"
        DECIMAL to_income "19,2 nullable"
        DECIMAL rate "5,2"
        DECIMAL tax "19,2"
    }
```

## Composite Constraints

| Table | Unique Columns | Purpose |
| --- | --- | --- |
| `invoice_counters` | `(owner_id, financial_year)` | Independent annual sequence per seller. |
| `invoices` | `(owner_id, invoice_number)` | Per-seller uniqueness for `INV-YYYY-YY-NNNN`. |
| `invoice_items` | `(invoice_id, sort_order)` | Preserves item order within an invoice. |
| `tax_calculation_slabs` | `(calculation_id, slab_order)` | Stores the 7 slab snapshots (`0..6`) per calculation. |

## Flyway Migrations

| Migration | Tables & Indexes Added |
| --- | --- |
| [V1__accounts_and_logout.sql](../src/main/resources/db/migration/V1__accounts_and_logout.sql) | `app_users`, `revoked_tokens` |
| [V2__invoices_and_counters.sql](../src/main/resources/db/migration/V2__invoices_and_counters.sql) | `invoices`, `invoice_items`, `invoice_counters`, owner/date/status indexes |
| [V3__income_tax_history.sql](../src/main/resources/db/migration/V3__income_tax_history.sql) | `tax_calculations`, `tax_calculation_slabs`, `(owner_id, calculated_at)` index |
| [V4__refresh_tokens.sql](../src/main/resources/db/migration/V4__refresh_tokens.sql) | `refresh_tokens`, expiry and active-user indexes |
