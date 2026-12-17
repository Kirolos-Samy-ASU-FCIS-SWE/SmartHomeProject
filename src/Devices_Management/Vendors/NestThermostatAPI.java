package Devices_Management.Vendors;

public class NestThermostatAPI {
    private String mode = "OFF";
    private double targetCelsius = 22.0;

    public void setMode(String mode) {
        this.mode = mode;
    }

    public void setTargetCelsius(double celsius) {
        this.targetCelsius = celsius;
    }

    public String getMode() { return mode; }
    public double getTargetCelsius() { return targetCelsius; }
}
