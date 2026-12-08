package com.example.restaurant.exception;

/** Действие противоречит данным в БД (например, удаление ресторана, у которого есть столики) — HTTP 409 */
public class ConflictException extends RuntimeException {
    public ConflictException(String message) {
        super(message);
    }
}
