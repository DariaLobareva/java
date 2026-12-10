package com.example.restaurant.configuration;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;

/**
 * Настройка безопасности. Без входа доступны только главная страница, «Об авторе», вход и
 * регистрация; все функции системы (рестораны, бронирование, профиль, отзывы, администрирование)
 * открываются только после авторизации (требование методических указаний).
 */
@Configuration
@EnableWebSecurity
public class SecurityConfiguration {

    /**
     * REST API (/api/**): HTTP Basic, без сессий и без CSRF (клиент — не браузерная форма).
     * Ошибки 401/403 возвращаются в JSON.
     */
    @Bean
    @Order(1)
    public SecurityFilterChain apiSecurityFilterChain(HttpSecurity http, ApiSecurityHandlers handlers)
            throws Exception {
        http
                .securityMatcher("/api/**")
                .authorizeHttpRequests(auth -> auth
                        // регистрация нового пользователя — до входа
                        .requestMatchers(HttpMethod.POST, "/api/auth/register").permitAll()
                        // функции администратора
                        .requestMatchers("/api/admin/**").hasRole("ADMIN")
                        // всё остальное — только после входа
                        .anyRequest().authenticated()
                )
                .httpBasic(basic -> basic.authenticationEntryPoint(handlers))
                .exceptionHandling(ex -> ex
                        .authenticationEntryPoint(handlers)
                        .accessDeniedHandler(handlers))
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .csrf(csrf -> csrf.disable());

        return http.build();
    }

    /** Сайт (HTML-страницы): вход через форму, CSRF включён */
    @Bean
    @Order(2)
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
                .authorizeHttpRequests(auth -> auth
                        // без входа: главная страница, «Об авторе», вход, регистрация, оформление, страница ошибки
                        .requestMatchers(HttpMethod.GET, "/", "/about").permitAll()
                        .requestMatchers("/login", "/register", "/css/**", "/js/**", "/images/**", "/error").permitAll()
                        // документация API и проверка состояния приложения
                        .requestMatchers("/swagger-ui.html", "/swagger-ui/**", "/v3/api-docs", "/v3/api-docs/**").permitAll()
                        .requestMatchers("/actuator/health", "/actuator/health/**").permitAll()
                        // только администратор
                        .requestMatchers("/admin/**", "/statistics", "/statistics/**").hasRole("ADMIN")
                        // все функции системы — только после входа
                        .anyRequest().authenticated()
                )
                // вход через свою страницу /login
                .formLogin(form -> form
                        .loginPage("/login")
                        .defaultSuccessUrl("/restaurants", false)
                        .failureUrl("/login?error")
                        .permitAll()
                )
                // выход
                .logout(logout -> logout
                        .logoutSuccessUrl("/")
                        .permitAll()
                );

        return http.build();
    }
}
