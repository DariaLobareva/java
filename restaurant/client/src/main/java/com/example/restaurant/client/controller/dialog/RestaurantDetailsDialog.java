package com.example.restaurant.client.controller.dialog;

import com.example.restaurant.client.Navigator;
import com.example.restaurant.client.api.Session;
import com.example.restaurant.client.model.Item;
import com.example.restaurant.client.model.Restaurant;
import com.example.restaurant.client.model.Review;
import com.example.restaurant.client.util.Format;
import com.example.restaurant.client.util.Fx;
import com.example.restaurant.client.util.Tables;
import javafx.geometry.Insets;
import javafx.scene.control.*;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.stage.Window;

import java.util.List;
import java.util.stream.Collectors;

import static com.example.restaurant.client.util.Tables.column;

/** Карточка ресторана: фото, описание, часы работы, зоны и отзывы гостей */
public final class RestaurantDetailsDialog {

    private final Dialog<Void> dialog = new Dialog<>();

    public RestaurantDetailsDialog(Restaurant r, Runnable onBook) {
        dialog.setTitle("Ресторан «" + r.name() + "»");
        dialog.setHeaderText(null);
        Window owner = Window.getWindows().stream().filter(Window::isFocused).findFirst().orElse(null);
        if (owner != null) {
            dialog.initOwner(owner);
        }
        dialog.setResizable(true);
        dialog.getDialogPane().getStylesheets().add(Navigator.class.getResource("css/app.css").toExternalForm());

        Label title = new Label(r.name());
        title.getStyleClass().add("section-title");
        Label theme = new Label(r.theme() == null ? "" : r.theme());
        theme.getStyleClass().add("hint");
        Label info = new Label("Адрес: " + r.city() + ", " + r.address()
                + "\nТелефон: " + (r.phone() == null ? "—" : r.phone())
                + "\nЧасы работы: " + r.hours()
                + "\nРейтинг: " + Format.rating(r.rating()));
        Label zones = new Label("Зоны: загрузка…");
        Label description = new Label(r.description() == null ? "" : r.description());
        description.setWrapText(true);
        description.setMaxWidth(420);

        VBox text = new VBox(6, title, theme, info, zones, description);
        HBox top = new HBox(16, text);
        ImageView photo = image(r.imageUrl());
        if (photo != null) {
            top.getChildren().addFirst(photo);
        }

        TableView<Review> reviews = new TableView<>();
        reviews.setPrefHeight(200);
        reviews.getColumns().setAll(List.of(
                column("Оценка", Review::rating, v -> "★".repeat(v) + "☆".repeat(5 - v), 90),
                column("Гость", Review::guestName, 160),
                column("Визит", Review::visitDate, Format::date, 90),
                column("Отзыв", Review::text, 320)));
        reviews.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        Tables.placeholder(reviews, "Отзывов пока нет");

        VBox content = new VBox(12, top, new Label("Отзывы гостей"), reviews);
        content.setPadding(new Insets(8));
        content.setPrefWidth(760);
        dialog.getDialogPane().setContent(content);

        ButtonType book = new ButtonType("Забронировать столик", ButtonBar.ButtonData.OK_DONE);
        dialog.getDialogPane().getButtonTypes().addAll(book, new ButtonType("Закрыть", ButtonBar.ButtonData.CANCEL_CLOSE));
        dialog.setResultConverter(button -> {
            if (button == book) {
                javafx.application.Platform.runLater(onBook);
            }
            return null;
        });

        Fx.async("Не удалось загрузить данные ресторана",
                () -> new Object[]{Session.api().zones(r.id()), Session.api().reviews(r.id())},
                data -> {
                    @SuppressWarnings("unchecked")
                    List<Item> z = (List<Item>) data[0];
                    @SuppressWarnings("unchecked")
                    List<Review> rv = (List<Review>) data[1];
                    zones.setText("Зоны: " + (z.isEmpty() ? "нет столиков"
                            : z.stream().map(Item::title).collect(Collectors.joining(", "))));
                    reviews.getItems().setAll(rv);
                });
    }

    /** Фото с сервера; если не загрузилось — просто не показываем */
    private static ImageView image(String url) {
        String full = Session.api().client().resolve(url);
        if (full == null) {
            return null;
        }
        Image img = new Image(full, 280, 200, true, true, true);
        ImageView view = new ImageView(img);
        // место под фото резервируется сразу: картинка грузится в фоне, а окно уже показано
        view.setFitWidth(280);
        view.setFitHeight(200);
        view.setPreserveRatio(true);
        img.errorProperty().addListener((obs, was, failed) -> {
            view.setVisible(!failed);
            view.setManaged(!failed);
        });
        return view;
    }

    public void show() {
        dialog.showAndWait();
    }
}
