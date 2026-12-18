package Devices_Management.Creators;

import Devices_Management.SmartDevice;
import Devices_Management.Vendor;

/** Factory Method participant: one creator per device family. */
public abstract class DeviceCreator {
    public abstract SmartDevice create(String name, double watts, Vendor vendor);

    protected void validate(String name, double watts) {
        if (name == null || name.equals("")) {
            throw new IllegalArgumentException("name is required");
        }
        if (watts <= 0) {
            throw new IllegalArgumentException("watts must be > 0");
        }
    }
}
