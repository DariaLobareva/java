package com.example.restaurant.dto.api;

import com.example.restaurant.model.Role;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;

// новая роль пользователя
@Schema(description = "Новая роль пользователя")
public record RoleRequest(
        @Schema(description = "Роль: GUEST или ADMIN", example = "ADMIN")
        @NotNull(message = "Выберите роль")
        Role role) {
}
