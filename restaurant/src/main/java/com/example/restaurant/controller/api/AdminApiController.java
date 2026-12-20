package com.example.restaurant.controller.api;

import com.example.restaurant.configuration.OpenApiConfig;
import com.example.restaurant.dto.api.ApiError;
import com.example.restaurant.dto.api.BookingResponse;
import com.example.restaurant.dto.api.RejectRequest;
import com.example.restaurant.dto.api.StatisticsResponse;
import com.example.restaurant.model.BookingStatus;
import com.example.restaurant.service.BookingService;
import com.example.restaurant.service.StatisticsService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.List;

// api для админа: обработка броней и статистика
@Slf4j
@RestController
@RequiredArgsConstructor
@RequestMapping("/api/admin")
@SecurityRequirement(name = OpenApiConfig.SECURITY_SCHEME)
@Tag(name = "Администрирование", description = "Обработка броней и статистика. Только для роли ADMIN.")
@ApiResponse(responseCode = "401", description = "Нужна авторизация",
        content = @Content(schema = @Schema(implementation = ApiError.class)))
@ApiResponse(responseCode = "403", description = "Недостаточно прав (нужна роль ADMIN)",
        content = @Content(schema = @Schema(implementation = ApiError.class)))
public class AdminApiController {
    private final BookingService bookingService;
    private final StatisticsService statisticsService;

    @GetMapping("/bookings")
    @Operation(summary = "Все бронирования", description = "Фильтры по ресторану, статусу, дате и гостю; сортировка по дате, числу гостей, дате создания, гостю или ресторану.")
    @ApiResponse(responseCode = "200", description = "Список броней")
    public List<BookingResponse> bookings(
            @Parameter(description = "Ресторан") @RequestParam(required = false) Long restaurantId,
            @Parameter(description = "Статус") @RequestParam(required = false) BookingStatus status,
            @Parameter(description = "Дата визита", example = "2027-01-15")
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
            @Parameter(description = "Гость: часть ФИО или логина") @RequestParam(required = false) String guest,
            @Parameter(description = "Сортировка: date, guests, created, guest, restaurant")
            @RequestParam(defaultValue = "date") String sort,
            @Parameter(description = "Направление: asc или desc") @RequestParam(defaultValue = "desc") String dir) {
        return bookingService.search(restaurantId, status, date, guest, sort, dir).stream()
                .map(BookingResponse::from)
                .toList();
    }

    @PostMapping("/bookings/{id}/confirm")
    @Operation(summary = "Подтвердить бронь", description = "Переход NEW → CONFIRMED.")
    @ApiResponse(responseCode = "200", description = "Бронь подтверждена")
    @ApiResponse(responseCode = "400", description = "Бронь не в статусе NEW",
            content = @Content(schema = @Schema(implementation = ApiError.class)))
    @ApiResponse(responseCode = "404", description = "Бронь не найдена",
            content = @Content(schema = @Schema(implementation = ApiError.class)))
    public BookingResponse confirm(@Parameter(description = "Идентификатор брони") @PathVariable Long id) {
        bookingService.confirm(id);
        return BookingResponse.from(bookingService.findById(id));
    }

    @PostMapping("/bookings/{id}/reject")
    @Operation(summary = "Отклонить бронь", description = "Переход NEW → REJECTED, причина обязательна.")
    @ApiResponse(responseCode = "200", description = "Бронь отклонена")
    @ApiResponse(responseCode = "400", description = "Бронь не в статусе NEW или не указана причина",
            content = @Content(schema = @Schema(implementation = ApiError.class)))
    @ApiResponse(responseCode = "404", description = "Бронь не найдена",
            content = @Content(schema = @Schema(implementation = ApiError.class)))
    public BookingResponse reject(@Parameter(description = "Идентификатор брони") @PathVariable Long id,
                                  @RequestBody(required = false) RejectRequest request) {
        bookingService.reject(id, request == null ? null : request.reason());
        return BookingResponse.from(bookingService.findById(id));
    }

    @PostMapping("/bookings/{id}/complete")
    @Operation(summary = "Завершить визит", description = "Переход CONFIRMED → COMPLETED. После этого гость может оставить отзыв.")
    @ApiResponse(responseCode = "200", description = "Визит завершён")
    @ApiResponse(responseCode = "400", description = "Бронь не в статусе CONFIRMED",
            content = @Content(schema = @Schema(implementation = ApiError.class)))
    @ApiResponse(responseCode = "404", description = "Бронь не найдена",
            content = @Content(schema = @Schema(implementation = ApiError.class)))
    public BookingResponse complete(@Parameter(description = "Идентификатор брони") @PathVariable Long id) {
        bookingService.complete(id);
        return BookingResponse.from(bookingService.findById(id));
    }

    @GetMapping("/statistics")
    @Operation(summary = "Статистика", description = "Количество пользователей и броней, среднее время ожидания подтверждения, данные для диаграмм.")
    @ApiResponse(responseCode = "200", description = "Статистика")
    public StatisticsResponse statistics() {
        return new StatisticsResponse(
                statisticsService.totalUsers(),
                statisticsService.totalBookings(),
                statisticsService.averageWaitMinutes(),
                statisticsService.bookingsByStatus(),
                statisticsService.bookingsByRestaurant(),
                statisticsService.bookingsByHour(),
                statisticsService.ratingByRestaurant());
    }
}
