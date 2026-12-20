package com.example.restaurant.controller.api;

import com.example.restaurant.configuration.OpenApiConfig;
import com.example.restaurant.dto.api.ReferenceResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

// справочники для выпадающих списков: зоны, роли, статусы
@RestController
@SecurityRequirement(name = OpenApiConfig.SECURITY_SCHEME)
@Tag(name = "Справочники", description = "Зоны, роли и статусы для выпадающих списков")
public class ReferenceApiController {
    @GetMapping("/api/reference")
    @Operation(summary = "Справочники")
    public ReferenceResponse reference() {
        return ReferenceResponse.create();
    }
}
