package com.example.restaurant.controller.api;

import com.example.restaurant.configuration.OpenApiConfig;
import com.example.restaurant.dto.api.ApiError;
import com.example.restaurant.dto.api.RegistrationRequest;
import com.example.restaurant.dto.api.UserResponse;
import com.example.restaurant.exception.BookingException;
import com.example.restaurant.service.UserService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.security.Principal;

// api регистрации и проверки входа
@Slf4j
@RestController
@RequiredArgsConstructor
@RequestMapping("/api/auth")
@Tag(name = "Авторизация", description = "Регистрация и проверка входа")
public class AuthApiController {
    private final UserService userService;

    @PostMapping("/register")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Регистрация", description = "Доступна без входа. Новый пользователь получает роль GUEST.")
    @ApiResponse(responseCode = "201", description = "Пользователь создан")
    @ApiResponse(responseCode = "400", description = "Ошибка в данных, пароли не совпадают или логин занят",
            content = @Content(schema = @Schema(implementation = ApiError.class)))
    public UserResponse register(@Valid @RequestBody RegistrationRequest request) {
        if (!request.password().equals(request.confirmPassword())) {
            throw new BookingException("Пароли не совпадают");
        }
        return UserResponse.from(userService.register(request.login(), request.password(),
                request.fullName().trim(), request.phone(), request.email()));
    }

    @GetMapping("/me")
    @SecurityRequirement(name = OpenApiConfig.SECURITY_SCHEME)
    @Operation(summary = "Текущий пользователь",
            description = "Клиент вызывает при входе: 200 — логин и пароль верны, в ответе роль пользователя.")
    @ApiResponse(responseCode = "200", description = "Данные пользователя")
    @ApiResponse(responseCode = "401", description = "Неверный логин или пароль",
            content = @Content(schema = @Schema(implementation = ApiError.class)))
    public UserResponse me(Principal principal) {
        UserResponse user = UserResponse.from(userService.findByLogin(principal.getName()));
        log.info("Вход в клиентское приложение: пользователь '{}' ({})", user.login(), user.role());
        return user;
    }
}
