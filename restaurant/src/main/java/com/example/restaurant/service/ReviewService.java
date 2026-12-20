package com.example.restaurant.service;

import com.example.restaurant.exception.BookingException;
import com.example.restaurant.model.Booking;
import com.example.restaurant.model.BookingStatus;
import com.example.restaurant.model.Review;
import com.example.restaurant.model.User;
import com.example.restaurant.repository.ReviewRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

// отзывы гостей
@Slf4j
@Service
@RequiredArgsConstructor
public class ReviewService {
    private final ReviewRepository reviewRepository;
    private final BookingService bookingService;

    @Transactional
    public Review create(Long bookingId, User user, int rating, String text) {
        Booking booking = bookingService.findById(bookingId);

        if (!booking.getUser().getId().equals(user.getId())) {
            throw new BookingException("Можно оставить отзыв только о своём визите");
        }
        // отзыв можно оставить только после визита
        if (booking.getStatus() != BookingStatus.COMPLETED) {
            throw new BookingException("Отзыв можно оставить только после визита");
        }
        // к одной брони только один отзыв
        if (reviewRepository.existsByBookingId(bookingId)) {
            throw new BookingException("Вы уже оставили отзыв об этом визите");
        }
        if (rating < 1 || rating > 5) {
            throw new BookingException("Оценка должна быть от 1 до 5");
        }

        Review review = new Review();
        review.setBooking(booking);
        review.setRating(rating);
        review.setText(text);
        Review saved = reviewRepository.save(review);
        log.info("Пользователь '{}' оставил отзыв id={} к брони id={}, оценка {}",
                user.getLogin(), saved.getId(), bookingId, rating);
        return saved;
    }

    public List<Review> findByRestaurant(Long restaurantId) {
        return reviewRepository.findByBookingTableRestaurantIdOrderByCreatedAtDesc(restaurantId);
    }
}
