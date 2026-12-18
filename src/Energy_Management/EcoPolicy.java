package Energy_Management;

import Devices_Management.DeviceSettings;
import Devices_Management.SmartDevice;

/** Eco strategy: dimmed light and a slightly higher thermostat target. */
public final class EcoPolicy implements EnergyPolicy {
    private static final DeviceSettings SETTINGS = new DeviceSettings(60, 28.0, false);

    @Override
    public String getName() {
        return "Eco";
    }

    @Override
    public DeviceSettings settings() {
        return SETTINGS;
    }

    @Override
    public double estimateKwh(SmartDevice device, double hours) {
        return device == null ? 0.0 : device.estimateKwh(SETTINGS, hours);
    }
}
