package Devices_Management;

public enum SensorType {

    HEAT("\u00B0C"),
    MOTION("Boolean"),
    LIGHT("Lux"),
    PRESSURE("hPa");

    private final String unit;

    SensorType(String unit) {
        this.unit = unit;
    }

    public String getUnit() {
        return unit;
    }
}
