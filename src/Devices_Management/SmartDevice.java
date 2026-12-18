package Devices_Management;

import Core_Contracts.IdGenerator;
import java.util.Objects;

/** Base simulated device. Identity is a run-scoped UUID string. */
public abstract class SmartDevice implements Controllable {
    private final String deviceId = IdGenerator.newId();
    private final String name;
    private final double watts;
    private Vendor vendor;
    private boolean on;
    private boolean online;
    private boolean hasFault;
    private String faultMessage = "";

    public SmartDevice(String name, boolean online, double watts, Vendor vendor) {
        if (name == null || name.equals("")) { throw new IllegalArgumentException("name is required"); }
        if (watts <= 0) { throw new IllegalArgumentException("watts must be > 0"); }
        this.name = name;
        this.online = online;
        this.watts = watts;
        this.vendor = vendor == null ? Vendor.GENERIC : vendor;
    }

    public SmartDevice(String name, double watts, Vendor vendor) { this(name, true, watts, vendor); }

    @Override
    public boolean turnOn() {
        if (!online || hasFault) { return false; }
        on = true;
        return true;
    }

    @Override
    public boolean turnOff() {
        if (!online) { return false; }
        on = false;
        return true;
    }

    public void setOnline(boolean online) {
        this.online = online;
        if (!online) { on = false; }
    }

    public void reportFault(String message) {
        hasFault = true;
        faultMessage = message == null ? "" : message;
        on = false;
    }

    public void clearFault() { hasFault = false; faultMessage = ""; }
    public double getCurrentPowerUsageWatts() { return on ? watts : 0.0; }

    public double calculateEnergyKwh(double hours) {
        if (hours < 0) { throw new IllegalArgumentException("hours cannot be negative"); }
        return (getCurrentPowerUsageWatts() * hours) / 1000.0;
    }

    /** Policies propose settings; each device decides how to apply them. */
    public void applySettings(DeviceSettings settings) {
        if (settings != null && settings.switchOff) { turnOff(); }
    }

    /** Read-only what-if estimate; never changes device state. */
    public double estimateKwh(DeviceSettings settings, double hours) {
        if (hours < 0) { throw new IllegalArgumentException("hours cannot be negative"); }
        if (settings == null || settings.switchOff || !on) { return 0.0; }
        return calculateEnergyKwh(hours);
    }

    @Override
    public String getId() { return deviceId; }
    public String getDeviceId() { return deviceId; }
    @Override
    public String getName() { return name; }
    public String getDeviceName() { return name; }
    public boolean isStatus() { return on; }
    public void setStatus(boolean on) { this.on = on; }
    public boolean isOnline() { return online; }
    public boolean isHasFault() { return hasFault; }
    public String getFaultMessage() { return faultMessage; }
    public double getPowerInWatts() { return watts; }
    @Override
    public double getPowerWatts() { return getCurrentPowerUsageWatts(); }

    public DeviceStatus status() {
        if (hasFault) { return DeviceStatus.FAULT; }
        return online ? DeviceStatus.ONLINE : DeviceStatus.OFFLINE;
    }

    public Vendor getVendor() { return vendor; }
    public void setVendor(Vendor vendor) { this.vendor = vendor == null ? Vendor.GENERIC : vendor; }

    @Override
    public boolean equals(Object other) {
        if (this == other) { return true; }
        if (!(other instanceof SmartDevice)) { return false; }
        return Objects.equals(deviceId, ((SmartDevice) other).deviceId);
    }

    @Override
    public int hashCode() { return Objects.hash(deviceId); }

    @Override
    public String toString() {
        return "Device ID: " + deviceId + ", Name: " + name
                + ", Vendor: " + vendor.getDisplayName()
                + ", Status: " + (on ? "ON" : "OFF")
                + ", Online: " + online + ", Fault: " + hasFault
                + ", RatedPower(W): " + watts;
    }
}
