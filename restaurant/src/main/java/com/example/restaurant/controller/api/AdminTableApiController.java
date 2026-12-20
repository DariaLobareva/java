package com.example.restaurant.controller.api;

import com.example.restaurant.configuration.OpenApiConfig;
import com.example.restaurant.dto.api.ApiError;
import com.example.restaurant.dto.api.TableRequest;
import com.example.restaurant.dto.api.TableResponse;
import com.example.restaurant.exception.ConflictException;
import com.example.restaurant.model.RestaurantTable;
import com.example.restaurant.service.RestaurantService;
import com.example.restaurant.service.TableService;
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

// api для админа: столики
@Slf4j
@RestController
@RequiredArgsConstructor
@RequestMapping("/api/admin/tables")
@SecurityRequirement(name = OpenApiConfig.SECURITY_SCHEME)
@Tag(name = "Администрирование: столики", description = "Добавление, изменение и удаление столиков")
@ApiResponse(responseCode = "403", description = "Нужна роль ADMIN",
        content = @Content(schema = @Schema(implementation = ApiError.class)))
public class AdminTableApiController {
    private final TableService tableService;
    private final RestaurantService restaurantService;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Добавить столик", description = "Номер столика уникален в пределах ресторана.")
    @ApiResponse(responseCode = "201", description = "Столик создан")
    @ApiResponse(responseCode = "400", description = "Ошибка в данных или номер занят",
            content = @Content(schema = @Schema(implementation = ApiError.class)))
    public TableResponse create(@Valid @RequestBody TableRequest request) {
        return TableResponse.from(tableService.save(fill(new RestaurantTable(), request)));
    }

    @PutMapping("/{id}")
    @Operation(summary = "Изменить столик")
    @ApiResponse(responseCode = "200", description = "Столик сохранён")
    @ApiResponse(responseCode = "404", description = "Столик или ресторан не найден",
            content = @Content(schema = @Schema(implementation = ApiError.class)))
    public TableResponse update(@PathVariable Long id, @Valid @RequestBody TableRequest request) {
        return TableResponse.from(tableService.save(fill(tableService.findById(id), request)));
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Удалить столик", description = "Нельзя удалить столик, на который есть брони.")
    @ApiResponse(responseCode = "204", description = "Столик удалён")
    @ApiResponse(responseCode = "409", description = "На столик есть брони",
            content = @Content(schema = @Schema(implementation = ApiError.class)))
    public void delete(@PathVariable Long id) {
        try {
            tableService.delete(id);
        } catch (DataIntegrityViolationException e) {
            log.warn("Не удалось удалить столик id={}: на него есть брони", id);
            throw new ConflictException("Нельзя удалить столик, на который есть брони. Сделайте его недоступным.");
        }
    }

    private RestaurantTable fill(RestaurantTable table, TableRequest request) {
        table.setRestaurant(restaurantService.findById(request.restaurantId()));
        table.setNumber(request.number());
        table.setSeats(request.seats());
        table.setZone(request.zone());
        table.setActive(request.active() == null || request.active());
        return table;
    }
}
