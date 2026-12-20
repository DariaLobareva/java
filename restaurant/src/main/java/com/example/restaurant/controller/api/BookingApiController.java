package com.example.restaurant.controller.api;

import com.example.restaurant.configuration.OpenApiConfig;
import com.example.restaurant.dto.api.ApiError;
import com.example.restaurant.dto.api.BookingRequest;
import com.example.restaurant.dto.api.BookingResponse;
import com.example.restaurant.model.Booking;
import com.example.restaurant.model.BookingStatus;
import com.example.restaurant.model.User;
import com.example.restaurant.service.BookingService;
import com.example.restaurant.service.UserService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.security.Principal;
import java.util.List;

// api бронирования, работает через те же сервисы что и сайт
@Slf4j
@RestController
@RequiredArgsConstructor
@RequestMapping("/api/bookings")
@SecurityRequirement(name = OpenApiConfig.SECURITY_SCHEME)
@Tag(name = "Мои бронирования", description = "Бронирование столиков. Нужен вход (HTTP Basic).")
@ApiResponse(responseCode = "401", description = "Нужна авторизация",
        content = @Content(schema = @Schema(implementation = ApiError.class)))
public class BookingApiController {
    private final BookingService bookingService;
    private final UserService userService;

    @GetMapping("/my")
    @Operation(summary = "Мои бронирования", description = "Брони текущего пользователя, новые сверху.")
    @ApiResponse(responseCode = "200", description = "Список броней")
    public List<BookingResponse> my(@Parameter(description = "Фильтр по статусу")
                                    @RequestParam(required = false) BookingStatus status,
                                    Principal principal) {
        User user = userService.findByLogin(principal.getName());
        return bookingService.findByUser(user.getId(), status).stream().map(BookingResponse::from).toList();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Создать бронь",
            description = "Проверяется: дата и время не в прошлом, конец позже начала, часы работы ресторана, "
                    + "столик активен и вмещает гостей, столик не занят на это время. Новая бронь — в статусе NEW.")
    @ApiResponse(responseCode = "201", description = "Бронь создана")
    @ApiResponse(responseCode = "400", description = "Ошибка в данных или столик занят",
            content = @Content(schema = @Schema(implementation = ApiError.class)))
    @ApiResponse(responseCode = "404", description = "Столик не найден",
            content = @Content(schema = @Schema(implementation = ApiError.class)))
    public BookingResponse create(@Valid @RequestBody BookingRequest request, Principal principal) {
        User user = userService.findByLogin(principal.getName());
        Booking booking = bookingService.create(user, request.tableId(), request.bookingDate(),
                request.startTime(), request.endTime(), request.guestsCount(), request.comment());
        return BookingResponse.from(booking);
    }

    @PostMapping("/{id}/cancel")
    @Operation(summary = "Отменить свою бронь", description = "Можно отменить только свою бронь в статусе NEW или CONFIRMED.")
    @ApiResponse(responseCode = "200", description = "Бронь отменена")
    @ApiResponse(responseCode = "400", description = "Бронь чужая или её уже нельзя отменить",
            content = @Content(schema = @Schema(implementation = ApiError.class)))
    @ApiResponse(responseCode = "404", description = "Бронь не найдена",
            content = @Content(schema = @Schema(implementation = ApiError.class)))
    public BookingResponse cancel(@Parameter(description = "Идентификатор брони", example = "15") @PathVariable Long id,
                                  Principal principal) {
        bookingService.cancel(id, userService.findByLogin(principal.getName()));
        return BookingResponse.from(bookingService.findById(id));
    }
}
