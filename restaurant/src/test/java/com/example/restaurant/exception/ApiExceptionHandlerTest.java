package com.example.restaurant.exception;

import com.example.restaurant.dto.api.ApiError;
import org.junit.jupiter.api.Test;
import org.springframework.core.MethodParameter;
import org.springframework.http.HttpInputMessage;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.validation.BeanPropertyBindingResult;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;

class ApiExceptionHandlerTest {

    private final ApiExceptionHandler handler = new ApiExceptionHandler();
    private final MockHttpServletRequest request = new MockHttpServletRequest("POST", "/api/bookings");

    @Test
    void notFoundAndBadRequest() {
        ResponseEntity<ApiError> nf = handler.notFound(new NotFoundException("нет"), request);
        assertThat(nf.getStatusCode().value()).isEqualTo(404);
        assertThat(nf.getBody().message()).isEqualTo("нет");
        assertThat(nf.getBody().path()).isEqualTo("/api/bookings");

        assertThat(handler.badRequest(new BookingException("занят"), request).getStatusCode().value()).isEqualTo(400);
        assertThat(handler.badRequest(new IllegalArgumentException("x"), request).getBody().message()).isEqualTo("x");
    }

    @Test
    void validationErrorsAreReturnedPerField() throws Exception {
        BeanPropertyBindingResult result = new BeanPropertyBindingResult(new Object(), "request");
        result.rejectValue(null, "x"); // глобальная ошибка — не попадает в поля
        result.addError(new org.springframework.validation.FieldError("request", "tableId", "Выберите столик"));
        result.addError(new org.springframework.validation.FieldError("request", "tableId", "второе сообщение"));
        MethodParameter parameter = new MethodParameter(getClass().getDeclaredMethod("dummy", String.class), 0);

        ResponseEntity<ApiError> response = handler.validation(new MethodArgumentNotValidException(parameter, result), request);

        assertThat(response.getStatusCode().value()).isEqualTo(400);
        assertThat(response.getBody().fieldErrors()).containsExactly(
                org.assertj.core.api.Assertions.entry("tableId", "Выберите столик"));
    }

    @SuppressWarnings("unused")
    private void dummy(String value) {
    }

    @Test
    void malformedRequests() {
        var mismatch = new MethodArgumentTypeMismatchException("abc", Long.class, "id", null, null);
        assertThat(handler.malformed(mismatch, request).getBody().message()).contains("«id»");

        var missing = new MissingServletRequestParameterException("date", "LocalDate");
        assertThat(handler.malformed(missing, request).getBody().message()).contains("«date»");

        var unreadable = new HttpMessageNotReadableException("bad", mock(HttpInputMessage.class));
        assertThat(handler.malformed(unreadable, request).getBody().message()).contains("JSON");
    }

    @Test
    void conflictsAndUnknownAddress() {
        assertThat(handler.conflict(new ConflictException("есть столики"), request).getStatusCode().value())
                .isEqualTo(409);
        ResponseEntity<ApiError> integrity = handler.integrity(
                new org.springframework.dao.DataIntegrityViolationException("fk_constraint"), request);
        assertThat(integrity.getStatusCode().value()).isEqualTo(409);
        assertThat(integrity.getBody().message()).doesNotContain("fk_constraint");
        ResponseEntity<ApiError> noPage = handler.noResource(new org.springframework.web.servlet.resource
                .NoResourceFoundException(org.springframework.http.HttpMethod.GET, "/x", "x"), request);
        assertThat(noPage.getStatusCode().value()).isEqualTo(404);
    }

    @Test
    void otherStatuses() {
        assertThat(handler.methodNotAllowed(new HttpRequestMethodNotSupportedException("DELETE"), request)
                .getStatusCode().value()).isEqualTo(405);
        assertThat(handler.forbidden(new AccessDeniedException("no"), request).getStatusCode().value()).isEqualTo(403);
        ResponseEntity<ApiError> error = handler.other(new IllegalStateException("boom"), request);
        assertThat(error.getStatusCode().value()).isEqualTo(500);
        assertThat(error.getBody().message()).doesNotContain("boom");
    }
}
