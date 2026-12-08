package com.example.restaurant.client.util;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;

/** Форматы дат и чисел для отображения в таблицах */
public final class Format {

    public static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("dd.MM.yyyy");
    public static final DateTimeFormatter DATE_TIME = DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm");
    public static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("HH:mm");

    private Format() {
    }

    public static String date(LocalDate date) {
        return date == null ? "" : DATE.format(date);
    }

    public static String dateTime(LocalDateTime dateTime) {
        return dateTime == null ? "" : DATE_TIME.format(dateTime);
    }

    public static String time(LocalTime time) {
        return time == null ? "" : TIME.format(time);
    }

    public static String rating(Double rating) {
        return rating == null || rating == 0 ? "нет отзывов" : String.format("%.1f ★", rating);
    }

    /** Пустая строка → null (для необязательных полей) */
    public static String trimToNull(String s) {
        return s == null || s.isBlank() ? null : s.trim();
    }

    /** Разбор времени ЧЧ:ММ; пустая строка — null */
    public static LocalTime parseTime(String text, String field) {
        String t = trimToNull(text);
        if (t == null) {
            return null;
        }
        try {
            return LocalTime.parse(t.length() == 4 ? "0" + t : t, TIME);
        } catch (Exception e) {
            throw new IllegalArgumentException("Поле «" + field + "»: время нужно указать в формате ЧЧ:ММ, например 10:00");
        }
    }

    /** Разбор целого числа с понятной ошибкой */
    public static int parseInt(String text, String field) {
        String t = trimToNull(text);
        if (t == null) {
            throw new IllegalArgumentException("Заполните поле «" + field + "»");
        }
        try {
            return Integer.parseInt(t);
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("Поле «" + field + "» должно быть целым числом");
        }
    }
}
