package com.iams.api;

import com.iams.api.asset.AssetController;
import com.iams.api.error.ApiExceptionHandler;
import com.iams.service.AssetService;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.setup.MockMvcBuilders.standaloneSetup;

class ApiExceptionHandlerTest {

    @Test
    void unexpectedExceptionReturnsSanitizedProblemDetail() throws Exception {
        AssetService assetService = mock(AssetService.class);
        when(assetService.getAsset(1L))
                .thenThrow(new IllegalStateException("internal SQL and secret details"));
        MockMvc mockMvc = standaloneSetup(new AssetController(assetService))
                .setControllerAdvice(new ApiExceptionHandler())
                .build();

        mockMvc.perform(get("/api/assets/1"))
                .andExpect(status().isInternalServerError())
                .andExpect(content().contentTypeCompatibleWith(
                        "application/problem+json"
                ))
                .andExpect(jsonPath("$.status").value(500))
                .andExpect(jsonPath("$.title").value("Internal Server Error"))
                .andExpect(jsonPath("$.detail").value(
                        "An unexpected error occurred."
                ))
                .andExpect(jsonPath("$.instance").value("/api/assets/1"))
                .andExpect(content().string(org.hamcrest.Matchers.not(
                        org.hamcrest.Matchers.containsString(
                                "internal SQL and secret details"
                        )
                )));
    }
}
