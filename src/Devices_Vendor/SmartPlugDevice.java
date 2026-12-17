package Devices_Vendor;

public class SmartPlugDevice extends SmartDevice {
    // No separate plugOn field: use inherited ON/OFF state to avoid conflicting state.

    public SmartPlugDevice(String deviceName, boolean isOnline, double powerInWatts) {
        super(deviceName, isOnline, powerInWatts);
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