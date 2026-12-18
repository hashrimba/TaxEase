# Try the API

Import [the Postman collection](../postman/TaxEase.postman_collection.json) and choose **Run collection** in the listed order. It targets `http://127.0.0.1:8080`. Each run creates a synthetic seller, two invoices and three calculations, then deletes one draft. Use a disposable local database.

The runner generates credentials and keeps tokens in variables scoped to the run. No personal data or API keys are needed. For individual requests outside the runner, use your own signup and login, then supply `Authorization: Bearer <accessToken>`. Send JSON bodies with `Content-Type: application/json`.

## Routes

| Method | Path | Successful result |
| --- | --- | --- |
| POST | `/api/auth/signup` | 201 with public user details |
| POST | `/api/auth/login` | 200 with a 30-minute JWT, refresh token and user |
| GET | `/api/users/me` | 200 with the signed-in profile |
| POST | `/api/auth/refresh` | 200 with a new pair. Send the current bearer and a body containing `refreshToken` |
| POST | `/api/auth/logout` | 204. The pair stops working immediately |
| POST | `/api/invoices` | 201 with the draft number, line amounts and totals |
| GET | `/api/invoices` | 200 with `content` and `page` |
| GET | `/api/invoices/{id}` | 200 with invoice details |
| PUT | `/api/invoices/{id}` | 200 after replacing draft fields and items |
| DELETE | `/api/invoices/{id}` | 204 after removing a draft |
| PATCH | `/api/invoices/{id}/status` | 200 with the new status |
| GET | `/api/invoices/summary?month=2026-04` | 200 with counts, taxable sales and three GST components |
| POST | `/api/tax/calculate` | 201 with a saved calculation and seven slabs |
| GET | `/api/tax/history` | 200 with the user's calculations, newest first |

For the generated OpenAPI JSON, open `GET /v3/api-docs` (or Swagger UI at `/swagger-ui/index.html`). Signup, login, OpenAPI docs and Swagger UI are public; all other endpoints require `Authorization: Bearer <accessToken>`. Renew before expiry. Once the access token expires, sign in again.

## Example invoice

A seller in MH submits this body to `POST /api/invoices`.

```json
{
  "customerName": "Maple Stationery",
  "customerStateCode": "MH",
  "invoiceDate": "2026-04-01",
  "items": [
    {"description": "Laptop", "quantity": 2, "unitPrice": 50000, "gstRate": 18, "discountPercent": 10},
    {"description": "Mouse", "quantity": 5, "unitPrice": 499, "gstRate": 5}
  ]
}
```

| Customer | Taxable sales | CGST | SGST | IGST | Round off | Total |
| --- | ---: | ---: | ---: | ---: | ---: | ---: |
| MH | 92,495.00 | 8,162.38 | 8,162.37 | 0.00 | +0.25 | 1,08,820.00 |
| KA | 92,495.00 | 0.00 | 0.00 | 16,324.75 | +0.25 | 1,08,820.00 |

Supply 1–100 items. Quantity is a whole number from 1 through 10,00,000. Unit price is positive with up to 11 integer digits and two decimals. GST rates are 0, 5, 12, 18 and 28. Discount defaults to 0 and can reach 100 percent. The seller state comes from signup. See [the accepted two-letter codes](../src/main/java/com/taxease/common/StateCode.java).

Filter the invoice list with `?page=0&size=20&status=ISSUED&from=2026-04-01&to=2026-04-30`. All filters are optional. Page numbering starts at zero. Size defaults to 20 and tops out at 100. Both date boundaries are inclusive.

Use the same body for a draft replacement. To issue it, send `{"status":"ISSUED"}` to the status route. Then send either `PAID` or `CANCELLED` in that field. Only issued and paid invoices count toward sales.

## Example tax request

```json
{"grossSalary":1800000,"otherIncome":50000,"financialYear":"2026-27"}
```

After the 75,000 deduction, taxable income is 17,75,000. The seven bands contribute 0, 20,000, 40,000, 60,000, 35,000, 0 and 0. The result is 1,55,000 plus 6,200 cess, or **1,61,200**. Monthly TDS is 13,433.33 and the effective rate is 8.71%.

Omit `otherIncome` to use zero. Each successful calculation adds a history entry. The exercise uses fixed rates for every year.

## When something goes wrong

A duplicate email returns 409. Wrong credentials return 401. Five failures lock the account for 15 minutes and a subsequent attempt returns 423. Exceeding 60 login attempts from one IP in a minute returns 429. Invalid input returns 400. An edit to an issued invoice returns 409. A missing or foreign invoice returns 404.

```json
{
  "timestamp": "2026-04-01T10:00:00Z",
  "status": 404,
  "error": "Not Found",
  "message": "Invoice was not found",
  "path": "/api/invoices/42"
}
```
