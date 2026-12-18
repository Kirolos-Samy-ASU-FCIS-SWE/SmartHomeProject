package Devices_Management;

import java.util.Objects;
import java.util.UUID;

public abstract class SmartDevice implements Controllable {
    private static final long serialVersionUID = 1L;

    private final String deviceId;
    private String deviceName;
    private boolean status;
    private DeviceStatus onlineStatus;
    private boolean hasFault;
    private String faultMessage;
    private double powerInWatts;
    private String vendorName;

    // Constructor used by the adapter/factory classes from the GitHub commit.
    public SmartDevice(String deviceName, double powerInWatts) {
        this(deviceName, true, powerInWatts, "Unknown");
    }

    // Constructor used by our device/catalog/energy code.
    public SmartDevice(String deviceName, boolean isOnline, double powerInWatts) {
        this(deviceName, isOnline, powerInWatts, "Unknown");
    }

    public SmartDevice(String deviceName, boolean isOnline, double powerInWatts, String vendorName) {
        if (deviceName == null || deviceName.isBlank()) {
            throw new IllegalArgumentException("deviceName is required");
        }
        // Finite check prevents NaN/Infinity from slipping into energy calculations.
        if (!Double.isFinite(powerInWatts) || powerInWatts <= 0) {
            throw new IllegalArgumentException("powerInWatts must be > 0");
        }

        this.deviceId = UUID.randomUUID().toString();
        this.deviceName = deviceName;
        this.onlineStatus = isOnline ? DeviceStatus.ONLINE : DeviceStatus.OFFLINE;
        this.powerInWatts = powerInWatts;
        this.vendorName = (vendorName == null || vendorName.isBlank()) ? "Unknown" : vendorName;
        this.status = false; // devices start turned off
        this.hasFault = false;
        this.faultMessage = "";
    }

    @Override
    public boolean turnOn() {
        if (onlineStatus != DeviceStatus.ONLINE || hasFault) {
            return false;
        }
        this.status = true;
        return true;
    }

    @Override
    public boolean turnOff() {
        if (onlineStatus != DeviceStatus.ONLINE) {
            return false;
        }
        this.status = false;
        return true;
    }

    public void setOnline(boolean online) {
        this.onlineStatus = online ? DeviceStatus.ONLINE : DeviceStatus.OFFLINE;
        if (!online) {
            // Offline devices are treated as not actively running.
            this.status = false;
        }
    }

    public void setOnlineStatus(DeviceStatus onlineStatus) {
        this.onlineStatus = (onlineStatus == null) ? DeviceStatus.OFFLINE : onlineStatus;
        if (this.onlineStatus != DeviceStatus.ONLINE) {
            this.status = false;
        }
    }

    public void reportFault(String message) {
        this.hasFault = true;
        this.faultMessage = (message == null) ? "" : message;
        this.onlineStatus = DeviceStatus.FAULT;
        this.status = false; // fail-safe: faulty device stops
    }

    public void clearFault() {
        this.hasFault = false;
        this.faultMessage = "";
        if (this.onlineStatus == DeviceStatus.FAULT) {
            this.onlineStatus = DeviceStatus.ONLINE;
        }
    }

    // Simulated current consumption (used by energy reporting).
    public double getCurrentPowerUsageWatts() {
        return status ? getPowerInWatts() : 0.0;
    }

    public double calculateEnergyKwh(double hours) {
        if (!Double.isFinite(hours) || hours < 0) {
            throw new IllegalArgumentException("hours cannot be negative");
        }
        return (getCurrentPowerUsageWatts() * hours) / 1000.0;
    }

    /**
     * Apply a policy's proposed settings. The base rule covers switchable loads;
     * thermostats and sensors override it because they must stay on for monitoring.
     */
    public void applySettings(DeviceSettings settings) {
        if (settings == null) {
            return;
        }
        if (settings.isSwitchOff()) {
            turnOff();
        }
    }

    /** Read-only what-if estimate for a proposed setting; never changes device state. */
    public double estimateKwh(DeviceSettings settings, double hours) {
        if (!Double.isFinite(hours) || hours < 0) {
            throw new IllegalArgumentException("hours cannot be negative");
        }
        if (!isStatus() || settings == null || settings.isSwitchOff()) {
            return 0.0;
        }
        return calculateEnergyKwh(hours);
    }

    @Override
    public String getId() {
        return deviceId;
    }

    // Backward-friendly alias for our previous code.
    public String getDeviceId() {
        return deviceId;
    }

    @Override
    public String getName() {
        return deviceName;
    }

    // Backward-friendly alias for our previous code.
    public String getDeviceName() {
        return deviceName;
    }

    public boolean isStatus() {
        return status;
    }

    public void setStatus(boolean status) {
        this.status = status;
    }

    public DeviceStatus isOnline() {
        return onlineStatus;
    }

    public boolean isOnlineBoolean() {
        return onlineStatus == DeviceStatus.ONLINE;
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

    @Override
    public double getPowerWatts() {
        return getCurrentPowerUsageWatts();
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
                + ", Online: " + onlineStatus
                + ", Fault: " + (hasFault ? ("YES (" + faultMessage + ")") : "NO")
                + ", RatedPower(W): " + powerInWatts;
    }
}