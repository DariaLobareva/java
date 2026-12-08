package com.example.restaurant.controller.api;

import com.example.restaurant.exception.BookingException;
import com.example.restaurant.exception.NotFoundException;
import com.example.restaurant.model.Zone;
import com.example.restaurant.service.RestaurantService;
import com.example.restaurant.service.ReviewService;
import com.example.restaurant.service.TableService;
import com.example.restaurant.support.MvcTestConfig;
import com.example.restaurant.support.TestData;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.security.test.context.support.WithAnonymousUser;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalTime;
import java.util.List;
import java.util.Map;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(RestaurantApiController.class)
@Import(MvcTestConfig.class)
@WithMockUser(username = "guest", roles = "GUEST")
class RestaurantApiControllerTest {

    @Autowired
    private MockMvc mvc;
    @MockitoBean
    private RestaurantService restaurantService;
    @MockitoBean
    private TableService tableService;
    @MockitoBean
    private ReviewService reviewService;

    @Test
    @WithAnonymousUser
    void anonymousIs401() throws Exception {
        mvc.perform(get("/api/restaurants"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401));
    }

    @Test
    void allTablesIncludingInactive() throws Exception {
        var inactive = TestData.table(11L, TestData.restaurant(), 2, 6, Zone.VERANDA);
        inactive.setActive(false);
        when(tableService.findByRestaurant(1L)).thenReturn(List.of(TestData.table(), inactive));
        mvc.perform(get("/api/restaurants/1/tables"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[1].number").value(2))
                .andExpect(jsonPath("$[1].active").value(false))
                .andExpect(jsonPath("$[1].zoneTitle").value("Веранда"));
    }

    @Test
    void reviews() throws Exception {
        var booking = TestData.booking(com.example.restaurant.model.BookingStatus.COMPLETED);
        when(reviewService.findByRestaurant(1L)).thenReturn(List.of(TestData.review(5L, booking, 4)));
        mvc.perform(get("/api/restaurants/1/reviews"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].rating").value(4))
                .andExpect(jsonPath("$[0].guestName").value("Иванов guest"))
                .andExpect(jsonPath("$[0].bookingId").value(100));
    }

    @Test
    void listJsonWithRatings() throws Exception {
        when(restaurantService.search("рим", "rating", "desc")).thenReturn(new RestaurantService.SearchResult(
                List.of(TestData.restaurant()), Map.of(1L, 4.5), "rating"));

        mvc.perform(get("/api/restaurants").param("search", "рим").param("sort", "rating").param("dir", "desc"))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith("application/json"))
                .andExpect(jsonPath("$[0].id").value(1))
                .andExpect(jsonPath("$[0].name").value("Мама в Риме"))
                .andExpect(jsonPath("$[0].rating").value(4.5))
                .andExpect(jsonPath("$[0].password").doesNotExist());
    }

    @Test
    void getById() throws Exception {
        when(restaurantService.findById(1L)).thenReturn(TestData.restaurant());
        when(restaurantService.averageRating(1L)).thenReturn(0.0);
        mvc.perform(get("/api/restaurants/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.city").value("Москва"))
                .andExpect(jsonPath("$.openTime").value(org.hamcrest.Matchers.startsWith("10:00")));
    }

    @Test
    void notFoundIsJson404() throws Exception {
        when(restaurantService.findById(9L)).thenThrow(new NotFoundException("Ресторан с id 9 не найден"));
        mvc.perform(get("/api/restaurants/9"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.message").value("Ресторан с id 9 не найден"))
                .andExpect(jsonPath("$.path").value("/api/restaurants/9"));
        mvc.perform(get("/api/restaurants/9/zones")).andExpect(status().isNotFound());
    }

    @Test
    void wrongIdTypeIsJson400() throws Exception {
        mvc.perform(get("/api/restaurants/abc"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Недопустимое значение параметра «id»"));
    }

    @Test
    void zones() throws Exception {
        when(tableService.findZones(1L)).thenReturn(List.of(Zone.FLOOR_1, Zone.FLOOR_2));
        mvc.perform(get("/api/restaurants/1/zones"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].code").value("FLOOR_1"))
                .andExpect(jsonPath("$[1].title").value("Зал, 2 этаж"));
    }

    @Test
    void availableTables() throws Exception {
        when(tableService.findAvailable(eq(1L), eq(Zone.HALL), any(), eq(LocalTime.of(19, 0)),
                eq(LocalTime.of(21, 0)), eq(2))).thenReturn(List.of(TestData.table()));
        mvc.perform(get("/api/restaurants/1/available-tables").param("date", "2027-01-15")
                        .param("start", "19:00").param("end", "21:00").param("guests", "2").param("zone", "HALL"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(10))
                .andExpect(jsonPath("$[0].seats").value(4))
                .andExpect(jsonPath("$[0].zoneTitle").value("Зал, 1 этаж"));
    }

    @Test
    void availableTablesValidation() throws Exception {
        mvc.perform(get("/api/restaurants/1/available-tables").param("start", "19:00"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value(org.hamcrest.Matchers.containsString("Не указан параметр")));

        when(tableService.findAvailable(any(), any(), any(), any(), any(), anyInt()))
                .thenThrow(new BookingException("Время окончания должно быть позже времени начала"));
        mvc.perform(get("/api/restaurants/1/available-tables").param("date", "2027-01-15")
                        .param("start", "21:00").param("end", "19:00").param("guests", "2"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("Некорректные данные"));
    }

    @Test
    void unexpectedErrorIsJson500() throws Exception {
        when(restaurantService.findById(1L)).thenThrow(new IllegalStateException("db down"));
        mvc.perform(get("/api/restaurants/1"))
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.status").value(500))
                .andExpect(jsonPath("$.message").value(org.hamcrest.Matchers.not(
                        org.hamcrest.Matchers.containsString("db down"))));
    }
}
