package com.example.restaurant.configuration;

import com.example.restaurant.dto.api.ApiError;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.MediaType;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.security.web.access.AccessDeniedHandler;
import org.springframework.stereotype.Component;
import tools.jackson.databind.json.JsonMapper;

import java.io.IOException;
import java.nio.charset.StandardCharsets;

/**
 * Ответы 401 и 403 для REST API в JSON (вместо редиректа на страницу входа).
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class ApiSecurityHandlers implements AuthenticationEntryPoint, AccessDeniedHandler {

    private final JsonMapper jsonMapper;

    /** 401: не передан или неверен логин/пароль */
    @Override
    public void commence(HttpServletRequest request, HttpServletResponse response,
                         AuthenticationException authException) throws IOException {
        log.warn("API 401 на {}: {}", request.getRequestURI(), authException.getClass().getSimpleName());
        response.setHeader("WWW-Authenticate", "Basic realm=\"restaurant-api\"");
        write(response, ApiError.of(401, "Нужна авторизация",
                "Укажите логин и пароль (HTTP Basic)", request.getRequestURI()));
    }

    /** 403: пользователь вошёл, но у него нет нужной роли */
    @Override
    public void handle(HttpServletRequest request, HttpServletResponse response,
                       AccessDeniedException accessDeniedException) throws IOException {
        log.warn("API 403 на {}: пользователь '{}' без нужной роли", request.getRequestURI(),
                request.getRemoteUser());
        write(response, ApiError.of(403, "Доступ запрещён",
                "Недостаточно прав для этого действия", request.getRequestURI()));
    }

    private void write(HttpServletResponse response, ApiError error) throws IOException {
        response.setStatus(error.status());
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.setCharacterEncoding(StandardCharsets.UTF_8.name());
        jsonMapper.writeValue(response.getOutputStream(), error);
    }
}
