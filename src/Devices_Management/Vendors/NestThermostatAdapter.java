package Devices_Management.Vendors;

import Devices_Management.ThermostatDevice;

/**
 * Adapter: exposes a Nest thermostat as the project's ThermostatDevice.
 * Keeps the vendor API in sync so policies/energy use the normal SmartHome model.
 */
public class NestThermostatAdapter extends ThermostatDevice {
    private static final long serialVersionUID = 1L;

    private final NestThermostatAPI nestApi;

    // The overridden setter null-checks nestApi until it is assigned below, so the
    // super-constructor call cannot observe uninitialized adapter state.
    @SuppressWarnings("this-escape")
    public NestThermostatAdapter(String name, double powerInWatts, NestThermostatAPI nestApi) {
        super(name, true, powerInWatts, 24.0);
        if (nestApi == null) {
            throw new IllegalArgumentException("nestApi is required");
        }
        this.nestApi = nestApi;
        this.nestApi.setTargetCelsius(getTargetTemperature());
        this.nestApi.setMode("OFF"); // keep vendor state aligned with SmartDevice (starts OFF)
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