package com.example.restaurant.controller.api;

import com.example.restaurant.configuration.OpenApiConfig;
import com.example.restaurant.dto.api.ApiError;
import com.example.restaurant.dto.api.ProfileRequest;
import com.example.restaurant.dto.api.UserResponse;
import com.example.restaurant.service.UserService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.security.Principal;

// api профиля
@RestController
@RequiredArgsConstructor
@RequestMapping("/api/profile")
@SecurityRequirement(name = OpenApiConfig.SECURITY_SCHEME)
@Tag(name = "Профиль", description = "Личные данные текущего пользователя")
@ApiResponse(responseCode = "401", description = "Нужна авторизация",
        content = @Content(schema = @Schema(implementation = ApiError.class)))
public class ProfileApiController {
    private final UserService userService;

    @GetMapping
    @Operation(summary = "Мои данные")
    public UserResponse get(Principal principal) {
        return UserResponse.from(userService.findByLogin(principal.getName()));
    }

    @PutMapping
    @Operation(summary = "Изменить мои данные", description = "ФИО, телефон и email. Логин и роль не меняются.")
    @ApiResponse(responseCode = "200", description = "Данные сохранены")
    @ApiResponse(responseCode = "400", description = "Ошибка в данных",
            content = @Content(schema = @Schema(implementation = ApiError.class)))
    public UserResponse update(@Valid @RequestBody ProfileRequest request, Principal principal) {
        userService.updateProfile(principal.getName(), request.fullName().trim(), request.phone(), request.email());
        return UserResponse.from(userService.findByLogin(principal.getName()));
    }
}
