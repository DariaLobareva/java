package com.example.restaurant.controller.api;

import com.example.restaurant.dto.api.ApiError;
import com.example.restaurant.dto.api.RestaurantResponse;
import com.example.restaurant.dto.api.TableResponse;
import com.example.restaurant.dto.api.ZoneResponse;
import com.example.restaurant.model.Restaurant;
import com.example.restaurant.model.Zone;
import com.example.restaurant.service.RestaurantService;
import com.example.restaurant.service.TableService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

@Slf4j
@RestController
@RequiredArgsConstructor
@RequestMapping("/api/restaurants")
@Tag(name = "Рестораны", description = "Справочная информация о ресторанах сети. Доступно всем без входа.")
public class RestaurantApiController {

    private final RestaurantService restaurantService;
    private final TableService tableService;

    @GetMapping
    @Operation(summary = "Список ресторанов",
            description = "Поиск по названию, городу или тематике и сортировка по name, city или rating.")
    @ApiResponse(responseCode = "200", description = "Список ресторанов")
    public List<RestaurantResponse> list(
            @Parameter(description = "Строка поиска", example = "Рим") @RequestParam(required = false) String search,
            @Parameter(description = "Поле сортировки: name, city, rating", example = "name")
            @RequestParam(defaultValue = "name") String sort,
            @Parameter(description = "Направление: asc или desc", example = "asc")
            @RequestParam(defaultValue = "asc") String dir) {
        RestaurantService.SearchResult result = restaurantService.search(search, sort, dir);
        return result.restaurants().stream()
                .map(r -> RestaurantResponse.from(r, result.ratings().get(r.getId())))
                .toList();
    }

    @GetMapping("/{id}")
    @Operation(summary = "Ресторан по идентификатору")
    @ApiResponse(responseCode = "200", description = "Ресторан найден")
    @ApiResponse(responseCode = "404", description = "Ресторан не найден",
            content = @Content(schema = @Schema(implementation = ApiError.class)))
    public RestaurantResponse get(@Parameter(description = "Идентификатор ресторана", example = "1")
                                  @PathVariable Long id) {
        Restaurant restaurant = restaurantService.findById(id);
        return RestaurantResponse.from(restaurant, restaurantService.averageRating(id));
    }

    @GetMapping("/{id}/zones")
    @Operation(summary = "Зоны ресторана", description = "Например: зал на 1 этаже, веранда, комната с PS5.")
    @ApiResponse(responseCode = "200", description = "Список зон")
    @ApiResponse(responseCode = "404", description = "Ресторан не найден",
            content = @Content(schema = @Schema(implementation = ApiError.class)))
    public List<ZoneResponse> zones(@Parameter(description = "Идентификатор ресторана", example = "1")
                                    @PathVariable Long id) {
        restaurantService.findById(id);
        return tableService.findZones(id).stream().map(ZoneResponse::from).toList();
    }

    @GetMapping("/{id}/available-tables")
    @Operation(summary = "Свободные столики",
            description = "Активные столики нужной вместимости, не занятые на указанные дату и время. "
                    + "Если зона не указана — поиск во всех зонах.")
    @ApiResponse(responseCode = "200", description = "Список свободных столиков (может быть пустым)")
    @ApiResponse(responseCode = "400", description = "Некорректные параметры (время, число гостей)",
            content = @Content(schema = @Schema(implementation = ApiError.class)))
    @ApiResponse(responseCode = "404", description = "Ресторан не найден",
            content = @Content(schema = @Schema(implementation = ApiError.class)))
    public List<TableResponse> availableTables(
            @Parameter(description = "Идентификатор ресторана", example = "1") @PathVariable Long id,
            @Parameter(description = "Дата визита", example = "2027-01-15")
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
            @Parameter(description = "Время начала, ЧЧ:ММ", example = "19:00")
            @RequestParam @DateTimeFormat(pattern = "HH:mm") LocalTime start,
            @Parameter(description = "Время окончания, ЧЧ:ММ", example = "21:00")
            @RequestParam @DateTimeFormat(pattern = "HH:mm") LocalTime end,
            @Parameter(description = "Количество гостей", example = "2") @RequestParam int guests,
            @Parameter(description = "Зона (необязательно)") @RequestParam(required = false) Zone zone) {
        restaurantService.findById(id);
        return tableService.findAvailable(id, zone, date, start, end, guests).stream()
                .map(TableResponse::from)
                .toList();
    }
}
