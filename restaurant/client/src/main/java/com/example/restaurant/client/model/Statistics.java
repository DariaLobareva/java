package com.example.restaurant.client.model;

import java.util.Map;

/** Статистика сети ресторанов (только администратор) */
public record Statistics(long totalUsers, long totalBookings, double averageWaitMinutes,
                         Map<String, Long> bookingsByStatus, Map<String, Long> bookingsByRestaurant,
                         Map<Integer, Long> bookingsByHour, Map<String, Double> ratingByRestaurant) {
}
