# Design rationale

## 1. The original SRP violation

`ProblematicRegistrationManager` is the isolated, intentionally problematic BEFORE-refactoring example, and it is not used by the application. It validates user information, saves users in its own in-memory map, and simulates email notification by recording recipients in an outbox and printing a sent message. These are separate reasons to change: validation rules, storage behavior, or notification delivery could each change independently. Putting them together gives the class more than one responsibility.

## 2. The refactored registration design

The after-refactoring design gives each part a focused job. `DefaultUserValidator` checks the supplied user. `UserRepository` describes persistence, and `InMemoryUserRepository` stores users and rejects duplicate email addresses. `EmailSender` describes registration notification, and `ConsoleEmailSender` provides a simple runnable implementation. `UserRegistrationService` only coordinates the steps in order: validate, save, then notify. It does not contain validation, persistence, or email-delivery mechanics. This separated design replaces the combined responsibilities shown in the before example.

The in-memory repository is an adapter used to run the assignment without infrastructure; it is not durable storage. A JDBC/database implementation can implement `UserRepository` and be injected instead, leaving the registration service unchanged.

## 3. Strategy pattern

`DiscountStrategy` describes the discount calculation without choosing an algorithm. `PercentageDiscountStrategy` and `FixedAmountDiscountStrategy` implement that contract. `CheckoutService` receives the contract, so callers can choose a discount policy when wiring the service rather than adding conditionals to checkout for every new policy. The service validates amounts and caps a valid strategy's discount at the order value.

## 4. Constructor injection

`UserRegistrationService` takes `UserValidator`, `UserRepository`, and `EmailSender`; `CheckoutService` takes `DiscountStrategy`. Their constructors do not create concrete dependencies. `Main` is the composition point that wires real demonstration implementations, while tests can supply lightweight test doubles. This reduces tight coupling to specific implementations and makes ordering, failure, and output behavior testable without a database or notification service.

## 5. Factory pattern

When the caller asks for a notification channel, `NotificationSenderFactory` creates the sender for `EMAIL` or `SMS`. Callers use the shared `NotificationSender` interface and do not scatter channel-specific construction throughout business code. The factory is kept small because there are only two choices in this example.

## 6. Adapter pattern

The application expects `NotificationSender.send(recipient, message)`, while the simulated legacy API exposes `LegacySmsGateway.deliverTextMessage(mobileNumber, textContent)`. `LegacySmsGatewayAdapter` implements the application's interface and translates the call to the gateway's differently named API. `SimulatedLegacySmsGateway` only prints a message locally; no real external SMS provider is integrated.

## 7. Repository pattern

`UserRepository` expresses the operations registration needs—save a user and find one by email—without exposing storage details. `InMemoryUserRepository` is the current implementation. A database-backed implementation can replace it through constructor injection; `UserRegistrationService` continues to use the same abstraction and does not issue database operations itself.

## 8. Builder pattern

`UserProfile.Builder` makes required values (`name` and `email`) explicit and lets callers add optional `phoneNumber` and `address` fluently. It rejects missing required values before producing the profile, which keeps invalid profiles from being built and makes construction readable when optional fields are present.

## 9. Use patterns when they solve a real problem

Patterns are tools, not goals. Adding abstractions and factories where there is only one stable implementation can increase the number of files, make the call path harder to follow, and create extra coupling between abstractions that must be maintained together. In this example each requested pattern has a concrete purpose—replaceable persistence, interchangeable discount policies, channel creation, API adaptation, or readable multi-field construction—but a smaller real application should avoid patterns that do not address an actual change or testing need.
