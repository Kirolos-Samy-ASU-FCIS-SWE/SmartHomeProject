package Devices_Vendor;

import java.util.UUID;

public abstract class SmartDevice {
    private String deviceId;
    private String deviceName;
    private boolean status;
    private boolean isOnline;
    private double powerInWatts;

    public SmartDevice(String deviceName, boolean isOnline, double powerInWatts) {
        this.deviceId = UUID.randomUUID().toString();
        this.deviceName = deviceName;
        this.isOnline = isOnline;
        this.powerInWatts = powerInWatts;
        this.status = false; // devices start turned off
    }

    public void setStatus(boolean status) {
        this.status = status;
    }

    public boolean turnOn() {
        if (!isOnline) {
            return false;
        }
        setStatus(true);
        return true;
    }

    public boolean turnOff() {
        if (!isOnline) {
            return false;
        }
        setStatus(false);
        return true;
    }

    public String getDeviceId() {
        return deviceId;
    }

    public String getDeviceName() {
        return deviceName;
    }

    public boolean isStatus() {
        return status;
    }

    public boolean isOnline() {
        return isOnline;
    }

    public double getPowerInWatts() {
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
