package Energy_Management;

import Devices_Management.DeviceSettings;
import Devices_Management.SmartDevice;

/** Away strategy: switchable loads off, thermostat set back, sensors stay on. */
public final class AwayPolicy implements EnergyPolicy {
    private static final DeviceSettings SETTINGS = new DeviceSettings(null, 30.0, true);

    @Override
    public String getName() {
        return "Away";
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
