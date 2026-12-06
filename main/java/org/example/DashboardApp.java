package org.example;

import javafx.application.Application;
import javafx.application.Platform;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.geometry.VPos;
import javafx.scene.Scene;
import javafx.scene.chart.LineChart;
import javafx.scene.chart.NumberAxis;
import javafx.scene.chart.XYChart;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressBar;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.ColumnConstraints;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Pane;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.paint.CycleMethod;
import javafx.scene.paint.LinearGradient;
import javafx.scene.paint.Stop;
import javafx.scene.shape.Circle;
import javafx.scene.shape.Line;
import javafx.scene.shape.Rectangle;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;
import javafx.scene.text.Text;
import javafx.scene.transform.Rotate;
import javafx.stage.Stage;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class DashboardApp extends Application {

    private static final Locale RU = Locale.forLanguageTag("ru-RU");
    private static final int MAX_POINTS = 90;

    private TelemetryClient client;

    private Label connBadge;
    private Label engineBadge;
    private Label gearLabel;
    private Label tripLabel;
    private Label seqLabel;
    private Label offlineBanner;

    private Dial speedDial;
    private Dial rpmDial;

    private ProgressBar fuelBar;
    private Label fuelText;
    private Label fuelRateText;

    private TireSlot tireFl;
    private TireSlot tireFr;
    private TireSlot tireRl;
    private TireSlot tireRr;

    private Label coolantLbl;
    private Label oilLbl;
    private Label voltageLbl;
    private Label outsideLbl;

    private XYChart.Series<Number, Number> speedSeries;
    private VBox warningsBox;

    @Override
    public void start(Stage stage) {
        BorderPane root = new BorderPane();
        root.getStyleClass().add("root-pane");
        root.setPadding(new Insets(16));

        offlineBanner = new Label("Нет связи с автомобилем — ожидание потока 127.0.0.1:8080/telemetry");
        offlineBanner.getStyleClass().add("offline-banner");
        offlineBanner.setMaxWidth(Double.MAX_VALUE);

        warningsBox = new VBox(6);

        VBox bottom = new VBox(10, offlineBanner, wrapCard("ПРЕДУПРЕЖДЕНИЯ", warningsBox));
        root.setTop(buildTopBar());
        root.setCenter(buildCenter());
        root.setBottom(bottom);

        Scene scene = new Scene(root, 1240, 760);
        var css = getClass().getResource("/styles/dark-dash.css");
        if (css != null) scene.getStylesheets().add(css.toExternalForm());

        stage.setTitle("Бортовой компьютер");
        stage.setMinWidth(1020);
        stage.setMinHeight(680);
        stage.setScene(scene);
        stage.show();

        setConnected(false);
        client = new TelemetryClient(
                d -> Platform.runLater(() -> updateUi(d)),
                ok -> Platform.runLater(() -> setConnected(ok))
        );
        client.start();
    }

    @Override
    public void stop() {
        if (client != null) client.stop();
    }

    private HBox buildTopBar() {
        connBadge = badge("Нет связи с автомобилем", "badge-offline");
        engineBadge = badge("ДВИГАТЕЛЬ: ВЫКЛ", "badge-neutral");

        gearLabel = new Label("—");
        gearLabel.getStyleClass().add("gear-box");
        Label gearCap = muted("КПП");
        HBox gearBox = new HBox(8, gearCap, gearLabel);
        gearBox.setAlignment(Pos.CENTER);

        tripLabel = new Label("В пути: 00:00");
        tripLabel.getStyleClass().add("meta-text");
        seqLabel = muted("#0");

        Region gap = new Region();
        HBox.setHgrow(gap, Priority.ALWAYS);

        HBox bar = new HBox(14, connBadge, engineBadge, gearBox, gap, tripLabel, seqLabel);
        bar.setAlignment(Pos.CENTER_LEFT);
        bar.getStyleClass().add("card");
        bar.setPadding(new Insets(10, 16, 10, 16));
        return bar;
    }

    private GridPane buildCenter() {
        GridPane grid = new GridPane();
        grid.setHgap(14);
        grid.setVgap(14);
        grid.setPadding(new Insets(14, 0, 14, 0));

        for (int w : new int[]{35, 34, 31}) {
            ColumnConstraints cc = new ColumnConstraints();
            cc.setPercentWidth(w);
            grid.getColumnConstraints().add(cc);
        }

        speedDial = new Dial("КМ/Ч", 0, 240, 20, 10, true);
        rpmDial = new Dial("ОБ/МИН", 0, 8000, 1000, 500, false);
        VBox.setVgrow(speedDial, Priority.ALWAYS);
        VBox.setVgrow(rpmDial, Priority.ALWAYS);

        VBox left = new VBox(14, speedDial, rpmDial);
        VBox center = new VBox(14, buildFuelCard(), buildTiresCard());
        VBox.setVgrow(center.getChildren().get(1), Priority.ALWAYS);

        VBox chartCard = buildChartCard();
        VBox.setVgrow(chartCard, Priority.ALWAYS);
        VBox right = new VBox(14, chartCard, buildSystemsCard());

        grid.add(left, 0, 0);
        grid.add(center, 1, 0);
        grid.add(right, 2, 0);
        return grid;
    }

    private VBox buildFuelCard() {
        fuelText = new Label("— / 50 л");
        fuelText.getStyleClass().add("card-value-sm");
        Region sp = new Region();
        HBox.setHgrow(sp, Priority.ALWAYS);
        Label title = new Label("ТОПЛИВО");
        title.getStyleClass().add("card-title");
        HBox top = new HBox(title, sp, fuelText);
        top.setAlignment(Pos.CENTER_LEFT);

        fuelBar = new ProgressBar(0);
        fuelBar.setMaxWidth(Double.MAX_VALUE);
        fuelBar.setPrefHeight(16);
        fuelBar.getStyleClass().add("fuel-bar");

        Region s1 = new Region();
        Region s2 = new Region();
        HBox.setHgrow(s1, Priority.ALWAYS);
        HBox.setHgrow(s2, Priority.ALWAYS);
        HBox ticks = new HBox(tick("0"), s1, tick("25 л"), s2, tick("50 л"));

        fuelRateText = new Label("Расход: —");
        fuelRateText.getStyleClass().add("sub-metric");

        return wrapCard(null, new VBox(10, top, fuelBar, ticks, fuelRateText));
    }

    private VBox buildTiresCard() {
        tireFl = new TireSlot("ПЛ", true);
        tireFr = new TireSlot("ПП", false);
        tireRl = new TireSlot("ЗЛ", true);
        tireRr = new TireSlot("ЗП", false);

        Pane carPane = createLada2107TopDown();

        GridPane layout = new GridPane();
        layout.setAlignment(Pos.CENTER);
        layout.setHgap(4);
        layout.setVgap(14);

        layout.add(tireFl, 0, 0);
        layout.add(carPane, 1, 0, 1, 2);
        layout.add(tireFr, 2, 0);
        layout.add(tireRl, 0, 1);
        layout.add(tireRr, 2, 1);

        GridPane.setValignment(tireFl, VPos.TOP);
        GridPane.setValignment(tireFr, VPos.TOP);
        GridPane.setValignment(tireRl, VPos.BOTTOM);
        GridPane.setValignment(tireRr, VPos.BOTTOM);

        GridPane.setMargin(tireFl, new Insets(16, 0, 0, 0));
        GridPane.setMargin(tireFr, new Insets(16, 0, 0, 0));
        GridPane.setMargin(tireRl, new Insets(0, 0, 16, 0));
        GridPane.setMargin(tireRr, new Insets(0, 0, 16, 0));

        VBox block = new VBox(4, smallCap("ПЕРЕД"), layout, smallCap("ЗАД"));
        block.setAlignment(Pos.CENTER);

        return wrapCard("ДАВЛЕНИЕ В ШИНАХ", block);
    }

    private static Pane createLada2107TopDown() {
        double w = 84;
        double h = 168;
        Pane p = new Pane();
        p.setPrefSize(w, h);
        p.setMinSize(w, h);
        p.setMaxSize(w, h);

        Rectangle mirrorL = new Rectangle(4, 52, 8, 12);
        mirrorL.setArcWidth(4);
        mirrorL.setArcHeight(4);
        mirrorL.setFill(Color.web("#252d3a"));
        mirrorL.setStroke(Color.web("#64748b"));

        Rectangle mirrorR = new Rectangle(w - 12, 52, 8, 12);
        mirrorR.setArcWidth(4);
        mirrorR.setArcHeight(4);
        mirrorR.setFill(Color.web("#252d3a"));
        mirrorR.setStroke(Color.web("#64748b"));

        Rectangle body = new Rectangle(11, 4, w - 22, h - 8);
        body.setArcWidth(14);
        body.setArcHeight(14);
        body.setFill(new LinearGradient(
                0, 0, 1, 0, true, CycleMethod.NO_CYCLE,
                new Stop(0, Color.web("#2b3648")),
                new Stop(0.5, Color.web("#3b4a61")),
                new Stop(1, Color.web("#252f3e"))
        ));
        body.setStroke(Color.web("#7c8ea6"));
        body.setStrokeWidth(1.5);

        Rectangle grille = new Rectangle(22, 6, w - 44, 11);
        grille.setArcWidth(3);
        grille.setArcHeight(3);
        grille.setFill(Color.web("#141920"));
        grille.setStroke(Color.web("#cbd5e1"));
        grille.setStrokeWidth(1.3);

        Rectangle headL = new Rectangle(14, 7, 7, 7);
        headL.setArcWidth(2);
        headL.setArcHeight(2);
        headL.setFill(Color.web("#e2e8f0"));

        Rectangle headR = new Rectangle(w - 21, 7, 7, 7);
        headR.setArcWidth(2);
        headR.setArcHeight(2);
        headR.setFill(Color.web("#e2e8f0"));

        Rectangle hoodLine = new Rectangle(15, 20, w - 30, 22);
        hoodLine.setArcWidth(5);
        hoodLine.setArcHeight(5);
        hoodLine.setFill(Color.web("#ffffff", 0.04));
        hoodLine.setStroke(Color.web("#64748b", 0.55));
        hoodLine.setStrokeWidth(1);

        Rectangle windshield = new Rectangle(16, 44, w - 32, 18);
        windshield.setArcWidth(5);
        windshield.setArcHeight(5);
        windshield.setFill(Color.web("#111827"));
        windshield.setStroke(Color.web("#94a3b8", 0.6));
        windshield.setStrokeWidth(1);

        Rectangle roof = new Rectangle(17, 64, w - 34, 52);
        roof.setArcWidth(7);
        roof.setArcHeight(7);
        roof.setFill(Color.web("#334155"));
        roof.setStroke(Color.web("#64748b", 0.65));
        roof.setStrokeWidth(1);

        Rectangle rearGlass = new Rectangle(16, 118, w - 32, 16);
        rearGlass.setArcWidth(5);
        rearGlass.setArcHeight(5);
        rearGlass.setFill(Color.web("#111827"));
        rearGlass.setStroke(Color.web("#94a3b8", 0.6));
        rearGlass.setStrokeWidth(1);

        Rectangle trunk = new Rectangle(15, 136, w - 30, 18);
        trunk.setArcWidth(5);
        trunk.setArcHeight(5);
        trunk.setFill(Color.web("#ffffff", 0.04));
        trunk.setStroke(Color.web("#64748b", 0.55));
        trunk.setStrokeWidth(1);

        Rectangle tailL = new Rectangle(14, h - 13, 12, 5);
        tailL.setArcWidth(2);
        tailL.setArcHeight(2);
        tailL.setFill(Color.web("#ef4444"));

        Rectangle tailR = new Rectangle(w - 26, h - 13, 12, 5);
        tailR.setArcWidth(2);
        tailR.setArcHeight(2);
        tailR.setFill(Color.web("#ef4444"));

        p.getChildren().addAll(
                mirrorL, mirrorR, body,
                hoodLine, grille, headL, headR,
                windshield, roof, rearGlass, trunk,
                tailL, tailR
        );
        return p;
    }

    private VBox buildChartCard() {
        NumberAxis x = new NumberAxis();
        x.setLabel("Время, с");
        x.setForceZeroInRange(false);
        x.setAutoRanging(true);

        NumberAxis y = new NumberAxis(0, 220, 40);
        y.setLabel("км/ч");

        LineChart<Number, Number> chart = new LineChart<>(x, y);
        chart.setAnimated(false);
        chart.setCreateSymbols(false);
        chart.setLegendVisible(false);
        chart.getStyleClass().add("speed-chart");
        VBox.setVgrow(chart, Priority.ALWAYS);

        speedSeries = new XYChart.Series<>();
        chart.getData().add(speedSeries);

        return wrapCard("СКОРОСТЬ ВО ВРЕМЕНИ", chart);
    }

    private VBox buildSystemsCard() {
        coolantLbl = metricVal("— °C");
        oilLbl = metricVal("— %");
        voltageLbl = metricVal("— В");
        outsideLbl = metricVal("— °C");

        GridPane g = new GridPane();
        g.setHgap(16);
        g.setVgap(10);
        g.add(metricBlock("Охлаждение", coolantLbl), 0, 0);
        g.add(metricBlock("Масло", oilLbl), 1, 0);
        g.add(metricBlock("Сеть", voltageLbl), 0, 1);
        g.add(metricBlock("На улице", outsideLbl), 1, 1);

        return wrapCard("ПОКАЗАНИЯ", g);
    }

    private void setConnected(boolean ok) {
        offlineBanner.setVisible(!ok);
        offlineBanner.setManaged(!ok);
        connBadge.getStyleClass().removeAll("badge-online", "badge-offline");
        connBadge.setText(ok ? "СВЯЗЬ АКТИВНА" : "Нет связи с автомобилем");
        connBadge.getStyleClass().add(ok ? "badge-online" : "badge-offline");
    }

    private void updateUi(TelemetryData d) {
        setConnected(true);
        seqLabel.setText("#" + d.sequence());
        tripLabel.setText(String.format(RU, "В пути: %02d:%02d", d.tripSeconds() / 60, d.tripSeconds() % 60));

        engineBadge.getStyleClass().removeAll("badge-engine-on", "badge-neutral");
        engineBadge.setText(d.engineRunning() ? "ДВИГАТЕЛЬ: ЗАПУЩЕН" : "ДВИГАТЕЛЬ: ЗАГЛУШЁН");
        engineBadge.getStyleClass().add(d.engineRunning() ? "badge-engine-on" : "badge-neutral");

        String gear = d.gear() != null && !d.gear().isBlank() ? d.gear() : "—";
        gearLabel.setText(gear);

        speedDial.setValue(d.speedKmh(), d.speedKmh(), gear);
        rpmDial.setValue(d.rpm(), d.rpm() / 100, gear);

        double ratio = Math.clamp(d.fuelLiters() / TelemetryData.TANK_CAPACITY, 0.0, 1.0);
        fuelBar.setProgress(ratio);
        fuelText.setText(String.format(RU, "%.1f / 50 л", d.fuelLiters()));
        fuelBar.getStyleClass().removeAll("fuel-low");
        if (ratio <= 0.15) fuelBar.getStyleClass().add("fuel-low");

        if (d.speedKmh() > 0) {
            fuelRateText.setText(String.format(RU, "Расход: %.1f л/100 км", (100.0 * d.fuelRateLph()) / d.speedKmh()));
        } else {
            fuelRateText.setText(String.format(RU, "Расход: %.2f л/ч", d.fuelRateLph()));
        }

        tireFl.setBar(d.tireFrontLeftBar());
        tireFr.setBar(d.tireFrontRightBar());
        tireRl.setBar(d.tireRearLeftBar());
        tireRr.setBar(d.tireRearRightBar());

        coolantLbl.setText(String.format(RU, "%.1f °C", d.coolantC()));
        markState(coolantLbl, d.coolantC() >= TelemetryData.HIGH_COOLANT_C, d.coolantC() >= 98.0);

        oilLbl.setText(String.format(RU, "%.0f %%", d.oilPercent()));
        markState(oilLbl, d.oilPercent() < TelemetryData.LOW_OIL_PCT, false);

        voltageLbl.setText(String.format(RU, "%.2f В", d.voltageV()));
        outsideLbl.setText(String.format(RU, "%.1f °C", d.outsideC()));

        speedSeries.getData().add(new XYChart.Data<>(d.tripSeconds(), d.speedKmh()));
        if (speedSeries.getData().size() > MAX_POINTS) speedSeries.getData().removeFirst();

        updateWarnings(d);
    }

    private void updateWarnings(TelemetryData d) {
        List<String> list = new ArrayList<>();
        if (d.engineError()) list.add("Проверьте двигатель");
        if (d.tireFrontLeftBar() < TelemetryData.LOW_TIRE_BAR)
            list.add(String.format(RU, "Переднее левое колесо: %.2f бар (< 2,0 бар)", d.tireFrontLeftBar()));
        if (d.tireFrontRightBar() < TelemetryData.LOW_TIRE_BAR)
            list.add(String.format(RU, "Переднее правое колесо: %.2f бар (< 2,0 бар)", d.tireFrontRightBar()));
        if (d.tireRearLeftBar() < TelemetryData.LOW_TIRE_BAR)
            list.add(String.format(RU, "Заднее левое колесо: %.2f бар (< 2,0 бар)", d.tireRearLeftBar()));
        if (d.tireRearRightBar() < TelemetryData.LOW_TIRE_BAR)
            list.add(String.format(RU, "Заднее правое колесо: %.2f бар (< 2,0 бар)", d.tireRearRightBar()));
        if (d.oilPercent() < TelemetryData.LOW_OIL_PCT) list.add("Низкий уровень масла");
        if (d.coolantC() >= TelemetryData.HIGH_COOLANT_C) list.add("Высокая температура охлаждающей жидкости");

        warningsBox.getChildren().clear();
        if (list.isEmpty()) {
            Label ok = new Label("Активных предупреждений нет");
            ok.getStyleClass().add("no-warnings");
            warningsBox.getChildren().add(ok);
            return;
        }
        for (String msg : list) {
            Label row = new Label(msg);
            row.getStyleClass().add("warning-item");
            row.setMaxWidth(Double.MAX_VALUE);
            warningsBox.getChildren().add(row);
        }
    }

    private static void markState(Label lbl, boolean crit, boolean warn) {
        lbl.getStyleClass().removeAll("val-crit", "val-warn");
        if (crit) lbl.getStyleClass().add("val-crit");
        else if (warn) lbl.getStyleClass().add("val-warn");
    }

    private static VBox wrapCard(String title, javafx.scene.Node body) {
        VBox box = new VBox(8);
        box.getStyleClass().add("card");
        box.setPadding(new Insets(14));
        if (title != null) {
            Label t = new Label(title);
            t.getStyleClass().add("card-title");
            box.getChildren().add(t);
        }
        box.getChildren().add(body);
        return box;
    }

    private static Label badge(String text, String cls) {
        Label l = new Label(text);
        l.getStyleClass().addAll("badge", cls);
        return l;
    }

    private static Label muted(String text) {
        Label l = new Label(text);
        l.getStyleClass().add("muted-caption");
        return l;
    }

    private static Label tick(String text) {
        Label l = new Label(text);
        l.getStyleClass().add("tick-label");
        return l;
    }

    private static Label smallCap(String text) {
        Label l = new Label(text);
        l.getStyleClass().add("car-axis-label");
        return l;
    }

    private static Label metricVal(String text) {
        Label l = new Label(text);
        l.getStyleClass().add("metric-num");
        return l;
    }

    private static VBox metricBlock(String cap, Label val) {
        return new VBox(2, muted(cap), val);
    }

    private static final class TireSlot extends HBox {
        private final String code;
        private final Label pressureLbl;
        private final Rectangle tireShape;
        private final List<Line> treads = new ArrayList<>();

        TireSlot(String code, boolean labelOnLeft) {
            this.code = code;
            setAlignment(Pos.CENTER);
            setSpacing(3);

            Pane wheelPane = new Pane();
            double w = 16, h = 34;
            wheelPane.setPrefSize(w, h);
            wheelPane.setMinSize(w, h);
            wheelPane.setMaxSize(w, h);

            tireShape = new Rectangle(0, 0, w, h);
            tireShape.setArcWidth(6);
            tireShape.setArcHeight(6);
            tireShape.setFill(Color.web("#232933"));
            tireShape.setStroke(Color.web("#5b6678"));
            tireShape.setStrokeWidth(1.5);
            wheelPane.getChildren().add(tireShape);

            for (int y = 7; y <= h - 7; y += 6) {
                Line tread = new Line(3, y, w - 3, y);
                tread.setStroke(Color.web("#6d7a8e"));
                tread.setStrokeWidth(1.3);
                treads.add(tread);
                wheelPane.getChildren().add(tread);
            }

            pressureLbl = new Label(code + ": —");
            pressureLbl.getStyleClass().add("tire-pill");
            pressureLbl.setMinWidth(88);

            if (labelOnLeft) {
                getChildren().addAll(pressureLbl, wheelPane);
            } else {
                getChildren().addAll(wheelPane, pressureLbl);
            }
        }

        void setBar(double bar) {
            boolean low = bar < TelemetryData.LOW_TIRE_BAR;
            pressureLbl.setText(String.format(RU, "%s: %.2f бар", code, bar));
            pressureLbl.getStyleClass().removeAll("tire-ok", "tire-low");
            pressureLbl.getStyleClass().add(low ? "tire-low" : "tire-ok");

            tireShape.setFill(Color.web(low ? "#3b171b" : "#232933"));
            tireShape.setStroke(Color.web(low ? "#ef4444" : "#64748b"));
            for (Line tread : treads) {
                tread.setStroke(Color.web(low ? "#f87171" : "#8fa1b8"));
            }
        }
    }

    private static final class Dial extends VBox {
        private final double min;
        private final double max;
        private final Rotate rotate;
        private final Text ledLeft;
        private final Text ledRight;

        Dial(String unit, double min, double max, double majorStep, double minorStep, boolean showGearInLed) {
            this.min = min;
            this.max = max;
            setAlignment(Pos.CENTER);
            getStyleClass().add("card");
            setPadding(new Insets(8));

            double size = 236;
            double cx = size / 2.0;
            double cy = size / 2.0;
            double bezelR = 110;
            double faceR = 98;
            double tickOuter = 92;

            Pane face = new Pane();
            face.setPrefSize(size, size);
            face.setMinSize(size, size);
            face.setMaxSize(size, size);

            Circle bezel = new Circle(cx, cy, bezelR);
            bezel.setFill(new LinearGradient(
                    0, 0, 1, 1, true, CycleMethod.NO_CYCLE,
                    new Stop(0, Color.web("#9aa3ad")),
                    new Stop(0.5, Color.web("#cfd6de")),
                    new Stop(1, Color.web("#78818c"))
            ));
            bezel.setStroke(Color.web("#4b525a"));
            bezel.setStrokeWidth(1.5);

            Circle dialPlate = new Circle(cx, cy, faceR);
            dialPlate.setFill(new LinearGradient(
                    0, 0, 0, 1, true, CycleMethod.NO_CYCLE,
                    new Stop(0, Color.web("#d5dae0")),
                    new Stop(0.55, Color.web("#e6eaef")),
                    new Stop(1, Color.web("#c7cdd4"))
            ));
            dialPlate.setStroke(Color.web("#8d96a0"));
            dialPlate.setStrokeWidth(1.2);

            face.getChildren().addAll(bezel, dialPlate);

            double startDeg = 135.0;
            double sweepDeg = 270.0;

            for (double v = min; v <= max + 0.001; v += minorStep) {
                double frac = (v - min) / (max - min);
                double rad = Math.toRadians(startDeg + frac * sweepDeg);
                boolean isMajor = Math.abs((v - min) % majorStep) < 0.001 || Math.abs(majorStep - ((v - min) % majorStep)) < 0.001;
                double inner = isMajor ? tickOuter - 12 : tickOuter - 6;

                double x1 = cx + Math.cos(rad) * inner;
                double y1 = cy + Math.sin(rad) * inner;
                double x2 = cx + Math.cos(rad) * tickOuter;
                double y2 = cy + Math.sin(rad) * tickOuter;

                Line tickLine = new Line(x1, y1, x2, y2);
                tickLine.setStroke(Color.web("#181c20"));
                tickLine.setStrokeWidth(isMajor ? 2.4 : 1.1);
                face.getChildren().add(tickLine);

                if (isMajor) {
                    int labelNum = unit.equals("ОБ/МИН") ? (int) Math.round(v / 100.0) : (int) Math.round(v);
                    Text numTxt = new Text(String.valueOf(labelNum));
                    numTxt.setFont(Font.font("Segoe UI", FontWeight.BOLD, 12.5));
                    numTxt.setFill(Color.web("#14181d"));
                    double labelR = inner - 12;
                    double tx = cx + Math.cos(rad) * labelR - numTxt.getLayoutBounds().getWidth() / 2.0;
                    double ty = cy + Math.sin(rad) * labelR + numTxt.getLayoutBounds().getHeight() / 4.0;
                    numTxt.setX(tx);
                    numTxt.setY(ty);
                    face.getChildren().add(numTxt);
                }
            }

            Text unitTxt = new Text(unit);
            unitTxt.setFont(Font.font("Segoe UI", FontWeight.EXTRA_BOLD, 12.5));
            unitTxt.setFill(Color.web("#15191e"));
            unitTxt.setX(cx - unitTxt.getLayoutBounds().getWidth() / 2.0);
            unitTxt.setY(cy + 34);

            double boxW = 74, boxH = 17;
            double boxX = cx - boxW / 2.0, boxY = cy + 44;

            Rectangle ledBox = new Rectangle(boxX, boxY, boxW, boxH);
            ledBox.setArcWidth(3);
            ledBox.setArcHeight(3);
            ledBox.setFill(Color.web("#1b1616"));
            ledBox.setStroke(Color.web("#5e656d"));
            ledBox.setStrokeWidth(1.0);

            ledLeft = new Text(showGearInLed ? "—" : "RPM");
            ledLeft.setFont(Font.font("Consolas", FontWeight.BOLD, 10));
            ledLeft.setFill(Color.web("#ff5247"));
            ledLeft.setX(boxX + 6);
            ledLeft.setY(boxY + 12);

            ledRight = new Text("000");
            ledRight.setFont(Font.font("Consolas", FontWeight.BOLD, 10.5));
            ledRight.setFill(Color.web("#ff4d42"));
            ledRight.setX(boxX + 42);
            ledRight.setY(boxY + 12);

            Line needle = new Line(cx, cy + 16, cx, cy - 76);
            needle.setStroke(Color.web("#e52424"));
            needle.setStrokeWidth(4.2);
            rotate = new Rotate(-135.0, cx, cy);
            needle.getTransforms().add(rotate);

            Circle cap = new Circle(cx, cy, 10, Color.web("#e52424"));
            cap.setStroke(Color.web("#991b1b"));
            cap.setStrokeWidth(1.2);

            Circle pin = new Circle(cx, cy, 3.2, Color.web("#fca5a5"));

            face.getChildren().addAll(unitTxt, ledBox, ledLeft, ledRight, needle, cap, pin);
            getChildren().add(face);
        }

        void setValue(double needleVal, int displayNum, String gear) {
            double norm = (Math.clamp(needleVal, min, max) - min) / (max - min);
            rotate.setAngle(-135.0 + norm * 270.0);
            if (!"RPM".equals(ledLeft.getText())) {
                ledLeft.setText(gear);
            }
            ledRight.setText(String.format(Locale.ROOT, "%03d", Math.max(0, displayNum)));
        }
    }
}