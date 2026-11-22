package com.example.restaurant.model;

/** Зоны ресторана, где стоят столики */
public enum Zone {
    FLOOR_1("Зал, 1 этаж"),
    FLOOR_2("Зал, 2 этаж"),
    HALL("Основной зал"),
    VERANDA("Веранда"),
    PS5_ROOM("Комната с PS5");

    private final String title;

    Zone(String title) {
        this.title = title;
    }

    public String getTitle() {
        return title;
    }
}