package com.example.restaurant.logging;

import lombok.extern.slf4j.Slf4j;
import org.springframework.context.event.EventListener;
import org.springframework.security.authentication.event.AbstractAuthenticationFailureEvent;
import org.springframework.security.authentication.event.AuthenticationSuccessEvent;
import org.springframework.security.authentication.event.InteractiveAuthenticationSuccessEvent;
import org.springframework.stereotype.Component;

/**
 * Логирует входы в систему по событиям Spring Security.
 * Пишется только логин и тип ошибки — пароль (credentials) никогда не попадает в лог.
 */
@Slf4j
@Component
public class AuthenticationEventLogger {

    /** Вход через форму на сайте */
    @EventListener
    public void onInteractiveSuccess(InteractiveAuthenticationSuccessEvent event) {
        log.info("Успешный вход пользователя '{}' через форму", event.getAuthentication().getName());
    }

    /** Любая успешная аутентификация, в том числе HTTP Basic в REST API (на каждый запрос) */
    @EventListener
    public void onSuccess(AuthenticationSuccessEvent event) {
        log.debug("Успешная аутентификация пользователя '{}'", event.getAuthentication().getName());
    }

    @EventListener
    public void onFailure(AbstractAuthenticationFailureEvent event) {
        log.warn("Неудачная попытка входа: логин '{}', причина: {}",
                event.getAuthentication().getName(), event.getException().getClass().getSimpleName());
    }
}
