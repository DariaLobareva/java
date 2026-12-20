package com.example.restaurant.dto.api;

import io.swagger.v3.oas.annotations.media.Schema;

// причина отказа в брони
@Schema(description = "Отклонение брони администратором")
public record RejectRequest(
        @Schema(description = "Причина отказа (обязательна)", example = "Ресторан закрыт на спецобслуживание")
        String reason) {
}
