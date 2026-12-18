package Devices_Management.Vendors;

import Devices_Management.LightDevice;
import Devices_Management.Vendor;

/** Adapter: makes the Philips Hue API behave like a normal LightDevice. */
public class HueLightAdapter extends LightDevice {
    private final PhilipsHueLightAPI hueApi;

    public HueLightAdapter(String name, double watts, PhilipsHueLightAPI hueApi) {
        super(name, true, watts, 100, "#FFFFFF", Vendor.HUE);
        if (hueApi == null) {
            throw new IllegalArgumentException("hueApi is required");
        }
        this.hueApi = hueApi;
        this.hueApi.switchPower(false);
    }

    @Override
    public boolean turnOn() {
        boolean turnedOn = super.turnOn();
        if (turnedOn) {
            hueApi.switchPower(true);
            hueApi.adjustDimmer(getBrightness());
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

    @Override
    public void setBrightness(int brightness) {
        super.setBrightness(brightness);
        if (hueApi != null) {
            hueApi.adjustDimmer(brightness);
        }
    }
}
