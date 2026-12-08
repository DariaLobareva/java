package com.example.restaurant.client.model;

/** Элемент справочника: код для сервера и название для пользователя (зона, роль, статус) */
public record Item(String code, String title) {

    @Override
    public String toString() {
        return title;
    }
}
