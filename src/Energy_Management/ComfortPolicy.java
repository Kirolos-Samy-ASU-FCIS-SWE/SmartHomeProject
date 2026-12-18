package Energy_Management;

import Devices_Management.DeviceSettings;
import Devices_Management.SmartDevice;

/** Comfort strategy: full brightness and a comfortable thermostat target. */
public class ComfortPolicy implements EnergyPolicy {
    private static final long serialVersionUID = 1L;

    private static final DeviceSettings SETTINGS = DeviceSettings.comfortSettings();

    @Override
    public String getName() {
        return "Comfort";
    }

    @Override
    public void apply(SmartDevice device) {
        if (device != null) {
            device.applySettings(SETTINGS);
        }
    }

    @Override
    public double estimateKwh(SmartDevice device, double hours) {
        if (!Double.isFinite(hours) || hours < 0) {
            throw new IllegalArgumentException("hours cannot be negative");
        }
        if (device == null) {
            return 0.0;
        }
        return device.estimateKwh(SETTINGS, hours);
    }
}
