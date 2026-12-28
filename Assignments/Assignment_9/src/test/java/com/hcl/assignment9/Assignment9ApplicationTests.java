package com.hcl.assignment9;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.Level;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.classic.spi.ThrowableProxyUtil;
import ch.qos.logback.core.read.ListAppender;
import com.hcl.assignment9.api.OperationRequest;
import com.hcl.assignment9.api.ApiExceptionHandler;
import com.hcl.assignment9.monitoring.CorrelationIdFilter;
import com.hcl.assignment9.service.OperationService;
import java.util.UUID;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.test.json.JsonCompareMode;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;

@SpringBootTest
@AutoConfigureMockMvc
class Assignment9ApplicationTests {

    private static final String CORRELATION_HEADER = "X-Correlation-ID";

    @Autowired
    private MockMvc mockMvc;

    @MockitoSpyBean
    private OperationService operationService;

    @AfterEach
    void clearMdc() {
        MDC.clear();
    }

    @Test
    void reusesValidCorrelationIdAndReturnsItInResponse() throws Exception {
        String correlationId = "review-123_test";

        mockMvc.perform(post("/api/operations")
                        .header(CORRELATION_HEADER, correlationId)
                        .contentType("application/json")
                        .content("""
                                {"operation":"SYNC","itemCount":4}
                                """))
                .andExpect(status().isOk())
                .andExpect(header().string(CORRELATION_HEADER, correlationId))
                .andExpect(jsonPath("$.processedItems").value(4));

        assertThat(MDC.get("correlationId")).isNull();
    }

    @Test
    void generatesCorrelationIdWhenHeaderIsMissing() throws Exception {
        String generatedId = mockMvc.perform(get("/actuator/health"))
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getHeader(CORRELATION_HEADER);

        assertThat(UUID.fromString(generatedId)).isNotNull();
        assertThat(MDC.get("correlationId")).isNull();
    }

    @Test
    void replacesInvalidCorrelationId() throws Exception {
        String generatedId = mockMvc.perform(get("/actuator/health")
                        .header(CORRELATION_HEADER, "invalid id;not-safe"))
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getHeader(CORRELATION_HEADER);

        assertThat(generatedId).isNotEqualTo("invalid id;not-safe");
        assertThat(UUID.fromString(generatedId)).isNotNull();
    }

    @Test
    void clearsMdcAfterBusinessRuleFailure() throws Exception {
        mockMvc.perform(post("/api/operations")
                        .header(CORRELATION_HEADER, "business-rule-test")
                        .contentType("application/json")
                        .content("""
                                {"operation":"REBUILD","itemCount":75}
                                """))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(header().string(CORRELATION_HEADER, "business-rule-test"));

        assertThat(MDC.get("correlationId")).isNull();
    }

    @Test
    void returnsSanitizedValidationFailure() throws Exception {
        mockMvc.perform(post("/api/operations")
                        .contentType("application/json")
                        .content("""
                                {"operation":"INVALID","itemCount":0}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_FAILED"))
                .andExpect(jsonPath("$.message").value("Request validation failed"))
                .andExpect(content().string(org.hamcrest.Matchers.not(
                        org.hamcrest.Matchers.containsString("INVALID"))));
    }

    @Test
    void actuatorExposesHealthWithoutDetails() throws Exception {
        mockMvc.perform(get("/actuator/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("UP"))
                .andExpect(jsonPath("$.components").doesNotExist());

        mockMvc.perform(get("/actuator/env")).andExpect(status().isNotFound());
    }

    @Test
    void applicationLogsDoNotIncludeRejectedInput() throws Exception {
        Logger rootLogger = (Logger) LoggerFactory.getLogger(Logger.ROOT_LOGGER_NAME);
        ListAppender<ILoggingEvent> appender = new ListAppender<>();
        appender.start();
        rootLogger.addAppender(appender);
        String sensitiveMarker = "PRIVATE_SENTINEL_4821";

        try {
            mockMvc.perform(post("/api/operations")
                            .contentType("application/json")
                            .content("""
                                    {"operation":"PRIVATE_SENTINEL_4821","itemCount":1}
                                    """))
                    .andExpect(status().isBadRequest());
        } finally {
            rootLogger.detachAppender(appender);
            appender.stop();
        }

        assertThat(appender.list)
                .extracting(ILoggingEvent::getFormattedMessage)
                .doesNotContain(sensitiveMarker);
    }

    @Test
    void clearsMdcWhenDownstreamFilterChainThrows() {
        MDC.clear();
        CorrelationIdFilter filter = new CorrelationIdFilter();
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.addHeader(CORRELATION_HEADER, "exception-path-test");
        MockHttpServletResponse response = new MockHttpServletResponse();
        IllegalStateException failure = new IllegalStateException("controlled downstream failure");

        try {
            assertThatThrownBy(() -> filter.doFilter(request, response, (servletRequest, servletResponse) -> {
                assertThat(MDC.get(CorrelationIdFilter.MDC_KEY)).isEqualTo("exception-path-test");
                throw failure;
            })).isSameAs(failure);

            assertThat(MDC.get(CorrelationIdFilter.MDC_KEY)).isNull();
        } finally {
            MDC.clear();
        }
    }

    @Test
    void unexpectedServiceFailureReturnsSanitizedErrorAndLogsAtError() throws Exception {
        String sensitiveMarker = "INTERNAL_EXCEPTION_SECRET_TEST_MARKER";
        String internalMessage = "unexpected backend failure: " + sensitiveMarker;
        doThrow(new IllegalStateException(internalMessage))
                .when(operationService)
                .process(any(OperationRequest.class));

        Logger rootLogger = (Logger) LoggerFactory.getLogger(Logger.ROOT_LOGGER_NAME);
        ListAppender<ILoggingEvent> appender = new ListAppender<>();
        appender.start();
        rootLogger.addAppender(appender);

        try {
            mockMvc.perform(post("/api/operations")
                            .contentType("application/json")
                            .content("""
                                    {"operation":"SYNC","itemCount":4}
                                    """))
                    .andExpect(status().isInternalServerError())
                    .andExpect(content().json("""
                            {"code":"INTERNAL_ERROR","message":"An unexpected error occurred"}
                            """, JsonCompareMode.STRICT));
        } finally {
            rootLogger.detachAppender(appender);
            appender.stop();
        }

        verify(operationService).process(any(OperationRequest.class));
        assertThat(appender.list)
                .anySatisfy(event -> {
                    assertThat(event.getLevel()).isEqualTo(Level.ERROR);
                    assertThat(event.getLoggerName()).isEqualTo(ApiExceptionHandler.class.getName());
                    assertThat(event.getFormattedMessage())
                            .isEqualTo("Unexpected request processing failure");
                });

        assertThat(appender.list)
                .allSatisfy(event -> {
                    String throwableDetails = event.getThrowableProxy() == null
                            ? ""
                            : ThrowableProxyUtil.asString(event.getThrowableProxy());
                    assertThat(event.getFormattedMessage()).doesNotContain(internalMessage, sensitiveMarker);
                    assertThat(throwableDetails).doesNotContain(internalMessage, sensitiveMarker);
                });
    }
}
