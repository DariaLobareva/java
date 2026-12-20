package com.example.restaurant.dto.api;

import com.example.restaurant.model.Restaurant;
import io.swagger.v3.oas.annotations.media.Schema;

import java.time.LocalTime;

// ресторан в ответе api
@Schema(description = "Ресторан сети")
public record RestaurantResponse(
        @Schema(description = "Идентификатор", example = "1") Long id,
        @Schema(description = "Название", example = "Мама в Риме") String name,
        @Schema(description = "Тематика", example = "Как дома. Только в Риме") String theme,
        @Schema(description = "Описание") String description,
        @Schema(description = "Город", example = "Москва") String city,
        @Schema(description = "Адрес", example = "ул. Тверская, 10") String address,
        @Schema(description = "Телефон", example = "+7 (495) 111-11-11") String phone,
        @Schema(description = "Время открытия", type = "string", example = "10:00") LocalTime openTime,
        @Schema(description = "Время закрытия", type = "string", example = "23:00") LocalTime closeTime,
        @Schema(description = "Адрес фотографии") String imageUrl,
        @Schema(description = "Адрес фотографии меню") String menuImageUrl,
        @Schema(description = "Средняя оценка по отзывам (0 — отзывов нет)", example = "4.5") Double rating) {
    public static RestaurantResponse from(Restaurant r, Double rating) {
        return new RestaurantResponse(r.getId(), r.getName(), r.getTheme(), r.getDescription(), r.getCity(),
                r.getAddress(), r.getPhone(), r.getOpenTime(), r.getCloseTime(), r.getImageUrl(),
                r.getMenuImageUrl(), rating);
    }
}
