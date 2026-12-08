package com.example.restaurant.client;

import javafx.application.Application;

/**
 * Точка входа для запуска из jar-файла (java -jar restaurant-client.jar).
 * Отдельный класс нужен, потому что главный класс jar не должен наследовать Application.
 */
public final class Launcher {

    private Launcher() {
    }

    public static void main(String[] args) {
        Application.launch(ClientApp.class, args);
    }
}
