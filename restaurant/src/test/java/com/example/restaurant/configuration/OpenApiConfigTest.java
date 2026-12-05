package com.example.restaurant.configuration;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class OpenApiConfigTest {

    @Test
    void describesProjectAndBasicAuth() {
        OpenAPI api = new OpenApiConfig().restaurantOpenApi("1.2.3");
        assertThat(api.getInfo().getTitle()).contains("Вкус Италии");
        assertThat(api.getInfo().getVersion()).isEqualTo("1.2.3");
        assertThat(api.getInfo().getDescription()).isNotBlank();
        SecurityScheme scheme = api.getComponents().getSecuritySchemes().get(OpenApiConfig.SECURITY_SCHEME);
        assertThat(scheme.getType()).isEqualTo(SecurityScheme.Type.HTTP);
        assertThat(scheme.getScheme()).isEqualTo("basic");
    }
}
