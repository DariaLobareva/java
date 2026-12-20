package com.example.restaurant.dto.api;

import com.example.restaurant.model.Review;
import io.swagger.v3.oas.annotations.media.Schema;

import java.time.LocalDate;
import java.time.LocalDateTime;

// отзыв в ответе api
@Schema(description = "Отзыв гостя")
public record ReviewResponse(
        @Schema(description = "Идентификатор", example = "1") Long id,
        @Schema(description = "Бронь", example = "15") Long bookingId,
        @Schema(description = "ФИО гостя") String guestName,
        @Schema(description = "Дата визита") LocalDate visitDate,
        @Schema(description = "Оценка", example = "5") Integer rating,
        @Schema(description = "Текст") String text,
        @Schema(description = "Когда оставлен") LocalDateTime createdAt) {
    public static ReviewResponse from(Review r) {
        var booking = r.getBooking();
        return new ReviewResponse(r.getId(), booking.getId(), booking.getUser().getFullName(),
                booking.getBookingDate(), r.getRating(), r.getText(), r.getCreatedAt());
    }
}
