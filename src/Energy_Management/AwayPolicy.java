package Energy_Management;

import Devices_Management.*;

public class AwayPolicy implements EnergyPolicy {
    private static final long serialVersionUID = 1L;

    private static final double AWAY_TARGET_TEMPERATURE = 30.0;

    @Override
    public String getName() {
        return "Away";
    }

    @Override
    public void apply(SmartDevice device) {
        if (device == null) {
            return;
        }

        if (device instanceof LightDevice) {
            LightDevice light = (LightDevice) device;
            light.turnOff();
            return;
        }

        if (device instanceof ThermostatDevice) {
            ThermostatDevice thermostat = (ThermostatDevice) device;
            thermostat.setTargetTemperature(AWAY_TARGET_TEMPERATURE);
            return;
        }

        if (device instanceof SmartPlugDevice) {
            SmartPlugDevice plug = (SmartPlugDevice) device;
            plug.turnOff();
            return;
        }

        // Sensors: leave unchanged (monitoring may still be needed while away).
    }

    @Override
    public double estimateKwh(SmartDevice device, double hours) {
        if (!Double.isFinite(hours) || hours < 0) {
            throw new IllegalArgumentException("hours cannot be negative");
        }
        if (device == null || !device.isStatus()) {
            return 0.0;
        }

        if (device instanceof LightDevice) {
            // Away = nobody home, so lights should be off.
            return 0.0;
        }

        if (device instanceof SmartPlugDevice) {
            // Away = plug-connected appliances should be off.
            return 0.0;
        }

        if (device instanceof ThermostatDevice) {
            ThermostatDevice thermostat = (ThermostatDevice) device;
            return thermostat.calculateEnergyKwhForTarget(AWAY_TARGET_TEMPERATURE, hours);
        }

        return device.calculateEnergyKwh(hours);
    }
}