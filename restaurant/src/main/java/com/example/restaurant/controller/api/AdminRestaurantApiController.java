package com.example.restaurant.controller.api;

import com.example.restaurant.configuration.OpenApiConfig;
import com.example.restaurant.dto.api.ApiError;
import com.example.restaurant.dto.api.RestaurantRequest;
import com.example.restaurant.dto.api.RestaurantResponse;
import com.example.restaurant.exception.ConflictException;
import com.example.restaurant.model.Restaurant;
import com.example.restaurant.service.RestaurantService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

// api для админа: добавление, изменение и удаление ресторанов
@Slf4j
@RestController
@RequiredArgsConstructor
@RequestMapping("/api/admin/restaurants")
@SecurityRequirement(name = OpenApiConfig.SECURITY_SCHEME)
@Tag(name = "Администрирование: рестораны", description = "Добавление, изменение и удаление ресторанов")
@ApiResponse(responseCode = "403", description = "Нужна роль ADMIN",
        content = @Content(schema = @Schema(implementation = ApiError.class)))
public class AdminRestaurantApiController {
    private final RestaurantService restaurantService;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Добавить ресторан")
    @ApiResponse(responseCode = "201", description = "Ресторан создан")
    @ApiResponse(responseCode = "400", description = "Ошибка в данных",
            content = @Content(schema = @Schema(implementation = ApiError.class)))
    public RestaurantResponse create(@Valid @RequestBody RestaurantRequest request) {
        Restaurant saved = restaurantService.save(request.applyTo(new Restaurant()));
        return RestaurantResponse.from(saved, 0.0);
    }

    @PutMapping("/{id}")
    @Operation(summary = "Изменить ресторан")
    @ApiResponse(responseCode = "200", description = "Ресторан сохранён")
    @ApiResponse(responseCode = "404", description = "Ресторан не найден",
            content = @Content(schema = @Schema(implementation = ApiError.class)))
    public RestaurantResponse update(@PathVariable Long id, @Valid @RequestBody RestaurantRequest request) {
        Restaurant saved = restaurantService.save(request.applyTo(restaurantService.findById(id)));
        return RestaurantResponse.from(saved, restaurantService.averageRating(id));
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Удалить ресторан", description = "Нельзя удалить ресторан, у которого есть столики.")
    @ApiResponse(responseCode = "204", description = "Ресторан удалён")
    @ApiResponse(responseCode = "409", description = "У ресторана есть столики",
            content = @Content(schema = @Schema(implementation = ApiError.class)))
    public void delete(@PathVariable Long id) {
        try {
            restaurantService.delete(id);
        } catch (DataIntegrityViolationException e) {
            log.warn("Не удалось удалить ресторан id={}: у него есть столики", id);
            throw new ConflictException("Нельзя удалить ресторан, у которого есть столики. Сначала удалите столики.");
        }
    }
}
