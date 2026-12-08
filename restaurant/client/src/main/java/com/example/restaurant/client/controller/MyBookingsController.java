package com.example.restaurant.client.controller;

import com.example.restaurant.client.api.Session;
import com.example.restaurant.client.controller.dialog.ReviewDialog;
import com.example.restaurant.client.model.Booking;
import com.example.restaurant.client.model.Item;
import com.example.restaurant.client.util.Dialogs;
import com.example.restaurant.client.util.Format;
import com.example.restaurant.client.util.Fx;
import com.example.restaurant.client.util.Tables;
import javafx.fxml.FXML;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TableView;

import java.util.List;

import static com.example.restaurant.client.util.Tables.column;

public class MyBookingsController implements Refreshable {

    private static final Item ALL = new Item(null, "Все");

    @FXML
    private ComboBox<Item> statusBox;
    @FXML
    private TableView<Booking> table;
    @FXML
    private Label countLabel;

    @FXML
    private void initialize() {
        statusBox.getItems().setAll(ALL);
        statusBox.getItems().addAll(Session.reference().statuses());
        statusBox.getSelectionModel().selectFirst();
        statusBox.setOnAction(e -> refresh());

        table.getColumns().setAll(List.of(
                column("Ресторан", Booking::restaurantName, 150),
                column("Дата", Booking::bookingDate, Format::date, 90),
                column("Время", Booking::time, 100),
                column("Столик", Booking::tableNumber, 60),
                column("Зона", Booking::zone, 120),
                column("Гостей", Booking::guestsCount, 60),
                column("Статус", Booking::statusTitle, 110),
                column("Создана", Booking::createdAt, Format::dateTime, 120),
                column("Комментарий / причина отказа", b -> b.rejectReason() != null
                        ? "Отказ: " + b.rejectReason() : b.comment(), 220)));
        Tables.placeholder(table, "Бронирований нет");
    }

    @Override
    public void refresh() {
        String status = statusBox.getValue() == null ? null : statusBox.getValue().code();
        Fx.async("Не удалось загрузить бронирования", () -> Session.api().myBookings(status), list -> {
            table.getItems().setAll(list);
            countLabel.setText("Бронирований: " + list.size());
            Tables.placeholder(table, status == null
                    ? "У вас пока нет бронирований. Выберите ресторан на вкладке «Рестораны»."
                    : "Бронирований в статусе «" + statusBox.getValue().title() + "» нет");
        });
    }

    @FXML
    private void onRefresh() {
        refresh();
    }

    @FXML
    private void onCancel() {
        Booking b = Tables.selected(table, "бронирование");
        if (b == null) {
            return;
        }
        if (!b.canCancel()) {
            Dialogs.warning("Отмена невозможна", "Отменить можно только новую или подтверждённую бронь. "
                    + "Текущий статус: «" + b.statusTitle() + "».");
            return;
        }
        if (Dialogs.confirm("Отмена бронирования", "Отменить бронь в ресторане «" + b.restaurantName() + "» на "
                + Format.date(b.bookingDate()) + ", " + b.time() + "?")) {
            Fx.async("Бронь не отменена", () -> Session.api().cancelBooking(b.id()), cancelled -> {
                Dialogs.info("Бронь отменена", "Бронирование отменено.");
                refresh();
            });
        }
    }

    @FXML
    private void onReview() {
        Booking b = Tables.selected(table, "бронирование");
        if (b == null) {
            return;
        }
        if (!"COMPLETED".equals(b.status())) {
            Dialogs.warning("Отзыв пока нельзя оставить",
                    "Отзыв можно оставить только после визита — когда бронь в статусе «Завершена».");
            return;
        }
        ReviewDialog.open(b).ifPresent(request ->
                Fx.async("Отзыв не сохранён", () -> Session.api().createReview(request),
                        review -> Dialogs.info("Спасибо за отзыв!",
                                "Ваша оценка: " + review.stars() + "\nОтзыв виден в карточке ресторана.")));
    }
}
