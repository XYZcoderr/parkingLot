# Phase 2 — Session 06: Pricing and Payment Abstractions

## Scope

Separated parking price calculation from payment processing. Preserved the original normal-day and weekend rates and the original minimum-one-hour billing rule.

## Added production classes

- `model/Money.java`: immutable monetary value carrying `BigDecimal` amount and `Currency`; rejects negative amounts and normalizes to two decimal places using HALF_UP.
- `strategy/pricing/PricingStrategy.java`: pricing contract returning `Money`.
- `strategy/pricing/NormalPricingStrategy.java`: original rates: Bike ₹20/hour, Car ₹50/hour, Truck ₹100/hour.
- `strategy/pricing/WeekendPricingStrategy.java`: original rates: Bike ₹40/hour, Car ₹100/hour, Truck ₹200/hour.
- `enums/PaymentStatus.java`: SUCCESS, FAILED, PENDING.
- `model/PaymentResult.java`: immutable structured outcome with optional transaction reference and message.
- `strategy/payment/PaymentStrategy.java`: payment contract accepting `Money` and returning `PaymentResult`.
- `UPIPaymentStrategy`, `CardPaymentStrategy`, `CashPaymentStrategy`: explicitly simulated payment implementations with method-specific references/messages.

## Design decisions

1. Pricing and payment are independent strategies: pricing determines the amount; payment attempts to collect that amount.
2. `BigDecimal` is used instead of `double` for decimal financial arithmetic.
3. `Money` carries currency to avoid silently treating an unqualified number as a monetary amount.
4. The original minimum-one-hour rule is preserved (`billableHours <= 0` is normalized to one hour). A future ticket lifecycle session should ensure the duration supplied to pricing is valid and correctly rounded.
5. Payment returns SUCCESS, FAILED, or PENDING rather than `void`.
6. Payment implementations are simulations only. They do not contact banks, card networks, or UPI providers and must not be represented as production payment integrations.
7. ExitGate, ParkingLot, and ticket payment lifecycle are not migrated in this session because they are absent from the modular project scaffold and belong to later sessions.

## Tests added

- `MoneyTest`: scale, currency, invalid values, multiplication.
- `PricingStrategyTest`: normal/weekend rates, minimum-hour rule, currency, null input.
- `PaymentStrategyTest`: method-specific simulated results, null input, failure/pending result representation.

## Verification

- Production source compiled with `javac --release 17`.
- Standalone Session 06 smoke test passed.
- JUnit tests were authored but not executed because Maven is unavailable in the environment.

## Deferred

- Integrating pricing and payment into ExitGate/application services.
- Ticket billing lifecycle and preventing ticket closure before successful payment.
- Payment idempotency, provider timeouts, reconciliation, refunds, and real provider integration.
- Currency conversion, tax, discounts, grace periods, and configurable rate tables.
