package com.example.restaurant.client.controller.dialog;

import com.example.restaurant.client.Navigator;
import com.example.restaurant.client.util.Dialogs;
import javafx.event.ActionEvent;
import javafx.scene.Node;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.layout.ColumnConstraints;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.Priority;
import javafx.stage.Window;

import java.util.Optional;
import java.util.function.Supplier;

/**
 * Основа диалогов-форм: поля в две колонки, кнопки «Сохранить»/«Отмена».
 * Если данные неверны, окно не закрывается, а показывает сообщение об ошибке.
 */
public class FormDialog<R> {

    protected final Dialog<R> dialog = new Dialog<>();
    protected final GridPane grid = new GridPane();
    protected final ButtonType okType;
    private int row;

    public FormDialog(String title, String header, String okText) {
        dialog.setTitle(title);
        dialog.setHeaderText(header);
        Window owner = Window.getWindows().stream().filter(Window::isFocused).findFirst().orElse(null);
        if (owner != null) {
            dialog.initOwner(owner);
        }
        dialog.getDialogPane().getStylesheets().add(
                Navigator.class.getResource("css/app.css").toExternalForm());
        okType = new ButtonType(okText, ButtonBar.ButtonData.OK_DONE);
        dialog.getDialogPane().getButtonTypes().addAll(okType,
                new ButtonType("Отмена", ButtonBar.ButtonData.CANCEL_CLOSE));
        grid.setHgap(10);
        grid.setVgap(8);
        ColumnConstraints labels = new ColumnConstraints();
        labels.setMinWidth(150);
        ColumnConstraints fields = new ColumnConstraints();
        fields.setHgrow(Priority.ALWAYS);
        fields.setPrefWidth(320);
        grid.getColumnConstraints().addAll(labels, fields);
        dialog.getDialogPane().setContent(grid);
    }

    protected void addRow(String label, Node field) {
        grid.add(new Label(label), 0, row);
        grid.add(field, 1, row);
        row++;
    }

    protected void addFull(Node node) {
        grid.add(node, 0, row, 2, 1);
        row++;
    }

    /**
     * builder собирает результат из полей и бросает IllegalArgumentException с понятным
     * текстом, если данные неверны — тогда окно остаётся открытым.
     */
    protected Optional<R> showAndWait(Supplier<R> builder) {
        Node ok = dialog.getDialogPane().lookupButton(okType);
        final Object[] result = new Object[1];
        ok.addEventFilter(ActionEvent.ACTION, event -> {
            try {
                result[0] = builder.get();
            } catch (IllegalArgumentException e) {
                event.consume();
                Dialogs.warning("Проверьте данные", e.getMessage());
            }
        });
        dialog.setResultConverter(button -> {
            @SuppressWarnings("unchecked")
            R value = button == okType ? (R) result[0] : null;
            return value;
        });
        return dialog.showAndWait();
    }
}
