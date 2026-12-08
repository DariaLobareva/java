package com.example.restaurant.client.controller;

import com.example.restaurant.client.api.Session;
import com.example.restaurant.client.controller.dialog.TableFormDialog;
import com.example.restaurant.client.model.Item;
import com.example.restaurant.client.model.Restaurant;
import com.example.restaurant.client.model.TableInfo;
import com.example.restaurant.client.util.Dialogs;
import com.example.restaurant.client.util.Fx;
import com.example.restaurant.client.util.Tables;
import javafx.fxml.FXML;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TableView;

import java.util.ArrayList;
import java.util.List;

import static com.example.restaurant.client.util.Tables.column;

public class TablesController implements Refreshable {

    private static final Item ALL_ZONES = new Item(null, "Все зоны");

    @FXML
    private ComboBox<Restaurant> restaurantBox;
    @FXML
    private ComboBox<Item> zoneBox;
    @FXML
    private TableView<TableInfo> table;
    @FXML
    private Label countLabel;

    private List<TableInfo> all = new ArrayList<>();

    @FXML
    private void initialize() {
        zoneBox.getItems().setAll(ALL_ZONES);
        zoneBox.getItems().addAll(Session.reference().zones());
        zoneBox.getSelectionModel().selectFirst();
        zoneBox.setOnAction(e -> applyFilter());
        restaurantBox.setOnAction(e -> loadTables());
        restaurantBox.setPromptText("Выберите ресторан");

        table.getColumns().setAll(List.of(
                column("Номер", TableInfo::number, 80),
                column("Мест", TableInfo::seats, 80),
                column("Зона", TableInfo::zoneTitle, 180),
                column("Доступен для бронирования", TableInfo::active, a -> a ? "да" : "нет", 200)));
        Tables.placeholder(table, "Выберите ресторан");
        Tables.onDoubleClick(table, t -> onEdit());
    }

    @Override
    public void refresh() {
        Fx.async("Не удалось загрузить рестораны", () -> Session.api().restaurants(null, "name", "asc"), list -> {
            Restaurant selected = restaurantBox.getValue();
            restaurantBox.getItems().setAll(list);
            Restaurant keep = selected == null ? null
                    : list.stream().filter(r -> r.id().equals(selected.id())).findFirst().orElse(null);
            if (keep == null && !list.isEmpty()) {
                keep = list.getFirst();
            }
            restaurantBox.setValue(keep);
            loadTables();
        });
    }

    private void loadTables() {
        Restaurant r = restaurantBox.getValue();
        if (r == null) {
            all = new ArrayList<>();
            applyFilter();
            return;
        }
        Fx.async("Не удалось загрузить столики", () -> Session.api().tables(r.id()), list -> {
            all = list;
            applyFilter();
        });
    }

    private void applyFilter() {
        String zone = zoneBox.getValue() == null ? null : zoneBox.getValue().code();
        List<TableInfo> shown = all.stream().filter(t -> zone == null || zone.equals(t.zone())).toList();
        table.getItems().setAll(shown);
        countLabel.setText("Столиков: " + shown.size() + ", мест: "
                + shown.stream().mapToInt(TableInfo::seats).sum());
        Tables.placeholder(table, restaurantBox.getValue() == null ? "Выберите ресторан"
                : "В этом ресторане нет столиков" + (zone == null ? "" : " в выбранной зоне"));
    }

    @FXML
    private void onAdd() {
        Restaurant r = restaurantBox.getValue();
        if (r == null) {
            Dialogs.warning("Не выбран ресторан", "Выберите ресторан, в который нужно добавить столик.");
            return;
        }
        TableFormDialog.open(r, null, Session.reference().zones()).ifPresent(request ->
                Fx.async("Столик не добавлен", () -> Session.api().createTable(request), saved -> {
                    Dialogs.info("Столик добавлен", "Столик №" + saved.number() + " сохранён.");
                    loadTables();
                }));
    }

    @FXML
    private void onEdit() {
        Restaurant r = restaurantBox.getValue();
        TableInfo t = Tables.selected(table, "столик");
        if (r == null || t == null) {
            return;
        }
        TableFormDialog.open(r, t, Session.reference().zones()).ifPresent(request ->
                Fx.async("Столик не сохранён", () -> Session.api().updateTable(t.id(), request), saved -> {
                    Dialogs.info("Изменения сохранены", "Столик №" + saved.number() + " изменён.");
                    loadTables();
                }));
    }

    @FXML
    private void onDelete() {
        TableInfo t = Tables.selected(table, "столик");
        if (t != null && Dialogs.confirm("Удаление столика", "Удалить столик №" + t.number() + "?")) {
            Fx.async("Столик не удалён", () -> {
                Session.api().deleteTable(t.id());
                return null;
            }, ignored -> {
                Dialogs.info("Столик удалён", "Столик №" + t.number() + " удалён.");
                loadTables();
            });
        }
    }
}
