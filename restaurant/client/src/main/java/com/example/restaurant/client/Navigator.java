package com.example.restaurant.client;

import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.stage.Modality;
import javafx.stage.Stage;

import java.io.IOException;
import java.io.UncheckedIOException;

/** Переходы между экранами: вход, регистрация, главное окно, «Об авторе» */
public final class Navigator {

    /** Адрес сервера по умолчанию; можно изменить на экране входа */
    public static final String DEFAULT_SERVER = "http://localhost:8081";

    private static Stage stage;
    private static String serverUrl = DEFAULT_SERVER;

    private Navigator() {
    }

    static void init(Stage primaryStage, String server) {
        stage = primaryStage;
        String fromEnv = System.getenv("RESTAURANT_SERVER_URL");
        if (server != null && !server.isBlank()) {
            serverUrl = server;
        } else if (fromEnv != null && !fromEnv.isBlank()) {
            serverUrl = fromEnv;
        }
    }

    public static String serverUrl() {
        return serverUrl;
    }

    public static void rememberServer(String url) {
        serverUrl = url;
    }

    public static void showLogin() {
        show("login.fxml", 480, 560, false);
    }

    public static void showRegister() {
        show("register.fxml", 520, 640, false);
    }

    public static void showMain() {
        show("main.fxml", 1200, 760, true);
    }

    /** «Об авторе» — отдельное окно */
    public static void showAbout() {
        Stage about = new Stage();
        about.initOwner(stage);
        about.initModality(Modality.WINDOW_MODAL);
        about.setTitle("Об авторе");
        about.setScene(scene(load("about.fxml")));
        about.setResizable(false);
        about.showAndWait();
    }

    public static Parent load(String fxml) {
        try {
            return FXMLLoader.load(Navigator.class.getResource("view/" + fxml));
        } catch (IOException e) {
            throw new UncheckedIOException("Не удалось загрузить экран " + fxml, e);
        }
    }

    public static Scene scene(Parent root) {
        Scene scene = new Scene(root);
        scene.getStylesheets().add(Navigator.class.getResource("css/app.css").toExternalForm());
        return scene;
    }

    private static void show(String fxml, double width, double height, boolean resizable) {
        boolean wasMaximized = stage.isMaximized();
        stage.setScene(scene(load(fxml)));
        stage.setResizable(resizable);
        stage.setMinWidth(resizable ? 1000 : 0);
        stage.setMinHeight(resizable ? 640 : 0);
        stage.setMaximized(resizable && wasMaximized);
        if (!stage.isMaximized()) {
            stage.setWidth(width);
            stage.setHeight(height);
            stage.centerOnScreen();
        }
    }
}
