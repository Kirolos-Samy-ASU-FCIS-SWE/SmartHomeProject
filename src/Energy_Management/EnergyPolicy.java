package Energy_Management;

import Devices_Management.DeviceSettings;
import Devices_Management.SmartDevice;

/** Strategy: describe proposed settings and estimate their impact read-only. */
public interface EnergyPolicy {
    String getName();

    DeviceSettings settings();

    double estimateKwh(SmartDevice device, double hours);
}
