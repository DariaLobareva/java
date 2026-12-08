package com.example.restaurant.client.model;

import java.time.LocalDateTime;

/** Пользователь системы */
public record User(Long id, String login, String fullName, String phone, String email, String role,
                   String roleTitle, LocalDateTime createdAt) {

    public boolean isAdmin() {
        return "ADMIN".equals(role);
    }
}
