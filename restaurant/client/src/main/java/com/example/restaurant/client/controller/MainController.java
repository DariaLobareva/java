package com.example.restaurant.client.controller;

import com.example.restaurant.client.Navigator;
import com.example.restaurant.client.api.Session;
import com.example.restaurant.client.model.User;
import com.example.restaurant.client.util.Dialogs;
import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.scene.control.Label;
import javafx.scene.control.Menu;
import javafx.scene.control.MenuItem;
import javafx.scene.control.Tab;
import javafx.scene.control.TabPane;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Главное окно: меню, шапка с пользователем и вкладки.
 * Состав вкладок зависит от роли: администратору доступны управление бронями,
 * столиками, пользователями (смена ролей) и статистика.
 */
public class MainController {

    @FXML
    private TabPane tabs;
    @FXML
    private Menu sectionsMenu;
    @FXML
    private Label userLabel;
    @FXML
    private Tab restaurantsTab;
    @FXML
    private Tab myBookingsTab;
    @FXML
    private Tab profileTab;
    @FXML
    private Tab adminBookingsTab;
    @FXML
    private Tab tablesTab;
    @FXML
    private Tab usersTab;
    @FXML
    private Tab statisticsTab;

    // контроллеры вложенных экранов (fx:include)
    @FXML
    private RestaurantsController restaurantsController;
    @FXML
    private MyBookingsController myBookingsController;
    @FXML
    private ProfileController profileController;
    @FXML
    private AdminBookingsController adminBookingsController;
    @FXML
    private TablesController tablesController;
    @FXML
    private UsersController usersController;
    @FXML
    private StatisticsController statisticsController;

    private final Map<Tab, Refreshable> screens = new LinkedHashMap<>();

    @FXML
    private void initialize() {
        User user = Session.user();
        userLabel.setText(user.fullName() + "  •  " + user.roleTitle());

        screens.put(restaurantsTab, restaurantsController);
        screens.put(myBookingsTab, myBookingsController);
        screens.put(profileTab, profileController);
        if (Session.isAdmin()) {
            screens.put(adminBookingsTab, adminBookingsController);
            screens.put(tablesTab, tablesController);
            screens.put(usersTab, usersController);
            screens.put(statisticsTab, statisticsController);
        } else {
            tabs.getTabs().removeAll(List.of(adminBookingsTab, tablesTab, usersTab, statisticsTab));
        }

        // пункты меню «Разделы» — только доступные роли
        for (Tab tab : tabs.getTabs()) {
            MenuItem item = new MenuItem(tab.getText());
            item.setOnAction(e -> tabs.getSelectionModel().select(tab));
            sectionsMenu.getItems().add(item);
        }

        // при открытии вкладки данные загружаются заново
        tabs.getSelectionModel().selectedItemProperty().addListener((obs, old, tab) -> refresh(tab));
        refresh(tabs.getSelectionModel().getSelectedItem());
    }

    private void refresh(Tab tab) {
        Refreshable screen = screens.get(tab);
        if (screen != null) {
            screen.refresh();
        }
    }

    @FXML
    private void onRefresh() {
        refresh(tabs.getSelectionModel().getSelectedItem());
    }

    @FXML
    private void onAbout() {
        Navigator.showAbout();
    }

    @FXML
    private void onLogout() {
        if (Dialogs.confirm("Выход из учётной записи", "Завершить сеанс пользователя " + Session.user().login() + "?")) {
            Session.end();
            Navigator.showLogin();
        }
    }

    @FXML
    private void onExit() {
        if (Dialogs.confirm("Выход", "Закрыть приложение?")) {
            Session.end();
            Platform.exit();
        }
    }
}
