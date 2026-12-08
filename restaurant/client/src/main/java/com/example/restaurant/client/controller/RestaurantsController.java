package com.example.restaurant.client.controller;

import com.example.restaurant.client.api.Session;
import com.example.restaurant.client.controller.dialog.BookingDialog;
import com.example.restaurant.client.controller.dialog.RestaurantDetailsDialog;
import com.example.restaurant.client.controller.dialog.RestaurantFormDialog;
import com.example.restaurant.client.model.Item;
import com.example.restaurant.client.model.Restaurant;
import com.example.restaurant.client.util.Dialogs;
import com.example.restaurant.client.util.Format;
import com.example.restaurant.client.util.Fx;
import com.example.restaurant.client.util.Tables;
import javafx.fxml.FXML;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.layout.HBox;

import java.util.List;

import static com.example.restaurant.client.util.Tables.column;

public class RestaurantsController implements Refreshable {

    @FXML
    private TextField searchField;
    @FXML
    private ComboBox<Item> sortBox;
    @FXML
    private ComboBox<Item> dirBox;
    @FXML
    private TableView<Restaurant> table;
    @FXML
    private HBox adminBox;
    @FXML
    private Label countLabel;

    @FXML
    private void initialize() {
        sortBox.getItems().setAll(new Item("name", "По названию"), new Item("city", "По городу"),
                new Item("rating", "По рейтингу"));
        dirBox.getItems().setAll(new Item("asc", "По возрастанию"), new Item("desc", "По убыванию"));
        sortBox.getSelectionModel().selectFirst();
        dirBox.getSelectionModel().selectFirst();
        sortBox.setOnAction(e -> refresh());
        dirBox.setOnAction(e -> refresh());

        table.getColumns().setAll(List.of(
                column("Название", Restaurant::name, 170),
                column("Город", Restaurant::city, 100),
                column("Адрес", Restaurant::address, 190),
                column("Тематика", Restaurant::theme, 200),
                column("Часы работы", Restaurant::hours, 100),
                column("Телефон", Restaurant::phone, 140),
                column("Рейтинг", Restaurant::rating, Format::rating, 100)));
        Tables.placeholder(table, "Рестораны не найдены");
        Tables.onDoubleClick(table, this::showDetails);

        boolean admin = Session.isAdmin();
        adminBox.setVisible(admin);
        adminBox.setManaged(admin);
    }

    @Override
    public void refresh() {
        String search = Format.trimToNull(searchField.getText());
        Fx.async("Не удалось загрузить рестораны",
                () -> Session.api().restaurants(search, sortBox.getValue().code(), dirBox.getValue().code()),
                list -> {
                    table.getItems().setAll(list);
                    countLabel.setText("Найдено ресторанов: " + list.size());
                    Tables.placeholder(table, search == null ? "В сети пока нет ресторанов"
                            : "По запросу «" + search + "» ничего не найдено. Измените условия поиска.");
                });
    }

    @FXML
    private void onSearch() {
        refresh();
    }

    @FXML
    private void onReset() {
        searchField.clear();
        sortBox.getSelectionModel().selectFirst();
        dirBox.getSelectionModel().selectFirst();
        refresh();
    }

    @FXML
    private void onDetails() {
        Restaurant r = Tables.selected(table, "ресторан");
        if (r != null) {
            showDetails(r);
        }
    }

    private void showDetails(Restaurant r) {
        new RestaurantDetailsDialog(r, () -> BookingDialog.open(r)).show();
    }

    @FXML
    private void onBook() {
        Restaurant r = Tables.selected(table, "ресторан");
        if (r != null) {
            BookingDialog.open(r);
        }
    }

    @FXML
    private void onAdd() {
        RestaurantFormDialog.open(null).ifPresent(request ->
                Fx.async("Ресторан не добавлен", () -> Session.api().createRestaurant(request), saved -> {
                    Dialogs.info("Ресторан добавлен", "Ресторан «" + saved.name() + "» сохранён.");
                    refresh();
                }));
    }

    @FXML
    private void onEdit() {
        Restaurant r = Tables.selected(table, "ресторан");
        if (r == null) {
            return;
        }
        RestaurantFormDialog.open(r).ifPresent(request ->
                Fx.async("Ресторан не сохранён", () -> Session.api().updateRestaurant(r.id(), request), saved -> {
                    Dialogs.info("Изменения сохранены", "Ресторан «" + saved.name() + "» изменён.");
                    refresh();
                }));
    }

    @FXML
    private void onDelete() {
        Restaurant r = Tables.selected(table, "ресторан");
        if (r != null && Dialogs.confirm("Удаление ресторана",
                "Удалить ресторан «" + r.name() + "»? Действие нельзя отменить.")) {
            Fx.async("Ресторан не удалён", () -> {
                Session.api().deleteRestaurant(r.id());
                return null;
            }, ignored -> {
                Dialogs.info("Ресторан удалён", "Ресторан «" + r.name() + "» удалён.");
                refresh();
            });
        }
    }
}
