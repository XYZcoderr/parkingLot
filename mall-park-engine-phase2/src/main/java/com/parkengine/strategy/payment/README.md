# Payment Strategy and Simulations

- `PaymentStrategy` defines `pay(Money)` and returns a `PaymentResult`.
- `CardPaymentStrategy`, `CashPaymentStrategy`, and `UPIPaymentStrategy` are simulations that generate references and report success.

These classes do not contact external processors or move real money. A production provider adapter must handle idempotency, provider references, timeouts, authenticated callbacks, and reconciliation. `ExitParkingService` calls the strategy outside the ticket monitor after claiming `PAYMENT_PROCESSING`.
