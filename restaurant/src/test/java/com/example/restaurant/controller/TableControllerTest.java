package com.example.restaurant.controller;

import com.example.restaurant.exception.BookingException;
import com.example.restaurant.model.RestaurantTable;
import com.example.restaurant.model.Zone;
import com.example.restaurant.service.RestaurantService;
import com.example.restaurant.service.TableService;
import com.example.restaurant.support.MvcTestConfig;
import com.example.restaurant.support.TestData;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(TableController.class)
@Import(MvcTestConfig.class)
@WithMockUser(roles = "ADMIN")
class TableControllerTest {

    private static final String TABLES = "/admin/restaurants/1/tables";

    @Autowired
    private MockMvc mvc;
    @MockitoBean
    private TableService tableService;
    @MockitoBean
    private RestaurantService restaurantService;

    private final RestaurantTable table = TestData.table();

    @BeforeEach
    void setUp() {
        when(restaurantService.findById(1L)).thenReturn(table.getRestaurant());
        when(tableService.findById(10L)).thenReturn(table);
    }

    @Test
    void tablesAndEditPages() throws Exception {
        RestaurantTable inactive = TestData.table(11L, table.getRestaurant(), 2, 8, Zone.PS5_ROOM);
        inactive.setActive(false);
        when(tableService.findByRestaurant(1L)).thenReturn(List.of(table, inactive));
        mvc.perform(get(TABLES)).andExpect(status().isOk()).andExpect(view().name("tables"));
        mvc.perform(get("/admin/tables/10/edit")).andExpect(status().isOk()).andExpect(view().name("table-form"))
                .andExpect(model().attribute("table", table));
    }

    @Test
    void saveRejectsMissingOrNonPositiveNumber() throws Exception {
        mvc.perform(post("/admin/tables/save").with(csrf()).param("restaurantId", "1").param("seats", "4"))
                .andExpect(redirectedUrl(TABLES))
                .andExpect(flash().attribute("error", "Укажите номер столика (положительное число)"));
        mvc.perform(post("/admin/tables/save").with(csrf()).param("restaurantId", "1").param("number", "0"))
                .andExpect(flash().attributeExists("error"));
        verify(tableService, never()).save(any());
    }

    @Test
    void newTableIsAlwaysActive() throws Exception {
        mvc.perform(post("/admin/tables/save").with(csrf()).param("restaurantId", "1")
                        .param("number", "5").param("seats", "4").param("zone", "HALL"))
                .andExpect(redirectedUrl(TABLES))
                .andExpect(flash().attribute("success", "Столик №5 сохранён"));
        ArgumentCaptor<RestaurantTable> captor = ArgumentCaptor.forClass(RestaurantTable.class);
        verify(tableService).save(captor.capture());
        assertThat(captor.getValue().getActive()).isTrue();
        assertThat(captor.getValue().getZone()).isEqualTo(Zone.HALL);
    }

    @Test
    void editTableCanBeDeactivated() throws Exception {
        mvc.perform(post("/admin/tables/save").with(csrf()).param("restaurantId", "1").param("id", "10")
                        .param("number", "1").param("seats", "6").param("zone", "FLOOR_2"))
                .andExpect(flash().attributeExists("success"));
        assertThat(table.getActive()).isFalse();
        assertThat(table.getSeats()).isEqualTo(6);

        mvc.perform(post("/admin/tables/save").with(csrf()).param("restaurantId", "1").param("id", "10")
                        .param("number", "1").param("seats", "6").param("zone", "FLOOR_2").param("active", "true"))
                .andExpect(flash().attributeExists("success"));
        assertThat(table.getActive()).isTrue();
    }

    @Test
    void saveShowsServiceError() throws Exception {
        when(tableService.save(any())).thenThrow(new BookingException("Столик №5 уже есть в этом ресторане"));
        mvc.perform(post("/admin/tables/save").with(csrf()).param("restaurantId", "1")
                        .param("number", "5").param("seats", "4").param("zone", "HALL"))
                .andExpect(flash().attribute("error", "Столик №5 уже есть в этом ресторане"));
    }

    @Test
    void deleteTable() throws Exception {
        mvc.perform(post("/admin/tables/10/delete").with(csrf()))
                .andExpect(redirectedUrl(TABLES))
                .andExpect(flash().attribute("success", "Столик удалён"));

        doThrow(new DataIntegrityViolationException("fk")).when(tableService).delete(10L);
        mvc.perform(post("/admin/tables/10/delete").with(csrf()))
                .andExpect(flash().attributeExists("error"));
    }
}
