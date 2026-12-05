package com.example.restaurant.service;

import com.example.restaurant.model.Booking;
import com.example.restaurant.model.BookingStatus;
import com.example.restaurant.model.Restaurant;
import com.example.restaurant.repository.BookingRepository;
import com.example.restaurant.repository.RestaurantRepository;
import com.example.restaurant.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

@Slf4j
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class StatisticsService {

    private final UserRepository userRepository;
    private final BookingRepository bookingRepository;
    private final RestaurantRepository restaurantRepository;
    private final RestaurantService restaurantService;

    public long totalUsers() {
        return userRepository.count();
    }

    public long totalBookings() {
        return bookingRepository.count();
    }

    /** Количество броней по каждому статусу */
    public Map<String, Long> bookingsByStatus() {
        Map<String, Long> result = new LinkedHashMap<>();
        for (BookingStatus status : BookingStatus.values()) {
            result.put(status.getTitle(), bookingRepository.countByStatus(status));
        }
        return result;
    }

    /** Количество броней по ресторанам */
    public Map<String, Long> bookingsByRestaurant() {
        Map<String, Long> result = new LinkedHashMap<>();
        for (Restaurant r : restaurantRepository.findAll()) {
            result.put(r.getName(), (long) bookingRepository
                    .findByTableRestaurantIdOrderByBookingDateDescStartTimeDesc(r.getId()).size());
        }
        return result;
    }

    /** Среднее время ожидания подтверждения брони, в минутах */
    public double averageWaitMinutes() {
        List<Booking> processed = bookingRepository.findAll().stream()
                .filter(b -> b.getProcessedAt() != null)
                .toList();
        if (processed.isEmpty()) {
            return 0;
        }
        double avg = processed.stream()
                .mapToLong(b -> Duration.between(b.getCreatedAt(), b.getProcessedAt()).toMinutes())
                .average()
                .orElse(0);
        return Math.round(avg * 10) / 10.0;
    }

    /** Популярные часы: сколько броней начинается в каждый час */
    public Map<Integer, Long> bookingsByHour() {
        Map<Integer, Long> result = new TreeMap<>();
        for (Booking b : bookingRepository.findAll()) {
            result.merge(b.getStartTime().getHour(), 1L, Long::sum);
        }
        return result;
    }

    /** Средний рейтинг каждого ресторана */
    public Map<String, Double> ratingByRestaurant() {
        Map<String, Double> result = new LinkedHashMap<>();
        for (Restaurant r : restaurantRepository.findAll()) {
            result.put(r.getName(), restaurantService.averageRating(r.getId()));
        }
        return result;
    }
}