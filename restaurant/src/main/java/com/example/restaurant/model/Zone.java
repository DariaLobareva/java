package com.example.restaurant.model;

/** Зоны ресторана, где стоят столики */
public enum Zone {
    FLOOR_1("Зал, 1 этаж"),
    FLOOR_2("Зал, 2 этаж"),
    HALL("Основной зал"),
    VERANDA("Веранда");

    private final String title;

    Zone(String title) {
        this.title = title;
    }

    public String getTitle() {
        return title;
    }
}