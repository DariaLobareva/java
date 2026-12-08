package com.example.restaurant.controller.api;

import com.example.restaurant.exception.BookingException;
import com.example.restaurant.exception.NotFoundException;
import com.example.restaurant.model.Restaurant;
import com.example.restaurant.model.RestaurantTable;
import com.example.restaurant.model.Role;
import com.example.restaurant.model.Zone;
import com.example.restaurant.service.RestaurantService;
import com.example.restaurant.service.TableService;
import com.example.restaurant.service.UserService;
import com.example.restaurant.support.MvcTestConfig;
import com.example.restaurant.support.TestData;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest({AdminRestaurantApiController.class, AdminTableApiController.class, AdminUserApiController.class})
@Import(MvcTestConfig.class)
@WithMockUser(username = "admin", roles = "ADMIN")
class AdminCrudApiControllerTest {

    private static final String RESTAURANT = """
            {"name":" Новый ","theme":"Тема","description":"Описание","city":"Казань","address":"ул. Баумана, 1",
             "phone":"+7 843 000-00-00","openTime":"10:00","closeTime":"22:00",
             "imageUrl":"/images/restaurant1.jpg","menuImageUrl":"/images/menu1.jpg"}""";

    @Autowired
    private MockMvc mvc;
    @MockitoBean
    private RestaurantService restaurantService;
    @MockitoBean
    private TableService tableService;
    @MockitoBean
    private UserService userService;

    // ===================== доступ =====================

    @Test
    @WithMockUser(username = "guest", roles = "GUEST")
    void guestCannotManage() throws Exception {
        mvc.perform(post("/api/admin/restaurants").contentType(MediaType.APPLICATION_JSON).content(RESTAURANT))
                .andExpect(status().isForbidden());
        mvc.perform(delete("/api/admin/tables/1")).andExpect(status().isForbidden());
        mvc.perform(get("/api/admin/users")).andExpect(status().isForbidden());
        verifyNoInteractions(restaurantService, tableService, userService);
    }

    // ===================== рестораны =====================

    @Test
    void createRestaurant() throws Exception {
        when(restaurantService.save(any())).thenAnswer(inv -> {
            Restaurant r = inv.getArgument(0);
            r.setId(5L);
            return r;
        });
        mvc.perform(post("/api/admin/restaurants").contentType(MediaType.APPLICATION_JSON).content(RESTAURANT))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(5))
                .andExpect(jsonPath("$.name").value("Новый"))
                .andExpect(jsonPath("$.rating").value(0.0));
    }

    @Test
    void updateRestaurant() throws Exception {
        Restaurant existing = TestData.restaurant();
        when(restaurantService.findById(1L)).thenReturn(existing);
        when(restaurantService.save(existing)).thenReturn(existing);
        when(restaurantService.averageRating(1L)).thenReturn(4.0);
        mvc.perform(put("/api/admin/restaurants/1").contentType(MediaType.APPLICATION_JSON).content(RESTAURANT))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.city").value("Казань"))
                .andExpect(jsonPath("$.rating").value(4.0));
        assertThat(existing.getCloseTime()).isEqualTo(LocalTime.of(22, 0));
    }

    @Test
    void restaurantValidationAndErrors() throws Exception {
        mvc.perform(post("/api/admin/restaurants").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"\",\"city\":\"\",\"address\":\"\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.name").value("Введите название"))
                .andExpect(jsonPath("$.fieldErrors.city").value("Введите город"))
                .andExpect(jsonPath("$.fieldErrors.address").value("Введите адрес"));

        when(restaurantService.save(any()))
                .thenThrow(new IllegalArgumentException("Время открытия должно быть раньше времени закрытия"));
        mvc.perform(post("/api/admin/restaurants").contentType(MediaType.APPLICATION_JSON).content(RESTAURANT))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Время открытия должно быть раньше времени закрытия"));

        mvc.perform(post("/api/admin/restaurants").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"X\",\"city\":\"Y\",\"address\":\"Z\",\"openTime\":\"25:99\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Тело запроса не является корректным JSON нужного формата"));
    }

    @Test
    void deleteRestaurant() throws Exception {
        mvc.perform(delete("/api/admin/restaurants/1")).andExpect(status().isNoContent());
        verify(restaurantService).delete(1L);

        doThrow(new DataIntegrityViolationException("fk")).when(restaurantService).delete(2L);
        mvc.perform(delete("/api/admin/restaurants/2"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value(org.hamcrest.Matchers.startsWith("Нельзя удалить ресторан")));

        doThrow(new NotFoundException("Ресторан с id 3 не найден")).when(restaurantService).delete(3L);
        mvc.perform(delete("/api/admin/restaurants/3")).andExpect(status().isNotFound());
    }

    // ===================== столики =====================

    @Test
    void createAndUpdateTable() throws Exception {
        when(restaurantService.findById(1L)).thenReturn(TestData.restaurant());
        when(tableService.save(any())).thenAnswer(inv -> {
            RestaurantTable t = inv.getArgument(0);
            if (t.getId() == null) {
                t.setId(50L);
            }
            return t;
        });

        mvc.perform(post("/api/admin/tables").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"restaurantId\":1,\"number\":7,\"seats\":4,\"zone\":\"VERANDA\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(50))
                .andExpect(jsonPath("$.active").value(true))
                .andExpect(jsonPath("$.zoneTitle").value("Веранда"));

        RestaurantTable existing = TestData.table();
        when(tableService.findById(10L)).thenReturn(existing);
        mvc.perform(put("/api/admin/tables/10").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"restaurantId\":1,\"number\":3,\"seats\":6,\"zone\":\"HALL\",\"active\":false}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.number").value(3))
                .andExpect(jsonPath("$.active").value(false));
        mvc.perform(put("/api/admin/tables/10").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"restaurantId\":1,\"number\":3,\"seats\":6,\"zone\":\"HALL\",\"active\":true}"))
                .andExpect(jsonPath("$.active").value(true));
        ArgumentCaptor<RestaurantTable> saved = ArgumentCaptor.forClass(RestaurantTable.class);
        verify(tableService, times(3)).save(saved.capture());
        assertThat(saved.getValue().getZone()).isEqualTo(Zone.HALL);
    }

    @Test
    void tableValidationAndErrors() throws Exception {
        mvc.perform(post("/api/admin/tables").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"restaurantId\":1,\"number\":0,\"seats\":30}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.number").value("Номер столика — положительное число"))
                .andExpect(jsonPath("$.fieldErrors.seats").value("Не больше 20 мест за столиком"))
                .andExpect(jsonPath("$.fieldErrors.zone").value("Выберите зону"));

        when(restaurantService.findById(1L)).thenReturn(TestData.restaurant());
        when(tableService.save(any())).thenThrow(new BookingException("Столик №7 уже есть в этом ресторане"));
        mvc.perform(post("/api/admin/tables").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"restaurantId\":1,\"number\":7,\"seats\":4,\"zone\":\"HALL\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Столик №7 уже есть в этом ресторане"));
    }

    @Test
    void deleteTable() throws Exception {
        mvc.perform(delete("/api/admin/tables/10")).andExpect(status().isNoContent());
        doThrow(new DataIntegrityViolationException("fk")).when(tableService).delete(11L);
        mvc.perform(delete("/api/admin/tables/11"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value(org.hamcrest.Matchers.containsString("есть брони")));
    }

    // ===================== пользователи =====================

    @Test
    void listUsers() throws Exception {
        when(userService.search("Ив", Role.GUEST)).thenReturn(List.of(TestData.guest()));
        mvc.perform(get("/api/admin/users").param("search", "Ив").param("role", "GUEST"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].login").value("guest"))
                .andExpect(jsonPath("$[0].password").doesNotExist());
    }

    @Test
    void changeRole() throws Exception {
        when(userService.findById(2L)).thenReturn(TestData.guest());
        mvc.perform(put("/api/admin/users/2/role").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"role\":\"ADMIN\"}"))
                .andExpect(status().isOk());
        verify(userService).changeRole(2L, Role.ADMIN);

        when(userService.findById(1L)).thenReturn(TestData.admin());
        mvc.perform(put("/api/admin/users/1/role").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"role\":\"GUEST\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Нельзя изменить роль самому себе"));

        mvc.perform(put("/api/admin/users/2/role").contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.role").value("Выберите роль"));
    }

    @Test
    void deleteUser() throws Exception {
        when(userService.findById(1L)).thenReturn(TestData.admin());
        mvc.perform(delete("/api/admin/users/1"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Нельзя удалить самого себя"));

        when(userService.findById(2L)).thenReturn(TestData.guest());
        mvc.perform(delete("/api/admin/users/2")).andExpect(status().isNoContent());
        verify(userService).delete(2L);

        when(userService.findById(3L)).thenReturn(TestData.user(3L, "busy", Role.GUEST));
        doThrow(new DataIntegrityViolationException("fk")).when(userService).delete(3L);
        mvc.perform(delete("/api/admin/users/3"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value("Нельзя удалить пользователя, у которого есть бронирования"));
    }
}
