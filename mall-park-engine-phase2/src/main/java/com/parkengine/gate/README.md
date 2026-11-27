# Gate Value Objects

- `EntryGate` represents a validated entry terminal number.
- `ExitGate` represents a validated exit terminal number.

Both are records and validate that their gate number is positive. They are identifiers passed to application workflows; they do not perform parking allocation or exit processing themselves.
