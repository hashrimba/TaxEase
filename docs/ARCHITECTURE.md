# TaxEase Architecture

[Home](../README.md) · [API Guide](API.md) · [Data Model](DATA-MODEL.md) · [Java Classes](CLASSES.md) · [Sequences](SEQUENCES.md)

TaxEase is a modular monolith split into `auth`, `invoice`, `tax`, and `common` packages. Each feature owns its `controller`, `service`, `entity`, `repository`, and `dto` subpackages (`auth` also has `security`).

![Request flow through Spring Security and MVC to MySQL](diagrams/system.svg)

[Open full size](diagrams/system.svg) · [Excalidraw source](diagrams/system.excalidraw)

## Request Handling

- **Public routes**: `POST /api/auth/signup`, `POST /api/auth/login`, `/v3/api-docs/**`, `/swagger-ui/**`, `/actuator/health/**`, and `/actuator/info` (plus `/h2-console/**` when `mode=h2`).
- **Protected routes**: require `Authorization: Bearer <accessToken>`. `JwtConfiguration` validates signature, issuer, expiry, and `RevokedTokenValidator` (`revoked_tokens` table).
- **Principal extraction**: `SecurityConfiguration` converts the JWT `sub` claim into `UserAuthenticationToken` (`Long userId`). Services scope every query by `ownerId`, returning `404` on missing or foreign invoices so IDs are not leaked.
- **Error contract**: `ApiExceptionHandler` maps validation, JSON parse, and `ApiException` failures to `{ timestamp, status, error, message, path }`.

## Invoice Number Allocation

![Concurrent invoice creation locking the seller row](diagrams/invoice-race.svg)

- Format: `INV-<FY>-<0001>` per user (financial year runs April–March; `2026-03-31` -> `2025-26`, `2026-04-01` -> `2026-27`).
- `InvoiceService.create` locks the seller (`app_users`) with a pessimistic write lock before reading/creating the `invoice_counters` row, preventing duplicate numbers under concurrent requests. Any failure rolls back both the invoice and the sequence increment.

## GST Split and Rounding

![GST split and per-item rounding flow](diagrams/gst.svg)

- Every money value uses `BigDecimal` with `RoundingMode.HALF_UP` to 2 decimals.
- Per item: `gstAmount = round(taxableValue * gstRate / 100)`.
  - **Intra-state** (`sellerStateCode == customerStateCode`): `CGST = round(gstAmount / 2)`, `SGST = gstAmount - CGST`.
  - **Inter-state**: `IGST = gstAmount`, `CGST = 0`, `SGST = 0`.
- Totals: `grandTotal = round(subTotal + all GST)` to nearest rupee (`0` decimals); `roundOff = grandTotal - rawTotal`.

## Invoice Lifecycle and Monthly Sales

![Invoice state transitions](diagrams/invoice-state.svg)

- Allowed transitions: `DRAFT -> ISSUED -> PAID`, or `ISSUED -> CANCELLED`.
- Only `DRAFT` invoices can be edited (`PUT`) or deleted (`DELETE`). Editing an `ISSUED` invoice returns `409`.
- `GET /api/invoices/summary?month=YYYY-MM` aggregates only `ISSUED` and `PAID` invoices.

## Annual Income Tax

![Progressive income tax bands and rebate](diagrams/annual-tax.svg)

- `totalIncome = grossSalary + otherIncome`
- `taxableIncome = max(0, totalIncome - 75,000)`
- Progressive 7-slab tax (`0%` up to 4L, `5%` 4–8L, `10%` 8–12L, `15%` 12–16L, `20%` 16–20L, `25%` 20–24L, `30%` above 24L).
- Rebate: if `taxableIncome <= 12,00,000`, tax after rebate becomes `0`.
- `cess = 4%` of tax after rebate; `totalTax = taxAfterRebate + cess`; `monthlyTds = totalTax / 12`; `effectiveTaxRate = totalTax / totalIncome * 100`.
- Each calculation and its 7 slab snapshots are persisted to `tax_calculations` and `tax_calculation_slabs`.
