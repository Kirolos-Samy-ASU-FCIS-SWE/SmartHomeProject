package Devices_Management;

/** Thermostat; it stays on for monitoring while its target changes with policies. */
public class ThermostatDevice extends SmartDevice implements TemperatureControllable {
    private double targetTemperature;
    private double currentTemperature;

    // Adapters override setTargetTemperature but null-check their API until it is assigned.
    @SuppressWarnings("this-escape")
    public ThermostatDevice(String name, boolean online, double watts, double targetTemperature, Vendor vendor) {
        super(name, online, watts, vendor);
        setTargetTemperature(targetTemperature);
        this.currentTemperature = targetTemperature;
    }

    public ThermostatDevice(String name, double watts, double targetTemperature, Vendor vendor) {
        this(name, true, watts, targetTemperature, vendor);
    }

    @Override
    public double getCurrentPowerUsageWatts() {
        return isStatus() ? getPowerInWatts() * loadFactor(targetTemperature) : 0.0;
    }

    private double loadFactor(double target) {
        double difference = Math.abs(target - currentTemperature);
        return 0.3 + Math.min(difference, 10.0) / 10.0 * 0.7;
    }

    /** What-if estimate for a proposed target; does not change this device. */
    public double calculateEnergyKwhForTarget(double target, double hours) {
        if (target < 5 || target > 35) { throw new IllegalArgumentException("temperature must be 5-35"); }
        if (hours < 0) { throw new IllegalArgumentException("hours cannot be negative"); }
        return isStatus() ? (getPowerInWatts() * loadFactor(target) * hours) / 1000.0 : 0.0;
    }

    @Override
    public void applySettings(DeviceSettings settings) {
        if (settings != null && settings.targetTemperature != null) {
            setTargetTemperature(settings.targetTemperature);
        }
    }

    @Override
    public double estimateKwh(DeviceSettings settings, double hours) {
        if (hours < 0) { throw new IllegalArgumentException("hours cannot be negative"); }
        if (!isStatus()) { return 0.0; }
        if (settings != null && settings.targetTemperature != null) {
            return calculateEnergyKwhForTarget(settings.targetTemperature, hours);
        }
        return calculateEnergyKwh(hours);
    }

    @Override
    public void setTargetTemperature(double targetTemperature) {
        if (targetTemperature < 5 || targetTemperature > 35) {
            throw new IllegalArgumentException("temperature must be 5-35");
        }
        this.targetTemperature = targetTemperature;
    }

    @Override
    public double getTargetTemperature() { return targetTemperature; }
    public double getCurrentTemperature() { return currentTemperature; }
    public void updateCurrentTemperature(double currentTemperature) { this.currentTemperature = currentTemperature; }

    @Override
    public String toString() {
        return super.toString() + ", TargetTemp: " + targetTemperature + ", CurrentTemp: " + currentTemperature;
    }
}
