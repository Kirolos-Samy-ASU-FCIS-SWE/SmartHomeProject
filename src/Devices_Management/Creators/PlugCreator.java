package Devices_Management.Creators;

import Devices_Management.SmartDevice;
import Devices_Management.SmartPlugDevice;
import Devices_Management.Vendor;

/** Creates a generic smart plug. */
public class PlugCreator extends DeviceCreator {
    @Override
    public SmartDevice create(String name, double watts, Vendor vendor) {
        validate(name, watts);
        return new SmartPlugDevice(name, true, watts, vendor);
    }
}
