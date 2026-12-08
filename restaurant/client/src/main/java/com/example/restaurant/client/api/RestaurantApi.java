package com.example.restaurant.client.api;

import com.example.restaurant.client.model.*;
import com.fasterxml.jackson.core.type.TypeReference;

import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

import static com.example.restaurant.client.api.ApiClient.params;

/**
 * Все операции системы, которые клиент выполняет на сервере.
 * Каждый метод — один запрос к REST API; ошибки приходят как ApiException.
 */
public class RestaurantApi {

    /** Время в параметрах запроса — строго ЧЧ:ММ (так его ждёт сервер) */
    private static final DateTimeFormatter HH_MM = DateTimeFormatter.ofPattern("HH:mm");

    private final ApiClient client;

    public RestaurantApi(ApiClient client) {
        this.client = client;
    }

    public ApiClient client() {
        return client;
    }

    // ===================== вход и регистрация =====================

    /** Проверяет логин и пароль; при успехе они сохраняются для следующих запросов */
    public User login(String login, String password) {
        client.setCredentials(login, password);
        try {
            return client.get("/api/auth/me", null, new TypeReference<>() { });
        } catch (ApiException e) {
            client.clearCredentials();
            throw e;
        }
    }

    public void logout() {
        client.clearCredentials();
    }

    public User register(RegistrationRequest request) {
        return client.post("/api/auth/register", request, new TypeReference<>() { });
    }

    public Reference reference() {
        return client.get("/api/reference", null, new TypeReference<>() { });
    }

    // ===================== профиль =====================

    public User profile() {
        return client.get("/api/profile", null, new TypeReference<>() { });
    }

    public User updateProfile(ProfileRequest request) {
        return client.put("/api/profile", request, new TypeReference<>() { });
    }

    // ===================== рестораны, столики, отзывы =====================

    public List<Restaurant> restaurants(String search, String sort, String dir) {
        return client.get("/api/restaurants", params("search", search, "sort", sort, "dir", dir),
                new TypeReference<>() { });
    }

    public List<Item> zones(long restaurantId) {
        return client.get("/api/restaurants/" + restaurantId + "/zones", null, new TypeReference<>() { });
    }

    public List<TableInfo> tables(long restaurantId) {
        return client.get("/api/restaurants/" + restaurantId + "/tables", null, new TypeReference<>() { });
    }

    public List<TableInfo> availableTables(long restaurantId, LocalDate date, LocalTime start, LocalTime end,
                                           int guests, String zone) {
        return client.get("/api/restaurants/" + restaurantId + "/available-tables",
                params("date", date, "start", HH_MM.format(start), "end", HH_MM.format(end),
                        "guests", guests, "zone", zone),
                new TypeReference<>() { });
    }

    public List<Review> reviews(long restaurantId) {
        return client.get("/api/restaurants/" + restaurantId + "/reviews", null, new TypeReference<>() { });
    }

    public Review createReview(ReviewRequest request) {
        return client.post("/api/reviews", request, new TypeReference<>() { });
    }

    // ===================== бронирования гостя =====================

    public List<Booking> myBookings(String status) {
        return client.get("/api/bookings/my", params("status", status), new TypeReference<>() { });
    }

    public Booking createBooking(BookingRequest request) {
        return client.post("/api/bookings", request, new TypeReference<>() { });
    }

    public Booking cancelBooking(long id) {
        return client.post("/api/bookings/" + id + "/cancel", null, new TypeReference<>() { });
    }

    // ===================== администратор: брони и статистика =====================

    public List<Booking> allBookings(Long restaurantId, String status, LocalDate date, String guest,
                                     String sort, String dir) {
        return client.get("/api/admin/bookings", params("restaurantId", restaurantId, "status", status,
                "date", date, "guest", guest, "sort", sort, "dir", dir), new TypeReference<>() { });
    }

    public Booking confirmBooking(long id) {
        return client.post("/api/admin/bookings/" + id + "/confirm", null, new TypeReference<>() { });
    }

    public Booking rejectBooking(long id, String reason) {
        return client.post("/api/admin/bookings/" + id + "/reject", params("reason", reason),
                new TypeReference<>() { });
    }

    public Booking completeBooking(long id) {
        return client.post("/api/admin/bookings/" + id + "/complete", null, new TypeReference<>() { });
    }

    public Statistics statistics() {
        return client.get("/api/admin/statistics", null, new TypeReference<>() { });
    }

    // ===================== администратор: рестораны и столики =====================

    public Restaurant createRestaurant(RestaurantRequest request) {
        return client.post("/api/admin/restaurants", request, new TypeReference<>() { });
    }

    public Restaurant updateRestaurant(long id, RestaurantRequest request) {
        return client.put("/api/admin/restaurants/" + id, request, new TypeReference<>() { });
    }

    public void deleteRestaurant(long id) {
        client.delete("/api/admin/restaurants/" + id);
    }

    public TableInfo createTable(TableRequest request) {
        return client.post("/api/admin/tables", request, new TypeReference<>() { });
    }

    public TableInfo updateTable(long id, TableRequest request) {
        return client.put("/api/admin/tables/" + id, request, new TypeReference<>() { });
    }

    public void deleteTable(long id) {
        client.delete("/api/admin/tables/" + id);
    }

    // ===================== администратор: пользователи =====================

    public List<User> users(String search, String role) {
        return client.get("/api/admin/users", params("search", search, "role", role), new TypeReference<>() { });
    }

    public User changeRole(long id, String role) {
        return client.put("/api/admin/users/" + id + "/role", params("role", role), new TypeReference<>() { });
    }

    public void deleteUser(long id) {
        client.delete("/api/admin/users/" + id);
    }
}
