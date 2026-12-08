package com.example.restaurant.client.controller.dialog;

import com.example.restaurant.client.model.Restaurant;
import com.example.restaurant.client.model.RestaurantRequest;
import com.example.restaurant.client.util.Format;
import com.example.restaurant.client.util.Validation;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;

import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static com.example.restaurant.client.util.Format.trimToNull;

/** Добавление и изменение ресторана (администратор) */
public final class RestaurantFormDialog extends FormDialog<RestaurantRequest> {

    private final TextField name = new TextField();
    private final TextField city = new TextField();
    private final TextField address = new TextField();
    private final TextField theme = new TextField();
    private final TextField phone = new TextField();
    private final TextField open = new TextField();
    private final TextField close = new TextField();
    private final TextField image = new TextField();
    private final TextField menuImage = new TextField();
    private final TextArea description = new TextArea();

    private RestaurantFormDialog(Restaurant r) {
        super(r == null ? "Новый ресторан" : "Изменение ресторана",
                r == null ? "Добавление ресторана в сеть" : "Ресторан «" + r.name() + "»", "Сохранить");
        open.setPromptText("10:00");
        close.setPromptText("23:00");
        image.setPromptText("/images/restaurant1.jpg");
        menuImage.setPromptText("/images/menu1.jpg");
        description.setWrapText(true);
        description.setPrefRowCount(4);
        addRow("Название *", name);
        addRow("Город *", city);
        addRow("Адрес *", address);
        addRow("Тематика", theme);
        addRow("Телефон", phone);
        addRow("Открытие (ЧЧ:ММ)", open);
        addRow("Закрытие (ЧЧ:ММ)", close);
        addRow("Фото (адрес)", image);
        addRow("Фото меню (адрес)", menuImage);
        addRow("Описание", description);
        if (r != null) {
            name.setText(r.name());
            city.setText(r.city());
            address.setText(r.address());
            theme.setText(r.theme());
            phone.setText(r.phone());
            open.setText(Format.time(r.openTime()));
            close.setText(Format.time(r.closeTime()));
            image.setText(r.imageUrl());
            menuImage.setText(r.menuImageUrl());
            description.setText(r.description());
        }
    }

    public static Optional<RestaurantRequest> open(Restaurant restaurant) {
        RestaurantFormDialog d = new RestaurantFormDialog(restaurant);
        return d.showAndWait(d::build);
    }

    private RestaurantRequest build() {
        List<String> errors = new ArrayList<>();
        Validation.required(name.getText(), "Название", errors);
        Validation.required(city.getText(), "Город", errors);
        Validation.required(address.getText(), "Адрес", errors);
        Validation.phone(phone.getText(), errors);
        LocalTime openTime = null;
        LocalTime closeTime = null;
        try {
            openTime = Format.parseTime(open.getText(), "Открытие");
            closeTime = Format.parseTime(close.getText(), "Закрытие");
        } catch (IllegalArgumentException e) {
            errors.add(e.getMessage());
        }
        if ((openTime == null) != (closeTime == null)) {
            errors.add("Укажите и время открытия, и время закрытия (или оставьте оба пустыми)");
        } else if (openTime != null && !openTime.isBefore(closeTime)) {
            errors.add("Время открытия должно быть раньше времени закрытия");
        }
        if (!errors.isEmpty()) {
            throw new IllegalArgumentException(Validation.join(errors));
        }
        return new RestaurantRequest(name.getText().trim(), trimToNull(theme.getText()),
                trimToNull(description.getText()), city.getText().trim(), address.getText().trim(),
                trimToNull(phone.getText()), openTime, closeTime, trimToNull(image.getText()),
                trimToNull(menuImage.getText()));
    }
}
