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
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestBuilders.formLogin;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.httpBasic;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * Сквозной сценарий на настоящем PostgreSQL (Testcontainers) со схемой из миграций Flyway:
 * регистрация → вход → бронь → подтверждение админом → завершение визита → отзыв.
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

        // 1. Регистрация
        mvc.perform(post("/register").with(csrf())
                        .param("login", "ivan").param("password", "secret1").param("confirmPassword", "secret1")
                        .param("fullName", "Иван Иванов").param("phone", "+7 999 000-11-22").param("email", "ivan@mail.ru"))
                .andExpect(redirectedUrl("/login"));

        // 2. Вход через форму
        MockHttpSession ivan = login("ivan", "secret1");

        // 3. Поиск свободных столиков и бронь
        String tables = mvc.perform(get("/api/restaurants/{id}/available-tables", rome.getId())
                        .param("date", date).param("start", "19:00").param("end", "21:00").param("guests", "4"))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        Long tableId = tableRepository.findByRestaurantIdAndActiveTrueAndSeatsGreaterThanEqualOrderByNumber(
                rome.getId(), 4).getFirst().getId();
        assertThat(tables).contains("\"id\":" + tableId);

        mvc.perform(post("/bookings").session(ivan).with(csrf()).param("restaurantId", rome.getId().toString())
                        .param("tableId", tableId.toString()).param("bookingDate", date)
                        .param("startTime", "19:00").param("endTime", "21:00").param("guestsCount", "4"))
                .andExpect(redirectedUrl("/bookings/my"));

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
        MockHttpSession admin = login("admin", ADMIN_PASSWORD);
        mvc.perform(post("/admin/bookings/{id}/confirm", booking.getId()).session(admin).with(csrf()))
                .andExpect(flash().attribute("success", "Бронирование подтверждено"));
        assertThat(bookingRepository.findById(booking.getId()).orElseThrow().getStatus())
                .isEqualTo(BookingStatus.CONFIRMED);

        // отзыв до завершения визита — нельзя
        mvc.perform(post("/reviews").session(ivan).with(csrf())
                        .param("bookingId", booking.getId().toString()).param("rating", "5"))
                .andExpect(model().attribute("error", "Отзыв можно оставить только после визита"));

        mvc.perform(post("/admin/bookings/{id}/complete", booking.getId()).session(admin).with(csrf()))
                .andExpect(flash().attribute("success", "Визит отмечен как завершённый"));

        // 5. Отзыв гостя
        mvc.perform(post("/reviews").session(ivan).with(csrf())
                        .param("bookingId", booking.getId().toString()).param("rating", "5")
                        .param("text", "Лучшая карбонара в городе"))
                .andExpect(redirectedUrl("/restaurants/" + rome.getId()));
        assertThat(reviewRepository.existsByBookingId(booking.getId())).isTrue();

        mvc.perform(get("/restaurants/{id}", rome.getId()))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Лучшая карбонара в городе")));
        mvc.perform(get("/api/restaurants/{id}", rome.getId()))
                .andExpect(jsonPath("$.rating").value(5.0));
    }

    private MockHttpSession login(String login, String password) throws Exception {
        MvcResult result = mvc.perform(formLogin("/login").user(login).password(password))
                .andExpect(redirectedUrl("/"))
                .andReturn();
        return (MockHttpSession) result.getRequest().getSession(false);
    }
}
