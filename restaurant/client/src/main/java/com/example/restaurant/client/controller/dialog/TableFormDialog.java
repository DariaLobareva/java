package com.example.restaurant.client.controller.dialog;

import com.example.restaurant.client.model.Item;
import com.example.restaurant.client.model.Restaurant;
import com.example.restaurant.client.model.TableInfo;
import com.example.restaurant.client.model.TableRequest;
import com.example.restaurant.client.util.Format;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ComboBox;
import javafx.scene.control.TextField;

import java.util.List;
import java.util.Optional;

/** Добавление и изменение столика (администратор) */
public final class TableFormDialog extends FormDialog<TableRequest> {

    private final TextField number = new TextField();
    private final TextField seats = new TextField();
    private final ComboBox<Item> zone = new ComboBox<>();
    private final CheckBox active = new CheckBox("Доступен для бронирования");
    private final Restaurant restaurant;

    private TableFormDialog(Restaurant r, TableInfo t, List<Item> zones) {
        super(t == null ? "Новый столик" : "Изменение столика", "Ресторан «" + r.name() + "»", "Сохранить");
        this.restaurant = r;
        zone.getItems().setAll(zones);
        zone.setMaxWidth(Double.MAX_VALUE);
        number.setPromptText("например, 7");
        seats.setPromptText("от 1 до 20");
        active.setSelected(true);
        addRow("Номер столика *", number);
        addRow("Количество мест *", seats);
        addRow("Зона *", zone);
        addRow("", active);
        if (t != null) {
            number.setText(String.valueOf(t.number()));
            seats.setText(String.valueOf(t.seats()));
            zone.setValue(zones.stream().filter(z -> z.code().equals(t.zone())).findFirst().orElse(null));
            active.setSelected(Boolean.TRUE.equals(t.active()));
        }
    }

    public static Optional<TableRequest> open(Restaurant restaurant, TableInfo table, List<Item> zones) {
        TableFormDialog d = new TableFormDialog(restaurant, table, zones);
        return d.showAndWait(d::build);
    }

    private TableRequest build() {
        int n = Format.parseInt(number.getText(), "Номер столика");
        int s = Format.parseInt(seats.getText(), "Количество мест");
        if (n < 1) {
            throw new IllegalArgumentException("Номер столика должен быть положительным числом");
        }
        if (s < 1 || s > 20) {
            throw new IllegalArgumentException("Количество мест — от 1 до 20");
        }
        if (zone.getValue() == null) {
            throw new IllegalArgumentException("Выберите зону");
        }
        return new TableRequest(restaurant.id(), n, s, zone.getValue().code(), active.isSelected());
    }
}
