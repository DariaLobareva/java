package com.example.restaurant.dto.api;

import com.fasterxml.jackson.annotation.JsonInclude;
import io.swagger.v3.oas.annotations.media.Schema;

import java.time.LocalDateTime;
import java.util.Map;

// единый формат ошибки в api
@Schema(description = "Описание ошибки REST API")
@JsonInclude(JsonInclude.Include.NON_EMPTY)
public record ApiError(
        @Schema(description = "Время ошибки") LocalDateTime timestamp,
        @Schema(description = "HTTP-статус", example = "400") int status,
        @Schema(description = "Краткое название ошибки", example = "Некорректные данные") String error,
        @Schema(description = "Понятное описание", example = "Столик уже занят на это время, выберите другое")
        String message,
        @Schema(description = "Адрес запроса", example = "/api/bookings") String path,
        @Schema(description = "Ошибки по полям (для ошибок валидации)") Map<String, String> fieldErrors) {
    public static ApiError of(int status, String error, String message, String path) {
        return new ApiError(LocalDateTime.now(), status, error, message, path, Map.of());
    }

    public static ApiError of(int status, String error, String message, String path,
                              Map<String, String> fieldErrors) {
        return new ApiError(LocalDateTime.now(), status, error, message, path, fieldErrors);
    }
}
