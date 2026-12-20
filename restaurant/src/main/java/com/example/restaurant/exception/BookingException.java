package com.example.restaurant.exception;

// ошибка в данных или нарушено правило, например столик занят
public class BookingException extends RuntimeException {
    public BookingException(String message) {
        super(message);
    }
}
