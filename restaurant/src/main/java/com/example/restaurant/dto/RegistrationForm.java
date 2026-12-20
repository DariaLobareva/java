package com.example.restaurant.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;

// данные формы регистрации
@Data
public class RegistrationForm {
    @NotBlank(message = "Введите логин")
    @Size(min = 3, max = 50, message = "Логин должен быть от 3 до 50 символов")
    @Pattern(regexp = "^[a-zA-Z0-9_]+$", message = "Логин может содержать только латинские буквы, цифры и _")
    private String login;

    @NotBlank(message = "Введите пароль")
    @Size(min = 6, max = 100, message = "Пароль должен быть не короче 6 символов")
    private String password;

    @NotBlank(message = "Повторите пароль")
    private String confirmPassword;

    @NotBlank(message = "Введите ФИО")
    @Size(max = 100, message = "ФИО не должно быть длиннее 100 символов")
    private String fullName;

    @Pattern(regexp = "^$|^\\+?[0-9\\s()-]{6,20}$", message = "Некорректный номер телефона")
    private String phone;

    @Email(message = "Некорректный email")
    private String email;
}
