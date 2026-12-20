package com.example.restaurant.dto.api;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

// данные для регистрации через api
@Schema(description = "Регистрация нового пользователя (роль — «Пользователь»)")
public record RegistrationRequest(
        @Schema(description = "Логин: латиница, цифры и _", example = "ivanov")
        @NotBlank(message = "Введите логин")
        @Size(min = 3, max = 50, message = "Логин должен быть от 3 до 50 символов")
        @Pattern(regexp = "^[a-zA-Z0-9_]*$", message = "Логин может содержать только латинские буквы, цифры и _")
        String login,

        @Schema(description = "Пароль, не короче 6 символов", example = "secret123")
        @NotBlank(message = "Введите пароль")
        @Size(min = 6, max = 100, message = "Пароль должен быть не короче 6 символов")
        String password,

        @Schema(description = "Повтор пароля", example = "secret123")
        @NotBlank(message = "Повторите пароль")
        String confirmPassword,

        @Schema(description = "ФИО", example = "Иванов Иван Иванович")
        @NotBlank(message = "Введите ФИО")
        @Size(max = 100, message = "ФИО не должно быть длиннее 100 символов")
        String fullName,

        @Schema(description = "Телефон (необязательно)", example = "+7 (999) 123-45-67")
        @Pattern(regexp = "^$|^\\+?[0-9\\s()-]{6,20}$", message = "Некорректный номер телефона")
        String phone,

        @Schema(description = "Email (необязательно)", example = "ivanov@mail.ru")
        @Email(message = "Некорректный email")
        @Size(max = 100, message = "Email не должен быть длиннее 100 символов")
        String email) {
}
