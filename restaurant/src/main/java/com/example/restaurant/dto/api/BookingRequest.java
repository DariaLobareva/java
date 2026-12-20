package com.example.restaurant.dto.api;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.FutureOrPresent;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;
import java.time.LocalTime;

// что присылает клиент, чтобы создать бронь
@Schema(description = "Заявка на бронирование столика")
public record BookingRequest(
        @Schema(description = "Идентификатор столика (из /api/restaurants/{id}/available-tables)", example = "3")
        @NotNull(message = "Выберите столик")
        Long tableId,

        @Schema(description = "Дата визита", example = "2027-01-15")
        @NotNull(message = "Укажите дату")
        @FutureOrPresent(message = "Дата не может быть в прошлом")
        LocalDate bookingDate,

        @Schema(description = "Время начала, ЧЧ:ММ", type = "string", example = "19:00")
        @NotNull(message = "Укажите время начала")
        LocalTime startTime,

        @Schema(description = "Время окончания, ЧЧ:ММ", type = "string", example = "21:00")
        @NotNull(message = "Укажите время окончания")
        LocalTime endTime,

        @Schema(description = "Количество гостей (1–20)", example = "2")
        @NotNull(message = "Укажите количество гостей")
        @Min(value = 1, message = "Минимум 1 гость")
        @Max(value = 20, message = "Максимум 20 гостей")
        Integer guestsCount,

        @Schema(description = "Комментарий (до 255 символов)", example = "Столик у окна, пожалуйста")
        @Size(max = 255, message = "Комментарий не должен быть длиннее 255 символов")
        String comment) {
}
