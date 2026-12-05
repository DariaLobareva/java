package com.example.restaurant.logging;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.authentication.event.AuthenticationFailureBadCredentialsEvent;
import org.springframework.security.authentication.event.AuthenticationSuccessEvent;
import org.springframework.security.authentication.event.InteractiveAuthenticationSuccessEvent;
import org.springframework.security.core.authority.AuthorityUtils;

import static org.assertj.core.api.Assertions.assertThat;

@ExtendWith(OutputCaptureExtension.class)
class AuthenticationEventLoggerTest {

    private final AuthenticationEventLogger logger = new AuthenticationEventLogger();

    @Test
    void logsSuccessfulFormLogin(CapturedOutput output) {
        var auth = UsernamePasswordAuthenticationToken.authenticated("admin", "secret-pass",
                AuthorityUtils.createAuthorityList("ROLE_ADMIN"));
        logger.onInteractiveSuccess(new InteractiveAuthenticationSuccessEvent(auth, getClass()));
        logger.onSuccess(new AuthenticationSuccessEvent(auth));

        assertThat(output).contains("Успешный вход пользователя 'admin'").doesNotContain("secret-pass");
    }

    @Test
    void logsFailedLoginWithoutPassword(CapturedOutput output) {
        var auth = UsernamePasswordAuthenticationToken.unauthenticated("guest", "wrong-pass");
        logger.onFailure(new AuthenticationFailureBadCredentialsEvent(auth, new BadCredentialsException("bad")));

        assertThat(output).contains("Неудачная попытка входа: логин 'guest'")
                .contains("BadCredentialsException")
                .doesNotContain("wrong-pass");
    }
}
