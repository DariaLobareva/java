package com.example.restaurant.client.util;

import org.junit.jupiter.api.Test;

import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class ValidationTest {

    @Test
    void registrationRules() {
        List<String> errors = new ArrayList<>();
        Validation.login("ab", errors);
        Validation.login("Иван", errors);
        Validation.login("", errors);
        Validation.password("123", "123", errors);
        Validation.password("secret1", "secret2", errors);
        Validation.phone("abc", errors);
        Validation.email("no-at-sign", errors);
        Validation.required(" ", "ФИО", errors);
        assertEquals(8, errors.size());
        assertTrue(Validation.join(errors).startsWith("• "));

        List<String> ok = new ArrayList<>();
        Validation.login("ivan_1", ok);
        Validation.password("secret1", "secret1", ok);
        Validation.phone("+7 (999) 123-45-67", ok);
        Validation.phone("", ok);
        Validation.email("ivan@mail.ru", ok);
        Validation.email(null, ok);
        Validation.required("Иван", "ФИО", ok);
        assertTrue(ok.isEmpty());
    }

    @Test
    void parsingWithFriendlyMessages() {
        assertEquals(LocalTime.of(9, 30), Format.parseTime("9:30", "Открытие"));
        assertEquals(LocalTime.of(23, 0), Format.parseTime("23:00", "Закрытие"));
        assertNull(Format.parseTime("  ", "Открытие"));
        IllegalArgumentException e = assertThrows(IllegalArgumentException.class,
                () -> Format.parseTime("25:99", "Открытие"));
        assertTrue(e.getMessage().contains("ЧЧ:ММ"));

        assertEquals(7, Format.parseInt(" 7 ", "Номер"));
        assertThrows(IllegalArgumentException.class, () -> Format.parseInt("семь", "Номер"));
        assertThrows(IllegalArgumentException.class, () -> Format.parseInt("", "Номер"));
        assertEquals("нет отзывов", Format.rating(0.0));
        assertEquals("4,5 ★".replace(',', java.text.DecimalFormatSymbols.getInstance().getDecimalSeparator()),
                Format.rating(4.5));
    }
}
