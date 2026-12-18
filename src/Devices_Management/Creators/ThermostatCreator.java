package Devices_Management.Creators;

import Devices_Management.SmartDevice;
import Devices_Management.ThermostatDevice;
import Devices_Management.Vendor;
import Devices_Management.Vendors.NestThermostatAdapter;
import Devices_Management.Vendors.NestThermostatAPI;

/** Creates a Nest-backed thermostat or a generic thermostat. */
public class ThermostatCreator extends DeviceCreator {
    @Override
    public SmartDevice create(String name, double watts, Vendor vendor) {
        validate(name, watts);
        if (vendor == Vendor.NEST) {
            return new NestThermostatAdapter(name, watts, new NestThermostatAPI());
        }
        return new ThermostatDevice(name, true, watts, 22.0, vendor);
    }
}
