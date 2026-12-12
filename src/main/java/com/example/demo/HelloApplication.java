package com.example.demo;

import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.application.Application;
import javafx.application.Platform;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;
import javafx.scene.control.*;
import javafx.util.Duration;

import java.io.IOException;
import java.util.List;
import java.util.concurrent.CompletionException;

public class HelloApplication extends Application {

    private final WeatherService weatherService = new WeatherService();

    private final ObservableList<WeatherRecord> histData = FXCollections.observableArrayList();
    private static final String CITY = WeatherService.DEFAULT_CITY;

    private Label temp;
    private Label wind;
    private Label update;
    private Label error;
    private Button refresh;
    private Timeline autoRefresh;


    @Override
    public void start(Stage stage) throws IOException {
        VBox root = new VBox();

        HBox top = new HBox();

        //POGODA
        VBox weatherInfo = new VBox(10);
        weatherInfo.setId("weather-info");

        Label city = new Label(CITY);
        city.setId("city");

        temp = new Label("-- °C");
        temp.setId("temp");

        wind = new Label("Prędkość wiatru: -- km/h");
        wind.setId("wind");

        update = new Label("Ostatnie odświeżenie: brak");
        update.setId("update");

        error = new Label("");
        error.setId("error");

        weatherInfo.getChildren().addAll(city, temp, wind, update, error);

        //GUZIK
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        VBox buttons = new VBox();
        buttons.setId("buttons");
        buttons.setAlignment(Pos.CENTER);

        refresh = new Button("↻");
        refresh.setId("refresh");
        refresh.setAlignment(Pos.CENTER);
        refresh.setTooltip(new Tooltip("Pobierz pogodę"));
        refresh.setOnAction(e -> pobierzPogode());

        buttons.getChildren().addAll(refresh);
        top.getChildren().addAll(weatherInfo, spacer, buttons);

        //HISTORIA REJESTRU

        VBox history = new VBox();
        VBox.setVgrow(history, Priority.ALWAYS);

        Label historyTitle = new Label("Historia odczytów");
        historyTitle.setId("history-title");

        TableView<WeatherRecord> tab = new TableView<>(histData);
        tab.setId("tab");
        tab.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        VBox.setVgrow(tab, Priority.ALWAYS);

        TableColumn<WeatherRecord, String> dateCol = new TableColumn<>("Data");
        dateCol.setCellValueFactory(cell -> new SimpleStringProperty(cell.getValue().date()));
        TableColumn<WeatherRecord, String> cityCol = new TableColumn<>("Miejscowość");
        cityCol.setCellValueFactory(cell -> new SimpleStringProperty(cell.getValue().city()));
        TableColumn<WeatherRecord, String> tempCol = new TableColumn<>("Temp. °C");
        tempCol.setCellValueFactory(cell -> new SimpleStringProperty(cell.getValue().temperature()));
        TableColumn<WeatherRecord, String> windCol = new TableColumn<>("Pr. Wiatru km/h");
        windCol.setCellValueFactory(cell -> new SimpleStringProperty(cell.getValue().windSpeed()));

        tab.getColumns().setAll(List.of(dateCol, cityCol, tempCol, windCol));
        tab.setPlaceholder(new Label("Brak zapisanych odczytów"));

        history.getChildren().addAll(historyTitle, tab);

        root.getChildren().addAll(top, history);



        Scene scene = new Scene(root, 500, 620);
        scene.getStylesheets().add(getClass().getResource("style.css").toExternalForm());

        stage.setTitle("Pogoda");
        stage.setScene(scene);
        stage.show();

        autoRefresh = new Timeline(new KeyFrame(Duration.seconds(60), e -> pobierzPogode()));
        autoRefresh.setCycleCount(Timeline.INDEFINITE);
        pobierzPogode();
    }

    private void pobierzPogode() {
        autoRefresh.playFromStart();
        refresh.setDisable(true);
        error.setText("");

        weatherService.fetchWeatherAsync()
                .thenAccept(data -> Platform.runLater(() -> {
                    temp.setText(data.formattedTemperature());
                    wind.setText("Prędkość wiatru: " + data.formattedWindSpeed());
                    update.setText("Ostatnie odświeżenie: " + data.updateTime());
                    histData.add(0, data.record());
                    refresh.setDisable(false);
                }))
                .exceptionally(ex -> {
                    Throwable cause = ex instanceof CompletionException && ex.getCause() != null ? ex.getCause() : ex;
                    String message = cause instanceof WeatherException
                            ? cause.getMessage()
                            : "Brak połączenia z internetem lub serwerem.";
                    Platform.runLater(() -> showError(message));
                    return null;
                });
    }

    private void showError(String message) {
        error.setText(message);
        refresh.setDisable(false);
    }

    public static void main(String[] args) {
        launch();
    }
}
