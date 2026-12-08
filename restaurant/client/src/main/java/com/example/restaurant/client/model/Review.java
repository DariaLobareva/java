package com.example.restaurant.client.model;

import java.time.LocalDate;
import java.time.LocalDateTime;

/** Отзыв гостя о визите */
public record Review(Long id, Long bookingId, String guestName, LocalDate visitDate, Integer rating, String text,
                     LocalDateTime createdAt) {

    /** Оценка звёздочками: ★★★★☆ */
    public String stars() {
        int r = rating == null ? 0 : rating;
        return "★".repeat(r) + "☆".repeat(5 - r);
    }
}
