package com.example.restaurant.service;

import com.example.restaurant.exception.BookingException;
import com.example.restaurant.exception.NotFoundException;
import com.example.restaurant.model.Restaurant;
import com.example.restaurant.model.RestaurantTable;
import com.example.restaurant.model.Zone;
import com.example.restaurant.repository.BookingRepository;
import com.example.restaurant.repository.RestaurantTableRepository;
import com.example.restaurant.support.TestData;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class TableServiceTest {

    @Mock
    private RestaurantTableRepository tableRepository;
    @Mock
    private BookingRepository bookingRepository;
    @InjectMocks
    private TableService tableService;

    private final Restaurant restaurant = TestData.restaurant();
    private final LocalDate date = TestData.futureDate();
    private final LocalTime start = LocalTime.of(19, 0);
    private final LocalTime end = LocalTime.of(21, 0);

    @Test
    void findByRestaurantAndZonesSorted() {
        RestaurantTable t = TestData.table();
        when(tableRepository.findByRestaurantIdOrderByNumber(1L)).thenReturn(List.of(t));
        when(tableRepository.findZonesByRestaurantId(1L)).thenReturn(List.of(Zone.VERANDA, Zone.HALL));

        assertThat(tableService.findByRestaurant(1L)).containsExactly(t);
        assertThat(tableService.findZones(1L)).containsExactly(Zone.HALL, Zone.VERANDA);
    }

    @Test
    void findByIdThrowsWhenMissing() {
        when(tableRepository.findById(7L)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> tableService.findById(7L)).isInstanceOf(NotFoundException.class);
    }

    @Test
    void findAvailableInAllZonesExcludesBusyTables() {
        RestaurantTable free = TestData.table(1L, restaurant, 1, 4, Zone.FLOOR_1);
        RestaurantTable busy = TestData.table(2L, restaurant, 2, 4, Zone.FLOOR_2);
        when(tableRepository.findByRestaurantIdAndActiveTrueAndSeatsGreaterThanEqualOrderByNumber(1L, 2))
                .thenReturn(List.of(free, busy));
        when(bookingRepository.existsOverlap(1L, date, start, end)).thenReturn(false);
        when(bookingRepository.existsOverlap(2L, date, start, end)).thenReturn(true);

        assertThat(tableService.findAvailable(1L, null, date, start, end, 2)).containsExactly(free);
    }

    @Test
    void findAvailableInZone() {
        RestaurantTable t = TestData.table(3L, restaurant, 3, 4, Zone.VERANDA);
        when(tableRepository.findByRestaurantIdAndZoneAndActiveTrueAndSeatsGreaterThanEqualOrderByNumber(
                1L, Zone.VERANDA, 3)).thenReturn(List.of(t));

        assertThat(tableService.findAvailable(1L, Zone.VERANDA, date, start, end, 3)).containsExactly(t);
    }

    @Test
    void findAvailableValidatesTimeAndGuests() {
        assertThatThrownBy(() -> tableService.findAvailable(1L, null, date, end, start, 2))
                .isInstanceOf(BookingException.class).hasMessageContaining("позже времени начала");
        assertThatThrownBy(() -> tableService.findAvailable(1L, null, date, start, start, 2))
                .isInstanceOf(BookingException.class);
        assertThatThrownBy(() -> tableService.findAvailable(1L, null, date, start, end, 0))
                .isInstanceOf(BookingException.class).hasMessageContaining("больше нуля");
        verifyNoInteractions(tableRepository);
    }

    @Test
    void saveValidatesSeatsAndZone() {
        RestaurantTable t = TestData.table(null, restaurant, 1, 4, Zone.HALL);
        t.setSeats(null);
        assertThatThrownBy(() -> tableService.save(t)).hasMessageContaining("мест");
        t.setSeats(0);
        assertThatThrownBy(() -> tableService.save(t)).hasMessageContaining("мест");
        t.setSeats(2);
        t.setZone(null);
        assertThatThrownBy(() -> tableService.save(t)).hasMessageContaining("зону");
        verify(tableRepository, never()).save(any());
    }

    @Test
    void saveNewTableRejectsDuplicateNumber() {
        RestaurantTable t = TestData.table(null, restaurant, 5, 4, Zone.HALL);
        when(tableRepository.existsByRestaurantIdAndNumber(1L, 5)).thenReturn(true);
        assertThatThrownBy(() -> tableService.save(t))
                .isInstanceOf(BookingException.class).hasMessageContaining("№5 уже есть");
    }

    @Test
    void saveNewTable() {
        RestaurantTable t = TestData.table(null, restaurant, 5, 4, Zone.HALL);
        when(tableRepository.existsByRestaurantIdAndNumber(1L, 5)).thenReturn(false);
        when(tableRepository.save(t)).thenAnswer(inv -> {
            t.setId(50L);
            return t;
        });
        assertThat(tableService.save(t).getId()).isEqualTo(50L);
    }

    @Test
    void editTableRejectsNumberOfAnotherTable() {
        RestaurantTable t = TestData.table(8L, restaurant, 3, 4, Zone.HALL);
        when(tableRepository.existsByRestaurantIdAndNumberAndIdNot(1L, 3, 8L)).thenReturn(true);
        assertThatThrownBy(() -> tableService.save(t)).hasMessageContaining("№3 уже есть");
    }

    @Test
    void editTableKeepsOwnNumber() {
        RestaurantTable t = TestData.table(8L, restaurant, 3, 4, Zone.HALL);
        when(tableRepository.existsByRestaurantIdAndNumberAndIdNot(1L, 3, 8L)).thenReturn(false);
        when(tableRepository.save(t)).thenReturn(t);
        assertThat(tableService.save(t)).isSameAs(t);
        verify(tableRepository, never()).existsByRestaurantIdAndNumber(any(), any());
    }

    @Test
    void deleteRemovesAndFlushes() {
        RestaurantTable t = TestData.table();
        when(tableRepository.findById(10L)).thenReturn(Optional.of(t));
        tableService.delete(10L);
        verify(tableRepository).delete(t);
        verify(tableRepository).flush();
    }
}
