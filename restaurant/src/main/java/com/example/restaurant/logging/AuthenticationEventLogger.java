package com.example.restaurant.logging;

import lombok.extern.slf4j.Slf4j;
import org.springframework.context.event.EventListener;
import org.springframework.security.authentication.event.AbstractAuthenticationFailureEvent;
import org.springframework.security.authentication.event.AuthenticationSuccessEvent;
import org.springframework.security.authentication.event.InteractiveAuthenticationSuccessEvent;
import org.springframework.stereotype.Component;

// пишет в лог успешные входы и неудачные попытки
@Slf4j
@Component
public class AuthenticationEventLogger {
    @EventListener
    public void onInteractiveSuccess(InteractiveAuthenticationSuccessEvent event) {
        log.info("Успешный вход пользователя '{}' через форму", event.getAuthentication().getName());
    }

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
