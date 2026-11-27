# Pricing Strategy Implementations

The `PricingStrategy` contract is owned by `model`. This package contains implementations:

- `NormalPricingStrategy`: original normal-day hourly rates.
- `WeekendPricingStrategy`: original weekend hourly rates.

Rates use `BigDecimal` and are converted to `Money` in INR. The existing rule charges at least one billable hour. Missing configuration produces `PricingConfigurationException`. These are domain pricing policies, not payment providers.
