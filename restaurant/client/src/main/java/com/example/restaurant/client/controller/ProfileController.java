package com.example.restaurant.client.controller;

import com.example.restaurant.client.api.Session;
import com.example.restaurant.client.model.ProfileRequest;
import com.example.restaurant.client.model.User;
import com.example.restaurant.client.util.Dialogs;
import com.example.restaurant.client.util.Format;
import com.example.restaurant.client.util.Fx;
import com.example.restaurant.client.util.Validation;
import javafx.fxml.FXML;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;

import java.util.ArrayList;
import java.util.List;

import static com.example.restaurant.client.util.Format.trimToNull;

public class ProfileController implements Refreshable {

    @FXML
    private Label loginLabel;
    @FXML
    private Label roleLabel;
    @FXML
    private Label createdLabel;
    @FXML
    private TextField fullNameField;
    @FXML
    private TextField phoneField;
    @FXML
    private TextField emailField;

    @Override
    public void refresh() {
        Fx.async("Не удалось загрузить профиль", () -> Session.api().profile(), this::show);
    }

    private void show(User u) {
        loginLabel.setText(u.login());
        roleLabel.setText(u.roleTitle());
        createdLabel.setText(Format.dateTime(u.createdAt()));
        fullNameField.setText(u.fullName());
        phoneField.setText(u.phone());
        emailField.setText(u.email());
    }

    @FXML
    private void onSave() {
        List<String> errors = new ArrayList<>();
        Validation.required(fullNameField.getText(), "ФИО", errors);
        Validation.phone(phoneField.getText(), errors);
        Validation.email(emailField.getText(), errors);
        if (!errors.isEmpty()) {
            Dialogs.warning("Исправьте ошибки", Validation.join(errors));
            return;
        }
        ProfileRequest request = new ProfileRequest(fullNameField.getText().trim(),
                trimToNull(phoneField.getText()), trimToNull(emailField.getText()));
        Fx.async("Данные не сохранены", () -> Session.api().updateProfile(request), user -> {
            Session.updateUser(user);
            show(user);
            Dialogs.info("Данные сохранены", "Личные данные обновлены.");
        });
    }

    @FXML
    private void onReset() {
        refresh();
    }
}
