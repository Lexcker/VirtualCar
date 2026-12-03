package org.example;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class WarningEvaluator {

    public static final double LOW_TIRE_BAR = 2.0;
    public static final double LOW_OIL_PERCENT = 25.0;
    public static final double HIGH_COOLANT_C = 105.0;

    public List<String> evaluate(TelemetryData d) {
        List<String> warnings = new ArrayList<>();

        if (d.engineError()) {
            warnings.add("Проверьте двигатель");
        }
        if (d.tireFrontLeftBar() < LOW_TIRE_BAR) {
            warnings.add(String.format(Locale.US,
                    "Переднее левое колесо: %.2f бар (ниже %.1f бар)", d.tireFrontLeftBar(), LOW_TIRE_BAR));
        }
        if (d.tireFrontRightBar() < LOW_TIRE_BAR) {
            warnings.add(String.format(Locale.US,
                    "Переднее правое колесо: %.2f бар (ниже %.1f бар)", d.tireFrontRightBar(), LOW_TIRE_BAR));
        }
        if (d.tireRearLeftBar() < LOW_TIRE_BAR) {
            warnings.add(String.format(Locale.US,
                    "Заднее левое колесо: %.2f бар (ниже %.1f бар)", d.tireRearLeftBar(), LOW_TIRE_BAR));
        }
        if (d.tireRearRightBar() < LOW_TIRE_BAR) {
            warnings.add(String.format(Locale.US,
                    "Заднее правое колесо: %.2f бар (ниже %.1f бар)", d.tireRearRightBar(), LOW_TIRE_BAR));
        }
        if (d.oilPercent() < LOW_OIL_PERCENT) {
            warnings.add(String.format(Locale.US,
                    "Низкий уровень масла (%.1f %%)", d.oilPercent()));
        }
        if (d.coolantC() >= HIGH_COOLANT_C) {
            warnings.add(String.format(Locale.US,
                    "Высокая температура охлаждающей жидкости (%.1f °C)", d.coolantC()));
        }

        return warnings;
    }

    public String formatConsumption(TelemetryData d) {
        if (d.speedKmh() > 0) {
            double lPer100Km = 100.0 * d.fuelRateLph() / d.speedKmh();
            return String.format(Locale.US, "Расход: %.2f л/100 км", lPer100Km);
        }
        return String.format(Locale.US, "Расход: %.2f л/ч", d.fuelRateLph());
    }
}
