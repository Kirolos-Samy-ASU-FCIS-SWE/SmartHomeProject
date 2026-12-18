package Energy_Management;

import Devices_Management.DeviceSettings;
import Devices_Management.SmartDevice;

/**
 * Fixed comparison yardstick. It never changes device state; it only describes
 * the "normal" settings used for read-only what-if estimates.
 */
public class BaselinePolicy implements EnergyPolicy {
    private static final long serialVersionUID = 1L;

    private static final DeviceSettings SETTINGS = DeviceSettings.baselineSettings();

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
        if (device == null) {
            return 0.0;
        }
        return device.estimateKwh(SETTINGS, hours);
    }
}
