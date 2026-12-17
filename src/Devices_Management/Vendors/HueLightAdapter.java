package Devices_Management.Vendors;

import Devices_Management.DeviceStatus;
import Devices_Management.SmartDevice;

public class HueLightAdapter extends SmartDevice {
    private final PhilipsHueLightAPI hueApi;

    public HueLightAdapter(double powerInWatts, String name, PhilipsHueLightAPI hueApi) {
        super(name,powerInWatts);
        this.hueApi = hueApi;
    }

    @Override
    public boolean turnOn() {
        hueApi.switchPower(true);
        return true;
    }

    @Override
    public boolean turnOff() {
        hueApi.switchPower(false);
        return true;
    }

    public void setBrightness(int level) {
        hueApi.adjustDimmer(level);

    }

    @Override
    public double getPowerWatts() {
        if (!hueApi.isPowered()) return 0.0;
        // Max 60W scaled by dimmer level
        return 60.0 * (hueApi.getLevel() / 100.0);
    }
}
