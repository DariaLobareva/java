package com.example.restaurant.client.util;

import com.example.restaurant.client.Navigator;
import com.example.restaurant.client.api.ApiException;
import com.example.restaurant.client.api.Session;
import javafx.application.Platform;
import javafx.concurrent.Task;
import javafx.scene.Cursor;
import javafx.scene.Scene;
import javafx.stage.Window;

import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.function.Consumer;

/**
 * Запросы к серверу выполняются в фоновом потоке, чтобы окно не «зависало».
 * Результат передаётся обратно в поток JavaFX; любая ошибка показывается во всплывающем окне,
 * поэтому сбой запроса никогда не приводит к аварийному завершению приложения.
 */
public final class Fx {

    private static final ExecutorService EXECUTOR = Executors.newCachedThreadPool(r -> {
        Thread t = new Thread(r, "api-request");
        t.setDaemon(true);
        return t;
    });

    private Fx() {
    }

    public static <T> void async(String errorHeader, Callable<T> call, Consumer<T> onSuccess) {
        async(errorHeader, call, onSuccess, null);
    }

    public static <T> void async(String errorHeader, Callable<T> call, Consumer<T> onSuccess,
                                 Consumer<Throwable> onError) {
        Task<T> task = new Task<>() {
            @Override
            protected T call() throws Exception {
                return call.call();
            }
        };
        setBusy(true);
        task.setOnSucceeded(e -> {
            setBusy(false);
            if (onSuccess != null) {
                onSuccess.accept(task.getValue());
            }
        });
        task.setOnFailed(e -> {
            setBusy(false);
            Throwable error = task.getException();
            if (onError != null) {
                onError.accept(error);
            }
            handle(errorHeader, error);
        });
        EXECUTOR.submit(task);
    }

    /** Ошибка запроса: 401 во время работы — сеанс недействителен (например, пользователя удалили) */
    static void handle(String header, Throwable error) {
        if (error instanceof ApiException api && api.isUnauthorized() && Session.user() != null) {
            Dialogs.error("Сеанс завершён", new ApiException(401,
                    "Учётная запись больше не действительна. Войдите снова.", null));
            Session.end();
            Navigator.showLogin();
            return;
        }
        Dialogs.error(header, error);
    }

    /** Курсор «ожидание» на время запроса */
    private static void setBusy(boolean busy) {
        Platform.runLater(() -> Window.getWindows().stream()
                .map(Window::getScene)
                .filter(java.util.Objects::nonNull)
                .forEach((Scene s) -> s.setCursor(busy ? Cursor.WAIT : Cursor.DEFAULT)));
    }
}
