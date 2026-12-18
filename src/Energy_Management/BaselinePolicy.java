package Energy_Management;

import Devices_Management.LightDevice;
import Devices_Management.SmartDevice;
import Devices_Management.ThermostatDevice;

public class BaselinePolicy implements EnergyPolicy {
    private static final long serialVersionUID = 1L;

    private static final int NORMAL_BRIGHTNESS = 100;
    private static final double NORMAL_TARGET_TEMPERATURE = 25.0;

    @Override
    public String getName() {
        return "Normal Baseline";
    }

    @Override
    public void apply(SmartDevice device) {
        // Baseline does not force devices into a saving state.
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
            LightDevice light = (LightDevice) device;
            return light.calculateEnergyKwhForBrightness(NORMAL_BRIGHTNESS, hours);
        }

        if (device instanceof ThermostatDevice) {
            ThermostatDevice thermostat = (ThermostatDevice) device;
            return thermostat.calculateEnergyKwhForTarget(NORMAL_TARGET_TEMPERATURE, hours);
        }

        return device.calculateEnergyKwh(hours);
    }
}