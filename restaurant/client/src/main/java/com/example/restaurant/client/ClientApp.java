package com.example.restaurant.client;

import com.example.restaurant.client.util.Dialogs;
import javafx.application.Application;
import javafx.application.Platform;
import javafx.scene.image.Image;
import javafx.stage.Stage;

import java.io.InputStream;

/**
 * Клиентское приложение «Вкус Италии» на JavaFX.
 * Клиентский слой трёхзвенной архитектуры: интерфейс → REST API сервера → PostgreSQL.
 */
public class ClientApp extends Application {

    private static final System.Logger LOG = System.getLogger(ClientApp.class.getName());

    @Override
    public void start(Stage stage) {
        // Любая необработанная ошибка показывается в окне, приложение продолжает работу
        Thread.setDefaultUncaughtExceptionHandler((thread, error) -> {
            LOG.log(System.Logger.Level.ERROR, "Необработанная ошибка в потоке " + thread.getName(), error);
            if (Platform.isFxApplicationThread()) {
                Dialogs.error("Непредвиденная ошибка", error);
            } else {
                Platform.runLater(() -> Dialogs.error("Непредвиденная ошибка", error));
            }
        });

        stage.setTitle("Вкус Италии — информационно-справочная система");
        try (InputStream icon = getClass().getResourceAsStream("view/icon.png")) {
            if (icon != null) {
                stage.getIcons().add(new Image(icon));
            }
        } catch (Exception e) {
            LOG.log(System.Logger.Level.WARNING, "Не удалось загрузить значок окна");
        }
        Dialogs.setOwner(stage);
        Navigator.init(stage, getParameters().getNamed().get("server"));
        Navigator.showLogin();
        stage.show();
    }
}
