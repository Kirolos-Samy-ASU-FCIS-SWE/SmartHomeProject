package Devices_Management.Creators;

import Devices_Management.SensorDevice;
import Devices_Management.SensorType;
import Devices_Management.SmartDevice;
import Devices_Management.Vendor;

/** Creates a simulated motion sensor. */
public class SensorCreator extends DeviceCreator {
    @Override
    public SmartDevice create(String name, double watts, Vendor vendor) {
        validate(name, watts);
        return new SensorDevice(name, true, watts, SensorType.Motion, vendor);
    }
}
