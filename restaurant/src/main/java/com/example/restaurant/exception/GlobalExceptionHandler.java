package com.example.restaurant.exception;

import com.example.restaurant.dto.api.ApiError;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.ui.Model;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.servlet.ModelAndView;
import org.springframework.web.servlet.view.json.JacksonJsonView;
import org.springframework.web.servlet.resource.NoResourceFoundException;

/**
 * Обработка ошибок для HTML-страниц сайта (показывает templates/error.html).
 * Ошибки REST API (/api/**) обрабатывает ApiExceptionHandler — он стоит раньше по порядку.
 * Исключение — ошибки, для которых контроллер ещё не найден (несуществующий адрес, неверный
 * HTTP-метод): они приходят сюда и для /api/**, поэтому для таких адресов ответ отдаётся в JSON.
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
    public ModelAndView handleNoPage(HttpServletRequest request, HttpServletResponse response) {
        log.warn("Запрошена несуществующая страница {}", request.getRequestURI());
        return errorView(request, response, 404, "Страница не найдена",
                "Такой страницы не существует.", "Проверьте адрес или перейдите на главную.");
    }

    /** Неверный HTTP-метод, например GET на адрес, который принимает только POST — 405 */
    @ExceptionHandler(HttpRequestMethodNotSupportedException.class)
    public ModelAndView handleMethodNotSupported(HttpRequestMethodNotSupportedException ex,
                                                 HttpServletRequest request, HttpServletResponse response) {
        log.warn("Метод {} не поддерживается для {}", ex.getMethod(), request.getRequestURI());
        return errorView(request, response, 405, "Действие недоступно",
                "Метод " + ex.getMethod() + " не поддерживается для этого адреса.",
                "Воспользуйтесь кнопками на странице.");
    }

    /** Ошибки бронирования и некорректные данные — 400 */
    @ExceptionHandler({BookingException.class, IllegalArgumentException.class})
    public String handleBadRequest(RuntimeException ex, HttpServletRequest request, Model model,
                                   HttpServletResponse response) {
        log.warn("Некорректный запрос {}: {}", request.getRequestURI(), ex.getMessage());
        return showError(model, response, 400, "Некорректные данные", ex.getMessage(),
                "Исправьте введённые данные и попробуйте ещё раз.");
    }

    /** Конфликт с данными: дубликат или удаление объекта, на который есть ссылки — 409 */
    @ExceptionHandler({ConflictException.class, DataIntegrityViolationException.class})
    public String handleConflict(RuntimeException ex, HttpServletRequest request, Model model,
                                 HttpServletResponse response) {
        log.warn("Конфликт данных на {}: {}", request.getRequestURI(), ex.getClass().getSimpleName());
        String message = ex instanceof ConflictException
                ? ex.getMessage()
                : "Операция нарушает целостность данных: объект связан с другими записями.";
        return showError(model, response, 409, "Конфликт данных", message,
                "Сначала удалите или измените связанные записи.");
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

    /** HTML-страница ошибки для сайта или JSON (ApiError) для адресов /api/** */
    private ModelAndView errorView(HttpServletRequest request, HttpServletResponse response, int status,
                                   String title, String message, String hint) {
        response.setStatus(status);
        if (request.getRequestURI().startsWith(request.getContextPath() + "/api/")) {
            JacksonJsonView json = new JacksonJsonView();
            json.setExtractValueFromSingleKeyModel(true);
            return new ModelAndView(json, "error", ApiError.of(status, title, message, request.getRequestURI()));
        }
        ModelAndView mav = new ModelAndView("error");
        mav.addObject("status", status);
        mav.addObject("title", title);
        mav.addObject("message", message);
        mav.addObject("hint", hint);
        return mav;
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
