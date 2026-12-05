package com.example.restaurant.logging;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.List;

/**
 * Логирует каждый HTTP-запрос: метод, адрес, статус ответа и время выполнения.
 * Стоит раньше фильтров Spring Security, поэтому видны и запросы, отклонённые защитой (401/403/302).
 * Строка запроса (?search=...) не пишется — в ней могут быть персональные данные.
 * Статика (/css, /js, /images, favicon) не логируется.
 */
@Slf4j
@Component
@Order(Ordered.HIGHEST_PRECEDENCE + 10)
public class RequestLoggingFilter extends OncePerRequestFilter {

    private static final List<String> STATIC_PREFIXES = List.of("/css/", "/js/", "/images/", "/favicon");

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        String path = request.getRequestURI().substring(request.getContextPath().length());
        return STATIC_PREFIXES.stream().anyMatch(path::startsWith);
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
                                    FilterChain chain) throws ServletException, IOException {
        long start = System.nanoTime();
        try {
            chain.doFilter(request, response);
        } finally {
            long millis = (System.nanoTime() - start) / 1_000_000;
            log.info("HTTP {} {} -> {} ({} мс)", request.getMethod(), request.getRequestURI(),
                    response.getStatus(), millis);
        }
    }
}
