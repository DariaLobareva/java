package com.example.restaurant.controller;

import com.example.restaurant.model.Role;
import com.example.restaurant.model.User;
import com.example.restaurant.service.UserService;
import com.example.restaurant.support.MvcTestConfig;
import com.example.restaurant.support.TestData;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(AdminController.class)
@Import(MvcTestConfig.class)
@WithMockUser(username = "admin", roles = "ADMIN")
class AdminControllerTest {

    @Autowired
    private MockMvc mvc;
    @MockitoBean
    private UserService userService;

    private final User admin = TestData.admin();
    private final User guest = TestData.guest();

    @BeforeEach
    void setUp() {
        guest.setFullName("Борис");
        admin.setFullName("Анна");
        when(userService.findById(1L)).thenReturn(admin);
        when(userService.findById(2L)).thenReturn(guest);
    }

    @Test
    @WithMockUser(username = "guest", roles = "GUEST")
    void guestIsForbidden() throws Exception {
        mvc.perform(get("/admin/users")).andExpect(status().isForbidden());
    }

    @Test
    void listUsesServiceSearchWithRoleFilter() throws Exception {
        when(userService.search("и", null)).thenReturn(List.of(admin, guest));
        mvc.perform(get("/admin/users").param("search", "и"))
                .andExpect(status().isOk())
                .andExpect(view().name("admin-users"))
                .andExpect(model().attribute("users", List.of(admin, guest)));

        when(userService.search(null, Role.GUEST)).thenReturn(List.of(guest));
        mvc.perform(get("/admin/users").param("role", "GUEST"))
                .andExpect(model().attribute("users", List.of(guest)))
                .andExpect(model().attribute("role", Role.GUEST));
    }

    @Test
    void changeRoleOfAnotherUser() throws Exception {
        mvc.perform(post("/admin/users/2/role").with(csrf()).param("role", "ADMIN"))
                .andExpect(redirectedUrl("/admin/users"))
                .andExpect(flash().attribute("success", "Роль пользователя Борис изменена на «Администратор»"));
        verify(userService).changeRole(2L, Role.ADMIN);
    }

    @Test
    void cannotChangeOwnRoleOrDeleteSelf() throws Exception {
        mvc.perform(post("/admin/users/1/role").with(csrf()).param("role", "GUEST"))
                .andExpect(flash().attribute("error", "Нельзя изменить роль самому себе"));
        mvc.perform(post("/admin/users/1/delete").with(csrf()))
                .andExpect(flash().attribute("error", "Нельзя удалить самого себя"));
        verify(userService, never()).changeRole(any(), any());
        verify(userService, never()).delete(any());
    }

    @Test
    void deleteUser() throws Exception {
        mvc.perform(post("/admin/users/2/delete").with(csrf()))
                .andExpect(flash().attribute("success", "Пользователь удалён"));

        doThrow(new DataIntegrityViolationException("fk")).when(userService).delete(2L);
        mvc.perform(post("/admin/users/2/delete").with(csrf()))
                .andExpect(flash().attributeExists("error"));
    }
}
