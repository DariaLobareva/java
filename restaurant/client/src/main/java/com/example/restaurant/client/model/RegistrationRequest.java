package com.example.restaurant.client.model;

/** Регистрация нового пользователя */
public record RegistrationRequest(String login, String password, String confirmPassword, String fullName,
                                  String phone, String email) {
}
