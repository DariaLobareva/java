package com.example.restaurant.client.api;

import java.util.List;
import java.util.Map;

/**
 * Ошибка при обращении к серверу: сервер ответил ошибкой (status > 0)
 * или сервер недоступен (status == 0). Сообщение понятно пользователю.
 */
public class ApiException extends RuntimeException {

    private final int status;
    private final Map<String, String> fieldErrors;

    public ApiException(int status, String message, Map<String, String> fieldErrors) {
        super(message);
        this.status = status;
        this.fieldErrors = fieldErrors == null ? Map.of() : Map.copyOf(fieldErrors);
    }

    public ApiException(String message, Throwable cause) {
        super(message, cause);
        this.status = 0;
        this.fieldErrors = Map.of();
    }

    public int getStatus() {
        return status;
    }

    public Map<String, String> getFieldErrors() {
        return fieldErrors;
    }

    public boolean isUnauthorized() {
        return status == 401;
    }

    public boolean isServerUnavailable() {
        return status == 0;
    }

    /** Полный текст для окна ошибки: сообщение и ошибки по полям */
    public String details() {
        if (fieldErrors.isEmpty()) {
            return getMessage();
        }
        List<String> lines = fieldErrors.values().stream().map(m -> "• " + m).sorted().toList();
        return getMessage() + ":\n" + String.join("\n", lines);
    }
}
