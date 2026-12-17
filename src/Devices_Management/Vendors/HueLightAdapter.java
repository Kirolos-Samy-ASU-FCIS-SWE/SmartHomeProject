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
        boolean turnedOn = super.turnOn();
        if (turnedOn) {
            hueApi.switchPower(true);
        }
        return turnedOn;
    }

    @Override
    public boolean turnOff() {
        boolean turnedOff = super.turnOff();
        if (turnedOff) {
            hueApi.switchPower(false);
        }
        return turnedOff;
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
