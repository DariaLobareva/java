package com.example.restaurant.dto.api;

import com.example.restaurant.model.Booking;
import com.example.restaurant.model.BookingStatus;
import io.swagger.v3.oas.annotations.media.Schema;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

// бронь в ответе api, наружу отдаём только нужные поля
@Schema(description = "Бронирование столика")
public record BookingResponse(
        @Schema(description = "Идентификатор брони", example = "15") Long id,
        @Schema(description = "Ресторан", example = "1") Long restaurantId,
        @Schema(description = "Название ресторана", example = "Мама в Риме") String restaurantName,
        @Schema(description = "Идентификатор столика", example = "3") Long tableId,
        @Schema(description = "Номер столика", example = "3") Integer tableNumber,
        @Schema(description = "Название зоны", example = "Зал, 1 этаж") String zone,
        @Schema(description = "Логин гостя", example = "guest") String guestLogin,
        @Schema(description = "ФИО гостя", example = "Петров Игорь Олегович") String guestName,
        @Schema(description = "Дата визита", example = "2027-01-15") LocalDate bookingDate,
        @Schema(description = "Время начала", type = "string", example = "19:00") LocalTime startTime,
        @Schema(description = "Время окончания", type = "string", example = "21:00") LocalTime endTime,
        @Schema(description = "Количество гостей", example = "2") Integer guestsCount,
        @Schema(description = "Комментарий гостя") String comment,
        @Schema(description = "Статус", example = "NEW") BookingStatus status,
        @Schema(description = "Название статуса", example = "Новая") String statusTitle,
        @Schema(description = "Когда создана") LocalDateTime createdAt,
        @Schema(description = "Когда обработана администратором") LocalDateTime processedAt,
        @Schema(description = "Причина отказа (для отклонённых)") String rejectReason) {
    // переводим сущность в объект для ответа
    public static BookingResponse from(Booking b) {
        var table = b.getTable();
        var restaurant = table.getRestaurant();
        var user = b.getUser();
        return new BookingResponse(b.getId(), restaurant.getId(), restaurant.getName(), table.getId(),
                table.getNumber(), table.getZone().getTitle(), user.getLogin(), user.getFullName(),
                b.getBookingDate(), b.getStartTime(), b.getEndTime(), b.getGuestsCount(), b.getComment(),
                b.getStatus(), b.getStatus().getTitle(), b.getCreatedAt(), b.getProcessedAt(), b.getRejectReason());
    }
}
