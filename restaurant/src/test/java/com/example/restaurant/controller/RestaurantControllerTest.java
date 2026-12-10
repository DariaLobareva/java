package com.example.restaurant.controller;

import com.example.restaurant.exception.NotFoundException;
import com.example.restaurant.model.BookingStatus;
import com.example.restaurant.model.Restaurant;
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
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;
import java.util.Map;

import static org.hamcrest.Matchers.containsString;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(RestaurantController.class)
@Import(MvcTestConfig.class)
class RestaurantControllerTest {

    @Autowired
    private MockMvc mvc;
    @MockitoBean
    private RestaurantService restaurantService;
    @MockitoBean
    private TableService tableService;
    @MockitoBean
    private ReviewService reviewService;

    private final Restaurant rome = TestData.restaurant();

    @Test
    void anonymousIsRedirectedToLogin() throws Exception {
        // все функции системы доступны только после входа
        mvc.perform(get("/restaurants")).andExpect(redirectedUrl("/login"));
        mvc.perform(get("/restaurants/1")).andExpect(redirectedUrl("/login"));
        verifyNoInteractions(restaurantService);
    }

    @Test
    @WithMockUser(username = "guest", roles = "GUEST")
    void listUsesServiceSearch() throws Exception {
        when(restaurantService.search(null, "rating", "desc"))
                .thenReturn(new RestaurantService.SearchResult(List.of(rome), Map.of(1L, 4.5), "rating"));
        mvc.perform(get("/restaurants").param("sort", "rating").param("dir", "desc"))
                .andExpect(status().isOk())
                .andExpect(view().name("restaurants"))
                .andExpect(model().attribute("sort", "rating"))
                .andExpect(model().attribute("ratings", Map.of(1L, 4.5)))
                .andExpect(model().attributeDoesNotExist("info"));
    }

    @Test
    @WithMockUser(username = "guest", roles = "GUEST")
    void emptySearchShowsInfo() throws Exception {
        when(restaurantService.search("суши", "name", "asc"))
                .thenReturn(new RestaurantService.SearchResult(List.of(), Map.of(), "name"));
        mvc.perform(get("/restaurants").param("search", "суши"))
                .andExpect(model().attribute("info", "По запросу «суши» ничего не найдено"));
    }

    @Test
    @WithMockUser(username = "guest", roles = "GUEST")
    void emptyListWithoutSearchHasNoInfo() throws Exception {
        when(restaurantService.search(any(), any(), any()))
                .thenReturn(new RestaurantService.SearchResult(List.of(), Map.of(), "name"));
        mvc.perform(get("/restaurants")).andExpect(model().attributeDoesNotExist("info"));
        mvc.perform(get("/restaurants").param("search", " ")).andExpect(model().attributeDoesNotExist("info"));
    }

    @Test
    @WithMockUser(username = "guest", roles = "GUEST")
    void detailsPageShowsTablesAndReviews() throws Exception {
        var table = TestData.table();
        var review = TestData.review(1L, TestData.booking(BookingStatus.COMPLETED), 5);
        when(restaurantService.findById(1L)).thenReturn(rome);
        when(tableService.findZones(1L)).thenReturn(List.of(Zone.FLOOR_1));
        when(tableService.findByRestaurant(1L)).thenReturn(List.of(table));
        when(reviewService.findByRestaurant(1L)).thenReturn(List.of(review));
        when(restaurantService.averageRating(1L)).thenReturn(5.0);

        mvc.perform(get("/restaurants/1"))
                .andExpect(status().isOk())
                .andExpect(view().name("restaurant-details"))
                .andExpect(content().string(containsString("Мама в Риме")));
    }

    @Test
    @WithMockUser(username = "guest", roles = "GUEST")
    void missingRestaurantGives404Page() throws Exception {
        when(restaurantService.findById(99L)).thenThrow(new NotFoundException("Ресторан с id 99 не найден"));
        mvc.perform(get("/restaurants/99"))
                .andExpect(status().isNotFound())
                .andExpect(view().name("error"))
                .andExpect(content().string(containsString("Ресторан с id 99 не найден")));
    }

    @Test
    @WithMockUser(username = "guest", roles = "GUEST")
    void textInsteadOfIdGives400Page() throws Exception {
        mvc.perform(get("/restaurants/abc")).andExpect(status().isBadRequest()).andExpect(view().name("error"));
    }

    @Test
    void adminPagesRequireAdmin() throws Exception {
        mvc.perform(get("/admin/restaurants/new")).andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login"));
        mvc.perform(get("/admin/restaurants/new").with(
                        org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors
                                .user("guest").roles("GUEST")))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void adminCreateAndEditForms() throws Exception {
        mvc.perform(get("/admin/restaurants/new")).andExpect(status().isOk()).andExpect(view().name("restaurant-form"));
        when(restaurantService.findById(1L)).thenReturn(rome);
        mvc.perform(get("/admin/restaurants/1/edit")).andExpect(status().isOk())
                .andExpect(model().attribute("restaurant", rome));
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void saveValidatesRequiredFields() throws Exception {
        mvc.perform(post("/admin/restaurants/save").with(csrf()).param("city", "Москва").param("address", "a"))
                .andExpect(view().name("restaurant-form"))
                .andExpect(model().attribute("error", "Заполните название, город и адрес"));
        mvc.perform(post("/admin/restaurants/save").with(csrf()).param("name", "X").param("address", "a"))
                .andExpect(model().attribute("error", "Заполните название, город и адрес"));
        mvc.perform(post("/admin/restaurants/save").with(csrf()).param("name", "X").param("city", "М")
                        .param("address", " "))
                .andExpect(model().attribute("error", "Заполните название, город и адрес"));
        verify(restaurantService, never()).save(any());
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void saveShowsServiceError() throws Exception {
        when(restaurantService.save(any())).thenThrow(new IllegalArgumentException("Время открытия должно быть раньше"));
        mvc.perform(post("/admin/restaurants/save").with(csrf())
                        .param("name", "X").param("city", "М").param("address", "a")
                        .param("openTime", "23:00").param("closeTime", "10:00"))
                .andExpect(view().name("restaurant-form"))
                .andExpect(model().attribute("error", "Время открытия должно быть раньше"));
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void saveSuccessRedirects() throws Exception {
        mvc.perform(post("/admin/restaurants/save").with(csrf())
                        .param("name", "Новый").param("city", "Москва").param("address", "ул. 1"))
                .andExpect(redirectedUrl("/restaurants"))
                .andExpect(flash().attribute("success", "Ресторан «Новый» сохранён"));
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void deleteSuccessAndConflict() throws Exception {
        mvc.perform(post("/admin/restaurants/1/delete").with(csrf()))
                .andExpect(redirectedUrl("/restaurants"))
                .andExpect(flash().attribute("success", "Ресторан удалён"));

        doThrow(new DataIntegrityViolationException("fk")).when(restaurantService).delete(2L);
        mvc.perform(post("/admin/restaurants/2/delete").with(csrf()))
                .andExpect(flash().attributeExists("error"));
    }
}
