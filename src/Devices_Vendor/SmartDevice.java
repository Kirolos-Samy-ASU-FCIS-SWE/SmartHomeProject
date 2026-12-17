package Devices_Vendor;

import java.util.Objects;
import java.util.UUID;

public abstract class SmartDevice {
    private final String deviceId;
    private String deviceName;
    private boolean status;      // ON/OFF
    private boolean isOnline;    // connection status
    private boolean hasFault;    // fault status
    private String faultMessage;
    private double powerInWatts; // rated/simulated power
    private String vendorName;   // minimal vendor link (vendor-specific integration can grow later)

    public SmartDevice(String deviceName, boolean isOnline, double powerInWatts) {
        this(deviceName, isOnline, powerInWatts, "Unknown");
    }

    public SmartDevice(String deviceName, boolean isOnline, double powerInWatts, String vendorName) {
        if (deviceName == null || deviceName.isBlank()) {
            throw new IllegalArgumentException("deviceName is required");
        }
        if (powerInWatts < 0) {
            throw new IllegalArgumentException("powerInWatts cannot be negative");
        }

        this.deviceId = UUID.randomUUID().toString();
        this.deviceName = deviceName;
        this.isOnline = isOnline;
        this.powerInWatts = powerInWatts;
        this.vendorName = (vendorName == null || vendorName.isBlank()) ? "Unknown" : vendorName;
        this.status = false; // devices start turned off
        this.hasFault = false;
        this.faultMessage = "";
    }

    // Safe on/off API (keeps rules in one place).
    public boolean turnOn() {
        if (!isOnline || hasFault) {
            return false;
        }
        this.status = true;
        return true;
    }

    public boolean turnOff() {
        if (!isOnline) {
            return false;
        }
        this.status = false;
        return true;
    }

    public void setOnline(boolean online) {
        this.isOnline = online;
        if (!online) {
            // Offline devices are treated as not actively running.
            this.status = false;
        }
    }

    public void reportFault(String message) {
        this.hasFault = true;
        this.faultMessage = (message == null) ? "" : message;
        this.status = false; // fail-safe: faulty device stops
    }

    public void clearFault() {
        this.hasFault = false;
        this.faultMessage = "";
    }

    // Simulated current consumption (used later by energy reporting).
    public double getCurrentPowerUsageWatts() {
        return status ? powerInWatts : 0.0;
    }

    public double calculateEnergyKwh(double hours){
        if(hours < 0){
            throw new IllegalArgumentException("hours cannot be negative");
        }
        return (getCurrentPowerUsageWatts() * hours) / 1000.0;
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

    public boolean isHasFault() {
        return hasFault;
    }

    public String getFaultMessage() {
        return faultMessage;
    }

    public double getPowerInWatts() {
        return powerInWatts;
    }

    public String getVendorName() {
        return vendorName;
    }

    public void setVendorName(String vendorName) {
        this.vendorName = (vendorName == null || vendorName.isBlank()) ? "Unknown" : vendorName;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof SmartDevice)) return false;
        SmartDevice other = (SmartDevice) o;
        return Objects.equals(deviceId, other.deviceId);
    }

    @Override
    public int hashCode() {
        return Objects.hash(deviceId);
    }

    @Override
    public String toString() {
        return "Device ID: " + deviceId
                + ", Name: " + deviceName
                + ", Vendor: " + vendorName
                + ", Status: " + (status ? "ON" : "OFF")
                + ", Online: " + isOnline
                + ", Fault: " + (hasFault ? ("YES (" + faultMessage + ")") : "NO")
                + ", RatedPower(W): " + powerInWatts;
    }
}