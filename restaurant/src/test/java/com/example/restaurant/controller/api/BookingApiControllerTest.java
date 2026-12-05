package com.example.restaurant.controller.api;

import com.example.restaurant.exception.BookingException;
import com.example.restaurant.exception.NotFoundException;
import com.example.restaurant.model.Booking;
import com.example.restaurant.model.BookingStatus;
import com.example.restaurant.service.BookingService;
import com.example.restaurant.service.UserService;
import com.example.restaurant.support.MvcTestConfig;
import com.example.restaurant.support.TestData;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(BookingApiController.class)
@Import(MvcTestConfig.class)
class BookingApiControllerTest {

    @Autowired
    private MockMvc mvc;
    @MockitoBean
    private BookingService bookingService;
    @MockitoBean
    private UserService userService;

    private final String date = TestData.futureDate().toString();

    @BeforeEach
    void setUp() {
        when(userService.findByLogin("guest")).thenReturn(TestData.guest());
    }

    @Test
    void anonymousGetsJson401() throws Exception {
        mvc.perform(get("/api/bookings/my"))
                .andExpect(status().isUnauthorized())
                .andExpect(header().string("WWW-Authenticate", org.hamcrest.Matchers.startsWith("Basic")))
                .andExpect(jsonPath("$.status").value(401));
        mvc.perform(post("/api/bookings").contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @WithMockUser(username = "guest")
    void myBookings() throws Exception {
        Booking b = TestData.booking(BookingStatus.NEW);
        when(bookingService.findByUser(2L, null)).thenReturn(List.of(b));
        mvc.perform(get("/api/bookings/my"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(100))
                .andExpect(jsonPath("$[0].restaurantName").value("Мама в Риме"))
                .andExpect(jsonPath("$[0].guestLogin").value("guest"))
                .andExpect(jsonPath("$[0].statusTitle").value("Новая"))
                .andExpect(jsonPath("$[0].password").doesNotExist());
    }

    @Test
    @WithMockUser(username = "guest")
    void createBookingWithoutCsrfReturns201() throws Exception {
        Booking b = TestData.booking(BookingStatus.NEW);
        when(bookingService.create(any(), eq(10L), eq(LocalDate.parse(date)), eq(LocalTime.of(19, 0)),
                eq(LocalTime.of(21, 0)), eq(2), eq("У окна"))).thenReturn(b);

        mvc.perform(post("/api/bookings").contentType(MediaType.APPLICATION_JSON).content("""
                        {"tableId":10,"bookingDate":"%s","startTime":"19:00","endTime":"21:00",
                         "guestsCount":2,"comment":"У окна"}""".formatted(date)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(100))
                .andExpect(jsonPath("$.status").value("NEW"));
    }

    @Test
    @WithMockUser(username = "guest")
    void createBookingValidationErrors() throws Exception {
        mvc.perform(post("/api/bookings").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"bookingDate\":\"2000-01-01\",\"guestsCount\":0}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("Ошибка валидации"))
                .andExpect(jsonPath("$.fieldErrors.tableId").value("Выберите столик"))
                .andExpect(jsonPath("$.fieldErrors.bookingDate").value("Дата не может быть в прошлом"))
                .andExpect(jsonPath("$.fieldErrors.guestsCount").value("Минимум 1 гость"));
        verify(bookingService, never()).create(any(), any(), any(), any(), any(), anyInt(), any());
    }

    @Test
    @WithMockUser(username = "guest")
    void createBookingBusinessErrorAndBadJson() throws Exception {
        when(bookingService.create(any(), any(), any(), any(), any(), anyInt(), any()))
                .thenThrow(new BookingException("Столик уже занят на это время, выберите другое"));
        mvc.perform(post("/api/bookings").contentType(MediaType.APPLICATION_JSON).content("""
                        {"tableId":10,"bookingDate":"%s","startTime":"19:00","endTime":"21:00","guestsCount":2}"""
                        .formatted(date)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Столик уже занят на это время, выберите другое"));

        mvc.perform(post("/api/bookings").contentType(MediaType.APPLICATION_JSON).content("{oops"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("Некорректный запрос"));
    }

    @Test
    @WithMockUser(username = "guest")
    void cancel() throws Exception {
        Booking b = TestData.booking(BookingStatus.CANCELLED);
        when(bookingService.findById(100L)).thenReturn(b);
        mvc.perform(post("/api/bookings/100/cancel"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CANCELLED"));
        verify(bookingService).cancel(eq(100L), any());

        doThrow(new NotFoundException("Бронирование с id 7 не найдено")).when(bookingService).cancel(eq(7L), any());
        mvc.perform(post("/api/bookings/7/cancel")).andExpect(status().isNotFound());
    }

    @Test
    @WithMockUser(username = "guest")
    void wrongMethodIsJson405() throws Exception {
        mvc.perform(get("/api/bookings/100/cancel"))
                .andExpect(status().isMethodNotAllowed())
                .andExpect(jsonPath("$.status").value(405));
    }
}
