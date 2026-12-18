package Devices_Management;

public class ThermostatDevice extends SmartDevice implements TemperatureControllable {
    private static final long serialVersionUID = 1L;

    private double targetTemperature;  // setting (user-controlled)
    private double currentTemperature; // reading (simulated/updated by system)

    // Adapters override setTargetTemperature but null-check their vendor API before using it,
    // so this constructor call cannot observe uninitialized subclass state.
    @SuppressWarnings("this-escape")
    public ThermostatDevice(String deviceName, boolean isOnline, double powerInWatts, double targetTemperature) {
        super(deviceName, isOnline, powerInWatts);
        setTargetTemperature(targetTemperature);
        this.currentTemperature = targetTemperature; // simple starting point
    }

    // Constructor used by the GitHub factory/adapter side of the project.
    public ThermostatDevice(String deviceName, double powerInWatts, double temp) {
        this(deviceName, true, powerInWatts, temp);
    }

    @Override
    public double getCurrentPowerUsageWatts() {
        if (!isStatus()) {
            return 0.0;
        }
        return getPowerInWatts() * calculateLoadFactor(targetTemperature);
    }

    private double calculateLoadFactor(double givenTargetTemperature) {
        double difference = Math.abs(givenTargetTemperature - currentTemperature);
        return 0.3 + Math.min(difference, 10.0) / 10.0 * 0.7;
    }

    // What-if calculation: uses a proposed target temperature without changing this device.
    public double calculateEnergyKwhForTarget(double givenTargetTemperature, double hours) {
        if (!Double.isFinite(givenTargetTemperature) || givenTargetTemperature < 5.0 || givenTargetTemperature > 35.0) {
            throw new IllegalArgumentException("targetTemperature must be between 5 and 35");
        }
        if (!Double.isFinite(hours) || hours < 0) {
            throw new IllegalArgumentException("hours cannot be negative");
        }
        if (!isStatus()) {
            return 0.0;
        }

        double watts = getPowerInWatts() * calculateLoadFactor(givenTargetTemperature);
        return (watts * hours) / 1000.0;
    }

    @Override
    public void applySettings(DeviceSettings settings) {
        // A thermostat stays on (monitoring/heating continues while away); only its target changes.
        if (settings != null && settings.getTargetTemperature() != null) {
            setTargetTemperature(settings.getTargetTemperature());
        }
    }

    @Override
    public double estimateKwh(DeviceSettings settings, double hours) {
        if (!Double.isFinite(hours) || hours < 0) {
            throw new IllegalArgumentException("hours cannot be negative");
        }
        if (!isStatus()) {
            return 0.0;
        }
        if (settings != null && settings.getTargetTemperature() != null) {
            return calculateEnergyKwhForTarget(settings.getTargetTemperature(), hours);
        }
        return calculateEnergyKwh(hours);
    }

    public final double getTargetTemperature() {
        return targetTemperature;
    }

    public void setTargetTemperature(double targetTemperature) {
        if (!Double.isFinite(targetTemperature) || targetTemperature < 5.0 || targetTemperature > 35.0) {
            throw new IllegalArgumentException("targetTemperature must be between 5 and 35");
        }
        this.targetTemperature = targetTemperature;
    }

    public double getCurrentTemperature() {
        return currentTemperature;
    }

    public void updateCurrentTemperature(double currentTemperature) {
        if (!Double.isFinite(currentTemperature)) {
            throw new IllegalArgumentException("currentTemperature must be finite");
        }
        this.currentTemperature = currentTemperature;
    }

    // Backward-friendly aliases used by the GitHub EnergyPolicyStrategy classes.
    public double getTemp() {
        return targetTemperature;
    }

    public void setTemp(double temp) {
        setTargetTemperature(temp);
    }

    @Override
    public String toString() {
        return super.toString()
                + ", TargetTemp: " + targetTemperature
                + ", CurrentTemp: " + currentTemperature;
    }
}