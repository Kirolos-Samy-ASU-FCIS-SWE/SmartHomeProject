package Devices_Management;

import java.util.UUID;

public abstract class SmartDevice implements Controllable{
    private String deviceId;
    private String deviceName;
    private boolean status;
    private DeviceStatus isOnline;
    private double powerInWatts;

    public SmartDevice(String deviceName, double powerInWatts) {
        this.deviceId = UUID.randomUUID().toString();
        this.deviceName = deviceName;
        this.isOnline = DeviceStatus.ONLINE;
        this.powerInWatts = powerInWatts;
        this.status = false; // devices start turned off
    }

    // Controllable Interface functions
    @Override
    public boolean turnOn() {
        if (!(isOnline == DeviceStatus.ONLINE)) {
            return false;
        }
        setStatus(true);
        return true;
    }

    @Override
    public boolean turnOff() {
        if (!(isOnline == DeviceStatus.ONLINE)) {
            return false;
        }
        setStatus(false);
        return true;
    }

    @Override
    public String getId() {
        return deviceId;
    }

    @Override
    public String getName() {
        return deviceName;
    }

    public boolean isStatus() {
        return status;
    }

    public void setStatus(boolean status) {
        this.status = status;
    }

    public DeviceStatus isOnline() {
        return isOnline;
    }

    public double getPowerWatts() {
        return powerInWatts;
    }

    @Override
    public String toString() {
        return "Device ID: " + deviceId
                + ", Name: " + deviceName
                + ", Status: " + (status ? "ON" : "OFF")
                + ", Online: " + isOnline
                + ", Power(W): " + powerInWatts;
    }
}
