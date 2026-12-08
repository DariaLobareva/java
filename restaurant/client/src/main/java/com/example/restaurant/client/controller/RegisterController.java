package com.example.restaurant.client.controller;

import com.example.restaurant.client.Navigator;
import com.example.restaurant.client.api.ApiClient;
import com.example.restaurant.client.api.RestaurantApi;
import com.example.restaurant.client.model.RegistrationRequest;
import com.example.restaurant.client.util.Dialogs;
import com.example.restaurant.client.util.Fx;
import com.example.restaurant.client.util.Validation;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;

import java.util.ArrayList;
import java.util.List;

import static com.example.restaurant.client.util.Format.trimToNull;

/** Регистрация: проверка полей в клиенте, затем создание пользователя на сервере */
public class RegisterController {

    @FXML
    private TextField loginField;
    @FXML
    private PasswordField passwordField;
    @FXML
    private PasswordField confirmField;
    @FXML
    private TextField fullNameField;
    @FXML
    private TextField phoneField;
    @FXML
    private TextField emailField;
    @FXML
    private Button registerButton;

    @FXML
    private void onRegister() {
        RegistrationRequest request = new RegistrationRequest(
                text(loginField), passwordField.getText(), confirmField.getText(), text(fullNameField),
                text(phoneField), text(emailField));

        List<String> errors = new ArrayList<>();
        Validation.login(request.login(), errors);
        Validation.password(request.password(), request.confirmPassword(), errors);
        Validation.required(request.fullName(), "ФИО", errors);
        Validation.phone(request.phone(), errors);
        Validation.email(request.email(), errors);
        if (!errors.isEmpty()) {
            Dialogs.warning("Исправьте ошибки в форме", Validation.join(errors));
            return;
        }

        RestaurantApi api;
        try {
            api = new RestaurantApi(new ApiClient(Navigator.serverUrl()));
        } catch (IllegalArgumentException e) {
            Dialogs.error("Неверный адрес сервера", e);
            return;
        }
        registerButton.setDisable(true);
        Fx.async("Регистрация не выполнена", () -> api.register(request),
                user -> {
                    Dialogs.info("Регистрация прошла успешно",
                            "Пользователь «" + user.login() + "» создан. Теперь войдите в систему.");
                    Navigator.showLogin();
                },
                error -> registerButton.setDisable(false));
    }

    @FXML
    private void onBack() {
        Navigator.showLogin();
    }

    private static String text(TextField field) {
        String t = trimToNull(field.getText());
        return t == null ? "" : t;
    }
}
