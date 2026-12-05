package com.example.restaurant.exception;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

/**
 * Обработка ошибок для HTML-страниц сайта (показывает templates/error.html).
 * Ошибки REST API (/api/**) обрабатывает ApiExceptionHandler — он стоит раньше по порядку.
 */
@Slf4j
@ControllerAdvice
@Order(Ordered.LOWEST_PRECEDENCE)
public class GlobalExceptionHandler {

    /** Объект не найден в базе (ресторан, бронь, пользователь) — 404 */
    @ExceptionHandler(NotFoundException.class)
    public String handleNotFound(NotFoundException ex, HttpServletRequest request, Model model,
                                 HttpServletResponse response) {
        log.warn("404 на {}: {}", request.getRequestURI(), ex.getMessage());
        return showError(model, response, 404, "Не найдено", ex.getMessage(),
                "Проверьте адрес или вернитесь к списку.");
    }

    /** Несуществующая страница — 404 */
    @ExceptionHandler(NoResourceFoundException.class)
    public String handleNoPage(HttpServletRequest request, Model model, HttpServletResponse response) {
        log.warn("Запрошена несуществующая страница {}", request.getRequestURI());
        return showError(model, response, 404, "Страница не найдена",
                "Такой страницы не существует.", "Проверьте адрес или перейдите на главную.");
    }

    /** Ошибки бронирования и некорректные данные — 400 */
    @ExceptionHandler({BookingException.class, IllegalArgumentException.class})
    public String handleBadRequest(RuntimeException ex, HttpServletRequest request, Model model,
                                   HttpServletResponse response) {
        log.warn("Некорректный запрос {}: {}", request.getRequestURI(), ex.getMessage());
        return showError(model, response, 400, "Некорректные данные", ex.getMessage(),
                "Исправьте введённые данные и попробуйте ещё раз.");
    }

    /** В адресе вместо числа текст, например /restaurants/abc — 400 */
    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public String handleTypeMismatch(MethodArgumentTypeMismatchException ex, HttpServletRequest request,
                                     Model model, HttpServletResponse response) {
        log.warn("Недопустимое значение параметра '{}' в {}", ex.getName(), request.getRequestURI());
        return showError(model, response, 400, "Некорректный адрес",
                "В адресе указано недопустимое значение.", "Проверьте ссылку.");
    }

    /** Любая другая непредвиденная ошибка — 500 */
    @ExceptionHandler(Exception.class)
    public String handleOther(Exception ex, HttpServletRequest request, Model model,
                              HttpServletResponse response) {
        log.error("Непредвиденная ошибка при обработке {} {}", request.getMethod(), request.getRequestURI(), ex);
        return showError(model, response, 500, "Внутренняя ошибка",
                "Что-то пошло не так на сервере.", "Попробуйте повторить действие позже.");
    }

    private String showError(Model model, HttpServletResponse response, int status,
                             String title, String message, String hint) {
        response.setStatus(status);
        model.addAttribute("status", status);
        model.addAttribute("title", title);
        model.addAttribute("message", message);
        model.addAttribute("hint", hint);
        return "error";   // откроется templates/error.html
    }
}
