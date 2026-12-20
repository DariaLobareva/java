package com.example.restaurant.dto.api;

import com.example.restaurant.model.Role;
import com.example.restaurant.model.User;
import io.swagger.v3.oas.annotations.media.Schema;

import java.time.LocalDateTime;

// пользователь в ответе api, пароль сюда не попадает
@Schema(description = "Пользователь системы (без пароля)")
public record UserResponse(
        @Schema(description = "Идентификатор", example = "2") Long id,
        @Schema(description = "Логин", example = "guest") String login,
        @Schema(description = "ФИО", example = "Петров Игорь Олегович") String fullName,
        @Schema(description = "Телефон") String phone,
        @Schema(description = "Email") String email,
        @Schema(description = "Роль", example = "GUEST") Role role,
        @Schema(description = "Название роли", example = "Пользователь") String roleTitle,
        @Schema(description = "Дата регистрации") LocalDateTime createdAt) {
    public static UserResponse from(User u) {
        return new UserResponse(u.getId(), u.getLogin(), u.getFullName(), u.getPhone(), u.getEmail(),
                u.getRole(), u.getRole().getTitle(), u.getCreatedAt());
    }
}
