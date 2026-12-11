package com.teachus.backend.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {

    public static final String BEARER_AUTH = "bearerAuth";

    @Bean
    public OpenAPI teachUsOpenApi() {
        return new OpenAPI()
                .info(new Info()
                        .title("Teach Us College Management API")
                        .version("v1")
                        .description("""
                                REST API for Teach Us Student & Parent APK and Faculty & Admin APK.
                                
                                ### Authentication & Authorization
                                - Authenticate via `POST /api/v1/auth/login` to obtain JWT `accessToken` and `refreshToken`.
                                - Supply `Authorization: Bearer <accessToken>` for protected endpoints.
                                - Role permissions enforced strictly server-side: `STUDENT`, `PARENT`, `FACULTY`, `ADMIN`.
                                - Parents can only access ward data explicitly linked in `student_parent_mappings`.
                                
                                ### Standard Error Codes
                                - `INVALID_CREDENTIALS` (401)
                                - `SESSION_EXPIRED` / `TOKEN_REVOKED` (401)
                                - `ACCOUNT_DEACTIVATED` / `ROLE_FORBIDDEN` (403)
                                - `ACCOUNT_LOCKED` / `TOO_MANY_REQUESTS` (423 / 429)
                                - `VALIDATION_ERROR` (400)
                                - `RESOURCE_NOT_FOUND` (404)
                                """)
                        .contact(new Contact().name("Teach Us Platform Engineering")))
                .addSecurityItem(new SecurityRequirement().addList(BEARER_AUTH))
                .components(new Components()
                        .addSecuritySchemes(BEARER_AUTH, new SecurityScheme()
                                .name(BEARER_AUTH)
                                .type(SecurityScheme.Type.HTTP)
                                .scheme("bearer")
                                .bearerFormat("JWT")
                                .description("JWT access token issued by /api/v1/auth/login or /api/v1/auth/refresh")));
    }
}