package com.example.restaurant.controller.api;

import com.example.restaurant.exception.BookingException;
import com.example.restaurant.model.User;
import com.example.restaurant.service.UserService;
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

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest({AuthApiController.class, ProfileApiController.class, ReferenceApiController.class})
@Import(MvcTestConfig.class)
class AuthProfileReferenceApiControllerTest {

    private static final String REGISTRATION = """
            {"login":"ivanov","password":"secret1","confirmPassword":"%s",
             "fullName":"  Иванов Иван ","phone":"+7 999 123-45-67","email":"ivanov@mail.ru"}""";

    @Autowired
    private MockMvc mvc;
    @MockitoBean
    private UserService userService;

    @Test
    void registrationIsOpenWithoutLogin() throws Exception {
        User created = TestData.user(5L, "ivanov", com.example.restaurant.model.Role.GUEST);
        when(userService.register("ivanov", "secret1", "Иванов Иван", "+7 999 123-45-67", "ivanov@mail.ru"))
                .thenReturn(created);
        mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON)
                        .content(REGISTRATION.formatted("secret1")))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.login").value("ivanov"))
                .andExpect(jsonPath("$.roleTitle").value("Пользователь"))
                .andExpect(jsonPath("$.password").doesNotExist());
    }

    @Test
    void registrationErrors() throws Exception {
        mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON)
                        .content(REGISTRATION.formatted("other")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Пароли не совпадают"));

        mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"login\":\"я\",\"password\":\"1\",\"confirmPassword\":\"1\",\"fullName\":\"\","
                                + "\"phone\":\"abc\",\"email\":\"bad\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.login").exists())
                .andExpect(jsonPath("$.fieldErrors.password").value("Пароль должен быть не короче 6 символов"))
                .andExpect(jsonPath("$.fieldErrors.fullName").value("Введите ФИО"))
                .andExpect(jsonPath("$.fieldErrors.phone").value("Некорректный номер телефона"))
                .andExpect(jsonPath("$.fieldErrors.email").value("Некорректный email"));

        when(userService.register(any(), any(), any(), any(), any()))
                .thenThrow(new BookingException("Пользователь с логином «ivanov» уже существует"));
        mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON)
                        .content(REGISTRATION.formatted("secret1")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Пользователь с логином «ivanov» уже существует"));
    }

    @Test
    void meRequiresLogin() throws Exception {
        mvc.perform(get("/api/auth/me")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/profile")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/reference")).andExpect(status().isUnauthorized());
    }

    @Test
    @WithMockUser(username = "admin", roles = "ADMIN")
    void meReturnsRole() throws Exception {
        when(userService.findByLogin("admin")).thenReturn(TestData.admin());
        mvc.perform(get("/api/auth/me"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.role").value("ADMIN"))
                .andExpect(jsonPath("$.roleTitle").value("Администратор"));
    }

    @Test
    @WithMockUser(username = "guest")
    void profileGetAndUpdate() throws Exception {
        when(userService.findByLogin("guest")).thenReturn(TestData.guest());
        mvc.perform(get("/api/profile"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value("guest@mail.ru"));

        mvc.perform(put("/api/profile").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"fullName\":\" Петров Пётр \",\"phone\":\"\",\"email\":\"p@mail.ru\"}"))
                .andExpect(status().isOk());
        verify(userService).updateProfile("guest", "Петров Пётр", "", "p@mail.ru");

        mvc.perform(put("/api/profile").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"fullName\":\" \",\"phone\":\"\",\"email\":\"\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.fullName").value("ФИО не может быть пустым"));
    }

    @Test
    @WithMockUser(username = "guest")
    void reference() throws Exception {
        mvc.perform(get("/api/reference"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.zones[0].code").value("FLOOR_1"))
                .andExpect(jsonPath("$.roles[1].title").value("Администратор"))
                .andExpect(jsonPath("$.statuses.length()").value(5));
    }
}
