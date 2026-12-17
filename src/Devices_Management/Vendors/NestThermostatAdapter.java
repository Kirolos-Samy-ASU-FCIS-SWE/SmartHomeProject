package Devices_Management.Vendors;

import Devices_Management.DeviceStatus;
import Devices_Management.SmartDevice;
import Devices_Management.Vendors.NestThermostatAPI;

public class NestThermostatAdapter extends SmartDevice {
    private final NestThermostatAPI nestApi;

    public NestThermostatAdapter(String name, double powerInWatts, NestThermostatAPI nestApi) {
        super(name, powerInWatts);
        this.nestApi = nestApi;
    }

    @Override
    public boolean turnOn() {
        boolean turnedOn = super.turnOn();
        if (turnedOn) {
            nestApi.setMode("COOL");
        }
        return turnedOn;
    }

    @Override
    public boolean turnOff() {
        boolean turnedOff = super.turnOff();
        if (turnedOff) {
            nestApi.setMode("OFF");
        }
        return turnedOff;
    }

    public void setTemperature(double celsius) {
        nestApi.setTargetCelsius(celsius);
    }

    @Override
    public double getPowerWatts() {
        if ("OFF".equals(nestApi.getMode())) return 0.0;
        // Lower target temp = more cooling watts
        if (nestApi.getTargetCelsius() <= 22.0) return 2000.0;
        if (nestApi.getTargetCelsius() <= 25.0) return 1200.0;
        return 400.0;
    }

}