# SOLIDDesignPatterns

A small Java 21 registration and checkout application demonstrating SRP, constructor injection, and four practical design patterns.

## Technologies

- Java 21
- Maven
- JUnit 5
- Standard Java APIs only at runtime; no database, web framework, or real notification provider

## Build, run, and test

From this directory:

```shell
mvn clean test
mvn package
java -cp target/classes com.hcl.assignment10.Main
```

## Assignment mapping

| Requirement | Implementation |
|---|---|
| SRP | `registration.before.ProblematicRegistrationManager` is a small, isolated before-refactoring illustration. `UserValidator`, `UserRepository`, `EmailSender`, and `UserRegistrationService` show the separated design. |
| Strategy | `DiscountStrategy`, `PercentageDiscountStrategy`, `FixedAmountDiscountStrategy`, and `CheckoutService`. |
| Constructor injection | `UserRegistrationService` and `CheckoutService` receive abstractions in their constructors; `Main` wires concrete implementations. |
| Factory | `NotificationSenderFactory` selects `EmailNotificationSender` or `LegacySmsGatewayAdapter`. |
| Adapter | `LegacySmsGatewayAdapter` translates `NotificationSender.send` into `LegacySmsGateway.deliverTextMessage`; `SimulatedLegacySmsGateway` is only a local simulation. |
| Repository | `UserRepository` is the persistence abstraction; `InMemoryUserRepository` stores users for this runnable example. |
| Builder | `UserProfile.Builder` handles required name/email and optional phone/address. |
| Design rationale and diagrams | `docs/design-rationale.md` and `docs/class-diagram.md`. |

`InMemoryUserRepository` is an in-memory persistence adapter, not durable storage. A JDBC-backed implementation can implement `UserRepository` and be supplied to `UserRegistrationService` without changing registration orchestration. Registration validates, saves, and only then sends its email notification. Duplicate emails are rejected case-insensitively.

Checkout uses `double` because the assignment's strategy API specifies it; binary floating-point is not appropriate for production financial calculations. The strategies and service reject invalid amounts, and checkout caps discounts at the order amount.
