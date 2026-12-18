package Devices_Management.Vendors;

import Devices_Management.LightDevice;

/**
 * Adapter: exposes a Philips Hue light as the project's LightDevice.
 * Keeps the vendor API in sync so policies/energy use the normal SmartHome model.
 */
public class HueLightAdapter extends LightDevice {
    private static final long serialVersionUID = 1L;

    private final PhilipsHueLightAPI hueApi;

    public HueLightAdapter(double powerInWatts, String name, PhilipsHueLightAPI hueApi) {
        super(name, true, powerInWatts, 100, "#FFFFFF");
        if (hueApi == null) {
            throw new IllegalArgumentException("hueApi is required");
        }
        this.hueApi = hueApi;
        this.hueApi.switchPower(false); // keep vendor state aligned with SmartDevice (starts OFF)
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