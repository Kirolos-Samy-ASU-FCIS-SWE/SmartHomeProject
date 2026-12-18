package Energy_Management;

import Devices_Management.LightDevice;
import Devices_Management.SmartDevice;
import Devices_Management.ThermostatDevice;

public class ComfortPolicy implements EnergyPolicy {
    private static final long serialVersionUID = 1L;

    private static final int COMFORT_BRIGHTNESS = 100;
    private static final double COMFORT_TARGET_TEMPERATURE = 25.0;

    @Override
    public String getName() {
        return "Comfort";
    }

    @Override
    public void apply(SmartDevice device) {
        if (device == null) {
            return;
        }

        if (device instanceof LightDevice) {
            LightDevice light = (LightDevice) device;
            if (light.isStatus()) {
                light.setBrightness(COMFORT_BRIGHTNESS);
            }
            return;
        }

        if (device instanceof ThermostatDevice) {
            ThermostatDevice thermostat = (ThermostatDevice) device;
            thermostat.setTargetTemperature(COMFORT_TARGET_TEMPERATURE);
            return;
        }

        // Smart plugs and sensors: no comfort-specific change.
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
            return light.calculateEnergyKwhForBrightness(COMFORT_BRIGHTNESS, hours);
        }

        if (device instanceof ThermostatDevice) {
            ThermostatDevice thermostat = (ThermostatDevice) device;
            return thermostat.calculateEnergyKwhForTarget(COMFORT_TARGET_TEMPERATURE, hours);
        }

        return device.calculateEnergyKwh(hours);
    }
}