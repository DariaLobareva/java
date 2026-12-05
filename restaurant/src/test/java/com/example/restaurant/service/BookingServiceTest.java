package com.example.restaurant.service;

import com.example.restaurant.exception.BookingException;
import com.example.restaurant.exception.NotFoundException;
import com.example.restaurant.model.*;
import com.example.restaurant.repository.BookingRepository;
import com.example.restaurant.support.TestData;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class BookingServiceTest {

    @Mock
    private BookingRepository bookingRepository;
    @Mock
    private TableService tableService;
    @InjectMocks
    private BookingService bookingService;

    private final User guest = TestData.guest();
    private RestaurantTable table;
    private final LocalDate date = TestData.futureDate();

    @BeforeEach
    void setUp() {
        table = TestData.table();
    }

    private Booking create(LocalDate d, LocalTime start, LocalTime end, int guests) {
        return bookingService.create(guest, table.getId(), d, start, end, guests, "комментарий");
    }

    @Nested
    class Create {

        @BeforeEach
        void stubTable() {
            when(tableService.findById(table.getId())).thenReturn(table);
        }

        @Test
        void createsNewBookingWhenAllChecksPass() {
            when(bookingRepository.existsOverlap(table.getId(), date, LocalTime.of(19, 0), LocalTime.of(21, 0)))
                    .thenReturn(false);
            when(bookingRepository.save(any(Booking.class))).thenAnswer(inv -> {
                Booking b = inv.getArgument(0);
                b.setId(1L);
                return b;
            });

            Booking booking = create(date, LocalTime.of(19, 0), LocalTime.of(21, 0), 4);

            assertThat(booking.getId()).isEqualTo(1L);
            assertThat(booking.getStatus()).isEqualTo(BookingStatus.NEW);
            assertThat(booking.getUser()).isSameAs(guest);
            assertThat(booking.getTable()).isSameAs(table);
            assertThat(booking.getGuestsCount()).isEqualTo(4);
            assertThat(booking.getComment()).isEqualTo("комментарий");
        }

        @Test
        void rejectsMissingDateOrTime() {
            assertThatThrownBy(() -> create(null, LocalTime.NOON, LocalTime.of(13, 0), 2))
                    .isInstanceOf(BookingException.class).hasMessageContaining("Укажите дату и время");
            assertThatThrownBy(() -> create(date, null, LocalTime.of(13, 0), 2))
                    .isInstanceOf(BookingException.class);
            assertThatThrownBy(() -> create(date, LocalTime.NOON, null, 2))
                    .isInstanceOf(BookingException.class);
        }

        @Test
        void rejectsPastTime() {
            LocalDateTime past = LocalDateTime.now().minusHours(1);
            assertThatThrownBy(() -> create(past.toLocalDate().minusDays(1), LocalTime.NOON, LocalTime.of(13, 0), 2))
                    .isInstanceOf(BookingException.class).hasMessageContaining("прошедшее время");
        }

        @Test
        void rejectsEndBeforeStart() {
            assertThatThrownBy(() -> create(date, LocalTime.of(20, 0), LocalTime.of(19, 0), 2))
                    .isInstanceOf(BookingException.class).hasMessageContaining("позже времени начала");
        }

        @Test
        void rejectsEndEqualToStart() {
            assertThatThrownBy(() -> create(date, LocalTime.of(20, 0), LocalTime.of(20, 0), 2))
                    .isInstanceOf(BookingException.class).hasMessageContaining("позже времени начала");
        }

        @Test
        void rejectsStartBeforeOpening() {
            assertThatThrownBy(() -> create(date, LocalTime.of(9, 0), LocalTime.of(11, 0), 2))
                    .isInstanceOf(BookingException.class).hasMessageContaining("Ресторан работает с 10:00 до 23:00");
        }

        @Test
        void rejectsEndAfterClosing() {
            assertThatThrownBy(() -> create(date, LocalTime.of(22, 0), LocalTime.of(23, 30), 2))
                    .isInstanceOf(BookingException.class).hasMessageContaining("Ресторан работает");
        }

        @Test
        void allowsAnyTimeWhenWorkingHoursNotSet() {
            table.getRestaurant().setOpenTime(null);
            when(bookingRepository.save(any(Booking.class))).thenAnswer(inv -> inv.getArgument(0));
            assertThat(create(date, LocalTime.of(8, 0), LocalTime.of(9, 0), 2).getStatus())
                    .isEqualTo(BookingStatus.NEW);

            table.getRestaurant().setOpenTime(LocalTime.of(10, 0));
            table.getRestaurant().setCloseTime(null);
            assertThat(create(date, LocalTime.of(8, 0), LocalTime.of(9, 0), 2)).isNotNull();
        }

        @Test
        void rejectsInactiveTable() {
            table.setActive(false);
            assertThatThrownBy(() -> create(date, LocalTime.of(19, 0), LocalTime.of(21, 0), 2))
                    .isInstanceOf(BookingException.class).hasMessageContaining("недоступен");
        }

        @Test
        void rejectsZeroGuests() {
            assertThatThrownBy(() -> create(date, LocalTime.of(19, 0), LocalTime.of(21, 0), 0))
                    .isInstanceOf(BookingException.class).hasMessageContaining("больше нуля");
        }

        @Test
        void rejectsMoreGuestsThanSeats() {
            assertThatThrownBy(() -> create(date, LocalTime.of(19, 0), LocalTime.of(21, 0), 5))
                    .isInstanceOf(BookingException.class).hasMessageContaining("только 4 мест");
        }

        @Test
        void rejectsOverlappingBooking() {
            when(bookingRepository.existsOverlap(any(), any(), any(), any())).thenReturn(true);
            assertThatThrownBy(() -> create(date, LocalTime.of(19, 0), LocalTime.of(21, 0), 2))
                    .isInstanceOf(BookingException.class).hasMessageContaining("уже занят");
            verify(bookingRepository, never()).save(any());
        }
    }

    @Test
    void findByIdThrowsWhenMissing() {
        when(bookingRepository.findById(5L)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> bookingService.findById(5L))
                .isInstanceOf(NotFoundException.class).hasMessageContaining("5");
    }

    @Test
    void simpleFinders() {
        List<Booking> list = List.of(TestData.booking(BookingStatus.NEW));
        when(bookingRepository.findByUserIdOrderByBookingDateDescStartTimeDesc(2L)).thenReturn(list);
        when(bookingRepository.findByTableRestaurantIdOrderByBookingDateDescStartTimeDesc(1L)).thenReturn(list);
        when(bookingRepository.findAll()).thenReturn(list);

        assertThat(bookingService.findByUser(2L)).isEqualTo(list);
        assertThat(bookingService.findByRestaurant(1L)).isEqualTo(list);
        assertThat(bookingService.findAll()).isEqualTo(list);
    }

    @Test
    void findByUserFiltersByStatus() {
        Booking fresh = TestData.booking(BookingStatus.NEW);
        Booking done = TestData.booking(BookingStatus.COMPLETED);
        when(bookingRepository.findByUserIdOrderByBookingDateDescStartTimeDesc(2L)).thenReturn(List.of(fresh, done));

        assertThat(bookingService.findByUser(2L, null)).containsExactly(fresh, done);
        assertThat(bookingService.findByUser(2L, BookingStatus.COMPLETED)).containsExactly(done);
    }

    // ================= Переходы статусов =================

    private Booking stubBooking(BookingStatus status) {
        Booking b = TestData.booking(status);
        when(bookingRepository.findById(b.getId())).thenReturn(Optional.of(b));
        return b;
    }

    @Test
    void confirmMovesNewToConfirmed() {
        Booking b = stubBooking(BookingStatus.NEW);
        bookingService.confirm(b.getId());
        assertThat(b.getStatus()).isEqualTo(BookingStatus.CONFIRMED);
        assertThat(b.getProcessedAt()).isNotNull();
    }

    @ParameterizedTest
    @EnumSource(value = BookingStatus.class, names = "NEW", mode = EnumSource.Mode.EXCLUDE)
    void confirmIsForbiddenFromOtherStatuses(BookingStatus status) {
        Booking b = stubBooking(status);
        assertThatThrownBy(() -> bookingService.confirm(b.getId()))
                .isInstanceOf(BookingException.class).hasMessageContaining(status.name());
        assertThat(b.getStatus()).isEqualTo(status);
    }

    @Test
    void rejectMovesNewToRejectedWithReason() {
        Booking b = stubBooking(BookingStatus.NEW);
        bookingService.reject(b.getId(), "Нет мест");
        assertThat(b.getStatus()).isEqualTo(BookingStatus.REJECTED);
        assertThat(b.getRejectReason()).isEqualTo("Нет мест");
        assertThat(b.getProcessedAt()).isNotNull();
    }

    @Test
    void rejectRequiresReason() {
        Booking b = stubBooking(BookingStatus.NEW);
        assertThatThrownBy(() -> bookingService.reject(b.getId(), null)).hasMessageContaining("причину");
        assertThatThrownBy(() -> bookingService.reject(b.getId(), "  ")).hasMessageContaining("причину");
        assertThat(b.getStatus()).isEqualTo(BookingStatus.NEW);
    }

    @ParameterizedTest
    @EnumSource(value = BookingStatus.class, names = "NEW", mode = EnumSource.Mode.EXCLUDE)
    void rejectIsForbiddenFromOtherStatuses(BookingStatus status) {
        Booking b = stubBooking(status);
        assertThatThrownBy(() -> bookingService.reject(b.getId(), "причина")).isInstanceOf(BookingException.class);
    }

    @Test
    void completeMovesConfirmedToCompleted() {
        Booking b = stubBooking(BookingStatus.CONFIRMED);
        bookingService.complete(b.getId());
        assertThat(b.getStatus()).isEqualTo(BookingStatus.COMPLETED);
    }

    @ParameterizedTest
    @EnumSource(value = BookingStatus.class, names = "CONFIRMED", mode = EnumSource.Mode.EXCLUDE)
    void completeIsForbiddenFromOtherStatuses(BookingStatus status) {
        Booking b = stubBooking(status);
        assertThatThrownBy(() -> bookingService.complete(b.getId())).isInstanceOf(BookingException.class);
    }

    @ParameterizedTest
    @EnumSource(value = BookingStatus.class, names = {"NEW", "CONFIRMED"})
    void ownerCanCancelActiveBooking(BookingStatus status) {
        Booking b = stubBooking(status);
        bookingService.cancel(b.getId(), guest);
        assertThat(b.getStatus()).isEqualTo(BookingStatus.CANCELLED);
    }

    @ParameterizedTest
    @EnumSource(value = BookingStatus.class, names = {"REJECTED", "CANCELLED", "COMPLETED"})
    void cannotCancelFinishedBooking(BookingStatus status) {
        Booking b = stubBooking(status);
        assertThatThrownBy(() -> bookingService.cancel(b.getId(), guest))
                .isInstanceOf(BookingException.class).hasMessageContaining("уже нельзя отменить");
    }

    @Test
    void cannotCancelSomeoneElsesBooking() {
        Booking b = stubBooking(BookingStatus.NEW);
        assertThatThrownBy(() -> bookingService.cancel(b.getId(), TestData.user(99L, "other", Role.GUEST)))
                .isInstanceOf(BookingException.class).hasMessageContaining("только своё");
        assertThat(b.getStatus()).isEqualTo(BookingStatus.NEW);
    }

    // ================= Поиск для администратора =================

    @Nested
    class Search {

        private Booking b1;
        private Booking b2;
        private Booking b3;

        @BeforeEach
        void data() {
            Restaurant rome = TestData.restaurant(1L, "Мама в Риме");
            Restaurant milan = TestData.restaurant(2L, "Папа в Милане");
            b1 = TestData.booking(1L, TestData.user(5L, "anna", Role.GUEST),
                    TestData.table(1L, rome, 1, 4, Zone.FLOOR_1), BookingStatus.NEW);
            b1.getUser().setFullName("Анна Смирнова");
            b1.setBookingDate(LocalDate.of(2027, 1, 10));
            b1.setGuestsCount(3);
            b1.setCreatedAt(LocalDateTime.of(2026, 12, 1, 10, 0));

            b2 = TestData.booking(2L, TestData.user(6L, "boris", Role.GUEST),
                    TestData.table(2L, milan, 1, 4, Zone.HALL), BookingStatus.CONFIRMED);
            b2.getUser().setFullName("Борис Петров");
            b2.setBookingDate(LocalDate.of(2027, 1, 12));
            b2.setGuestsCount(1);
            b2.setCreatedAt(LocalDateTime.of(2026, 12, 3, 10, 0));

            b3 = TestData.booking(3L, TestData.user(7L, "vera", Role.GUEST),
                    TestData.table(1L, rome, 1, 4, Zone.FLOOR_1), BookingStatus.NEW);
            b3.getUser().setFullName("Вера Иванова");
            b3.setBookingDate(LocalDate.of(2027, 1, 10));
            b3.setStartTime(LocalTime.of(12, 0));
            b3.setGuestsCount(2);
            b3.setCreatedAt(LocalDateTime.of(2026, 12, 2, 10, 0));
        }

        @Test
        void defaultSortIsByDateAndTime() {
            when(bookingRepository.findAll()).thenReturn(List.of(b1, b2, b3));
            assertThat(bookingService.search(null, null, null, null, null, "asc")).containsExactly(b3, b1, b2);
            assertThat(bookingService.search(null, null, null, null, "date", "desc")).containsExactly(b2, b1, b3);
        }

        @Test
        void otherSortFields() {
            when(bookingRepository.findAll()).thenReturn(List.of(b1, b2, b3));
            assertThat(bookingService.search(null, null, null, null, "guests", "asc")).containsExactly(b2, b3, b1);
            assertThat(bookingService.search(null, null, null, null, "created", "asc")).containsExactly(b1, b3, b2);
            assertThat(bookingService.search(null, null, null, null, "guest", "desc")).containsExactly(b3, b2, b1);
            assertThat(bookingService.search(null, null, null, null, "restaurant", "asc").getFirst())
                    .isIn(b1, b3);
        }

        @Test
        void filtersByRestaurantStatusDateAndGuest() {
            when(bookingRepository.findByTableRestaurantIdOrderByBookingDateDescStartTimeDesc(1L))
                    .thenReturn(List.of(b1, b3));
            assertThat(bookingService.search(1L, BookingStatus.NEW, LocalDate.of(2027, 1, 10), "ВЕРА", "date", "asc"))
                    .containsExactly(b3);

            when(bookingRepository.findAll()).thenReturn(List.of(b1, b2, b3));
            // поиск по логину
            assertThat(bookingService.search(null, null, null, "bor", "date", "asc")).containsExactly(b2);
            // пустая строка гостя — фильтр не применяется
            assertThat(bookingService.search(null, null, null, " ", "date", "asc")).hasSize(3);
            assertThat(bookingService.search(null, BookingStatus.CANCELLED, null, null, "date", "asc")).isEmpty();
        }
    }
}
