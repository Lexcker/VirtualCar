package org.example;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

@JsonIgnoreProperties(ignoreUnknown = true)
public record TelemetryData(
        int sequence,
        int tripSeconds,
        boolean engineRunning,
        int speedKmh,
        int rpm,
        double coolantC,
        double fuelLiters,
        double fuelRateLph,
        double oilPercent,
        double voltageV,
        double tireFrontLeftBar,
        double tireFrontRightBar,
        double tireRearLeftBar,
        double tireRearRightBar,
        boolean engineError,
        String gear,
        double outsideC
) {
    public static final double TANK_CAPACITY = 50.0;
    public static final double LOW_TIRE_BAR = 2.0;
    public static final double LOW_OIL_PCT = 25.0;
    public static final double HIGH_COOLANT_C = 105.0;
}
