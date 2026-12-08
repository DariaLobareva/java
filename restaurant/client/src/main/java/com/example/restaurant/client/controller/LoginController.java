package com.example.restaurant.client.controller;

import com.example.restaurant.client.Navigator;
import com.example.restaurant.client.api.ApiClient;
import com.example.restaurant.client.api.RestaurantApi;
import com.example.restaurant.client.api.Session;
import com.example.restaurant.client.model.Reference;
import com.example.restaurant.client.model.User;
import com.example.restaurant.client.util.Dialogs;
import com.example.restaurant.client.util.Fx;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;

/** Вход: проверка логина и пароля на сервере, затем переход в главное окно */
public class LoginController {

    @FXML
    private TextField loginField;
    @FXML
    private PasswordField passwordField;
    @FXML
    private TextField serverField;
    @FXML
    private Button loginButton;

    /** Результат входа: пользователь и справочники */
    private record LoginResult(RestaurantApi api, User user, Reference reference) {
    }

    @FXML
    private void initialize() {
        serverField.setText(Navigator.serverUrl());
    }

    @FXML
    private void onLogin() {
        String login = loginField.getText() == null ? "" : loginField.getText().trim();
        String password = passwordField.getText() == null ? "" : passwordField.getText();
        if (login.isEmpty() || password.isEmpty()) {
            Dialogs.warning("Не заполнены поля", "Введите логин и пароль.");
            return;
        }
        RestaurantApi api;
        try {
            api = new RestaurantApi(new ApiClient(serverField.getText()));
        } catch (IllegalArgumentException e) {
            Dialogs.error("Неверный адрес сервера", e);
            return;
        }
        Navigator.rememberServer(api.client().getBaseUrl());
        loginButton.setDisable(true);
        Fx.async("Не удалось войти",
                () -> {
                    User user = api.login(login, password);
                    return new LoginResult(api, user, api.reference());
                },
                result -> {
                    Session.start(result.api(), result.user(), result.reference());
                    Navigator.showMain();
                },
                error -> {
                    loginButton.setDisable(false);
                    passwordField.clear();
                });
    }

    @FXML
    private void onRegister() {
        Navigator.rememberServer(serverField.getText());
        Navigator.showRegister();
    }
}
