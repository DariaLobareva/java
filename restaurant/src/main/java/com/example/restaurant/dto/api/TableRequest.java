package com.example.restaurant.dto.api;

import com.example.restaurant.model.Zone;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

// данные столика от админа
@Schema(description = "Данные столика для добавления или изменения")
public record TableRequest(
        @Schema(description = "Ресторан", example = "1")
        @NotNull(message = "Выберите ресторан")
        Long restaurantId,

        @Schema(description = "Номер столика (уникален в ресторане)", example = "7")
        @NotNull(message = "Укажите номер столика")
        @Min(value = 1, message = "Номер столика — положительное число")
        Integer number,

        @Schema(description = "Количество мест", example = "4")
        @NotNull(message = "Укажите количество мест")
        @Min(value = 1, message = "Количество мест должно быть больше нуля")
        @Max(value = 20, message = "Не больше 20 мест за столиком")
        Integer seats,

        @Schema(description = "Зона", example = "FLOOR_1")
        @NotNull(message = "Выберите зону")
        Zone zone,

        @Schema(description = "Доступен для бронирования (по умолчанию да)", example = "true")
        Boolean active) {
}
