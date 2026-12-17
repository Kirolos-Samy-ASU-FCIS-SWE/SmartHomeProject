package Devices_Management;

import Devices_Management.Vendors.HueLightAdapter;
import Devices_Management.Vendors.NestThermostatAPI;
import Devices_Management.Vendors.NestThermostatAdapter;
import Devices_Management.Vendors.PhilipsHueLightAPI;
import java.util.UUID;

public class DeviceFactory {
    public SmartDevice createDevice(String type, String vendor, String name, double powerInWatts) {
        String id = UUID.randomUUID().toString();

        if ("LIGHT".equalsIgnoreCase(type) && "HUE".equalsIgnoreCase(vendor)) {
            return new HueLightAdapter(powerInWatts, name, new PhilipsHueLightAPI());
        }
        if ("THERMOSTAT".equalsIgnoreCase(type) && "NEST".equalsIgnoreCase(vendor)) {
            return new NestThermostatAdapter(name, powerInWatts, new NestThermostatAPI());
        }

        throw new IllegalArgumentException(
                "Unsupported device combination: " + type + " / " + vendor
        );
    }
}