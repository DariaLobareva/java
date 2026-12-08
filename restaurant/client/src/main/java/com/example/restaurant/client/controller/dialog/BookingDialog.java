package com.example.restaurant.client.controller.dialog;

import com.example.restaurant.client.api.Session;
import com.example.restaurant.client.model.BookingRequest;
import com.example.restaurant.client.model.Item;
import com.example.restaurant.client.model.Restaurant;
import com.example.restaurant.client.model.TableInfo;
import com.example.restaurant.client.util.Dialogs;
import com.example.restaurant.client.util.Format;
import com.example.restaurant.client.util.Fx;
import javafx.scene.control.*;
import javafx.scene.layout.HBox;
import javafx.util.StringConverter;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static com.example.restaurant.client.util.Format.trimToNull;

/**
 * Бронирование столика: дата, время, число гостей и зона → поиск свободных столиков →
 * выбор столика и комментарий. Окончательные проверки (часы работы, занятость) делает сервер.
 */
public final class BookingDialog extends FormDialog<BookingRequest> {

    private static final Item ANY_ZONE = new Item(null, "Любая зона");

    private final Restaurant restaurant;
    private final DatePicker date = new DatePicker(LocalDate.now().plusDays(1));
    private final ComboBox<LocalTime> start = new ComboBox<>();
    private final ComboBox<LocalTime> end = new ComboBox<>();
    private final Spinner<Integer> guests = new Spinner<>(1, 20, 2);
    private final ComboBox<Item> zone = new ComboBox<>();
    private final ListView<TableInfo> tables = new ListView<>();
    private final Label tablesInfo = new Label("Укажите параметры и нажмите «Найти свободные столики»");
    private final TextArea comment = new TextArea();

    private BookingDialog(Restaurant r) {
        super("Бронирование", "Ресторан «" + r.name() + "», часы работы " + r.hours(), "Забронировать");
        this.restaurant = r;

        // нельзя выбрать прошедшую дату
        date.setDayCellFactory(p -> new DateCell() {
            @Override
            public void updateItem(LocalDate item, boolean empty) {
                super.updateItem(item, empty);
                setDisable(empty || item.isBefore(LocalDate.now()));
            }
        });
        date.setEditable(false);

        LocalTime open = r.openTime() == null ? LocalTime.of(10, 0) : r.openTime();
        LocalTime close = r.closeTime() == null ? LocalTime.of(23, 0) : r.closeTime();
        start.getItems().setAll(slots(open, close.minusMinutes(30)));
        end.getItems().setAll(slots(open.plusMinutes(30), close));
        start.setConverter(timeConverter());
        end.setConverter(timeConverter());
        selectOrFirst(start, LocalTime.of(19, 0));
        selectOrFirst(end, LocalTime.of(21, 0));
        start.setOnAction(e -> {
            // окончание по умолчанию — через 2 часа после начала
            LocalTime s = start.getValue();
            if (s != null && (end.getValue() == null || !end.getValue().isAfter(s))) {
                selectOrFirst(end, s.plusHours(2));
            }
        });

        guests.setEditable(true);
        zone.getItems().setAll(ANY_ZONE);
        zone.getSelectionModel().selectFirst();
        tables.setPrefHeight(140);
        tablesInfo.getStyleClass().add("hint");
        tablesInfo.setWrapText(true);
        comment.setPrefRowCount(2);
        comment.setWrapText(true);
        comment.setPromptText("Например: столик у окна (до 255 символов)");

        Button search = new Button("Найти свободные столики");
        search.getStyleClass().add("primary");
        search.setOnAction(e -> searchTables());

        addRow("Дата визита", date);
        addRow("Время", new HBox(8, start, new Label("—"), end));
        addRow("Количество гостей", guests);
        addRow("Зона", zone);
        addFull(search);
        addFull(tablesInfo);
        addFull(tables);
        addRow("Комментарий", comment);

        // если параметры изменились, найденные столики больше не актуальны
        for (var control : List.of(date.valueProperty(), start.valueProperty(), end.valueProperty(),
                guests.valueProperty(), zone.valueProperty())) {
            control.addListener((obs, o, n) -> {
                tables.getItems().clear();
                tablesInfo.setText("Параметры изменились — нажмите «Найти свободные столики»");
            });
        }

        Fx.async("Не удалось загрузить зоны ресторана", () -> Session.api().zones(r.id()), list -> {
            zone.getItems().setAll(ANY_ZONE);
            zone.getItems().addAll(list);
            zone.getSelectionModel().selectFirst();
        });
    }

    /** Открывает окно и, если пользователь подтвердил, отправляет заявку на сервер */
    public static void open(Restaurant restaurant) {
        BookingDialog d = new BookingDialog(restaurant);
        Optional<BookingRequest> request = d.showAndWait(d::build);
        request.ifPresent(r -> Fx.async("Бронирование не создано", () -> Session.api().createBooking(r),
                booking -> Dialogs.info("Заявка отправлена",
                        "Столик №" + booking.tableNumber() + " в ресторане «" + booking.restaurantName() + "» на "
                                + Format.date(booking.bookingDate()) + ", " + booking.time()
                                + ".\nСтатус: «" + booking.statusTitle() + "». Ожидайте подтверждения администратора.\n"
                                + "Заявки видны на вкладке «Мои бронирования».")));
    }

    private void searchTables() {
        try {
            Params p = params();
            Fx.async("Не удалось найти столики",
                    () -> Session.api().availableTables(restaurant.id(), p.date, p.start, p.end, p.guests,
                            zone.getValue() == null ? null : zone.getValue().code()),
                    list -> {
                        tables.getItems().setAll(list);
                        if (list.isEmpty()) {
                            tablesInfo.setText("На это время нет свободных мест. Попробуйте другое время или зону.");
                        } else {
                            tablesInfo.setText("Свободно столиков: " + list.size() + ". Выберите столик.");
                            tables.getSelectionModel().selectFirst();
                        }
                    });
        } catch (IllegalArgumentException e) {
            Dialogs.warning("Проверьте данные", e.getMessage());
        }
    }

    private record Params(LocalDate date, LocalTime start, LocalTime end, int guests) {
    }

    private Params params() {
        List<String> errors = new ArrayList<>();
        LocalDate d = date.getValue();
        if (d == null) {
            errors.add("Выберите дату визита");
        } else if (d.isBefore(LocalDate.now())) {
            errors.add("Дата не может быть в прошлом");
        }
        LocalTime s = start.getValue();
        LocalTime e = end.getValue();
        if (s == null || e == null) {
            errors.add("Выберите время начала и окончания");
        } else if (!s.isBefore(e)) {
            errors.add("Время окончания должно быть позже времени начала");
        }
        int g;
        try {
            g = Integer.parseInt(guests.getEditor().getText().trim());
        } catch (NumberFormatException ex) {
            g = 0;
        }
        if (g < 1 || g > 20) {
            errors.add("Количество гостей — от 1 до 20");
        }
        if (!errors.isEmpty()) {
            throw new IllegalArgumentException(String.join("\n", errors));
        }
        return new Params(d, s, e, g);
    }

    private BookingRequest build() {
        Params p = params();
        TableInfo table = tables.getSelectionModel().getSelectedItem();
        if (table == null) {
            throw new IllegalArgumentException("Сначала найдите свободные столики и выберите один из них");
        }
        String text = trimToNull(comment.getText());
        if (text != null && text.length() > 255) {
            throw new IllegalArgumentException("Комментарий не должен быть длиннее 255 символов");
        }
        return new BookingRequest(table.id(), p.date, p.start, p.end, p.guests, text);
    }

    private static List<LocalTime> slots(LocalTime from, LocalTime to) {
        List<LocalTime> result = new ArrayList<>();
        for (LocalTime t = from; !t.isAfter(to); t = t.plusMinutes(30)) {
            result.add(t);
            if (t.equals(LocalTime.of(23, 30))) {
                break;   // защита от перехода через полночь
            }
        }
        return result;
    }

    private static void selectOrFirst(ComboBox<LocalTime> box, LocalTime value) {
        if (box.getItems().contains(value)) {
            box.setValue(value);
        } else if (!box.getItems().isEmpty()) {
            box.setValue(box.getItems().getLast());
        }
    }

    private static StringConverter<LocalTime> timeConverter() {
        return new StringConverter<>() {
            @Override
            public String toString(LocalTime t) {
                return Format.time(t);
            }

            @Override
            public LocalTime fromString(String s) {
                return Format.parseTime(s, "Время");
            }
        };
    }
}
