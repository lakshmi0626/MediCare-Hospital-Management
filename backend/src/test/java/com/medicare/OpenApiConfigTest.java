package com.medicare;

import com.medicare.config.OpenApiConfig;
import io.swagger.v3.oas.models.OpenAPI;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class OpenApiConfigTest {

    @Test
    void openApiBeanConfiguresSecurityServersAndMetadata() {
        OpenApiConfig config = new OpenApiConfig();
        OpenAPI api = config.medicareOpenAPI();

        assertThat(api.getInfo().getTitle()).contains("MediCare");
        assertThat(api.getInfo().getLicense().getName()).isEqualTo("MIT");
        assertThat(api.getServers()).hasSize(2);
        assertThat(api.getTags()).extracting("name").containsExactly("Auth", "Clinical", "Operations");
        assertThat(api.getComponents().getSecuritySchemes()).containsKey("BearerAuth");
    }
}
