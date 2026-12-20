package com.example.restaurant.exception;

// конфликт данных, например удаление ресторана, у которого есть столики
public class ConflictException extends RuntimeException {
    public ConflictException(String message) {
        super(message);
    }
}
