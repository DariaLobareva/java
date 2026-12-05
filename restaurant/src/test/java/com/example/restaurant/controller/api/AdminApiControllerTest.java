package com.example.restaurant.controller.api;

import com.example.restaurant.exception.BookingException;
import com.example.restaurant.model.Booking;
import com.example.restaurant.model.BookingStatus;
import com.example.restaurant.service.BookingService;
import com.example.restaurant.service.StatisticsService;
import com.example.restaurant.support.MvcTestConfig;
import com.example.restaurant.support.TestData;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(AdminApiController.class)
@Import(MvcTestConfig.class)
class AdminApiControllerTest {

    @Autowired
    private MockMvc mvc;
    @MockitoBean
    private BookingService bookingService;
    @MockitoBean
    private StatisticsService statisticsService;

    @Test
    void anonymousIs401AndGuestIs403() throws Exception {
        mvc.perform(get("/api/admin/statistics")).andExpect(status().isUnauthorized());
    }

    @Test
    @WithMockUser(username = "guest", roles = "GUEST")
    void guestIsForbidden() throws Exception {
        mvc.perform(get("/api/admin/bookings"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403));
        mvc.perform(post("/api/admin/bookings/1/confirm")).andExpect(status().isForbidden());
        verifyNoInteractions(bookingService);
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void listWithFilters() throws Exception {
        Booking b = TestData.booking(BookingStatus.NEW);
        when(bookingService.search(1L, BookingStatus.NEW, LocalDate.of(2027, 1, 15), "anna", "guests", "asc"))
                .thenReturn(List.of(b));
        mvc.perform(get("/api/admin/bookings").param("restaurantId", "1").param("status", "NEW")
                        .param("date", "2027-01-15").param("guest", "anna").param("sort", "guests").param("dir", "asc"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].guestName").value("Иванов guest"));

        when(bookingService.search(null, null, null, null, "date", "desc")).thenReturn(List.of());
        mvc.perform(get("/api/admin/bookings")).andExpect(jsonPath("$").isEmpty());
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void statusTransitions() throws Exception {
        Booking confirmed = TestData.booking(BookingStatus.CONFIRMED);
        confirmed.setProcessedAt(LocalDateTime.now());
        when(bookingService.findById(100L)).thenReturn(confirmed);

        mvc.perform(post("/api/admin/bookings/100/confirm"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.status").value("CONFIRMED"));
        verify(bookingService).confirm(100L);

        mvc.perform(post("/api/admin/bookings/100/complete")).andExpect(status().isOk());
        verify(bookingService).complete(100L);

        mvc.perform(post("/api/admin/bookings/100/reject").contentType(MediaType.APPLICATION_JSON)
                .content("{\"reason\":\"Нет мест\"}")).andExpect(status().isOk());
        verify(bookingService).reject(100L, "Нет мест");
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void rejectWithoutBodyAndForbiddenTransition() throws Exception {
        doThrow(new BookingException("Укажите причину отказа")).when(bookingService).reject(eq100(), isNull());
        mvc.perform(post("/api/admin/bookings/100/reject"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Укажите причину отказа"));

        doThrow(new BookingException("Действие недоступно: бронирование в статусе COMPLETED"))
                .when(bookingService).confirm(5L);
        mvc.perform(post("/api/admin/bookings/5/confirm")).andExpect(status().isBadRequest());
    }

    private static Long eq100() {
        return org.mockito.ArgumentMatchers.eq(100L);
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void statistics() throws Exception {
        when(statisticsService.totalUsers()).thenReturn(3L);
        when(statisticsService.totalBookings()).thenReturn(5L);
        when(statisticsService.averageWaitMinutes()).thenReturn(12.5);
        when(statisticsService.bookingsByStatus()).thenReturn(Map.of("Новая", 2L));
        when(statisticsService.bookingsByRestaurant()).thenReturn(Map.of("Мама в Риме", 5L));
        when(statisticsService.bookingsByHour()).thenReturn(new TreeMap<>(Map.of(19, 5L)));
        when(statisticsService.ratingByRestaurant()).thenReturn(Map.of("Мама в Риме", 4.5));

        mvc.perform(get("/api/admin/statistics"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalUsers").value(3))
                .andExpect(jsonPath("$.averageWaitMinutes").value(12.5))
                .andExpect(jsonPath("$.bookingsByHour.19").value(5))
                .andExpect(jsonPath("$.ratingByRestaurant['Мама в Риме']").value(4.5));
    }
}
