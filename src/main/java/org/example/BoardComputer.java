package org.example;

import javafx.application.Application;
import javafx.application.Platform;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.chart.LineChart;
import javafx.scene.chart.NumberAxis;
import javafx.scene.chart.XYChart;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressBar;
import javafx.scene.layout.*;
import javafx.scene.paint.Color;
import javafx.scene.shape.ArcType;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;
import javafx.stage.Stage;

import java.util.List;
import java.util.Locale;

public class BoardComputer extends Application {

    private static final String TELEMETRY_URL = "http://127.0.0.1:8080/telemetry";
    private static final double TANK_CAPACITY_LITERS = 50.0;
    private static final int MAX_CHART_POINTS = 60;

    private final WarningEvaluator warningEvaluator = new WarningEvaluator();
    private TelemetryClient telemetryClient;

    private final Label connectionLabel = new Label("Нет связи с автомобилем");
    private final Label engineStateLabel = new Label("ДВИГАТЕЛЬ: ВЫКЛ");
    private final Label gearLabel = new Label("ПЕРЕДАЧА: -");
    private final Label metaLabel = new Label("Время: 0 с | Кадр: #0");

    private final GaugeCanvas speedGauge = new GaugeCanvas("СКОРОСТЬ", "км/ч", 240, Color.DODGERBLUE);
    private final GaugeCanvas rpmGauge = new GaugeCanvas("ОБОРОТЫ", "об/мин", 8000, Color.ORANGE);

    private final ProgressBar fuelBar = new ProgressBar(0);
    private final Label fuelDetailsLabel = new Label("Топливо: 0.0 / 50.0 л");

    private final Label flTireLabel = new Label("Переднее левое: -- бар");
    private final Label frTireLabel = new Label("Переднее правое: -- бар");
    private final Label rlTireLabel = new Label("Заднее левое: -- бар");
    private final Label rrTireLabel = new Label("Заднее правое: -- бар");

    private final Label coolantLabel = new Label("ОЖ: -- °C");
    private final Label oilLabel = new Label("Масло: -- %");
    private final Label voltageLabel = new Label("Сеть: -- В");
    private final Label outsideTempLabel = new Label("За бортом: -- °C");
    private final Label consumptionLabel = new Label("Расход: --");

    private final VBox warningsBox = new VBox(6);
    private final XYChart.Series<Number, Number> speedSeries = new XYChart.Series<>();

    @Override
    public void start(Stage stage) {
        BorderPane root = new BorderPane();
        root.setPadding(new Insets(14));
        root.setStyle("-fx-background-color: #12161f;");

        root.setTop(buildTopBar());
        root.setCenter(buildCenterGrid());
        root.setBottom(buildBottomWarningsPanel());

        Scene scene = new Scene(root, 1120, 720);
        stage.setTitle("Бортовой компьютер — Виртуальный автомобиль");
        stage.setScene(scene);
        stage.show();

        telemetryClient = new TelemetryClient(
                TELEMETRY_URL,
                data -> Platform.runLater(() -> applyTelemetry(data)),
                connected -> Platform.runLater(() -> {
                    if (connected) {
                        setConnectedState();
                    } else {
                        setDisconnectedState();
                    }
                })
        );
        telemetryClient.start();
    }

    @Override
    public void stop() {
        if (telemetryClient != null) {
            telemetryClient.stop();
        }
    }

    private HBox buildTopBar() {
        HBox top = new HBox(16);
        top.setPadding(new Insets(10, 14, 10, 14));
        top.setAlignment(Pos.CENTER_LEFT);
        top.setStyle("-fx-background-color: #1c2230; -fx-background-radius: 8;");

        connectionLabel.setFont(Font.font("System", FontWeight.BOLD, 14));
        setDisconnectedState();

        engineStateLabel.setFont(Font.font("System", FontWeight.BOLD, 14));
        engineStateLabel.setTextFill(Color.LIGHTGRAY);

        gearLabel.setFont(Font.font("System", FontWeight.BOLD, 18));
        gearLabel.setTextFill(Color.CYAN);
        gearLabel.setStyle("-fx-background-color: #10141d; -fx-padding: 4 12; -fx-background-radius: 6;");

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        metaLabel.setFont(Font.font("System", 13));
        metaLabel.setTextFill(Color.SILVER);

        top.getChildren().addAll(connectionLabel, engineStateLabel, gearLabel, spacer, metaLabel);
        return top;
    }

    private GridPane buildCenterGrid() {
        GridPane grid = new GridPane();
        grid.setHgap(14);
        grid.setVgap(14);
        grid.setPadding(new Insets(14, 0, 14, 0));

        VBox leftCol = new VBox(12);
        leftCol.setPrefWidth(360);

        HBox gaugesRow = new HBox(10);
        gaugesRow.setAlignment(Pos.CENTER);
        gaugesRow.getChildren().addAll(speedGauge, rpmGauge);

        VBox fuelCard = createCard("УРОВЕНЬ ТОПЛИВА");
        fuelBar.setMaxWidth(Double.MAX_VALUE);
        fuelBar.setPrefHeight(22);
        fuelDetailsLabel.setTextFill(Color.WHITE);
        fuelDetailsLabel.setFont(Font.font("System", FontWeight.BOLD, 13));
        fuelCard.getChildren().addAll(fuelBar, fuelDetailsLabel);

        VBox gaugesCard = createCard("ПРИБОРЫ");
        gaugesCard.getChildren().add(gaugesRow);

        leftCol.getChildren().addAll(gaugesCard, fuelCard);

        VBox midCol = new VBox(12);
        midCol.setPrefWidth(340);

        VBox tiresCard = createCard("ДАВЛЕНИЕ В ШИНАХ");
        GridPane tiresGrid = new GridPane();
        tiresGrid.setHgap(10);
        tiresGrid.setVgap(10);
        tiresGrid.setAlignment(Pos.CENTER);

        styleTireLabel(flTireLabel);
        styleTireLabel(frTireLabel);
        styleTireLabel(rlTireLabel);
        styleTireLabel(rrTireLabel);

        tiresGrid.add(flTireLabel, 0, 0);
        tiresGrid.add(frTireLabel, 1, 0);
        tiresGrid.add(rlTireLabel, 0, 1);
        tiresGrid.add(rrTireLabel, 1, 1);
        tiresCard.getChildren().add(tiresGrid);

        VBox paramsCard = createCard("ПОКАЗАТЕЛИ СИСТЕМ");
        for (Label lbl : List.of(coolantLabel, oilLabel, voltageLabel, outsideTempLabel, consumptionLabel)) {
            lbl.setTextFill(Color.WHITE);
            lbl.setFont(Font.font("System", 14));
            paramsCard.getChildren().add(lbl);
        }

        midCol.getChildren().addAll(tiresCard, paramsCard);

        VBox rightCol = new VBox(12);
        GridPane.setHgrow(rightCol, Priority.ALWAYS);

        VBox chartCard = createCard("ДИНАМИКА СКОРОСТИ ВО ВРЕМЕНИ");
        NumberAxis xAxis = new NumberAxis();
        xAxis.setLabel("Время поездки (с)");
        xAxis.setForceZeroInRange(false);
        xAxis.setTickLabelFill(Color.LIGHTGRAY);

        NumberAxis yAxis = new NumberAxis(0, 240, 40);
        yAxis.setLabel("Скорость (км/ч)");
        yAxis.setTickLabelFill(Color.LIGHTGRAY);

        LineChart<Number, Number> chart = new LineChart<>(xAxis, yAxis);
        chart.setAnimated(false);
        chart.setCreateSymbols(false);
        chart.setLegendVisible(false);
        chart.setPrefHeight(420);
        speedSeries.setName("Скорость");
        chart.getData().add(speedSeries);

        chartCard.getChildren().add(chart);
        rightCol.getChildren().add(chartCard);

        grid.add(leftCol, 0, 0);
        grid.add(midCol, 1, 0);
        grid.add(rightCol, 2, 0);
        return grid;
    }

    private VBox buildBottomWarningsPanel() {
        VBox card = createCard("ПРЕДУПРЕЖДЕНИЯ");
        warningsBox.setPrefHeight(95);
        Label okLabel = new Label("Активных предупреждений нет");
        okLabel.setTextFill(Color.LIGHTGREEN);
        okLabel.setFont(Font.font("System", FontWeight.BOLD, 13));
        warningsBox.getChildren().add(okLabel);
        card.getChildren().add(warningsBox);
        return card;
    }

    private VBox createCard(String title) {
        VBox box = new VBox(8);
        box.setPadding(new Insets(12));
        box.setStyle("-fx-background-color: #1c2230; -fx-background-radius: 8;");

        Label titleLbl = new Label(title);
        titleLbl.setFont(Font.font("System", FontWeight.BOLD, 12));
        titleLbl.setTextFill(Color.web("#9aa5b4"));

        box.getChildren().add(titleLbl);
        return box;
    }

    private void styleTireLabel(Label label) {
        label.setPrefWidth(150);
        label.setWrapText(true);
        label.setFont(Font.font("System", FontWeight.BOLD, 12));
        label.setTextFill(Color.WHITE);
        label.setStyle("-fx-background-color: #12161f; -fx-padding: 8; -fx-background-radius: 6;");
    }

    private void setDisconnectedState() {
        connectionLabel.setText("Нет связи с автомобилем");
        connectionLabel.setTextFill(Color.web("#ff5c5c"));
        connectionLabel.setStyle("-fx-background-color: #3a181e; -fx-padding: 4 10; -fx-background-radius: 6;");
    }

    private void setConnectedState() {
        connectionLabel.setText("Связь активна");
        connectionLabel.setTextFill(Color.web("#4ade80"));
        connectionLabel.setStyle("-fx-background-color: #153324; -fx-padding: 4 10; -fx-background-radius: 6;");
    }

    private void applyTelemetry(TelemetryData d) {
        setConnectedState();

        metaLabel.setText(String.format(Locale.US, "Время: %d с | Кадр: #%d", d.tripSeconds(), d.sequence()));

        if (d.engineRunning()) {
            engineStateLabel.setText("ДВИГАТЕЛЬ: ЗАПУЩЕН");
            engineStateLabel.setTextFill(Color.web("#4ade80"));
        } else {
            engineStateLabel.setText("ДВИГАТЕЛЬ: ЗАГЛУШЁН");
            engineStateLabel.setTextFill(Color.web("#f87171"));
        }

        gearLabel.setText("ПЕРЕДАЧА: " + d.gear());

        speedGauge.setValue(d.speedKmh());
        rpmGauge.setValue(d.rpm());

        double ratio = Math.max(0.0, Math.min(1.0, d.fuelLiters() / TANK_CAPACITY_LITERS));
        fuelBar.setProgress(ratio);
        fuelDetailsLabel.setText(String.format(Locale.US, "Остаток: %.2f / %.0f л (%.0f%%)",
                d.fuelLiters(), TANK_CAPACITY_LITERS, ratio * 100.0));

        updateTire(flTireLabel, "Переднее левое", d.tireFrontLeftBar());
        updateTire(frTireLabel, "Переднее правое", d.tireFrontRightBar());
        updateTire(rlTireLabel, "Заднее левое", d.tireRearLeftBar());
        updateTire(rrTireLabel, "Заднее правое", d.tireRearRightBar());

        coolantLabel.setText(String.format(Locale.US, "Охлаждающая жидкость: %.1f °C", d.coolantC()));
        coolantLabel.setTextFill(d.coolantC() >= WarningEvaluator.HIGH_COOLANT_C
                ? Color.web("#ff5c5c") : Color.WHITE);

        oilLabel.setText(String.format(Locale.US, "Уровень масла: %.1f %%", d.oilPercent()));
        oilLabel.setTextFill(d.oilPercent() < WarningEvaluator.LOW_OIL_PERCENT
                ? Color.web("#ff5c5c") : Color.WHITE);

        voltageLabel.setText(String.format(Locale.US, "Напряжение сети: %.2f В", d.voltageV()));
        outsideTempLabel.setText(String.format(Locale.US, "Температура воздуха: %.1f °C", d.outsideC()));
        consumptionLabel.setText(warningEvaluator.formatConsumption(d));

        speedSeries.getData().add(new XYChart.Data<>(d.tripSeconds(), d.speedKmh()));
        if (speedSeries.getData().size() > MAX_CHART_POINTS) {
            speedSeries.getData().remove(0);
        }

        renderWarnings(warningEvaluator.evaluate(d));
    }

    private void updateTire(Label label, String name, double bar) {
        boolean low = bar < WarningEvaluator.LOW_TIRE_BAR;
        label.setText(String.format(Locale.US, "%s:\n%.2f бар", name, bar));
        label.setTextFill(low ? Color.web("#ff6b6b") : Color.web("#e2e8f0"));
        label.setStyle(low
                ? "-fx-background-color: #3b171d; -fx-padding: 8; -fx-background-radius: 6; -fx-border-color: #ff6b6b; -fx-border-radius: 6;"
                : "-fx-background-color: #12161f; -fx-padding: 8; -fx-background-radius: 6;");
    }

    private void renderWarnings(List<String> active) {
        warningsBox.getChildren().clear();
        if (active.isEmpty()) {
            Label ok = new Label("Активных предупреждений нет");
            ok.setTextFill(Color.web("#4ade80"));
            ok.setFont(Font.font("System", FontWeight.BOLD, 13));
            warningsBox.getChildren().add(ok);
        } else {
            for (String msg : active) {
                Label warn = new Label("⚠ " + msg);
                warn.setTextFill(Color.web("#ff6b6b"));
                warn.setFont(Font.font("System", FontWeight.BOLD, 13));
                warningsBox.getChildren().add(warn);
            }
        }
    }

    private static class GaugeCanvas extends VBox {
        private final Canvas canvas = new Canvas(155, 130);
        private final String title;
        private final String unit;
        private final double maxValue;
        private final Color accentColor;
        private double value = 0;

        GaugeCanvas(String title, String unit, double maxValue, Color accentColor) {
            this.title = title;
            this.unit = unit;
            this.maxValue = maxValue;
            this.accentColor = accentColor;
            setAlignment(Pos.CENTER);
            getChildren().add(canvas);
            redraw();
        }

        void setValue(double value) {
            this.value = Math.max(0, value);
            redraw();
        }

        private void redraw() {
            GraphicsContext gc = canvas.getGraphicsContext2D();
            double w = canvas.getWidth();
            double h = canvas.getHeight();
            gc.clearRect(0, 0, w, h);

            double arcSize = 104;
            double x = (w - arcSize) / 2.0;
            double y = 10;

            gc.setStroke(Color.web("#2d3748"));
            gc.setLineWidth(11);
            gc.strokeArc(x, y, arcSize, arcSize, 210, -240, ArcType.OPEN);

            double ratio = Math.min(1.0, value / maxValue);
            gc.setStroke(accentColor);
            gc.setLineWidth(11);
            gc.strokeArc(x, y, arcSize, arcSize, 210, -240 * ratio, ArcType.OPEN);

            gc.setFill(Color.WHITE);
            gc.setFont(Font.font("System", FontWeight.BOLD, 15));
            String valText = value % 1 == 0
                    ? String.format(Locale.US, "%.0f", value)
                    : String.format(Locale.US, "%.1f", value);
            gc.fillText(valText, x + 22, y + 60);

            gc.setFill(Color.LIGHTGRAY);
            gc.setFont(Font.font("System", 11));
            gc.fillText(unit, x + 26, y + 76);

            gc.setFill(Color.SILVER);
            gc.setFont(Font.font("System", FontWeight.BOLD, 11));
            gc.fillText(title, x + 16, h - 4);
        }
    }
}
