package Energy_Management;

import Devices_Management.DeviceSettings;
import Devices_Management.SmartDevice;

/** Comfort strategy; also the documented savings baseline. */
public final class ComfortPolicy implements EnergyPolicy {
    private static final DeviceSettings SETTINGS = new DeviceSettings(100, 25.0, false);

    @Override
    public String getName() {
        return "Comfort";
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
