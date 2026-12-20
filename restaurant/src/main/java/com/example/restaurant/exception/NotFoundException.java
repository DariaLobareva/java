package com.example.restaurant.exception;

// запись не найдена в базе
public class NotFoundException extends RuntimeException {
    public NotFoundException(String message) {
        super(message);
    }
}
