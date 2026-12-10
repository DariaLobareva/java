package com.example.restaurant.controller;

import com.example.restaurant.exception.BookingException;
import com.example.restaurant.service.RestaurantService;
import com.example.restaurant.service.UserService;
import com.example.restaurant.support.MvcTestConfig;
import com.example.restaurant.support.TestData;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(AuthController.class)
@Import(MvcTestConfig.class)
class AuthControllerTest {

    @Autowired
    private MockMvc mvc;
    @MockitoBean
    private UserService userService;
    @MockitoBean
    private RestaurantService restaurantService;

    @Test
    void homePageIsPublic() throws Exception {
        when(restaurantService.findAll(null, "name", "asc")).thenReturn(List.of(TestData.restaurant()));
        mvc.perform(get("/"))
                .andExpect(status().isOk())
                .andExpect(view().name("index"))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Мама в Риме")));
    }

    @Test
    void loginAndRegisterPagesArePublic() throws Exception {
        mvc.perform(get("/login")).andExpect(status().isOk()).andExpect(view().name("login"));
        mvc.perform(get("/register")).andExpect(status().isOk()).andExpect(model().attributeExists("form"));
    }

    @Test
    void registerSuccessRedirectsToLoginWithFlash() throws Exception {
        mvc.perform(post("/register").with(csrf())
                        .param("login", "ivan").param("password", "secret1").param("confirmPassword", "secret1")
                        .param("fullName", "Иван Иванов").param("phone", "+7 999 123-45-67").param("email", "i@mail.ru"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login"))
                .andExpect(flash().attribute("success", "Регистрация прошла успешно. Войдите в систему."));
        verify(userService).register("ivan", "secret1", "Иван Иванов", "+7 999 123-45-67", "i@mail.ru");
    }

    @Test
    void registerShowsPasswordMismatch() throws Exception {
        mvc.perform(post("/register").with(csrf())
                        .param("login", "ivan").param("password", "secret1").param("confirmPassword", "other12")
                        .param("fullName", "Иван"))
                .andExpect(status().isOk())
                .andExpect(view().name("register"))
                .andExpect(model().attributeHasFieldErrorCode("form", "confirmPassword", "mismatch"));
        verify(userService, never()).register(any(), any(), any(), any(), any());
    }

    @Test
    void registerShowsValidationErrors() throws Exception {
        mvc.perform(post("/register").with(csrf()).param("login", "и").param("email", "bad"))
                .andExpect(status().isOk())
                .andExpect(model().attributeHasFieldErrors("form", "login", "password", "fullName", "email"));
    }

    @Test
    void registerShowsServiceError() throws Exception {
        when(userService.register(any(), any(), any(), any(), any()))
                .thenThrow(new BookingException("Пользователь с логином «ivan» уже существует"));
        mvc.perform(post("/register").with(csrf())
                        .param("login", "ivan").param("password", "secret1").param("confirmPassword", "secret1")
                        .param("fullName", "Иван"))
                .andExpect(status().isOk())
                .andExpect(view().name("register"))
                .andExpect(model().attributeHasErrors("form"))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("уже существует")));
    }

    @Test
    void registerWithoutCsrfIsForbidden() throws Exception {
        mvc.perform(post("/register").param("login", "ivan")).andExpect(status().isForbidden());
    }
}
