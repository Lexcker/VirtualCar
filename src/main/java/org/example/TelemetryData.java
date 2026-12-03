package org.example;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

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
    public static TelemetryData fromJson(String json) {
        return new TelemetryData(
                getInt(json, "sequence", 0),
                getInt(json, "tripSeconds", 0),
                getBoolean(json, "engineRunning", false),
                getInt(json, "speedKmh", 0),
                getInt(json, "rpm", 0),
                getDouble(json, "coolantC", 0.0),
                getDouble(json, "fuelLiters", 0.0),
                getDouble(json, "fuelRateLph", 0.0),
                getDouble(json, "oilPercent", 0.0),
                getDouble(json, "voltageV", 0.0),
                getDouble(json, "tireFrontLeftBar", 0.0),
                getDouble(json, "tireFrontRightBar", 0.0),
                getDouble(json, "tireRearLeftBar", 0.0),
                getDouble(json, "tireRearRightBar", 0.0),
                getBoolean(json, "engineError", false),
                getString(json, "gear", "P"),
                getDouble(json, "outsideC", 0.0)
        );
    }

    private static int getInt(String json, String key, int def) {
        Matcher m = Pattern.compile("\"" + key + "\"\\s*:\\s*(-?\\d+)").matcher(json);
        return m.find() ? Integer.parseInt(m.group(1)) : def;
    }

    private static double getDouble(String json, String key, double def) {
        Matcher m = Pattern.compile("\"" + key + "\"\\s*:\\s*(-?\\d+(?:\\.\\d+)?)").matcher(json);
        return m.find() ? Double.parseDouble(m.group(1)) : def;
    }

    private static boolean getBoolean(String json, String key, boolean def) {
        Matcher m = Pattern.compile("\"" + key + "\"\\s*:\\s*(true|false)").matcher(json);
        return m.find() ? Boolean.parseBoolean(m.group(1)) : def;
    }

    private static String getString(String json, String key, String def) {
        Matcher m = Pattern.compile("\"" + key + "\"\\s*:\\s*\"([^\"]*)\"").matcher(json);
        return m.find() ? m.group(1) : def;
    }
}
