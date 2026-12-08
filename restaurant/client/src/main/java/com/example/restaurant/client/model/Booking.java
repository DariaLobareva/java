package com.example.restaurant.client.model;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

/** Бронирование столика */
public record Booking(Long id, Long restaurantId, String restaurantName, Long tableId, Integer tableNumber,
                      String zone, String guestLogin, String guestName, LocalDate bookingDate,
                      LocalTime startTime, LocalTime endTime, Integer guestsCount, String comment,
                      String status, String statusTitle, LocalDateTime createdAt, LocalDateTime processedAt,
                      String rejectReason) {

    public String time() {
        return startTime + "–" + endTime;
    }

    public boolean canCancel() {
        return "NEW".equals(status) || "CONFIRMED".equals(status);
    }
}
