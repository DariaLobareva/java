package com.example.restaurant.integration;

import com.example.restaurant.model.Booking;
import com.example.restaurant.model.BookingStatus;
import com.example.restaurant.model.Restaurant;
import com.example.restaurant.repository.BookingRepository;
import com.example.restaurant.repository.RestaurantRepository;
import com.example.restaurant.repository.RestaurantTableRepository;
import com.example.restaurant.repository.ReviewRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.httpBasic;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * Сквозной сценарий на настоящем PostgreSQL (Testcontainers) со схемой из миграций Flyway:
 * регистрация → вход → бронь (всё через REST API, как в клиенте JavaFX) → подтверждение админом → завершение визита → отзыв.
 * Если Docker недоступен, тест пропускается.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Testcontainers(disabledWithoutDocker = true)
@TestPropertySource(properties = {
        "spring.flyway.enabled=true",
        "spring.jpa.hibernate.ddl-auto=validate"
})
class BookingFlowIntegrationTest {

    @Container
    @ServiceConnection
    static final PostgreSQLContainer POSTGRES = new PostgreSQLContainer("postgres:16-alpine");

    private static final String ADMIN_PASSWORD = "admin-test-pass";

    @Autowired
    private MockMvc mvc;
    @Autowired
    private JdbcTemplate jdbc;
    @Autowired
    private RestaurantRepository restaurantRepository;
    @Autowired
    private RestaurantTableRepository tableRepository;
    @Autowired
    private BookingRepository bookingRepository;
    @Autowired
    private ReviewRepository reviewRepository;

    @Test
    void flywayCreatedSchemaAndSeedData() {
        List<String> versions = jdbc.queryForList(
                "SELECT version FROM flyway_schema_history WHERE success ORDER BY installed_rank", String.class);
        assertThat(versions).containsExactly("1", "2");
        assertThat(restaurantRepository.findAll()).extracting(Restaurant::getName)
                .containsExactlyInAnyOrder("Мама в Риме", "Папа в Милане", "Ресторан 3");
        assertThat(tableRepository.count()).isEqualTo(18);
        assertThat(jdbc.queryForObject("SELECT count(*) FROM pg_indexes WHERE indexname IN "
                + "('idx_bookings_booking_date', 'idx_bookings_status', 'idx_bookings_user_id')", Integer.class))
                .isEqualTo(3);
        // пароли пользователей хранятся только в виде BCrypt-хеша
        assertThat(jdbc.queryForList("SELECT password FROM users", String.class)).allMatch(p -> p.startsWith("$2"));
    }

    @Test
    void registerLoginBookConfirmAndReview() throws Exception {
        Restaurant rome = restaurantRepository.findAll().stream()
                .filter(r -> r.getName().equals("Мама в Риме")).findFirst().orElseThrow();
        String date = LocalDate.now().plusDays(10).toString();

        // 1. Регистрация (без входа)
        mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON).content("""
                        {"login":"ivan","password":"secret1","confirmPassword":"secret1",
                         "fullName":"Иван Иванов","phone":"+7 999 000-11-22","email":"ivan@mail.ru"}"""))
                .andExpect(status().isCreated());

        // 2. Вход (так его выполняет клиент JavaFX)
        mvc.perform(get("/api/auth/me").with(httpBasic("ivan", "secret1")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.role").value("GUEST"));

        // 3. Поиск свободных столиков и бронь
        String tables = mvc.perform(get("/api/restaurants/{id}/available-tables", rome.getId())
                        .with(httpBasic("ivan", "secret1"))
                        .param("date", date).param("start", "19:00").param("end", "21:00").param("guests", "4"))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        Long tableId = tableRepository.findByRestaurantIdAndActiveTrueAndSeatsGreaterThanEqualOrderByNumber(
                rome.getId(), 4).getFirst().getId();
        assertThat(tables).contains("\"id\":" + tableId);

        mvc.perform(post("/api/bookings").with(httpBasic("ivan", "secret1")).contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"tableId":%d,"bookingDate":"%s","startTime":"19:00","endTime":"21:00","guestsCount":4}"""
                                .formatted(tableId, date)))
                .andExpect(status().isCreated());

        Booking booking = bookingRepository.findByStatus(BookingStatus.NEW).getFirst();
        assertThat(booking.getGuestsCount()).isEqualTo(4);

        // пересечение по времени на PostgreSQL: тот же столик, 20:00–22:00 — занято
        mvc.perform(post("/api/bookings").with(httpBasic("ivan", "secret1")).contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"tableId":%d,"bookingDate":"%s","startTime":"20:00","endTime":"22:00","guestsCount":2}"""
                                .formatted(tableId, date)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value(containsString("уже занят")));
        // касание по времени (21:00–23:00) — можно
        mvc.perform(post("/api/bookings").with(httpBasic("ivan", "secret1")).contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"tableId":%d,"bookingDate":"%s","startTime":"21:00","endTime":"23:00","guestsCount":2}"""
                                .formatted(tableId, date)))
                .andExpect(status().isCreated());

        // 4. Администратор подтверждает и завершает визит
        mvc.perform(post("/api/admin/bookings/{id}/confirm", booking.getId()).with(httpBasic("admin", ADMIN_PASSWORD)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CONFIRMED"));

        // отзыв до завершения визита — нельзя
        String review = """
                {"bookingId":%d,"rating":5,"text":"Лучшая карбонара в городе"}""".formatted(booking.getId());
        mvc.perform(post("/api/reviews").with(httpBasic("ivan", "secret1"))
                        .contentType(MediaType.APPLICATION_JSON).content(review))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Отзыв можно оставить только после визита"));

        mvc.perform(post("/api/admin/bookings/{id}/complete", booking.getId()).with(httpBasic("admin", ADMIN_PASSWORD)))
                .andExpect(jsonPath("$.status").value("COMPLETED"));

        // 5. Отзыв гостя
        mvc.perform(post("/api/reviews").with(httpBasic("ivan", "secret1"))
                        .contentType(MediaType.APPLICATION_JSON).content(review))
                .andExpect(status().isCreated());
        assertThat(reviewRepository.existsByBookingId(booking.getId())).isTrue();

        mvc.perform(get("/api/restaurants/{id}/reviews", rome.getId()).with(httpBasic("ivan", "secret1")))
                .andExpect(jsonPath("$[0].text").value("Лучшая карбонара в городе"));
        mvc.perform(get("/api/restaurants/{id}", rome.getId()).with(httpBasic("ivan", "secret1")))
                .andExpect(jsonPath("$.rating").value(5.0));

        // 6. Ресторан со столиками удалить нельзя — ограничение внешнего ключа в PostgreSQL
        mvc.perform(delete("/api/admin/restaurants/{id}", rome.getId()).with(httpBasic("admin", ADMIN_PASSWORD)))
                .andExpect(status().isConflict());
    }
}
