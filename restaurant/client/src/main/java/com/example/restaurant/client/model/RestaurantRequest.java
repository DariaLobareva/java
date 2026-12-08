package com.example.restaurant.client.model;

import java.time.LocalTime;

/** Данные для добавления и изменения ресторана */
public record RestaurantRequest(String name, String theme, String description, String city, String address,
                                String phone, LocalTime openTime, LocalTime closeTime, String imageUrl,
                                String menuImageUrl) {
}
