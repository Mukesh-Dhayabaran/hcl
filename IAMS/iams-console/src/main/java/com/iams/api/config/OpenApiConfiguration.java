package com.iams.api.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfiguration {

    @Bean
    public OpenAPI iamsOpenApi() {
        return new OpenAPI()
                .info(new Info()
                        .title("IAMS REST API")
                        .description("IT Asset Management System REST API. "
                                + "Authentication and authorization are not implemented yet.")
                        .version("1.0.0"));
    }
}
