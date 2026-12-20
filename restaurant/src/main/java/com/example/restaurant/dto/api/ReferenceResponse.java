package com.example.restaurant.dto.api;

import com.example.restaurant.model.BookingStatus;
import com.example.restaurant.model.Role;
import com.example.restaurant.model.Zone;
import io.swagger.v3.oas.annotations.media.Schema;

import java.util.Arrays;
import java.util.List;

// справочники одним ответом
@Schema(description = "Справочники для выпадающих списков клиента")
public record ReferenceResponse(
        @Schema(description = "Зоны ресторанов") List<Item> zones,
        @Schema(description = "Роли пользователей") List<Item> roles,
        @Schema(description = "Статусы бронирований") List<Item> statuses) {
    @Schema(description = "Элемент справочника")
    public record Item(@Schema(example = "FLOOR_1") String code, @Schema(example = "Зал, 1 этаж") String title) {
    }

    public static ReferenceResponse create() {
        return new ReferenceResponse(
                Arrays.stream(Zone.values()).map(z -> new Item(z.name(), z.getTitle())).toList(),
                Arrays.stream(Role.values()).map(r -> new Item(r.name(), r.getTitle())).toList(),
                Arrays.stream(BookingStatus.values()).map(s -> new Item(s.name(), s.getTitle())).toList());
    }
}
