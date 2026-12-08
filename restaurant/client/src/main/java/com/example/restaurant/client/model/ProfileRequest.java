package com.example.restaurant.client.model;

/** Изменение личных данных */
public record ProfileRequest(String fullName, String phone, String email) {
}
