# API Guide and Worked Examples

[Home](../README.md) · [Architecture](ARCHITECTURE.md) · [Swagger UI](http://localhost:8080/swagger-ui/index.html) · [Postman Collection](../postman/TaxEase.postman_collection.json)

All endpoints expect `Content-Type: application/json`. Protected endpoints require `Authorization: Bearer <accessToken>`.

## Accounts and Sessions

| Method | Path | Auth | Success |
| --- | --- | --- | --- |
| `POST` | `/api/auth/signup` | No | `201` with `UserResponse` |
| `POST` | `/api/auth/login` | No | `200` with `accessToken`, `refreshToken`, `user` |
| `GET` | `/api/users/me` | Yes | `200` with `UserResponse` |
| `POST` | `/api/auth/refresh` | Yes | `200` with rotated `accessToken` + `refreshToken` |
| `POST` | `/api/auth/logout` | Yes | `204 No Content` (revokes `jti` + refresh pair) |

### Register and log in
```json
// POST /api/auth/signup
{
  "fullName": "Asha Rao",
  "email": "asha@example.com",
  "password": "Password@123",
  "stateCode": "MH"
}
```
```json
// POST /api/auth/login
{
  "email": "asha@example.com",
  "password": "Password@123"
}
```

### Rotate before expiry
Send the active `Authorization: Bearer <accessToken>` header and current `refreshToken`:
```json
// POST /api/auth/refresh
{
  "refreshToken": "<REFRESH_TOKEN>"
}
```

## Invoices and Monthly Sales

| Method | Path | Success |
| --- | --- | --- |
| `POST` | `/api/invoices` | `201` with `DRAFT` invoice and generated number |
| `GET` | `/api/invoices` | `200` paged (`page`, `size`, `status`, `from`, `to`) |
| `GET` | `/api/invoices/{id}` | `200` invoice with item breakdown |
| `PUT` | `/api/invoices/{id}` | `200` updated `DRAFT` invoice |
| `DELETE` | `/api/invoices/{id}` | `204 No Content` (`DRAFT` only) |
| `PATCH` | `/api/invoices/{id}/status` | `200` transitioned status (`ISSUED`, `PAID`, `CANCELLED`) |
| `GET` | `/api/invoices/summary?month=2026-04` | `200` count, `totalSales`, `totalCgst`, `totalSgst`, `totalIgst` |

### Create the sample bill
Seller in `MH` creating an invoice dated `2026-04-01`:
```json
{
  "customerName": "Maple Stationery",
  "customerStateCode": "MH",
  "invoiceDate": "2026-04-01",
  "items": [
    { "description": "Laptop", "quantity": 2, "unitPrice": 50000, "gstRate": 18, "discountPercent": 10 },
    { "description": "Mouse", "quantity": 5, "unitPrice": 499, "gstRate": 5 }
  ]
}
```

| Customer State | SubTotal | CGST | SGST | IGST | Round Off | Grand Total |
| --- | ---: | ---: | ---: | ---: | ---: | ---: |
| `MH` (intra-state) | `92,495.00` | `8,162.38` | `8,162.37` | `0.00` | `+0.25` | `1,08,820.00` |
| `KA` (inter-state) | `92,495.00` | `0.00` | `0.00` | `16,324.75` | `+0.25` | `1,08,820.00` |

### Issue the bill and check April sales
```json
// PATCH /api/invoices/{id}/status
{ "status": "ISSUED" }
```
`GET /api/invoices/summary?month=2026-04` aggregates all `ISSUED` and `PAID` invoices for that month.

## Annual Tax and History

| Method | Path | Success |
| --- | --- | --- |
| `POST` | `/api/tax/calculate` | `201` with slab breakdown, rebate, cess, total tax, TDS |
| `GET` | `/api/tax/history` | `200` saved calculations (newest first) |

```json
// POST /api/tax/calculate
{
  "grossSalary": 1800000,
  "otherIncome": 50000,
  "financialYear": "2026-27"
}
```
Expected result: `taxableIncome = 17,75,000`, `slabTax = 1,55,000`, `cess = 6,200`, `totalTax = 1,61,200`, `monthlyTds = 13,433.33`, `effectiveTaxRate = 8.71`.

## End the Session and Interpret Errors

- `POST /api/auth/logout` returns `204` and invalidates the access `jti` + paired refresh token immediately.
- **Common status codes**: `400` validation/bad JSON/future date/invalid `gstRate`, `401` invalid credentials or revoked/expired JWT, `404` missing or another user's invoice, `409` duplicate email or editing a non-`DRAFT` invoice, `423` account locked after 5 failed logins (15 minutes), `429` login rate limit exceeded.
