package com.example.restaurant.logging;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class LogMaskerTest {

    @Test
    void masksPhone() {
        assertThat(LogMasker.phone("+7 (999) 123-45-67")).isEqualTo("***67");
        assertThat(LogMasker.phone("12")).isEqualTo("***");
        assertThat(LogMasker.phone(null)).isEqualTo("-");
        assertThat(LogMasker.phone("  ")).isEqualTo("-");
    }

    @Test
    void masksEmail() {
        assertThat(LogMasker.email("ivan@mail.ru")).isEqualTo("i***@mail.ru");
        assertThat(LogMasker.email("@mail.ru")).isEqualTo("***");
        assertThat(LogMasker.email("no-at-sign")).isEqualTo("***");
        assertThat(LogMasker.email(null)).isEqualTo("-");
        assertThat(LogMasker.email("")).isEqualTo("-");
    }
}
