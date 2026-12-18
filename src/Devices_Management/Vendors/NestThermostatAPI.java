package Devices_Management.Vendors;

/** Simulated vendor API with its own method names. */
public class NestThermostatAPI {
    private String mode = "OFF";
    private double targetCelsius = 22.0;

    public void setMode(String mode) {
        this.mode = mode;
    }

    public void setTargetCelsius(double targetCelsius) {
        this.targetCelsius = targetCelsius;
    }

    public String getMode() {
        return mode;
    }

    public double getTargetCelsius() {
        return targetCelsius;
    }
}
