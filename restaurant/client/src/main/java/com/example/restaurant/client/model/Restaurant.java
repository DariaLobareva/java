package com.example.restaurant.client.model;

import java.time.LocalTime;

/** Ресторан сети (ответ /api/restaurants) */
public record Restaurant(Long id, String name, String theme, String description, String city, String address,
                         String phone, LocalTime openTime, LocalTime closeTime, String imageUrl,
                         String menuImageUrl, Double rating) {

    /** Часы работы для таблицы, например «10:00–23:00» */
    public String hours() {
        if (openTime == null || closeTime == null) {
            return "—";
        }
        return openTime + "–" + closeTime;
    }

    @Override
    public String toString() {
        return name;
    }
}
