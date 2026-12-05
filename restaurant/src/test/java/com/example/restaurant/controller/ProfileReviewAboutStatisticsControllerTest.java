package com.example.restaurant.controller;

import com.example.restaurant.exception.BookingException;
import com.example.restaurant.model.Booking;
import com.example.restaurant.model.BookingStatus;
import com.example.restaurant.service.BookingService;
import com.example.restaurant.service.ReviewService;
import com.example.restaurant.service.StatisticsService;
import com.example.restaurant.service.UserService;
import com.example.restaurant.support.MvcTestConfig;
import com.example.restaurant.support.TestData;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.Map;
import java.util.TreeMap;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest({ProfileController.class, ReviewController.class, AboutController.class, StatisticsController.class})
@Import(MvcTestConfig.class)
class ProfileReviewAboutStatisticsControllerTest {

    @Autowired
    private MockMvc mvc;
    @MockitoBean
    private UserService userService;
    @MockitoBean
    private ReviewService reviewService;
    @MockitoBean
    private BookingService bookingService;
    @MockitoBean
    private StatisticsService statisticsService;

    private final Booking completed = TestData.booking(BookingStatus.COMPLETED);

    @BeforeEach
    void setUp() {
        when(userService.findByLogin("guest")).thenReturn(TestData.guest());
        when(bookingService.findById(100L)).thenReturn(completed);
    }

    // ===== Об авторе =====

    @Test
    void aboutIsPublic() throws Exception {
        mvc.perform(get("/about")).andExpect(status().isOk()).andExpect(view().name("about"));
    }

    // ===== Профиль =====

    @Test
    void profileRequiresLogin() throws Exception {
        mvc.perform(get("/profile")).andExpect(redirectedUrl("/login"));
    }

    @Test
    @WithMockUser(username = "guest")
    void profilePageAndUpdate() throws Exception {
        mvc.perform(get("/profile")).andExpect(status().isOk()).andExpect(view().name("profile"));

        mvc.perform(post("/profile").with(csrf()).param("fullName", "  Новое Имя ").param("phone", "123456"))
                .andExpect(redirectedUrl("/profile"))
                .andExpect(flash().attribute("success", "Данные сохранены"));
        verify(userService).updateProfile("guest", "Новое Имя", "123456", null);
    }

    @Test
    @WithMockUser(username = "guest")
    void profileRejectsBlankName() throws Exception {
        mvc.perform(post("/profile").with(csrf()).param("fullName", "   "))
                .andExpect(flash().attribute("error", "ФИО не может быть пустым"));
        verify(userService, never()).updateProfile(any(), any(), any(), any());
    }

    // ===== Отзывы =====

    @Test
    @WithMockUser(username = "guest")
    void reviewForm() throws Exception {
        mvc.perform(get("/reviews/new").param("bookingId", "100"))
                .andExpect(status().isOk()).andExpect(view().name("review-form"));
    }

    @Test
    @WithMockUser(username = "guest")
    void reviewSuccessRedirectsToRestaurant() throws Exception {
        mvc.perform(post("/reviews").with(csrf()).param("bookingId", "100").param("rating", "5").param("text", "Вкусно"))
                .andExpect(redirectedUrl("/restaurants/1"))
                .andExpect(flash().attribute("success", "Спасибо за отзыв!"));
        verify(reviewService).create(any(), any(), anyInt(), any());
    }

    @Test
    @WithMockUser(username = "guest")
    void reviewValidationErrors() throws Exception {
        mvc.perform(post("/reviews").with(csrf()).param("bookingId", "100").param("rating", "9"))
                .andExpect(status().isOk())
                .andExpect(view().name("review-form"))
                .andExpect(model().attributeHasFieldErrors("form", "rating"));
        verify(reviewService, never()).create(any(), any(), anyInt(), any());
    }

    @Test
    @WithMockUser(username = "guest")
    void reviewServiceError() throws Exception {
        when(reviewService.create(any(), any(), anyInt(), any()))
                .thenThrow(new BookingException("Вы уже оставили отзыв об этом визите"));
        mvc.perform(post("/reviews").with(csrf()).param("bookingId", "100").param("rating", "4"))
                .andExpect(view().name("review-form"))
                .andExpect(model().attribute("error", "Вы уже оставили отзыв об этом визите"));
    }

    // ===== Статистика =====

    @Test
    @WithMockUser(roles = "GUEST")
    void statisticsForbiddenForGuest() throws Exception {
        mvc.perform(get("/statistics")).andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void statisticsForAdmin() throws Exception {
        when(statisticsService.totalUsers()).thenReturn(3L);
        when(statisticsService.totalBookings()).thenReturn(5L);
        when(statisticsService.averageWaitMinutes()).thenReturn(1.5);
        when(statisticsService.bookingsByStatus()).thenReturn(Map.of("Новая", 2L));
        when(statisticsService.bookingsByRestaurant()).thenReturn(Map.of("Мама в Риме", 5L));
        when(statisticsService.bookingsByHour()).thenReturn(new TreeMap<>(Map.of(19, 5L)));
        when(statisticsService.ratingByRestaurant()).thenReturn(Map.of("Мама в Риме", 4.5));

        mvc.perform(get("/statistics"))
                .andExpect(status().isOk())
                .andExpect(view().name("statistics"))
                .andExpect(model().attribute("totalBookings", 5L));
    }
}
