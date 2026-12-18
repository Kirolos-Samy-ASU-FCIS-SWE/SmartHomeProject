package Devices_Management.Vendors;

import Devices_Management.ThermostatDevice;
import Devices_Management.Vendor;

/** Adapter: makes the Nest API behave like a normal ThermostatDevice. */
public class NestThermostatAdapter extends ThermostatDevice {
    private final NestThermostatAPI nestApi;

    @SuppressWarnings("this-escape")
    public NestThermostatAdapter(String name, double watts, NestThermostatAPI nestApi) {
        super(name, true, watts, 24.0, Vendor.NEST);
        if (nestApi == null) {
            throw new IllegalArgumentException("nestApi is required");
        }
        this.nestApi = nestApi;
        this.nestApi.setTargetCelsius(getTargetTemperature());
        this.nestApi.setMode("OFF");
    }

    @Override
    public boolean turnOn() {
        boolean turnedOn = super.turnOn();
        if (turnedOn) {
            nestApi.setMode("COOL");
            nestApi.setTargetCelsius(getTargetTemperature());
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

    @Override
    public void setTargetTemperature(double targetTemperature) {
        super.setTargetTemperature(targetTemperature);
        if (nestApi != null) {
            nestApi.setTargetCelsius(targetTemperature);
        }
    }
}
