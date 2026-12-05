package com.example.restaurant.repository;

import com.example.restaurant.model.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jpa.test.autoconfigure.TestEntityManager;
import org.springframework.data.domain.Sort;

import java.time.LocalDate;
import java.time.LocalTime;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Slice-тесты репозиториев на встроенной H2 (профиль test).
 * Тот же запрос existsOverlap проверяется на настоящем PostgreSQL в интеграционных тестах.
 */
@DataJpaTest
class RepositoryTest {

    @Autowired
    private TestEntityManager em;
    @Autowired
    private BookingRepository bookingRepository;
    @Autowired
    private RestaurantTableRepository tableRepository;
    @Autowired
    private RestaurantRepository restaurantRepository;
    @Autowired
    private ReviewRepository reviewRepository;
    @Autowired
    private UserRepository userRepository;

    private static final LocalDate DATE = LocalDate.of(2027, 3, 1);

    private User guest;
    private Restaurant rome;
    private RestaurantTable table;
    private RestaurantTable otherTable;

    @BeforeEach
    void setUp() {
        guest = user("guest", "Петров Игорь", Role.GUEST);
        user("admin", "Администратор", Role.ADMIN);

        rome = restaurant("Мама в Риме", "Москва", "Как дома");
        restaurant("Папа в Милане", "Санкт-Петербург", "Большой город");

        table = table(rome, 1, 4, Zone.FLOOR_1, true);
        otherTable = table(rome, 2, 6, Zone.FLOOR_2, true);
        table(rome, 3, 8, Zone.FLOOR_2, false);
        em.flush();
    }

    // ===================== existsOverlap =====================

    @Test
    void overlapWhenIntervalsIntersect() {
        booking(table, DATE, 19, 21, BookingStatus.NEW);
        assertThat(overlaps(table, DATE, 20, 22)).isTrue();   // начинается внутри
        assertThat(overlaps(table, DATE, 18, 20)).isTrue();   // заканчивается внутри
        assertThat(overlaps(table, DATE, 18, 22)).isTrue();   // накрывает целиком
        assertThat(overlaps(table, DATE, 19, 21)).isTrue();   // совпадает
    }

    @Test
    void touchingIntervalsDoNotOverlap() {
        booking(table, DATE, 19, 21, BookingStatus.CONFIRMED);
        assertThat(overlaps(table, DATE, 21, 23)).isFalse();  // начало = конец существующей
        assertThat(overlaps(table, DATE, 17, 19)).isFalse();  // конец = начало существующей
    }

    @Test
    void confirmedBookingBlocksTable() {
        booking(table, DATE, 19, 21, BookingStatus.CONFIRMED);
        assertThat(overlaps(table, DATE, 20, 21)).isTrue();
    }

    @Test
    void cancelledRejectedAndCompletedBookingsDoNotBlock() {
        booking(table, DATE, 19, 21, BookingStatus.CANCELLED);
        booking(table, DATE, 19, 21, BookingStatus.REJECTED);
        booking(table, DATE, 19, 21, BookingStatus.COMPLETED);
        assertThat(overlaps(table, DATE, 19, 21)).isFalse();
    }

    @Test
    void otherDateOrOtherTableDoesNotBlock() {
        booking(table, DATE, 19, 21, BookingStatus.NEW);
        assertThat(overlaps(table, DATE.plusDays(1), 19, 21)).isFalse();
        assertThat(overlaps(otherTable, DATE, 19, 21)).isFalse();
    }

    // ===================== прочие запросы =====================

    @Test
    void bookingFinders() {
        Booking early = booking(table, DATE, 12, 13, BookingStatus.NEW);
        Booking late = booking(table, DATE, 19, 21, BookingStatus.CONFIRMED);
        Booking next = booking(otherTable, DATE.plusDays(1), 12, 13, BookingStatus.NEW);

        assertThat(bookingRepository.findByUserIdOrderByBookingDateDescStartTimeDesc(guest.getId()))
                .containsExactly(next, late, early);
        assertThat(bookingRepository.findByTableRestaurantIdOrderByBookingDateDescStartTimeDesc(rome.getId()))
                .containsExactly(next, late, early);
        assertThat(bookingRepository.findByStatus(BookingStatus.NEW)).containsExactlyInAnyOrder(early, next);
        assertThat(bookingRepository.countByStatus(BookingStatus.CONFIRMED)).isEqualTo(1);
    }

    @Test
    void tableQueries() {
        assertThat(tableRepository.findByRestaurantIdOrderByNumber(rome.getId()))
                .extracting(RestaurantTable::getNumber).containsExactly(1, 2, 3);
        // неактивный столик №3 на 8 мест не попадает
        assertThat(tableRepository.findByRestaurantIdAndActiveTrueAndSeatsGreaterThanEqualOrderByNumber(rome.getId(), 5))
                .extracting(RestaurantTable::getNumber).containsExactly(2);
        assertThat(tableRepository.findByRestaurantIdAndZoneAndActiveTrueAndSeatsGreaterThanEqualOrderByNumber(
                rome.getId(), Zone.FLOOR_1, 2)).containsExactly(table);
        assertThat(tableRepository.findZonesByRestaurantId(rome.getId()))
                .containsExactlyInAnyOrder(Zone.FLOOR_1, Zone.FLOOR_2);
        assertThat(tableRepository.existsByRestaurantIdAndNumber(rome.getId(), 1)).isTrue();
        assertThat(tableRepository.existsByRestaurantIdAndNumber(rome.getId(), 9)).isFalse();
        assertThat(tableRepository.existsByRestaurantIdAndNumberAndIdNot(rome.getId(), 1, table.getId())).isFalse();
        assertThat(tableRepository.existsByRestaurantIdAndNumberAndIdNot(rome.getId(), 1, otherTable.getId())).isTrue();
    }

    @Test
    void restaurantSearchIgnoresCase() {
        Sort byName = Sort.by("name");
        assertThat(restaurantRepository
                .findByNameContainingIgnoreCaseOrCityContainingIgnoreCaseOrThemeContainingIgnoreCase(
                        "рим", "рим", "рим", byName))
                .extracting(Restaurant::getName).containsExactly("Мама в Риме");
        assertThat(restaurantRepository
                .findByNameContainingIgnoreCaseOrCityContainingIgnoreCaseOrThemeContainingIgnoreCase(
                        "петербург", "петербург", "петербург", byName))
                .extracting(Restaurant::getName).containsExactly("Папа в Милане");
    }

    @Test
    void reviewQueries() {
        Booking visit = booking(table, DATE, 12, 13, BookingStatus.COMPLETED);
        Booking visit2 = booking(otherTable, DATE, 12, 13, BookingStatus.COMPLETED);
        assertThat(reviewRepository.averageRating(rome.getId())).isNull();

        review(visit, 4);
        review(visit2, 5);

        assertThat(reviewRepository.averageRating(rome.getId())).isEqualTo(4.5);
        assertThat(reviewRepository.existsByBookingId(visit.getId())).isTrue();
        assertThat(reviewRepository.findByBookingTableRestaurantIdOrderByCreatedAtDesc(rome.getId())).hasSize(2);
    }

    @Test
    void userQueries() {
        assertThat(userRepository.findByLogin("guest")).contains(guest);
        assertThat(userRepository.existsByLogin("nobody")).isFalse();
        assertThat(userRepository.findByRole(Role.ADMIN)).extracting(User::getLogin).containsExactly("admin");
        assertThat(userRepository.findByFullNameContainingIgnoreCase("петров")).containsExactly(guest);
    }

    // ===================== helpers =====================

    private boolean overlaps(RestaurantTable t, LocalDate date, int startHour, int endHour) {
        return bookingRepository.existsOverlap(t.getId(), date, LocalTime.of(startHour, 0), LocalTime.of(endHour, 0));
    }

    private User user(String login, String fullName, Role role) {
        User u = new User();
        u.setLogin(login);
        u.setPassword("hash");
        u.setFullName(fullName);
        u.setRole(role);
        return em.persist(u);
    }

    private Restaurant restaurant(String name, String city, String theme) {
        Restaurant r = new Restaurant();
        r.setName(name);
        r.setCity(city);
        r.setTheme(theme);
        r.setAddress("адрес");
        return em.persist(r);
    }

    private RestaurantTable table(Restaurant r, int number, int seats, Zone zone, boolean active) {
        RestaurantTable t = new RestaurantTable();
        t.setRestaurant(r);
        t.setNumber(number);
        t.setSeats(seats);
        t.setZone(zone);
        t.setActive(active);
        return em.persist(t);
    }

    private Booking booking(RestaurantTable t, LocalDate date, int startHour, int endHour, BookingStatus status) {
        Booking b = new Booking();
        b.setUser(guest);
        b.setTable(t);
        b.setBookingDate(date);
        b.setStartTime(LocalTime.of(startHour, 0));
        b.setEndTime(LocalTime.of(endHour, 0));
        b.setGuestsCount(2);
        b.setStatus(status);
        Booking saved = em.persist(b);
        em.flush();
        return saved;
    }

    private void review(Booking booking, int rating) {
        Review r = new Review();
        r.setBooking(booking);
        r.setRating(rating);
        em.persist(r);
        em.flush();
    }
}
