package com.example.restaurant.repository;

import com.example.restaurant.model.Booking;
import com.example.restaurant.model.BookingStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

// работа с таблицей броней, простые запросы spring строит сам по имени метода
public interface BookingRepository extends JpaRepository<Booking, Long> {
    List<Booking> findByUserIdOrderByBookingDateDescStartTimeDesc(Long userId);

    List<Booking> findByTableRestaurantIdOrderByBookingDateDescStartTimeDesc(Long restaurantId);

    List<Booking> findByStatus(BookingStatus status);

    long countByStatus(BookingStatus status);

    // проверка, занят ли столик: брони пересекаются, если старая начинается раньше конца новой
    // и заканчивается позже её начала, считаем только новые и подтверждённые брони
    @Query("""
            SELECT COUNT(b) > 0 FROM Booking b
            WHERE b.table.id = :tableId
              AND b.bookingDate = :date
              AND b.status IN (com.example.restaurant.model.BookingStatus.NEW,
                               com.example.restaurant.model.BookingStatus.CONFIRMED)
              AND b.startTime < :endTime
              AND b.endTime > :startTime
            """)
    boolean existsOverlap(@Param("tableId") Long tableId,
                          @Param("date") LocalDate date,
                          @Param("startTime") LocalTime startTime,
                          @Param("endTime") LocalTime endTime);
}
