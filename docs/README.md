# TaxEase Documentation

[Home](../README.md) · [Deployment](DEPLOYMENT.md) · [API Guide](API.md) · [Architecture](ARCHITECTURE.md) · [Diagrams](diagrams/README.md)

Use this map to jump directly from a feature to its API example, sequence flow, and Java implementation.

| Feature | API & Examples | Sequence Flow | Design & Classes |
| --- | --- | --- | --- |
| Signup, login & lockout | [Auth API](API.md#accounts-and-sessions) | [Login sequence](SEQUENCES.md#login-and-lockout) | [Auth classes](CLASSES.md#accounts-and-session-state) |
| JWT validation & logout | [Logout & errors](API.md#end-the-session-and-interpret-errors) | [Bearer & logout](SEQUENCES.md#bearer-validation-and-logout) | [JWT principal](CLASSES.md#how-a-jwt-becomes-the-controller-principal) |
| Refresh token rotation | [Refresh](API.md#rotate-before-expiry) | [Refresh sequence](SEQUENCES.md#refresh-rotation) | [Auth classes](CLASSES.md#accounts-and-session-state) |
| Create & edit GST invoice | [Invoice examples](API.md#create-the-sample-bill) | [Create](SEQUENCES.md#invoice-creation-and-rollback) · [Edit](SEQUENCES.md#editing-and-issuing-a-draft) | [GST classes](CLASSES.md#gst-input-calculation-and-persistence) · [GST split](ARCHITECTURE.md#gst-split-and-rounding) |
| Monthly sales summary | [April sales](API.md#issue-the-bill-and-check-april-sales) | [Monthly sales](SEQUENCES.md#monthly-sales) | [Invoice lifecycle](ARCHITECTURE.md#invoice-lifecycle-and-monthly-sales) |
| Annual income tax & history | [Tax examples](API.md#annual-tax-and-history) | [Tax sequence](SEQUENCES.md#annual-tax-and-history) | [Tax classes](CLASSES.md#annual-tax-and-history) |
