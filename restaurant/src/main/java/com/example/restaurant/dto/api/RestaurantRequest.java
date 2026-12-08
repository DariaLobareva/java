package com.example.restaurant.dto.api;

import com.example.restaurant.model.Restaurant;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.time.LocalTime;

@Schema(description = "Данные ресторана для добавления или изменения")
public record RestaurantRequest(
        @Schema(description = "Название", example = "Мама в Риме")
        @NotBlank(message = "Введите название")
        @Size(max = 100, message = "Название не должно быть длиннее 100 символов")
        String name,

        @Schema(description = "Тематика", example = "Как дома. Только в Риме")
        @Size(max = 100, message = "Тематика не должна быть длиннее 100 символов")
        String theme,

        @Schema(description = "Описание")
        @Size(max = 5000, message = "Описание не должно быть длиннее 5000 символов")
        String description,

        @Schema(description = "Город", example = "Москва")
        @NotBlank(message = "Введите город")
        @Size(max = 50, message = "Город не должен быть длиннее 50 символов")
        String city,

        @Schema(description = "Адрес", example = "ул. Тверская, 10")
        @NotBlank(message = "Введите адрес")
        @Size(max = 200, message = "Адрес не должен быть длиннее 200 символов")
        String address,

        @Schema(description = "Телефон", example = "+7 (495) 111-11-11")
        @Size(max = 20, message = "Телефон не должен быть длиннее 20 символов")
        String phone,

        @Schema(description = "Время открытия, ЧЧ:ММ", type = "string", example = "10:00") LocalTime openTime,
        @Schema(description = "Время закрытия, ЧЧ:ММ", type = "string", example = "23:00") LocalTime closeTime,

        @Schema(description = "Адрес фотографии", example = "/images/restaurant1.jpg")
        @Size(max = 255, message = "Адрес фотографии не должен быть длиннее 255 символов")
        String imageUrl,

        @Schema(description = "Адрес фотографии меню", example = "/images/menu1.jpg")
        @Size(max = 255, message = "Адрес фотографии меню не должен быть длиннее 255 символов")
        String menuImageUrl) {

    /** Переносит данные запроса в сущность (новую или уже существующую) */
    public Restaurant applyTo(Restaurant r) {
        r.setName(name.trim());
        r.setTheme(theme);
        r.setDescription(description);
        r.setCity(city.trim());
        r.setAddress(address.trim());
        r.setPhone(phone);
        r.setOpenTime(openTime);
        r.setCloseTime(closeTime);
        r.setImageUrl(imageUrl);
        r.setMenuImageUrl(menuImageUrl);
        return r;
    }
}
