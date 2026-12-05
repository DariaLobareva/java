package com.example.restaurant.support;

import com.example.restaurant.model.*;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

/** Готовые объекты для тестов: полностью заполнены, чтобы шаблоны и DTO не падали на null */
public final class TestData {

    private TestData() {
    }

    public static User user(Long id, String login, Role role) {
        User u = new User();
        u.setId(id);
        u.setLogin(login);
        u.setPassword("$2a$10$hash");
        u.setFullName("Иванов " + login);
        u.setPhone("+7 (999) 123-45-67");
        u.setEmail(login + "@mail.ru");
        u.setRole(role);
        u.setCreatedAt(LocalDateTime.of(2026, 1, 1, 12, 0));
        return u;
    }

    public static User guest() {
        return user(2L, "guest", Role.GUEST);
    }

    public static User admin() {
        return user(1L, "admin", Role.ADMIN);
    }

    public static Restaurant restaurant(Long id, String name) {
        Restaurant r = new Restaurant();
        r.setId(id);
        r.setName(name);
        r.setTheme("Тема " + name);
        r.setDescription("Описание " + name);
        r.setCity("Москва");
        r.setAddress("ул. Тверская, " + id);
        r.setPhone("+7 (495) 111-11-11");
        r.setOpenTime(LocalTime.of(10, 0));
        r.setCloseTime(LocalTime.of(23, 0));
        r.setImageUrl("/images/restaurant1.jpg");
        r.setMenuImageUrl("/images/menu1.jpg");
        return r;
    }

    public static Restaurant restaurant() {
        return restaurant(1L, "Мама в Риме");
    }

    public static RestaurantTable table(Long id, Restaurant restaurant, int number, int seats, Zone zone) {
        RestaurantTable t = new RestaurantTable();
        t.setId(id);
        t.setRestaurant(restaurant);
        t.setNumber(number);
        t.setSeats(seats);
        t.setZone(zone);
        t.setActive(true);
        return t;
    }

    public static RestaurantTable table() {
        return table(10L, restaurant(), 1, 4, Zone.FLOOR_1);
    }

    /** Дата в будущем, чтобы проверки «не в прошлом» проходили */
    public static LocalDate futureDate() {
        return LocalDate.now().plusDays(7);
    }

    public static Booking booking(Long id, User user, RestaurantTable table, BookingStatus status) {
        Booking b = new Booking();
        b.setId(id);
        b.setUser(user);
        b.setTable(table);
        b.setBookingDate(futureDate());
        b.setStartTime(LocalTime.of(19, 0));
        b.setEndTime(LocalTime.of(21, 0));
        b.setGuestsCount(2);
        b.setComment("У окна");
        b.setStatus(status);
        b.setCreatedAt(LocalDateTime.of(2026, 1, 1, 12, 0));
        return b;
    }

    public static Booking booking(BookingStatus status) {
        return booking(100L, guest(), table(), status);
    }

    public static Review review(Long id, Booking booking, int rating) {
        Review r = new Review();
        r.setId(id);
        r.setBooking(booking);
        r.setRating(rating);
        r.setText("Отлично");
        r.setCreatedAt(LocalDateTime.of(2026, 1, 2, 12, 0));
        return r;
    }
}
