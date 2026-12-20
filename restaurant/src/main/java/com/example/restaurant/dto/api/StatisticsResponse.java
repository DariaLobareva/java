package com.example.restaurant.dto.api;

import io.swagger.v3.oas.annotations.media.Schema;

import java.util.Map;

// все цифры для статистики одним ответом
@Schema(description = "Статистика сети ресторанов")
public record StatisticsResponse(
        @Schema(description = "Всего пользователей", example = "12") long totalUsers,
        @Schema(description = "Всего бронирований", example = "40") long totalBookings,
        @Schema(description = "Среднее время ожидания подтверждения, минут", example = "12.5") double averageWaitMinutes,
        @Schema(description = "Количество броней по статусам") Map<String, Long> bookingsByStatus,
        @Schema(description = "Количество броней по ресторанам") Map<String, Long> bookingsByRestaurant,
        @Schema(description = "Количество броней по часу начала") Map<Integer, Long> bookingsByHour,
        @Schema(description = "Средний рейтинг ресторанов") Map<String, Double> ratingByRestaurant) {
}
