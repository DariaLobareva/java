package com.example.restaurant.client.model;

import java.time.LocalDate;
import java.time.LocalTime;

/** Заявка на бронирование */
public record BookingRequest(Long tableId, LocalDate bookingDate, LocalTime startTime, LocalTime endTime,
                             Integer guestsCount, String comment) {
}
