package com.example.restaurant.dto;

import jakarta.validation.constraints.*;
import lombok.Data;
import org.springframework.format.annotation.DateTimeFormat;

import java.time.LocalDate;
import java.time.LocalTime;

// данные формы бронирования, аннотации над полями проверяют ввод
@Data
public class BookingForm {
    @NotNull(message = "Выберите столик")
    private Long tableId;

    @NotNull(message = "Укажите дату")
    @FutureOrPresent(message = "Дата не может быть в прошлом")
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate bookingDate;

    @NotNull(message = "Укажите время начала")
    @DateTimeFormat(pattern = "HH:mm")
    private LocalTime startTime;

    @NotNull(message = "Укажите время окончания")
    @DateTimeFormat(pattern = "HH:mm")
    private LocalTime endTime;

    @NotNull(message = "Укажите количество гостей")
    @Min(value = 1, message = "Минимум 1 гость")
    @Max(value = 20, message = "Максимум 20 гостей")
    private Integer guestsCount;

    @Size(max = 255, message = "Комментарий не должен быть длиннее 255 символов")
    private String comment;
}
