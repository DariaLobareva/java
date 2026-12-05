package com.example.restaurant.service;

import com.example.restaurant.exception.BookingException;
import com.example.restaurant.model.Booking;
import com.example.restaurant.model.BookingStatus;
import com.example.restaurant.model.Review;
import com.example.restaurant.model.Role;
import com.example.restaurant.repository.ReviewRepository;
import com.example.restaurant.support.TestData;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ReviewServiceTest {

    @Mock
    private ReviewRepository reviewRepository;
    @Mock
    private BookingService bookingService;
    @InjectMocks
    private ReviewService reviewService;

    private Booking completed() {
        Booking b = TestData.booking(BookingStatus.COMPLETED);
        when(bookingService.findById(b.getId())).thenReturn(b);
        return b;
    }

    @Test
    void createsReviewForOwnCompletedVisit() {
        Booking b = completed();
        when(reviewRepository.existsByBookingId(b.getId())).thenReturn(false);
        when(reviewRepository.save(any(Review.class))).thenAnswer(inv -> {
            Review r = inv.getArgument(0);
            r.setId(1L);
            return r;
        });

        Review review = reviewService.create(b.getId(), TestData.guest(), 5, "Вкусно");

        assertThat(review.getBooking()).isSameAs(b);
        assertThat(review.getRating()).isEqualTo(5);
        assertThat(review.getText()).isEqualTo("Вкусно");
    }

    @Test
    void rejectsSomeoneElsesBooking() {
        Booking b = completed();
        assertThatThrownBy(() -> reviewService.create(b.getId(), TestData.user(9L, "x", Role.GUEST), 5, ""))
                .isInstanceOf(BookingException.class).hasMessageContaining("только о своём");
    }

    @Test
    void rejectsNotCompletedVisit() {
        Booking b = TestData.booking(BookingStatus.CONFIRMED);
        when(bookingService.findById(b.getId())).thenReturn(b);
        assertThatThrownBy(() -> reviewService.create(b.getId(), TestData.guest(), 5, ""))
                .isInstanceOf(BookingException.class).hasMessageContaining("после визита");
    }

    @Test
    void rejectsSecondReview() {
        Booking b = completed();
        when(reviewRepository.existsByBookingId(b.getId())).thenReturn(true);
        assertThatThrownBy(() -> reviewService.create(b.getId(), TestData.guest(), 5, ""))
                .isInstanceOf(BookingException.class).hasMessageContaining("уже оставили");
    }

    @ParameterizedTest
    @ValueSource(ints = {0, 6})
    void rejectsRatingOutOfRange(int rating) {
        Booking b = completed();
        assertThatThrownBy(() -> reviewService.create(b.getId(), TestData.guest(), rating, ""))
                .isInstanceOf(BookingException.class).hasMessageContaining("от 1 до 5");
        verify(reviewRepository, never()).save(any());
    }

    @Test
    void findByRestaurant() {
        Review r = TestData.review(1L, TestData.booking(BookingStatus.COMPLETED), 4);
        when(reviewRepository.findByBookingTableRestaurantIdOrderByCreatedAtDesc(1L)).thenReturn(List.of(r));
        assertThat(reviewService.findByRestaurant(1L)).containsExactly(r);
    }
}
