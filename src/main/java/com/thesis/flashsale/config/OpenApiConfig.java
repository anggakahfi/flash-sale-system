package com.thesis.flashsale.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.info.Contact;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Configuration for Swagger/OpenAPI documentation.
 * Accessible at http://localhost:8080/swagger-ui.html
 */
@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI customOpenAPI() {
        return new OpenAPI()
                .info(new Info()
                        .title("Flash Sale Concurrency System API")
                        .version("1.0.0")
                        .description("REST API for analyzing concurrency control strategies in flash sale systems. " +
                                "Supports three strategies: NO_LOCK (baseline), OPTIMISTIC (version-based locking), " +
                                "and REDIS (atomic operations).")
                        .contact(new Contact()
                                .name("Thesis Project")
                                .email("student@university.edu")));
    }
}