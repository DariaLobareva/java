package com.example.restaurant.client.controller;

import javafx.fxml.FXML;
import javafx.scene.control.Label;
import javafx.stage.Stage;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.Properties;

/** Окно «Об авторе»: данные берутся из файла about.properties (его легко отредактировать) */
public class AboutController {

    @FXML
    private Label nameLabel;
    @FXML
    private Label groupLabel;
    @FXML
    private Label universityLabel;
    @FXML
    private Label topicLabel;
    @FXML
    private Label contactsLabel;
    @FXML
    private Label datesLabel;
    @FXML
    private Label experienceLabel;

    @FXML
    private void initialize() {
        Properties p = load();
        nameLabel.setText(p.getProperty("author.name", "—"));
        groupLabel.setText(p.getProperty("author.group", "—"));
        universityLabel.setText(p.getProperty("author.university", "—"));
        topicLabel.setText(p.getProperty("project.topic", "—"));
        contactsLabel.setText(p.getProperty("author.contacts", "—"));
        datesLabel.setText(p.getProperty("project.start", "—") + " — " + p.getProperty("project.end", "—"));
        experienceLabel.setText(p.getProperty("author.experience", "—"));
    }

    static Properties load() {
        Properties p = new Properties();
        try (InputStream in = AboutController.class.getResourceAsStream("/com/example/restaurant/client/about.properties")) {
            if (in != null) {
                p.load(new InputStreamReader(in, StandardCharsets.UTF_8));
            }
        } catch (IOException e) {
            System.getLogger(AboutController.class.getName())
                    .log(System.Logger.Level.WARNING, "Не удалось прочитать about.properties");
        }
        return p;
    }

    @FXML
    private void onClose() {
        ((Stage) nameLabel.getScene().getWindow()).close();
    }
}
