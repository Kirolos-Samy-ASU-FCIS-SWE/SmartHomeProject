package Devices_Management;

/** Capability interface for devices that expose a user-controlled temperature target. */
public interface TemperatureControllable {
    void setTargetTemperature(double targetTemperature);

    double getTargetTemperature();
}
