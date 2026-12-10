package com.example.restaurant.exception;

import com.example.restaurant.dto.api.ApiError;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.http.HttpMethod;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.ui.ExtendedModelMap;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.servlet.ModelAndView;
import org.springframework.web.servlet.view.json.JacksonJsonView;
import org.springframework.web.servlet.resource.NoResourceFoundException;

import static org.assertj.core.api.Assertions.assertThat;

@ExtendWith(OutputCaptureExtension.class)
class GlobalExceptionHandlerTest {

    private final GlobalExceptionHandler handler = new GlobalExceptionHandler();
    private final MockHttpServletRequest request = new MockHttpServletRequest("GET", "/restaurants/5");
    private final MockHttpServletResponse response = new MockHttpServletResponse();
    private final ExtendedModelMap model = new ExtendedModelMap();

    @Test
    void notFound(CapturedOutput output) {
        String view = handler.handleNotFound(new NotFoundException("Ресторан с id 5 не найден"), request, model, response);
        assertThat(view).isEqualTo("error");
        assertThat(response.getStatus()).isEqualTo(404);
        assertThat(model).containsEntry("status", 404).containsEntry("message", "Ресторан с id 5 не найден");
        assertThat(output).contains("WARN").contains("Ресторан с id 5 не найден");
    }

    @Test
    void noPageIsHtmlForSite() {
        ModelAndView mav = handler.handleNoPage(request, response);
        assertThat(response.getStatus()).isEqualTo(404);
        assertThat(mav.getViewName()).isEqualTo("error");
        assertThat(mav.getModel()).containsEntry("title", "Страница не найдена");
    }

    @Test
    void noPageIsJsonForApi() {
        ModelAndView mav = handler.handleNoPage(new MockHttpServletRequest("GET", "/api/unknown"), response);
        assertThat(response.getStatus()).isEqualTo(404);
        assertThat(mav.getView()).isInstanceOf(JacksonJsonView.class);
        assertThat(mav.getModel().get("error")).isInstanceOf(ApiError.class);
    }

    @Test
    void conflictsAre409WithoutDatabaseDetails() {
        String view = handler.handleConflict(new ConflictException("У ресторана есть столики"), request, model, response);
        assertThat(view).isEqualTo("error");
        assertThat(response.getStatus()).isEqualTo(409);
        assertThat(model).containsEntry("message", "У ресторана есть столики");

        ExtendedModelMap integrityModel = new ExtendedModelMap();
        handler.handleConflict(new org.springframework.dao.DataIntegrityViolationException("fk_constraint"),
                request, integrityModel, response);
        assertThat(response.getStatus()).isEqualTo(409);
        assertThat((String) integrityModel.get("message")).doesNotContain("fk_constraint");
    }

    @Test
    void wrongMethodIs405() {
        var ex = new HttpRequestMethodNotSupportedException("GET");
        ModelAndView mav = handler.handleMethodNotSupported(ex, request, response);
        assertThat(response.getStatus()).isEqualTo(405);
        assertThat(mav.getModel()).containsEntry("status", 405);
    }

    @Test
    void badRequest() {
        handler.handleBadRequest(new BookingException("Столик занят"), request, model, response);
        assertThat(response.getStatus()).isEqualTo(400);
        assertThat(model).containsEntry("message", "Столик занят");
    }

    @Test
    void typeMismatch() {
        var ex = new MethodArgumentTypeMismatchException("abc", Long.class, "id", null, null);
        handler.handleTypeMismatch(ex, request, model, response);
        assertThat(response.getStatus()).isEqualTo(400);
        assertThat(model).containsEntry("title", "Некорректный адрес");
    }

    @Test
    void unexpectedErrorIsLoggedWithStackTrace(CapturedOutput output) {
        handler.handleOther(new IllegalStateException("внутренний сбой"), request, model, response);
        assertThat(response.getStatus()).isEqualTo(500);
        assertThat(model).containsEntry("status", 500);
        assertThat(output).contains("ERROR").contains("java.lang.IllegalStateException: внутренний сбой")
                .contains("\tat ");
    }

    @Test
    void noResourceExceptionTypeExists() {
        // проверяем, что тип исключения из сигнатуры обработчика доступен (Spring 7)
        assertThat(new NoResourceFoundException(HttpMethod.GET, "/x", "x")).isNotNull();
    }
}
