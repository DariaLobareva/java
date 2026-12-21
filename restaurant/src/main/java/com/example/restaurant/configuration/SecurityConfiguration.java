package com.example.restaurant.configuration;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;

// настройки безопасности, тут две цепочки: для api и для сайта
@Configuration
@EnableWebSecurity
public class SecurityConfiguration {
    // для api: логин и пароль в каждом запросе, без сессии
    // csrf тут не нужен, потому что нет cookie
    @Bean
    @Order(1)
    public SecurityFilterChain apiSecurityFilterChain(HttpSecurity http, ApiSecurityHandlers handlers)
            throws Exception {
        http
                .securityMatcher("/api/**")
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers(HttpMethod.POST, "/api/auth/register").permitAll()
                        // админские адреса только для администратора
                        .requestMatchers("/api/admin/**").hasRole("ADMIN")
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

    // для сайта: вход через форму, сессия и защита форм csrf
    @Bean
    @Order(2)
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
                .authorizeHttpRequests(auth -> auth
                        // без входа открыты главная, об авторе, вход, регистрация, картинки и swagger
                        .requestMatchers(HttpMethod.GET, "/", "/about").permitAll()
                        .requestMatchers("/login", "/register", "/css/**", "/js/**", "/images/**", "/favicon.ico", "/error").permitAll()
                        .requestMatchers("/swagger-ui.html", "/swagger-ui/**", "/v3/api-docs", "/v3/api-docs/**").permitAll()
                        .requestMatchers("/actuator/health", "/actuator/health/**").permitAll()
                        // админ-панель и статистика только для администратора
                        .requestMatchers("/admin/**", "/statistics", "/statistics/**").hasRole("ADMIN")
                        .anyRequest().authenticated()
                )
                // своя страница входа, после входа всегда попадаем на список ресторанов
                .formLogin(form -> form
                        .loginPage("/login")
                        .defaultSuccessUrl("/restaurants", true)
                        .failureUrl("/login?error")
                        .permitAll()
                )
                .logout(logout -> logout
                        .logoutSuccessUrl("/")
                        .permitAll()
                );

        return http.build();
    }
}
