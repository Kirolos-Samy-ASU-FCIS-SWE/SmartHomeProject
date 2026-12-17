package Devices_Management.Creators;

import Devices_Management.SmartDevice;
import Devices_Management.Vendors.HueLightAdapter;
import Devices_Management.Vendors.PhilipsHueLightAPI;

/** Concrete Factory Method for a Philips Hue light. */
public class HueLightCreator extends DeviceCreator {
    @Override
    public SmartDevice create(String name, double powerInWatts) {
        validate(name, powerInWatts);
        return new HueLightAdapter(powerInWatts, name, new PhilipsHueLightAPI());
    }
}
