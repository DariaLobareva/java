package com.example.restaurant.model;

public enum Role {
    GUEST("Пользователь"),
    ADMIN("Администратор");

    private final String title;

    Role(String title) {
        this.title = title;
    }

    public String getTitle() {
        return title;
    }
}
