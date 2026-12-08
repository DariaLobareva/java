package com.example.restaurant.client.model;

import java.util.Map;

/** Описание ошибки, которое возвращает сервер */
public record ApiError(int status, String error, String message, String path, Map<String, String> fieldErrors) {
}
