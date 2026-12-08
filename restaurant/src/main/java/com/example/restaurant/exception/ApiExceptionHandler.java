package com.example.restaurant.exception;

import com.example.restaurant.dto.api.ApiError;
import jakarta.servlet.http.HttpServletRequest;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.validation.FieldError;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Обработка всех ошибок сервера: ответ всегда в JSON (ApiError) с понятным сообщением,
 * которое клиент JavaFX показывает пользователю во всплывающем окне.
 */
@Slf4j
@RestControllerAdvice
@Order(Ordered.HIGHEST_PRECEDENCE)
public class ApiExceptionHandler {

    @ExceptionHandler(NotFoundException.class)
    public ResponseEntity<ApiError> notFound(NotFoundException ex, HttpServletRequest request) {
        log.warn("API 404 на {}: {}", request.getRequestURI(), ex.getMessage());
        return build(HttpStatus.NOT_FOUND, "Не найдено", ex.getMessage(), request);
    }

    @ExceptionHandler({BookingException.class, IllegalArgumentException.class})
    public ResponseEntity<ApiError> badRequest(RuntimeException ex, HttpServletRequest request) {
        log.warn("API 400 на {}: {}", request.getRequestURI(), ex.getMessage());
        return build(HttpStatus.BAD_REQUEST, "Некорректные данные", ex.getMessage(), request);
    }

    /** Конфликт с данными в БД: дубликат или удаление объекта, на который есть ссылки */
    @ExceptionHandler(ConflictException.class)
    public ResponseEntity<ApiError> conflict(ConflictException ex, HttpServletRequest request) {
        log.warn("API 409 на {}: {}", request.getRequestURI(), ex.getMessage());
        return build(HttpStatus.CONFLICT, "Конфликт данных", ex.getMessage(), request);
    }

    /** Нарушение ограничения БД, которое не поймали проверки в сервисах */
    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<ApiError> integrity(DataIntegrityViolationException ex, HttpServletRequest request) {
        log.warn("API 409 на {}: нарушено ограничение БД", request.getRequestURI());
        return build(HttpStatus.CONFLICT, "Конфликт данных",
                "Операция нарушает целостность данных: объект связан с другими записями", request);
    }

    /** Несуществующий адрес — 404 */
    @ExceptionHandler(NoResourceFoundException.class)
    public ResponseEntity<ApiError> noResource(NoResourceFoundException ex, HttpServletRequest request) {
        log.warn("API 404: несуществующий адрес {}", request.getRequestURI());
        return build(HttpStatus.NOT_FOUND, "Не найдено", "Такого адреса не существует", request);
    }

    /** Ошибки валидации тела запроса (@Valid) */
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ApiError> validation(MethodArgumentNotValidException ex, HttpServletRequest request) {
        Map<String, String> fields = new LinkedHashMap<>();
        for (FieldError error : ex.getBindingResult().getFieldErrors()) {
            fields.putIfAbsent(error.getField(), error.getDefaultMessage());
        }
        log.warn("API 400 на {}: ошибки в полях {}", request.getRequestURI(), fields.keySet());
        ApiError body = ApiError.of(400, "Ошибка валидации", "Проверьте заполнение полей",
                request.getRequestURI(), fields);
        return ResponseEntity.badRequest().body(body);
    }

    /** Неверный тип параметра, отсутствующий параметр или нечитаемый JSON */
    @ExceptionHandler({MethodArgumentTypeMismatchException.class, MissingServletRequestParameterException.class,
            HttpMessageNotReadableException.class})
    public ResponseEntity<ApiError> malformed(Exception ex, HttpServletRequest request) {
        String message = switch (ex) {
            case MethodArgumentTypeMismatchException e -> "Недопустимое значение параметра «" + e.getName() + "»";
            case MissingServletRequestParameterException e -> "Не указан параметр «" + e.getParameterName() + "»";
            default -> "Тело запроса не является корректным JSON нужного формата";
        };
        log.warn("API 400 на {}: {}", request.getRequestURI(), message);
        return build(HttpStatus.BAD_REQUEST, "Некорректный запрос", message, request);
    }

    @ExceptionHandler(HttpRequestMethodNotSupportedException.class)
    public ResponseEntity<ApiError> methodNotAllowed(HttpRequestMethodNotSupportedException ex,
                                                     HttpServletRequest request) {
        log.warn("API 405 на {}: метод {}", request.getRequestURI(), ex.getMethod());
        return build(HttpStatus.METHOD_NOT_ALLOWED, "Метод не поддерживается",
                "Метод " + ex.getMethod() + " не поддерживается для этого адреса", request);
    }

    @ExceptionHandler(AccessDeniedException.class)
    public ResponseEntity<ApiError> forbidden(AccessDeniedException ex, HttpServletRequest request) {
        log.warn("API 403 на {}: {}", request.getRequestURI(), ex.getMessage());
        return build(HttpStatus.FORBIDDEN, "Доступ запрещён", "Недостаточно прав для этого действия", request);
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ApiError> other(Exception ex, HttpServletRequest request) {
        log.error("API 500: непредвиденная ошибка при обработке {} {}", request.getMethod(),
                request.getRequestURI(), ex);
        return build(HttpStatus.INTERNAL_SERVER_ERROR, "Внутренняя ошибка",
                "Что-то пошло не так на сервере. Попробуйте позже.", request);
    }

    private ResponseEntity<ApiError> build(HttpStatus status, String error, String message,
                                           HttpServletRequest request) {
        return ResponseEntity.status(status)
                .body(ApiError.of(status.value(), error, message, request.getRequestURI()));
    }
}
