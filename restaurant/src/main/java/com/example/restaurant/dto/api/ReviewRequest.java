package com.example.restaurant.dto.api;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

// новый отзыв
@Schema(description = "Отзыв о завершённом визите")
public record ReviewRequest(
        @Schema(description = "Бронь (в статусе COMPLETED)", example = "15")
        @NotNull(message = "Не указана бронь")
        Long bookingId,

        @Schema(description = "Оценка от 1 до 5", example = "5")
        @NotNull(message = "Поставьте оценку")
        @Min(value = 1, message = "Оценка от 1 до 5")
        @Max(value = 5, message = "Оценка от 1 до 5")
        Integer rating,

        @Schema(description = "Текст отзыва", example = "Очень вкусно!")
        @Size(max = 2000, message = "Отзыв не должен быть длиннее 2000 символов")
        String text) {
}
