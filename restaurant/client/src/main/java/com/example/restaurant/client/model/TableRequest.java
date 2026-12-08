package com.example.restaurant.client.model;

/** Данные для добавления и изменения столика */
public record TableRequest(Long restaurantId, Integer number, Integer seats, String zone, Boolean active) {
}
