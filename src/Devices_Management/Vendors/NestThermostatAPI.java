package Devices_Management.Vendors;

import java.io.Serializable;

public class NestThermostatAPI implements Serializable {
    private static final long serialVersionUID = 1L;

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