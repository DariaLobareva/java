package com.example.restaurant.client.controller;

import com.example.restaurant.client.api.Session;
import com.example.restaurant.client.model.Statistics;
import com.example.restaurant.client.util.Fx;
import javafx.fxml.FXML;
import javafx.scene.chart.BarChart;
import javafx.scene.chart.PieChart;
import javafx.scene.chart.XYChart;
import javafx.scene.control.Label;

import java.util.Map;

/** Статистика сети (администратор): показатели и диаграммы JavaFX Charts */
public class StatisticsController implements Refreshable {

    @FXML
    private Label usersLabel;
    @FXML
    private Label bookingsLabel;
    @FXML
    private Label waitLabel;
    @FXML
    private PieChart statusChart;
    @FXML
    private BarChart<String, Number> restaurantChart;
    @FXML
    private BarChart<String, Number> hourChart;
    @FXML
    private BarChart<String, Number> ratingChart;

    @FXML
    private void initialize() {
        for (BarChart<String, Number> chart : java.util.List.of(restaurantChart, hourChart, ratingChart)) {
            chart.setAnimated(false);
        }
        statusChart.setAnimated(false);
    }

    @Override
    public void refresh() {
        Fx.async("Не удалось загрузить статистику", () -> Session.api().statistics(), this::show);
    }

    @FXML
    private void onRefresh() {
        refresh();
    }

    private void show(Statistics s) {
        usersLabel.setText(String.valueOf(s.totalUsers()));
        bookingsLabel.setText(String.valueOf(s.totalBookings()));
        waitLabel.setText(waitText(s.averageWaitMinutes()));

        statusChart.getData().clear();
        s.bookingsByStatus().forEach((status, count) -> {
            if (count > 0) {
                statusChart.getData().add(new PieChart.Data(status + " (" + count + ")", count));
            }
        });
        statusChart.setTitle(statusChart.getData().isEmpty()
                ? "Бронирования по статусам — данных пока нет" : "Бронирования по статусам");

        fill(restaurantChart, s.bookingsByRestaurant());
        Map<String, Long> byHour = new java.util.LinkedHashMap<>();
        s.bookingsByHour().forEach((hour, count) -> byHour.put(String.format("%02d:00", hour), count));
        fill(hourChart, byHour);
        fill(ratingChart, s.ratingByRestaurant());
    }

    /** Время ожидания в понятном виде: минуты или часы и минуты */
    static String waitText(double minutes) {
        if (minutes <= 0) {
            return "нет данных";
        }
        long total = Math.round(minutes);
        if (total < 60) {
            return total + " мин";
        }
        return (total / 60) + " ч " + (total % 60) + " мин";
    }

    private static void fill(BarChart<String, Number> chart, Map<String, ? extends Number> data) {
        XYChart.Series<String, Number> series = new XYChart.Series<>();
        data.forEach((key, value) -> series.getData().add(new XYChart.Data<>(key, value)));
        chart.getData().setAll(java.util.List.of(series));
    }
}
