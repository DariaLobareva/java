package com.example.restaurant.client.model;

/** Новый отзыв */
public record ReviewRequest(Long bookingId, Integer rating, String text) {
}
