package com.example.restaurant.repository;

import com.example.restaurant.model.Review;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface ReviewRepository extends JpaRepository<Review, Long> {
    List<Review> findByBookingTableRestaurantIdOrderByCreatedAtDesc(Long restaurantId);

    boolean existsByBookingId(Long bookingId);

    // средняя оценка ресторана, идём от отзыва через бронь и столик к ресторану
    @Query("SELECT AVG(r.rating) FROM Review r WHERE r.booking.table.restaurant.id = :restaurantId")
    Double averageRating(@Param("restaurantId") Long restaurantId);
}
