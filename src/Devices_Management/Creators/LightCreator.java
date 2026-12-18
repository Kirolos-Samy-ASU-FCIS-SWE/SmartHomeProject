package Devices_Management.Creators;

import Devices_Management.LightDevice;
import Devices_Management.SmartDevice;
import Devices_Management.Vendor;
import Devices_Management.Vendors.HueLightAdapter;
import Devices_Management.Vendors.PhilipsHueLightAPI;

/** Creates a Hue-backed light or a generic light, selected by vendor. */
public class LightCreator extends DeviceCreator {
    @Override
    public SmartDevice create(String name, double watts, Vendor vendor) {
        validate(name, watts);
        if (vendor == Vendor.HUE) {
            return new HueLightAdapter(name, watts, new PhilipsHueLightAPI());
        }
        return new LightDevice(name, true, watts, 100, "#FFFFFF", vendor);
    }
}
