package com.example.restaurant.dto.api;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

// изменение своих данных в профиле
@Schema(description = "Изменение личных данных")
public record ProfileRequest(
        @Schema(description = "ФИО", example = "Иванов Иван Иванович")
        @NotBlank(message = "ФИО не может быть пустым")
        @Size(max = 100, message = "ФИО не должно быть длиннее 100 символов")
        String fullName,

        @Schema(description = "Телефон", example = "+7 (999) 123-45-67")
        @Pattern(regexp = "^$|^\\+?[0-9\\s()-]{6,20}$", message = "Некорректный номер телефона")
        String phone,

        @Schema(description = "Email", example = "ivanov@mail.ru")
        @Email(message = "Некорректный email")
        @Size(max = 100, message = "Email не должен быть длиннее 100 символов")
        String email) {
}
