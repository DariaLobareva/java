package com.example.restaurant.client.api;

import com.example.restaurant.client.model.BookingRequest;
import com.example.restaurant.client.model.Restaurant;
import com.example.restaurant.client.model.User;
import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.Base64;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.*;

/** Проверка обмена с сервером на встроенном HTTP-сервере JDK (без настоящего бэкенда) */
class ApiClientTest {

    private HttpServer server;
    private RestaurantApi api;
    private final AtomicReference<String> lastAuth = new AtomicReference<>();
    private final AtomicReference<String> lastBody = new AtomicReference<>();
    private final AtomicReference<String> lastQuery = new AtomicReference<>();

    @BeforeEach
    void start() throws IOException {
        server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/api/auth/me", ex -> {
            lastAuth.set(ex.getRequestHeaders().getFirst("Authorization"));
            String expected = "Basic " + Base64.getEncoder()
                    .encodeToString("admin:secret".getBytes(StandardCharsets.UTF_8));
            if (expected.equals(lastAuth.get())) {
                respond(ex, 200, """
                        {"id":1,"login":"admin","fullName":"Администратор","role":"ADMIN",
                         "roleTitle":"Администратор","createdAt":"2026-01-01T12:00:00.123456","extra":"ignored"}""");
            } else {
                respond(ex, 401, "{\"status\":401,\"error\":\"Нужна авторизация\",\"message\":\"Укажите логин\"}");
            }
        });
        server.createContext("/api/restaurants", ex -> {
            lastQuery.set(ex.getRequestURI().getRawQuery());
            respond(ex, 200, """
                    [{"id":1,"name":"Мама в Риме","city":"Москва","openTime":"10:00","closeTime":"23:00","rating":4.5}]""");
        });
        server.createContext("/api/bookings", ex -> {
            lastBody.set(new String(ex.getRequestBody().readAllBytes(), StandardCharsets.UTF_8));
            respond(ex, 400, """
                    {"status":400,"error":"Ошибка валидации","message":"Проверьте заполнение полей",
                     "fieldErrors":{"guestsCount":"Максимум 20 гостей"}}""");
        });
        server.createContext("/api/admin/tables/5", ex -> respond(ex, 409,
                "{\"status\":409,\"message\":\"Нельзя удалить столик, на который есть брони.\"}"));
        server.createContext("/api/admin/tables/6", ex -> {
            ex.sendResponseHeaders(204, -1);
            ex.close();
        });
        server.createContext("/api/broken", ex -> respond(ex, 500, "<html>oops</html>"));
        server.start();
        api = new RestaurantApi(new ApiClient("127.0.0.1:" + server.getAddress().getPort() + "/"));
    }

    @AfterEach
    void stop() {
        server.stop(0);
    }

    private static void respond(com.sun.net.httpserver.HttpExchange ex, int status, String body) throws IOException {
        byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
        ex.getResponseHeaders().add("Content-Type", "application/json");
        ex.sendResponseHeaders(status, bytes.length);
        try (OutputStream out = ex.getResponseBody()) {
            out.write(bytes);
        }
    }

    @Test
    void loginSendsBasicAuthAndParsesUser() {
        User user = api.login("admin", "secret");
        assertTrue(user.isAdmin());
        assertEquals("Администратор", user.fullName());
        assertEquals(2026, user.createdAt().getYear());
        assertTrue(lastAuth.get().startsWith("Basic "));
    }

    @Test
    void wrongPasswordGivesFriendlyMessageAndForgetsCredentials() {
        ApiException e = assertThrows(ApiException.class, () -> api.login("admin", "wrong"));
        assertTrue(e.isUnauthorized());
        assertEquals("Неверный логин или пароль", e.getMessage());
        // после неудачного входа логин и пароль не отправляются
        api.restaurants(null, "name", "asc");
        assertThrows(ApiException.class, () -> api.client().get("/api/auth/me", null,
                new com.fasterxml.jackson.core.type.TypeReference<User>() { }));
        assertNull(lastAuth.get());
    }

    @Test
    void queryParametersAreEncodedAndEmptyOnesSkipped() {
        List<Restaurant> list = api.restaurants("Мама в Риме", "rating", "desc");
        assertEquals(LocalTime.of(10, 0), list.getFirst().openTime());
        assertEquals("10:00–23:00", list.getFirst().hours());
        assertTrue(lastQuery.get().contains("search=%D0%9C"));
        assertTrue(lastQuery.get().contains("sort=rating"));

        api.restaurants("  ", "name", "asc");
        assertEquals("sort=name&dir=asc", lastQuery.get());
    }

    @Test
    void validationErrorsAreShownPerField() {
        BookingRequest request = new BookingRequest(3L, LocalDate.of(2027, 1, 15), LocalTime.of(19, 0),
                LocalTime.of(21, 0), 25, null);
        ApiException e = assertThrows(ApiException.class, () -> api.createBooking(request));
        assertEquals(400, e.getStatus());
        assertTrue(e.details().contains("Максимум 20 гостей"));
        // даты и время уходят на сервер в формате ISO
        assertTrue(lastBody.get().contains("\"bookingDate\":\"2027-01-15\""));
        assertTrue(lastBody.get().contains("\"startTime\":\"19:00"));
    }

    @Test
    void deleteConflictAndSuccess() {
        ApiException e = assertThrows(ApiException.class, () -> api.deleteTable(5));
        assertEquals(409, e.getStatus());
        assertEquals("Нельзя удалить столик, на который есть брони.", e.getMessage());
        assertDoesNotThrow(() -> api.deleteTable(6));
    }

    @Test
    void nonJsonErrorAndUnknownAddress() {
        ApiException e = assertThrows(ApiException.class, () -> api.client().get("/api/broken", null,
                new com.fasterxml.jackson.core.type.TypeReference<Object>() { }));
        assertEquals("Ошибка сервера (код 500)", e.getMessage());
        ApiException notFound = assertThrows(ApiException.class, () -> api.statistics());
        assertEquals(404, notFound.getStatus());
    }

    @Test
    void serverUnavailable() {
        server.stop(0);
        ApiException e = assertThrows(ApiException.class, () -> api.restaurants(null, "name", "asc"));
        assertTrue(e.isServerUnavailable());
        assertTrue(e.getMessage().contains("Не удалось подключиться к серверу"));
    }

    @Test
    void addressNormalizationAndImages() {
        assertEquals("http://localhost:8081", ApiClient.normalize(" localhost:8081/ "));
        assertEquals("https://host", ApiClient.normalize("https://host"));
        assertThrows(IllegalArgumentException.class, () -> ApiClient.normalize(" "));
        assertThrows(IllegalArgumentException.class, () -> ApiClient.normalize("http://bad host"));

        ApiClient client = new ApiClient("http://localhost:8081");
        assertEquals("http://localhost:8081/images/a.jpg", client.resolve("/images/a.jpg"));
        assertEquals("http://localhost:8081/images/a.jpg", client.resolve("images/a.jpg"));
        assertEquals("https://cdn/x.jpg", client.resolve("https://cdn/x.jpg"));
        assertNull(client.resolve(" "));
    }
}
