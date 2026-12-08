package com.example.restaurant.client.controller.dialog;

import com.example.restaurant.client.model.Booking;
import com.example.restaurant.client.model.ReviewRequest;
import com.example.restaurant.client.util.Format;
import javafx.scene.control.Slider;
import javafx.scene.control.TextArea;

import java.util.Optional;

import static com.example.restaurant.client.util.Format.trimToNull;

/** Отзыв о завершённом визите: оценка 1–5 и текст */
public final class ReviewDialog extends FormDialog<ReviewRequest> {

    private final Slider rating = new Slider(1, 5, 5);
    private final TextArea text = new TextArea();
    private final Booking booking;

    private ReviewDialog(Booking b) {
        super("Отзыв", "Визит в «" + b.restaurantName() + "» " + Format.date(b.bookingDate()), "Отправить");
        this.booking = b;
        rating.setMajorTickUnit(1);
        rating.setMinorTickCount(0);
        rating.setSnapToTicks(true);
        rating.setShowTickLabels(true);
        rating.setShowTickMarks(true);
        text.setWrapText(true);
        text.setPrefRowCount(5);
        text.setPromptText("Что понравилось, что можно улучшить (до 2000 символов)");
        addRow("Оценка", rating);
        addRow("Отзыв", text);
    }

    public static Optional<ReviewRequest> open(Booking booking) {
        ReviewDialog d = new ReviewDialog(booking);
        return d.showAndWait(d::build);
    }

    private ReviewRequest build() {
        String t = trimToNull(text.getText());
        if (t != null && t.length() > 2000) {
            throw new IllegalArgumentException("Отзыв не должен быть длиннее 2000 символов");
        }
        return new ReviewRequest(booking.id(), (int) Math.round(rating.getValue()), t);
    }
}
