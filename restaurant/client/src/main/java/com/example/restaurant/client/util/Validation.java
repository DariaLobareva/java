package com.example.restaurant.client.util;

import java.util.List;
import java.util.regex.Pattern;

/**
 * Проверка ввода в клиенте — до отправки на сервер, с понятными сообщениями.
 * Те же правила повторно проверяет сервер.
 */
public final class Validation {

    private static final Pattern LOGIN = Pattern.compile("^[a-zA-Z0-9_]{3,50}$");
    private static final Pattern PHONE = Pattern.compile("^\\+?[0-9\\s()-]{6,20}$");
    private static final Pattern EMAIL = Pattern.compile("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$");

    private Validation() {
    }

    public static void required(String value, String field, List<String> errors) {
        if (value == null || value.isBlank()) {
            errors.add("Заполните поле «" + field + "»");
        }
    }

    public static void login(String login, List<String> errors) {
        if (login == null || login.isBlank()) {
            errors.add("Введите логин");
        } else if (!LOGIN.matcher(login).matches()) {
            errors.add("Логин: от 3 до 50 символов, только латинские буквы, цифры и _");
        }
    }

    public static void password(String password, String confirm, List<String> errors) {
        if (password == null || password.length() < 6) {
            errors.add("Пароль должен быть не короче 6 символов");
        } else if (!password.equals(confirm)) {
            errors.add("Пароли не совпадают");
        }
    }

    public static void phone(String phone, List<String> errors) {
        if (phone != null && !phone.isBlank() && !PHONE.matcher(phone).matches()) {
            errors.add("Некорректный номер телефона (пример: +7 (999) 123-45-67)");
        }
    }

    public static void email(String email, List<String> errors) {
        if (email != null && !email.isBlank() && !EMAIL.matcher(email).matches()) {
            errors.add("Некорректный email (пример: name@mail.ru)");
        }
    }

    public static String join(List<String> errors) {
        return "• " + String.join("\n• ", errors);
    }
}
