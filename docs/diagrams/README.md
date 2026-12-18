# Diagram Index

[Home](../../README.md) · [Architecture](../ARCHITECTURE.md) · [Data Model](../DATA-MODEL.md) · [Java Classes](../CLASSES.md) · [Sequences](../SEQUENCES.md)

Each diagram includes a rendered **SVG** preview and an editable **Excalidraw** source file.

## Structure and Business Rules

| Diagram | Preview | Editable Source | Guide |
| --- | --- | --- | --- |
| System overview | [SVG](system.svg) | [Excalidraw](system.excalidraw) | [Architecture](../ARCHITECTURE.md#request-handling) |
| Deployment & Compose | [SVG](deployment.svg) | [Excalidraw](deployment.excalidraw) | [Deployment](../DEPLOYMENT.md) |
| Entity relationships (ERD) | [SVG](erd.svg) | [Excalidraw](erd.excalidraw) | [Data Model](../DATA-MODEL.md) |
| Concurrent invoice numbering | [SVG](invoice-race.svg) | [Excalidraw](invoice-race.excalidraw) | [Architecture](../ARCHITECTURE.md#invoice-number-allocation) |
| Invoice lifecycle states | [SVG](invoice-state.svg) | [Excalidraw](invoice-state.excalidraw) | [Architecture](../ARCHITECTURE.md#invoice-lifecycle-and-monthly-sales) |
| GST split & rounding | [SVG](gst.svg) | [Excalidraw](gst.excalidraw) | [Architecture](../ARCHITECTURE.md#gst-split-and-rounding) |
| Income tax slabs & rebate | [SVG](annual-tax.svg) | [Excalidraw](annual-tax.excalidraw) | [Architecture](../ARCHITECTURE.md#annual-income-tax) |

## Request Sequences

| Sequence | Preview | Editable Source | Mermaid Diagram |
| --- | --- | --- | --- |
| Login & lockout | [SVG](sequence-login.svg) | [Excalidraw](sequence-login.excalidraw) | [Mermaid](../SEQUENCES.md#login-and-lockout) |
| Bearer validation & logout | [SVG](sequence-logout.svg) | [Excalidraw](sequence-logout.excalidraw) | [Mermaid](../SEQUENCES.md#bearer-validation-and-logout) |
| Refresh token rotation | [SVG](sequence-refresh.svg) | [Excalidraw](sequence-refresh.excalidraw) | [Mermaid](../SEQUENCES.md#refresh-rotation) |
| Invoice creation & rollback | [SVG](sequence-invoice.svg) | [Excalidraw](sequence-invoice.excalidraw) | [Mermaid](../SEQUENCES.md#invoice-creation-and-rollback) |
| Editing & issuing a draft | [SVG](sequence-edit.svg) | [Excalidraw](sequence-edit.excalidraw) | [Mermaid](../SEQUENCES.md#editing-and-issuing-a-draft) |
| Monthly sales summary | [SVG](sequence-month.svg) | [Excalidraw](sequence-month.excalidraw) | [Mermaid](../SEQUENCES.md#monthly-sales) |
| Annual tax & history | [SVG](sequence-tax.svg) | [Excalidraw](sequence-tax.excalidraw) | [Mermaid](../SEQUENCES.md#annual-tax-and-history) |
