package com.example.restaurant.configuration;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;

/**
 * Безопасность серверной части.
 * Клиент — настольное приложение JavaFX, оно обращается к REST API по HTTP Basic.
 * Без входа доступны только регистрация, документация API, проверка состояния и картинки:
 * все функции системы требуют авторизации (требование методических указаний).
 */
@Configuration
@EnableWebSecurity
public class SecurityConfiguration {

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http, ApiSecurityHandlers handlers)
            throws Exception {
        http
                .authorizeHttpRequests(auth -> auth
                        // регистрация нового пользователя — до входа
                        .requestMatchers(HttpMethod.POST, "/api/auth/register").permitAll()
                        // документация API, проверка состояния, фотографии ресторанов, страница ошибки
                        .requestMatchers("/swagger-ui.html", "/swagger-ui/**", "/v3/api-docs", "/v3/api-docs/**").permitAll()
                        .requestMatchers("/actuator/health", "/actuator/health/**").permitAll()
                        .requestMatchers(HttpMethod.GET, "/images/**").permitAll()
                        .requestMatchers("/error").permitAll()
                        // функции администратора
                        .requestMatchers("/api/admin/**").hasRole("ADMIN")
                        // всё остальное — только после входа
                        .anyRequest().authenticated()
                )
                .httpBasic(basic -> basic.authenticationEntryPoint(handlers))
                .exceptionHandling(ex -> ex
                        .authenticationEntryPoint(handlers)
                        .accessDeniedHandler(handlers))
                // клиент передаёт логин и пароль в каждом запросе, сессии не нужны
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                // CSRF защищает браузерные формы; у настольного клиента нет cookie-сессии
                .csrf(csrf -> csrf.disable());
        return http.build();
    }
}
