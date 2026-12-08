package com.example.restaurant.client.util;

import com.example.restaurant.client.api.ApiException;
import javafx.scene.control.Alert;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Label;
import javafx.scene.control.TextArea;
import javafx.stage.Window;

import java.util.Optional;

/** Всплывающие окна: сообщения, ошибки с рекомендациями, подтверждения */
public final class Dialogs {

    private static Window owner;

    private Dialogs() {
    }

    /** Главное окно приложения — владелец всех сообщений */
    public static void setOwner(Window window) {
        owner = window;
    }

    public static void info(String header, String text) {
        Alert alert = create(Alert.AlertType.INFORMATION, "Информация", header, text);
        alert.showAndWait();
    }

    public static void warning(String header, String text) {
        Alert alert = create(Alert.AlertType.WARNING, "Проверьте данные", header, text);
        alert.showAndWait();
    }

    /** Ошибка: заголовок + понятное описание + рекомендация по устранению */
    public static void error(String header, Throwable error) {
        String text;
        String hint;
        if (error instanceof ApiException api) {
            text = api.details();
            hint = hint(api);
        } else if (error instanceof IllegalArgumentException) {
            text = error.getMessage();
            hint = "Исправьте введённые данные и повторите попытку.";
        } else {
            text = "Непредвиденная ошибка: " + (error.getMessage() == null
                    ? error.getClass().getSimpleName() : error.getMessage());
            hint = "Повторите действие. Если ошибка повторяется, перезапустите приложение.";
        }
        Alert alert = create(Alert.AlertType.ERROR, "Ошибка", header, text + (hint == null ? "" : "\n\n" + hint));
        alert.showAndWait();
    }

    static String hint(ApiException e) {
        if (e.isServerUnavailable()) {
            return "Запустите сервер (см. README) и попробуйте снова.";
        }
        return switch (e.getStatus()) {
            case 400 -> "Исправьте данные и повторите попытку.";
            case 401 -> "Проверьте логин и пароль.";
            case 403 -> "Это действие доступно только администратору.";
            case 404 -> "Возможно, запись уже удалена. Обновите список.";
            case 409 -> null;
            default -> "Повторите попытку позже.";
        };
    }

    public static boolean confirm(String header, String text) {
        Alert alert = create(Alert.AlertType.CONFIRMATION, "Подтверждение", header, text);
        ButtonType yes = new ButtonType("Да", ButtonBar.ButtonData.YES);
        ButtonType no = new ButtonType("Отмена", ButtonBar.ButtonData.CANCEL_CLOSE);
        alert.getButtonTypes().setAll(yes, no);
        Optional<ButtonType> answer = alert.showAndWait();
        return answer.isPresent() && answer.get() == yes;
    }

    private static Alert create(Alert.AlertType type, String title, String header, String text) {
        Alert alert = new Alert(type);
        if (owner != null && owner.isShowing()) {
            alert.initOwner(owner);
        }
        alert.setTitle(title);
        alert.setHeaderText(header);
        if (text != null && text.length() > 300) {
            TextArea area = new TextArea(text);
            area.setEditable(false);
            area.setWrapText(true);
            alert.getDialogPane().setContent(area);
        } else {
            Label label = new Label(text);
            label.setWrapText(true);
            label.setMaxWidth(460);
            alert.getDialogPane().setContent(label);
        }
        return alert;
    }
}
