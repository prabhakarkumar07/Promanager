package com.promanage.config;

import io.swagger.v3.oas.models.*;
import io.swagger.v3.oas.models.info.*;
import io.swagger.v3.oas.models.security.*;
import io.swagger.v3.oas.models.servers.Server;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.*;

import java.util.List;

@Configuration
public class OpenApiConfig {

    @Value("${spring.application.name}")
    private String appName;

    @Bean
    public OpenAPI openAPI() {
        return new OpenAPI()
            .info(new Info()
                .title("Issue Tracker API")
                .description("Production-grade Jira-like issue tracking system. " +
                    "Multi-tenant, JWT-secured REST API.")
                .version("1.0.0")
                .contact(new Contact()
                    .name("Platform Team")
                    .email("platform@company.com"))
                .license(new License().name("MIT")))
            .servers(List.of(
                new Server().url("http://localhost:8080").description("Local"),
                new Server().url("https://api-staging.company.com").description("Staging"),
                new Server().url("https://api.company.com").description("Production")
            ))
            .components(new Components()
                .addSecuritySchemes("bearerAuth",
                    new SecurityScheme()
                        .type(SecurityScheme.Type.HTTP)
                        .scheme("bearer")
                        .bearerFormat("JWT")
                        .description("JWT access token. Obtain via POST /api/v1/auth/login")))
            .addSecurityItem(new SecurityRequirement().addList("bearerAuth"));
    }
}
