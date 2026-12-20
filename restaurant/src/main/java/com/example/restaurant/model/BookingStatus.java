package com.example.restaurant.model;

// статусы брони, в базе хранится английское название, на сайте показываем русское
public enum BookingStatus {
    NEW("Новая"),
    CONFIRMED("Подтверждена"),
    REJECTED("Отклонена"),
    CANCELLED("Отменена"),
    COMPLETED("Завершена");

    private final String title;

    BookingStatus(String title) {
        this.title = title;
    }

    public String getTitle() {
        return title;
    }
}
