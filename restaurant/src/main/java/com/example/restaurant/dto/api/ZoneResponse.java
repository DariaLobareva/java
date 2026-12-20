package com.example.restaurant.dto.api;

import com.example.restaurant.model.Zone;
import io.swagger.v3.oas.annotations.media.Schema;

// зона в ответе api
@Schema(description = "Зона ресторана")
public record ZoneResponse(
        @Schema(description = "Код зоны (используется в параметре zone)", example = "FLOOR_1") Zone code,
        @Schema(description = "Название зоны", example = "Зал, 1 этаж") String title) {
    public static ZoneResponse from(Zone zone) {
        return new ZoneResponse(zone, zone.getTitle());
    }
}
