package com.yuvan.interviewscheduler.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Exposes Swagger UI at /swagger-ui/index.html with a working "Authorize" button:
 * paste an access token from POST /api/auth/login and every subsequent try-it-out
 * call automatically carries the Authorization: Bearer header.
 */
@Configuration
public class OpenApiConfig {

    private static final String SECURITY_SCHEME_NAME = "bearerAuth";

    @Bean
    public OpenAPI interviewSchedulerOpenAPI() {
        return new OpenAPI()
                .info(new Info()
                        .title("Interview Lifecycle & Scheduling Platform API")
                        .description("Multi-role RBAC backend for candidate intake, interview " +
                                "scheduling with double-booking prevention, and interviewer feedback.")
                        .version("v1.0")
                        .contact(new Contact().name("Yuvan Sankar Raj N")))
                .addSecurityItem(new SecurityRequirement().addList(SECURITY_SCHEME_NAME))
                .components(new Components()
                        .addSecuritySchemes(SECURITY_SCHEME_NAME, new SecurityScheme()
                                .name(SECURITY_SCHEME_NAME)
                                .type(SecurityScheme.Type.HTTP)
                                .scheme("bearer")
                                .bearerFormat("JWT")));
    }
}
