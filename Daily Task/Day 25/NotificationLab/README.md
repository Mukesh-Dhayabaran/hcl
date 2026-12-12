# NotificationLab

A small Java 21 Maven application demonstrating Spring Framework Core concepts without Spring Boot.

## Requirements

- JDK 21
- Maven 3.8 or newer

## Run

From the project directory:

```shell
mvn test
mvn exec:java
```

## Concepts demonstrated

- **IoC and constructor injection:** Spring creates `NotificationService` and supplies its dependencies through its constructor.
- **Stereotype annotations:** `@Component` registers email and SMS senders, `@Service` registers the service, and `@Repository` registers the in-memory history repository.
- **Java configuration:** `@Configuration` enables component scanning and defines a prototype `NotificationRequest` through `@Bean`.
- **Bean selection:** `EmailNotificationSender` is marked `@Primary`, so an unqualified `NotificationSender` resolves to email. The service uses `@Qualifier("smsNotificationSender")` to inject SMS explicitly.
- **Bean scopes:** Separate `ApplicationContext` lookups retrieve the singleton `NotificationService` and two prototype `NotificationRequest` instances. The entry point compares their identity hash codes and object references.
- **Lifecycle callbacks:** The singleton service logs initialization from `@PostConstruct` and shutdown from `@PreDestroy` when the context is closed. Prototype beans are not expected to receive automatic destruction callbacks.
- **ApplicationContext:** The entry point creates an `AnnotationConfigApplicationContext`, retrieves beans, sends both notifications, reads history, and closes the context.

The JUnit tests cover sender selection and behavior, scope identity, and singleton lifecycle callbacks.
