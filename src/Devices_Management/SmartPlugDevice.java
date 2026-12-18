package Devices_Management;

public class SmartPlugDevice extends SmartDevice {
    private static final long serialVersionUID = 1L;

    // No separate plugOn field: use inherited ON/OFF state to avoid conflicting state.

    public SmartPlugDevice(String deviceName, boolean isOnline, double powerInWatts) {
        super(deviceName, isOnline, powerInWatts);
    }

    // Constructor used by the GitHub side of the project.
    public SmartPlugDevice(String deviceName, double powerInWatts) {
        this(deviceName, true, powerInWatts);
    }

    public boolean isPlugOn() {
        return isStatus();
    }

    public void setPlugOn(boolean plugOn) {
        if (plugOn) {
            turnOn();
        } else {
            turnOff();
        }
    }

    @Override
    public String toString() {
        return super.toString() + ", PlugOn: " + isPlugOn() + ", CurrentUsage(W): " + getCurrentPowerUsageWatts();
    }
}