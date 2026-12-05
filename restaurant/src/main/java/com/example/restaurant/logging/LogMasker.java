package com.example.restaurant.logging;

/**
 * Маскирование персональных данных перед записью в лог.
 * Телефон и email никогда не пишутся целиком.
 */
public final class LogMasker {

    private static final String HIDDEN = "***";

    private LogMasker() {
    }

    /** «+7 (999) 123-45-67» → «***67». Пустое значение → «-». */
    public static String phone(String phone) {
        if (phone == null || phone.isBlank()) {
            return "-";
        }
        String digits = phone.replaceAll("\\D", "");
        if (digits.length() <= 2) {
            return HIDDEN;
        }
        return HIDDEN + digits.substring(digits.length() - 2);
    }

    /** «ivan@mail.ru» → «i***@mail.ru». Пустое значение → «-». */
    public static String email(String email) {
        if (email == null || email.isBlank()) {
            return "-";
        }
        int at = email.indexOf('@');
        if (at <= 0) {
            return HIDDEN;
        }
        return email.charAt(0) + HIDDEN + email.substring(at);
    }
}
