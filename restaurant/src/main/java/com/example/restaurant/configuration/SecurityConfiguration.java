package com.example.restaurant.configuration;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.web.SecurityFilterChain;

@Configuration
@EnableWebSecurity
public class SecurityConfiguration {

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
                .authorizeHttpRequests(auth -> auth
                        // доступно всем без входа: главная, рестораны, «Об авторе», вход, регистрация
                        .requestMatchers(HttpMethod.GET, "/", "/restaurants", "/restaurants/*", "/about").permitAll()
                        .requestMatchers("/login", "/register", "/css/**", "/js/**", "/images/**", "/error").permitAll()
                        // только администратор
                        .requestMatchers("/admin/**", "/statistics/**").hasRole("ADMIN")
                        // всё остальное (бронирование, профиль, отзывы) — только после входа
                        .anyRequest().authenticated()
                )
                // вход через форму (пока стандартная страница Spring)
                .formLogin(Customizer.withDefaults())
                // выход
                .logout(logout -> logout
                        .logoutSuccessUrl("/")
                        .permitAll()
                );

        return http.build();
    }
}