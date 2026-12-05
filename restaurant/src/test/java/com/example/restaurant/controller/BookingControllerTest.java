package com.example.restaurant.controller;

import com.example.restaurant.exception.BookingException;
import com.example.restaurant.model.Booking;
import com.example.restaurant.model.BookingStatus;
import com.example.restaurant.model.Zone;
import com.example.restaurant.service.BookingService;
import com.example.restaurant.service.RestaurantService;
import com.example.restaurant.service.TableService;
import com.example.restaurant.service.UserService;
import com.example.restaurant.support.MvcTestConfig;
import com.example.restaurant.support.TestData;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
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
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(BookingController.class)
@Import(MvcTestConfig.class)
class BookingControllerTest {

    @Autowired
    private MockMvc mvc;
    @MockitoBean
    private BookingService bookingService;
    @MockitoBean
    private RestaurantService restaurantService;
    @MockitoBean
    private TableService tableService;
    @MockitoBean
    private UserService userService;

    private final String date = TestData.futureDate().toString();

    @BeforeEach
    void setUp() {
        when(restaurantService.findById(1L)).thenReturn(TestData.restaurant());
        when(tableService.findZones(1L)).thenReturn(List.of(Zone.FLOOR_1, Zone.FLOOR_2));
        when(userService.findByLogin("guest")).thenReturn(TestData.guest());
    }

    @Test
    void bookingPagesRequireLogin() throws Exception {
        mvc.perform(get("/bookings/new").param("restaurantId", "1")).andExpect(redirectedUrl("/login"));
        mvc.perform(get("/bookings/my")).andExpect(redirectedUrl("/login"));
        mvc.perform(get("/admin/bookings")).andExpect(redirectedUrl("/login"));
    }

    @Test
    @WithMockUser(username = "guest")
    void guestCannotOpenAdminBookings() throws Exception {
        mvc.perform(get("/admin/bookings")).andExpect(status().isForbidden());
        mvc.perform(post("/admin/bookings/1/confirm").with(csrf())).andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(username = "guest")
    void formWithoutSearchDoesNotShowTables() throws Exception {
        mvc.perform(get("/bookings/new").param("restaurantId", "1"))
                .andExpect(status().isOk())
                .andExpect(view().name("booking-form"))
                .andExpect(model().attributeDoesNotExist("availableTables"));
        verify(tableService, never()).findAvailable(any(), any(), any(), any(), any(), anyInt());
    }

    @ParameterizedTest
    @CsvSource({"date", "start", "end", "guests"})
    @WithMockUser(username = "guest")
    void incompleteSearchDoesNotShowTables(String missing) throws Exception {
        var request = get("/bookings/new").param("restaurantId", "1");
        if (!missing.equals("date")) request.param("date", date);
        if (!missing.equals("start")) request.param("start", "19:00");
        if (!missing.equals("end")) request.param("end", "21:00");
        if (!missing.equals("guests")) request.param("guests", "2");
        mvc.perform(request).andExpect(status().isOk()).andExpect(model().attributeDoesNotExist("searched"));
    }

    @Test
    @WithMockUser(username = "guest")
    void searchShowsAvailableTables() throws Exception {
        when(tableService.findAvailable(eq(1L), eq(Zone.FLOOR_1), any(), any(), any(), eq(2)))
                .thenReturn(List.of(TestData.table()));
        mvc.perform(get("/bookings/new").param("restaurantId", "1").param("zone", "FLOOR_1")
                        .param("date", date).param("start", "19:00").param("end", "21:00").param("guests", "2"))
                .andExpect(status().isOk())
                .andExpect(model().attribute("searched", true))
                .andExpect(model().attributeDoesNotExist("info"));
    }

    @Test
    @WithMockUser(username = "guest")
    void searchWithoutFreeTablesShowsInfo() throws Exception {
        when(tableService.findAvailable(any(), any(), any(), any(), any(), anyInt())).thenReturn(List.of());
        mvc.perform(get("/bookings/new").param("restaurantId", "1")
                        .param("date", date).param("start", "19:00").param("end", "21:00").param("guests", "2"))
                .andExpect(model().attributeExists("info"));
    }

    @Test
    @WithMockUser(username = "guest")
    void searchWithWrongTimeShowsError() throws Exception {
        when(tableService.findAvailable(any(), any(), any(), any(), any(), anyInt()))
                .thenThrow(new BookingException("Время окончания должно быть позже времени начала"));
        mvc.perform(get("/bookings/new").param("restaurantId", "1")
                        .param("date", date).param("start", "21:00").param("end", "19:00").param("guests", "2"))
                .andExpect(status().isOk())
                .andExpect(model().attribute("error", "Время окончания должно быть позже времени начала"))
                .andExpect(model().attributeDoesNotExist("searched"));
    }

    @Test
    @WithMockUser(username = "guest")
    void createBookingSuccess() throws Exception {
        mvc.perform(post("/bookings").with(csrf()).param("restaurantId", "1")
                        .param("tableId", "10").param("bookingDate", date).param("startTime", "19:00")
                        .param("endTime", "21:00").param("guestsCount", "2").param("comment", "У окна"))
                .andExpect(redirectedUrl("/bookings/my"))
                .andExpect(flash().attributeExists("success"));
        verify(bookingService).create(any(), eq(10L), eq(LocalDate.parse(date)), eq(LocalTime.of(19, 0)),
                eq(LocalTime.of(21, 0)), eq(2), eq("У окна"));
    }

    @Test
    @WithMockUser(username = "guest")
    void createBookingValidationErrors() throws Exception {
        mvc.perform(post("/bookings").with(csrf()).param("restaurantId", "1").param("guestsCount", "50"))
                .andExpect(status().isOk())
                .andExpect(view().name("booking-form"))
                .andExpect(model().attributeHasFieldErrors("form", "tableId", "bookingDate", "guestsCount"));
        verify(bookingService, never()).create(any(), any(), any(), any(), any(), anyInt(), any());
    }

    @Test
    @WithMockUser(username = "guest")
    void createBookingServiceError() throws Exception {
        when(bookingService.create(any(), any(), any(), any(), any(), anyInt(), any()))
                .thenThrow(new BookingException("Столик уже занят на это время, выберите другое"));
        when(tableService.findAvailable(any(), any(), any(), any(), any(), anyInt())).thenReturn(List.of());
        mvc.perform(post("/bookings").with(csrf()).param("restaurantId", "1")
                        .param("tableId", "10").param("bookingDate", date).param("startTime", "19:00")
                        .param("endTime", "21:00").param("guestsCount", "2"))
                .andExpect(status().isOk())
                .andExpect(view().name("booking-form"))
                .andExpect(model().attribute("error", "Столик уже занят на это время, выберите другое"));
    }

    @Test
    @WithMockUser(username = "guest")
    void myBookingsWithStatusFilter() throws Exception {
        Booking b = TestData.booking(BookingStatus.CONFIRMED);
        when(bookingService.findByUser(2L, BookingStatus.CONFIRMED)).thenReturn(List.of(b));
        mvc.perform(get("/bookings/my").param("status", "CONFIRMED"))
                .andExpect(status().isOk())
                .andExpect(view().name("my-bookings"))
                .andExpect(model().attribute("bookings", List.of(b)));
    }

    @Test
    @WithMockUser(username = "guest")
    void cancelSuccessAndError() throws Exception {
        mvc.perform(post("/bookings/5/cancel").with(csrf()))
                .andExpect(redirectedUrl("/bookings/my"))
                .andExpect(flash().attribute("success", "Бронирование отменено"));

        doThrow(new BookingException("Это бронирование уже нельзя отменить"))
                .when(bookingService).cancel(eq(6L), any());
        mvc.perform(post("/bookings/6/cancel").with(csrf()))
                .andExpect(flash().attribute("error", "Это бронирование уже нельзя отменить"));
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void adminBookingsList() throws Exception {
        Booking b = TestData.booking(BookingStatus.NEW);
        when(bookingService.search(null, null, null, null, "date", "desc")).thenReturn(List.of(b));
        when(restaurantService.findAll(null, "name", "asc")).thenReturn(List.of(TestData.restaurant()));
        mvc.perform(get("/admin/bookings"))
                .andExpect(status().isOk())
                .andExpect(view().name("admin-bookings"))
                .andExpect(model().attribute("bookings", List.of(b)))
                .andExpect(model().attributeDoesNotExist("info"));
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void adminBookingsEmptyShowsInfo() throws Exception {
        when(bookingService.search(eq(1L), eq(BookingStatus.NEW), any(), eq("anna"), eq("guests"), eq("asc")))
                .thenReturn(List.of());
        mvc.perform(get("/admin/bookings").param("restaurantId", "1").param("status", "NEW")
                        .param("date", date).param("guest", "anna").param("sort", "guests").param("dir", "asc"))
                .andExpect(model().attribute("info", "Бронирований по заданным условиям нет"));
    }

    @Test
    @WithMockUser(username = "guest")
    void wrongHttpMethodGives405Page() throws Exception {
        mvc.perform(get("/bookings/5/cancel"))
                .andExpect(status().isMethodNotAllowed())
                .andExpect(view().name("error"));
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void adminActions() throws Exception {
        mvc.perform(post("/admin/bookings/1/confirm").with(csrf()))
                .andExpect(redirectedUrl("/admin/bookings"))
                .andExpect(flash().attribute("success", "Бронирование подтверждено"));
        mvc.perform(post("/admin/bookings/1/reject").with(csrf()).param("reason", "нет мест"))
                .andExpect(flash().attribute("success", "Бронирование отклонено"));
        verify(bookingService).reject(1L, "нет мест");
        mvc.perform(post("/admin/bookings/1/complete").with(csrf()))
                .andExpect(flash().attribute("success", "Визит отмечен как завершённый"));

        doThrow(new BookingException("Действие недоступно")).when(bookingService).confirm(2L);
        mvc.perform(post("/admin/bookings/2/confirm").with(csrf()))
                .andExpect(flash().attribute("error", "Действие недоступно"));
    }
}
