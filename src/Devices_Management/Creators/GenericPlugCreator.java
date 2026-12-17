package Devices_Management.Creators;

import Devices_Management.SmartDevice;
import Devices_Management.SmartPlugDevice;

/** Concrete Factory Method for a generic smart plug. */
public class GenericPlugCreator extends DeviceCreator {
    @Override
    public SmartDevice create(String name, double powerInWatts) {
        validate(name, powerInWatts);
        return new SmartPlugDevice(name, true, powerInWatts);
    }
}
