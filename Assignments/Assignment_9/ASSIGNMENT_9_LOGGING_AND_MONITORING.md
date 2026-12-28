# Assignment 9 — Logging and Monitoring

## Project overview

This independent Spring Boot 3.5.16 project uses Java 21 and Maven. Its small operations API demonstrates request validation, business-rule handling, structured application logging, correlation IDs, and health monitoring.

## Logging framework and configuration

Spring Boot's default SLF4J API and Logback implementation are used; no additional logging backend is required. `application.properties` sets the default level to `INFO` and formats console entries with a timestamp, level, correlation ID, logger name, and message.

- **INFO** records application startup and successful operation completion.
- **WARN** records invalid requests and expected business-rule rejections.
- **ERROR** records unexpected request processing failures. Internal exception text is not returned to clients or included in the application log message.

## Correlation ID lifecycle

`CorrelationIdFilter` runs once per servlet request. It reuses `X-Correlation-ID` only when it contains 1–64 ASCII letters, digits, hyphens, or underscores; otherwise it creates a UUID. The selected ID is added to the response header and placed in SLF4J MDC as `correlationId` for log formatting. The filter removes that MDC entry in a `finally` block, including when request processing fails.

## Sensitive information

Application logs do not include request or response bodies, passwords, tokens, authorization headers, secrets, or unnecessary personal information. Validation and exception messages are generic; service logs contain only the validated operation type and item count. SQL logging is not enabled.

Sanitized sample log extract (fictional data):

```text
2026-12-28T18:20:15.123Z INFO  [case_42] c.h.a.service.OperationService - Operation completed: type=SYNC, itemCount=4
2026-12-28T18:20:16.456Z WARN  [case_43] c.h.a.api.ApiExceptionHandler - Request validation failed
2026-12-28T18:20:17.789Z ERROR [case_44] c.h.a.api.ApiExceptionHandler - Unexpected request processing failure
```

## Actuator health endpoint and security policy

Only the Actuator `health` endpoint is exposed at `GET /actuator/health`; health component details are hidden. Environment, beans, mappings, configuration properties, and other Actuator endpoints are not exposed. Health indicates application status and should be treated as operational information: in production, restrict access to trusted monitoring systems using network controls or an authenticated gateway. This project does not add an application security layer.

## Production monitoring checklist

1. **Availability:** probe `/actuator/health` from the deployment platform and alert on sustained non-healthy responses.
2. **Latency:** measure request latency by route, track percentiles, and alert against service objectives.
3. **Errors:** track HTTP 5xx rates and application error logs; correlate incidents with `X-Correlation-ID`.
4. **Resource utilization:** monitor CPU, memory, JVM heap and garbage collection, thread pools, and container limits.

## Run and demonstrate

Start the application:

```bash
mvn spring-boot:run
```

Submit a successful operation (the response includes the correlation ID):

```bash
curl -i -X POST http://localhost:8080/api/operations \
  -H "Content-Type: application/json" \
  -H "X-Correlation-ID: demo-123" \
  -d "{\"operation\":\"SYNC\",\"itemCount\":4}"
```

Validation failure:

```bash
curl -i -X POST http://localhost:8080/api/operations \
  -H "Content-Type: application/json" \
  -d "{\"operation\":\"INVALID\",\"itemCount\":0}"
```

Expected business-rule rejection:

```bash
curl -i -X POST http://localhost:8080/api/operations \
  -H "Content-Type: application/json" \
  -d "{\"operation\":\"REBUILD\",\"itemCount\":75}"
```

Check health:

```bash
curl -i http://localhost:8080/actuator/health
```
