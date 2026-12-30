# Class diagrams

Diagrams reflect the Java types and dependencies in this project. A solid arrow indicates implementation or a direct dependency.

## SRP refactoring and constructor injection

```mermaid
classDiagram
    class ProblematicRegistrationManager {
        <<intentionally problematic BEFORE example>>
        -storedUsers Map~String, String~
        -simulatedEmailOutbox List~String~
        +register(name, email)
        -validateUser(name, email)
        -persistUser(emailKey, name)
        -sendRegistrationEmail(email)
    }
    class UserRegistrationService {
        +register(user) User
    }
    class UserValidator {
        <<interface>>
        +validate(user)
    }
    class DefaultUserValidator
    class UserRepository {
        <<interface>>
        +save(user)
        +findByEmail(email) Optional~User~
    }
    class InMemoryUserRepository
    class EmailSender {
        <<interface>>
        +sendRegistrationEmail(user)
    }
    class ConsoleEmailSender
    class User

    UserRegistrationService --> UserValidator
    UserRegistrationService --> UserRepository
    UserRegistrationService --> EmailSender
    DefaultUserValidator ..|> UserValidator
    InMemoryUserRepository ..|> UserRepository
    ConsoleEmailSender ..|> EmailSender
    UserRegistrationService ..> User
```

## Strategy

```mermaid
classDiagram
    class DiscountStrategy {
        <<interface>>
        +calculateDiscount(amount) double
    }
    class PercentageDiscountStrategy
    class FixedAmountDiscountStrategy
    class CheckoutService {
        +calculateDiscount(amount) double
        +calculateTotal(amount) double
    }
    CheckoutService --> DiscountStrategy
    PercentageDiscountStrategy ..|> DiscountStrategy
    FixedAmountDiscountStrategy ..|> DiscountStrategy
```

## Factory, Adapter, Repository, and Builder

```mermaid
classDiagram
    class NotificationSender {
        <<interface>>
        +send(recipient, message)
    }
    class EmailNotificationSender
    class NotificationSenderFactory {
        +create(type) NotificationSender
    }
    class NotificationType {
        <<enumeration>>
        EMAIL
        SMS
    }
    class LegacySmsGateway {
        <<interface>>
        +deliverTextMessage(mobileNumber, textContent)
    }
    class SimulatedLegacySmsGateway
    class LegacySmsGatewayAdapter
    EmailNotificationSender ..|> NotificationSender
    LegacySmsGatewayAdapter ..|> NotificationSender
    SimulatedLegacySmsGateway ..|> LegacySmsGateway
    NotificationSenderFactory ..> NotificationType
    NotificationSenderFactory ..> NotificationSender
    NotificationSenderFactory --> LegacySmsGateway
    LegacySmsGatewayAdapter --> LegacySmsGateway

    class UserRepository {
        <<interface>>
        +save(user)
        +findByEmail(email) Optional~User~
    }
    class InMemoryUserRepository
    InMemoryUserRepository ..|> UserRepository
    UserRepository ..> User

    class UserProfile {
        -name String
        -email String
        -phoneNumber String
        -address String
    }
    class UserProfile.Builder {
        +Builder(name, email)
        +phoneNumber(phoneNumber) Builder
        +address(address) Builder
        +build() UserProfile
    }
    UserProfile +-- UserProfile.Builder
```

`NotificationSenderFactory` is constructed with the `LegacySmsGateway` abstraction, and the SMS sender it creates is the adapter. `InMemoryUserRepository` is the concrete repository used by the runnable example.
