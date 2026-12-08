package com.example.restaurant.logging;

import lombok.extern.slf4j.Slf4j;
import org.springframework.context.event.EventListener;
import org.springframework.security.authentication.event.AbstractAuthenticationFailureEvent;
import org.springframework.security.authentication.event.AuthenticationSuccessEvent;
import org.springframework.stereotype.Component;

/**
 * Логирует входы в систему по событиям Spring Security.
 * Пишется только логин и тип ошибки — пароль (credentials) никогда не попадает в лог.
 */
@Slf4j
@Component
public class AuthenticationEventLogger {

    /** Успешная аутентификация HTTP Basic (клиент передаёт логин и пароль в каждом запросе) */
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
