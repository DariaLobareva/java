package com.example.restaurant.logging;

public final class LogMasker {
    private static final String HIDDEN = "***";

    private LogMasker() {
    }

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
