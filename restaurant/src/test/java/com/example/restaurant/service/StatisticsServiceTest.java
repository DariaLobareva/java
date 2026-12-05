package com.example.restaurant.service;

import com.example.restaurant.model.Booking;
import com.example.restaurant.model.BookingStatus;
import com.example.restaurant.repository.BookingRepository;
import com.example.restaurant.repository.RestaurantRepository;
import com.example.restaurant.repository.UserRepository;
import com.example.restaurant.support.TestData;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class StatisticsServiceTest {

    @Mock
    private UserRepository userRepository;
    @Mock
    private BookingRepository bookingRepository;
    @Mock
    private RestaurantRepository restaurantRepository;
    @Mock
    private RestaurantService restaurantService;
    @InjectMocks
    private StatisticsService statisticsService;

    @Test
    void totals() {
        when(userRepository.count()).thenReturn(3L);
        when(bookingRepository.count()).thenReturn(7L);
        assertThat(statisticsService.totalUsers()).isEqualTo(3L);
        assertThat(statisticsService.totalBookings()).isEqualTo(7L);
    }

    @Test
    void bookingsByStatusHasAllStatusesInOrder() {
        when(bookingRepository.countByStatus(any())).thenReturn(0L);
        when(bookingRepository.countByStatus(BookingStatus.NEW)).thenReturn(2L);
        assertThat(statisticsService.bookingsByStatus())
                .containsKeys("Новая", "Подтверждена", "Отклонена", "Отменена", "Завершена")
                .containsEntry("Новая", 2L);
    }

    @Test
    void bookingsAndRatingByRestaurant() {
        var rome = TestData.restaurant(1L, "Мама в Риме");
        when(restaurantRepository.findAll()).thenReturn(List.of(rome));
        when(bookingRepository.findByTableRestaurantIdOrderByBookingDateDescStartTimeDesc(1L))
                .thenReturn(List.of(TestData.booking(BookingStatus.NEW), TestData.booking(BookingStatus.NEW)));
        when(restaurantService.averageRating(1L)).thenReturn(4.5);

        assertThat(statisticsService.bookingsByRestaurant()).containsEntry("Мама в Риме", 2L);
        assertThat(statisticsService.ratingByRestaurant()).containsEntry("Мама в Риме", 4.5);
    }

    @Test
    void averageWaitIsZeroWithoutProcessedBookings() {
        when(bookingRepository.findAll()).thenReturn(List.of(TestData.booking(BookingStatus.NEW)));
        assertThat(statisticsService.averageWaitMinutes()).isZero();
    }

    @Test
    void averageWaitCountsOnlyProcessed() {
        Booking a = TestData.booking(BookingStatus.CONFIRMED);
        a.setCreatedAt(LocalDateTime.of(2026, 1, 1, 12, 0));
        a.setProcessedAt(LocalDateTime.of(2026, 1, 1, 12, 10));
        Booking b = TestData.booking(BookingStatus.REJECTED);
        b.setCreatedAt(LocalDateTime.of(2026, 1, 1, 12, 0));
        b.setProcessedAt(LocalDateTime.of(2026, 1, 1, 12, 15));
        Booking c = TestData.booking(BookingStatus.NEW);
        when(bookingRepository.findAll()).thenReturn(List.of(a, b, c));

        assertThat(statisticsService.averageWaitMinutes()).isEqualTo(12.5);
    }

    @Test
    void bookingsByHour() {
        Booking a = TestData.booking(BookingStatus.NEW);
        Booking b = TestData.booking(BookingStatus.NEW);
        Booking c = TestData.booking(BookingStatus.NEW);
        c.setStartTime(LocalTime.of(12, 30));
        when(bookingRepository.findAll()).thenReturn(List.of(a, b, c));

        assertThat(statisticsService.bookingsByHour()).containsExactly(
                org.assertj.core.api.Assertions.entry(12, 1L), org.assertj.core.api.Assertions.entry(19, 2L));
    }
}
