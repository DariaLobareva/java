package com.example.restaurant.client.util;

import javafx.beans.property.ReadOnlyObjectWrapper;
import javafx.scene.control.Label;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableRow;
import javafx.scene.control.TableView;

import java.util.function.Consumer;
import java.util.function.Function;

/**
 * Колонки таблиц. Значение колонки хранится «как есть» (число, дата), а на экран выводится
 * в удобном формате — поэтому сортировка щелчком по заголовку работает правильно.
 */
public final class Tables {

    private Tables() {
    }

    public static <S, T> TableColumn<S, T> column(String title, Function<S, T> getter,
                                                  Function<T, String> format, double width) {
        TableColumn<S, T> column = new TableColumn<>(title);
        column.setCellValueFactory(c -> new ReadOnlyObjectWrapper<>(getter.apply(c.getValue())));
        column.setCellFactory(c -> new TableCell<>() {
            @Override
            protected void updateItem(T item, boolean empty) {
                super.updateItem(item, empty);
                setText(empty || item == null ? "" : format.apply(item));
            }
        });
        column.setPrefWidth(width);
        return column;
    }

    public static <S, T> TableColumn<S, T> column(String title, Function<S, T> getter, double width) {
        return column(title, getter, String::valueOf, width);
    }

    /** Сообщение в пустой таблице */
    public static void placeholder(TableView<?> table, String text) {
        Label label = new Label(text);
        label.getStyleClass().add("placeholder");
        label.setWrapText(true);
        table.setPlaceholder(label);
    }

    /** Двойной щелчок по строке */
    public static <S> void onDoubleClick(TableView<S> table, Consumer<S> action) {
        table.setRowFactory(t -> {
            TableRow<S> row = new TableRow<>();
            row.setOnMouseClicked(e -> {
                if (e.getClickCount() == 2 && !row.isEmpty()) {
                    action.accept(row.getItem());
                }
            });
            return row;
        });
    }

    /** Выбранная строка или сообщение «выберите запись» */
    public static <S> S selected(TableView<S> table, String what) {
        S item = table.getSelectionModel().getSelectedItem();
        if (item == null) {
            Dialogs.warning("Ничего не выбрано", "Выберите " + what + " в таблице.");
        }
        return item;
    }
}
