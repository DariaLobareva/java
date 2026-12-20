package com.example.restaurant.model;

// роли: обычный пользователь и администратор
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
