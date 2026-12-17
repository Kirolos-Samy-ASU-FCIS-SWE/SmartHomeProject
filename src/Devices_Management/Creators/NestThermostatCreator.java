package Devices_Management.Creators;

import Devices_Management.SmartDevice;
import Devices_Management.Vendors.NestThermostatAPI;
import Devices_Management.Vendors.NestThermostatAdapter;

/** Concrete Factory Method for a Nest thermostat. */
public class NestThermostatCreator extends DeviceCreator {
    @Override
    public SmartDevice create(String name, double powerInWatts) {
        validate(name, powerInWatts);
        return new NestThermostatAdapter(name, powerInWatts, new NestThermostatAPI());
    }
}
