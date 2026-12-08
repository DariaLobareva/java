package com.example.restaurant.client.controller;

import com.example.restaurant.client.api.Session;
import com.example.restaurant.client.model.Booking;
import com.example.restaurant.client.model.Item;
import com.example.restaurant.client.model.Restaurant;
import com.example.restaurant.client.util.Dialogs;
import com.example.restaurant.client.util.Format;
import com.example.restaurant.client.util.Fx;
import com.example.restaurant.client.util.Tables;
import javafx.fxml.FXML;
import javafx.scene.control.*;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.Callable;

import static com.example.restaurant.client.util.Tables.column;

/** Обработка бронирований администратором: подтверждение, отказ с причиной, завершение визита */
public class AdminBookingsController implements Refreshable {

    private static final Item ALL = new Item(null, "Все");

    @FXML
    private ComboBox<Restaurant> restaurantBox;
    @FXML
    private ComboBox<Item> statusBox;
    @FXML
    private DatePicker datePicker;
    @FXML
    private TextField guestField;
    @FXML
    private ComboBox<Item> sortBox;
    @FXML
    private ComboBox<Item> dirBox;
    @FXML
    private TableView<Booking> table;
    @FXML
    private Label countLabel;

    @FXML
    private void initialize() {
        statusBox.getItems().setAll(ALL);
        statusBox.getItems().addAll(Session.reference().statuses());
        statusBox.getSelectionModel().selectFirst();
        sortBox.getItems().setAll(new Item("date", "По дате визита"), new Item("created", "По дате заявки"),
                new Item("guests", "По числу гостей"), new Item("guest", "По гостю"),
                new Item("restaurant", "По ресторану"));
        sortBox.getSelectionModel().selectFirst();
        dirBox.getItems().setAll(new Item("desc", "По убыванию"), new Item("asc", "По возрастанию"));
        dirBox.getSelectionModel().selectFirst();
        // пустой элемент списка означает «все рестораны»
        restaurantBox.setCellFactory(list -> new ListCell<>() {
            @Override
            protected void updateItem(Restaurant item, boolean empty) {
                super.updateItem(item, empty);
                setText(empty ? "" : item == null ? "Все рестораны" : item.name());
            }
        });
        restaurantBox.setButtonCell(restaurantBox.getCellFactory().call(null));

        table.getColumns().setAll(List.of(
                column("№", Booking::id, 50),
                column("Ресторан", Booking::restaurantName, 130),
                column("Гость", Booking::guestName, 160),
                column("Логин", Booking::guestLogin, 80),
                column("Дата", Booking::bookingDate, Format::date, 85),
                column("Время", Booking::time, 95),
                column("Столик", Booking::tableNumber, 55),
                column("Гостей", Booking::guestsCount, 55),
                column("Статус", Booking::statusTitle, 105),
                column("Заявка создана", Booking::createdAt, Format::dateTime, 115),
                column("Комментарий / причина отказа", b -> b.rejectReason() != null
                        ? "Отказ: " + b.rejectReason() : b.comment(), 180)));
        Tables.placeholder(table, "Бронирований нет");
    }

    @Override
    public void refresh() {
        // список ресторанов для фильтра
        Fx.async("Не удалось загрузить рестораны", () -> Session.api().restaurants(null, "name", "asc"), list -> {
            Restaurant selected = restaurantBox.getValue();
            restaurantBox.getItems().setAll(list);
            restaurantBox.getItems().addFirst(null);
            restaurantBox.setValue(selected == null ? null
                    : list.stream().filter(r -> r.id().equals(selected.id())).findFirst().orElse(null));
        });
        load();
    }

    private void load() {
        Long restaurantId = restaurantBox.getValue() == null ? null : restaurantBox.getValue().id();
        String status = statusBox.getValue() == null ? null : statusBox.getValue().code();
        LocalDate date = datePicker.getValue();
        String guest = Format.trimToNull(guestField.getText());
        Fx.async("Не удалось загрузить бронирования",
                () -> Session.api().allBookings(restaurantId, status, date, guest,
                        sortBox.getValue().code(), dirBox.getValue().code()),
                list -> {
                    table.getItems().setAll(list);
                    countLabel.setText("Найдено бронирований: " + list.size());
                    Tables.placeholder(table, "Бронирований по заданным условиям нет. Измените фильтры.");
                });
    }

    @FXML
    private void onSearch() {
        load();
    }

    @FXML
    private void onReset() {
        restaurantBox.setValue(null);
        statusBox.getSelectionModel().selectFirst();
        datePicker.setValue(null);
        guestField.clear();
        sortBox.getSelectionModel().selectFirst();
        dirBox.getSelectionModel().selectFirst();
        load();
    }

    @FXML
    private void onConfirm() {
        Booking b = selectedWithStatus("NEW", "Подтвердить можно только новую заявку");
        if (b != null) {
            action("Бронь подтверждена", () -> Session.api().confirmBooking(b.id()));
        }
    }

    @FXML
    private void onReject() {
        Booking b = selectedWithStatus("NEW", "Отклонить можно только новую заявку");
        if (b == null) {
            return;
        }
        TextInputDialog dialog = new TextInputDialog();
        dialog.setTitle("Отказ в бронировании");
        dialog.setHeaderText("Бронь №" + b.id() + ", гость " + b.guestName());
        dialog.setContentText("Причина отказа:");
        Optional<String> reason = dialog.showAndWait();
        if (reason.isEmpty()) {
            return;
        }
        if (reason.get().isBlank()) {
            Dialogs.warning("Не указана причина", "Укажите причину отказа — гость увидит её в своих бронированиях.");
            return;
        }
        action("Бронь отклонена", () -> Session.api().rejectBooking(b.id(), reason.get().trim()));
    }

    @FXML
    private void onComplete() {
        Booking b = selectedWithStatus("CONFIRMED", "Завершить можно только подтверждённую бронь");
        if (b != null && Dialogs.confirm("Визит состоялся",
                "Отметить визит гостя " + b.guestName() + " как состоявшийся? После этого гость сможет оставить отзыв.")) {
            action("Визит завершён", () -> Session.api().completeBooking(b.id()));
        }
    }

    private Booking selectedWithStatus(String status, String message) {
        Booking b = Tables.selected(table, "бронирование");
        if (b != null && !status.equals(b.status())) {
            Dialogs.warning("Действие недоступно", message + ". Текущий статус: «" + b.statusTitle() + "».");
            return null;
        }
        return b;
    }

    private void action(String done, Callable<Booking> call) {
        Fx.async("Действие не выполнено", call, booking -> {
            Dialogs.info(done, "Бронь №" + booking.id() + ": статус «" + booking.statusTitle() + "».");
            load();
        });
    }
}
