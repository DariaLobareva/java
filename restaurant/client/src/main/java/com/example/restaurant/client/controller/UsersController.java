package com.example.restaurant.client.controller;

import com.example.restaurant.client.api.Session;
import com.example.restaurant.client.model.Item;
import com.example.restaurant.client.model.User;
import com.example.restaurant.client.util.Dialogs;
import com.example.restaurant.client.util.Format;
import com.example.restaurant.client.util.Fx;
import com.example.restaurant.client.util.Tables;
import javafx.fxml.FXML;
import javafx.scene.control.ChoiceDialog;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;

import java.util.List;
import java.util.Optional;

import static com.example.restaurant.client.util.Tables.column;

/** Интерфейс изменения ролей пользователей — доступен только администратору */
public class UsersController implements Refreshable {

    private static final Item ALL = new Item(null, "Все роли");

    @FXML
    private TextField searchField;
    @FXML
    private ComboBox<Item> roleBox;
    @FXML
    private TableView<User> table;
    @FXML
    private Label countLabel;

    @FXML
    private void initialize() {
        roleBox.getItems().setAll(ALL);
        roleBox.getItems().addAll(Session.reference().roles());
        roleBox.getSelectionModel().selectFirst();
        roleBox.setOnAction(e -> refresh());

        table.getColumns().setAll(List.of(
                column("ФИО", User::fullName, 220),
                column("Логин", User::login, 120),
                column("Роль", User::roleTitle, 130),
                column("Телефон", User::phone, 150),
                column("Email", User::email, 180),
                column("Дата регистрации", User::createdAt, Format::dateTime, 140)));
        Tables.placeholder(table, "Пользователи не найдены");
    }

    @Override
    public void refresh() {
        String search = Format.trimToNull(searchField.getText());
        String role = roleBox.getValue() == null ? null : roleBox.getValue().code();
        Fx.async("Не удалось загрузить пользователей", () -> Session.api().users(search, role), list -> {
            table.getItems().setAll(list);
            countLabel.setText("Найдено пользователей: " + list.size());
            Tables.placeholder(table, "Пользователи по заданным условиям не найдены");
        });
    }

    @FXML
    private void onSearch() {
        refresh();
    }

    @FXML
    private void onReset() {
        searchField.clear();
        roleBox.getSelectionModel().selectFirst();
        refresh();
    }

    @FXML
    private void onChangeRole() {
        User u = Tables.selected(table, "пользователя");
        if (u == null) {
            return;
        }
        if (u.login().equals(Session.user().login())) {
            Dialogs.warning("Действие недоступно", "Нельзя изменить роль самому себе.");
            return;
        }
        List<Item> roles = Session.reference().roles();
        Item current = roles.stream().filter(r -> r.code().equals(u.role())).findFirst().orElse(roles.getFirst());
        ChoiceDialog<Item> dialog = new ChoiceDialog<>(current, roles);
        dialog.setTitle("Изменение роли");
        dialog.setHeaderText("Пользователь: " + u.fullName() + " (" + u.login() + ")");
        dialog.setContentText("Новая роль:");
        Optional<Item> role = dialog.showAndWait();
        if (role.isEmpty() || role.get().code().equals(u.role())) {
            return;
        }
        Fx.async("Роль не изменена", () -> Session.api().changeRole(u.id(), role.get().code()), updated -> {
            Dialogs.info("Роль изменена", updated.fullName() + " теперь: «" + updated.roleTitle() + "».");
            refresh();
        });
    }

    @FXML
    private void onDelete() {
        User u = Tables.selected(table, "пользователя");
        if (u == null) {
            return;
        }
        if (u.login().equals(Session.user().login())) {
            Dialogs.warning("Действие недоступно", "Нельзя удалить самого себя.");
            return;
        }
        if (Dialogs.confirm("Удаление пользователя", "Удалить пользователя " + u.fullName() + " (" + u.login()
                + ")? Действие нельзя отменить.")) {
            Fx.async("Пользователь не удалён", () -> {
                Session.api().deleteUser(u.id());
                return null;
            }, ignored -> {
                Dialogs.info("Пользователь удалён", u.fullName() + " удалён из системы.");
                refresh();
            });
        }
    }
}
