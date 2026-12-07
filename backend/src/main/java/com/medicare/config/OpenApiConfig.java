package com.medicare.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.info.License;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import io.swagger.v3.oas.models.servers.Server;
import io.swagger.v3.oas.models.tags.Tag;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.List;

@Configuration
public class OpenApiConfig {
    @Bean
    public OpenAPI medicareOpenAPI() {
        return new OpenAPI()
                .info(new Info()
                        .title("MediCare Hospital Management Platform API")
                        .version("1.0.0")
                        .description("RESTful API documentation for MediCare Hospital Management System")
                        .contact(new Contact().name("MediCare Engineering").email("support@medicare-hms.example"))
                        .license(new License().name("MIT").url("https://opensource.org/licenses/MIT")))
                .servers(List.of(
                        new Server().url("http://localhost:8080").description("Local Development API"),
                        new Server().url("http://localhost:3000/api").description("Docker Compose Frontend Proxy")
                ))
                .tags(List.of(
                        new Tag().name("Auth").description("Authentication, registration, and profile management"),
                        new Tag().name("Clinical").description("Patients, doctors, appointments, vitals, and prescriptions"),
                        new Tag().name("Operations").description("Pharmacy, laboratory, billing, and reports")
                ))
                .addSecurityItem(new SecurityRequirement().addList("BearerAuth"))
                .components(new Components().addSecuritySchemes("BearerAuth",
                        new SecurityScheme()
                                .type(SecurityScheme.Type.HTTP)
                                .scheme("bearer")
                                .bearerFormat("JWT")));
    }
}
