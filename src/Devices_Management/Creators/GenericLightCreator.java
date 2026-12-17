package Devices_Management.Creators;

import Devices_Management.LightDevice;
import Devices_Management.SmartDevice;

/** Concrete Factory Method for a generic light. */
public class GenericLightCreator extends DeviceCreator {
    @Override
    public SmartDevice create(String name, double powerInWatts) {
        validate(name, powerInWatts);
        return new LightDevice(name, true, powerInWatts, 100, "#FFFFFF");
    }
}
