# Spring Boot Fundamentals

A small Java 21 and Spring Boot 4.2.0 application demonstrating auto-configuration, profiles, typed configuration, Actuator, and conditional beans.

## Requirements

- JDK 21
- Maven 3.6.3 or later

## Build and test

```powershell
mvn clean verify
```

The tests load the application context with both profiles, check the `AppProperties` bindings, verify that the conditional feature bean exists in dev and is absent in prod, and exercise the HTTP controller using MockMvc.

## Run with the dev profile

```powershell
mvn spring-boot:run -Dspring-boot.run.profiles=dev
```

The dev profile listens on port `8081`, uses development-specific greeting settings, and enables the conditional feature.

## Run with the prod profile

```powershell
mvn spring-boot:run -Dspring-boot.run.profiles=prod
```

The prod profile listens on port `8080`, uses production-specific greeting settings, and disables the conditional feature.

Stop the running application with `Ctrl+C` before starting it with the other profile.

## Try the endpoints

With the dev profile running:

```powershell
Invoke-RestMethod http://localhost:8081/api/greetings
Invoke-RestMethod "http://localhost:8081/api/greetings?name=Spring"
Invoke-RestMethod http://localhost:8081/api/feature
Invoke-RestMethod http://localhost:8081/actuator/health
```

Use port `8080` instead when running the prod profile. The feature endpoint reports `enabled: true` in dev and `enabled: false` in prod. Actuator exposes the health and info endpoints over HTTP.

## View the auto-configuration report

```powershell
mvn spring-boot:run -Dspring-boot.run.profiles=dev -Dspring-boot.run.arguments=--debug
```

The `--debug` option logs the condition evaluation report, including matched and non-matched auto-configurations. The application also demonstrates `@ConditionalOnProperty`: the `DemoFeature` bean is created only when `app.feature.enabled=true`.
