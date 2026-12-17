package Devices_Management.Creators;

import Devices_Management.SmartDevice;
import Devices_Management.ThermostatDevice;

/** Concrete Factory Method for a generic thermostat. */
public class GenericThermostatCreator extends DeviceCreator {
    @Override
    public SmartDevice create(String name, double powerInWatts) {
        validate(name, powerInWatts);
        return new ThermostatDevice(name, true, powerInWatts, 22.0);
    }
}
