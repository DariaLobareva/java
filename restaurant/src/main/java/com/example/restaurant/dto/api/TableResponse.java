package com.example.restaurant.dto.api;

import com.example.restaurant.model.RestaurantTable;
import com.example.restaurant.model.Zone;
import io.swagger.v3.oas.annotations.media.Schema;

// столик в ответе api
@Schema(description = "Столик ресторана")
public record TableResponse(
        @Schema(description = "Идентификатор столика (используется при бронировании)", example = "3") Long id,
        @Schema(description = "Номер столика в ресторане", example = "3") Integer number,
        @Schema(description = "Количество мест", example = "4") Integer seats,
        @Schema(description = "Зона", example = "FLOOR_1") Zone zone,
        @Schema(description = "Название зоны", example = "Зал, 1 этаж") String zoneTitle,
        @Schema(description = "Доступен для бронирования", example = "true") Boolean active) {
    public static TableResponse from(RestaurantTable t) {
        return new TableResponse(t.getId(), t.getNumber(), t.getSeats(), t.getZone(), t.getZone().getTitle(), t.getActive());
    }
}
