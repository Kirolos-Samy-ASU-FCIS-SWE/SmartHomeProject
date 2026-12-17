package Devices_Management;

public enum SensorType {

    Heat("°C"),
    Motion("Boolean"),
    Light("Lux"),
    Pressure("hPa"),
    Power("W"); // useful for power/energy monitoring requirement

    private final String unit;

    SensorType(String unit) {
        this.unit = unit;
    }

    public String getUnit() {
        return unit;
    }
}