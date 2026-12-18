package Devices_Management;

/** Switchable load; ON/OFF state is the inherited SmartDevice state. */
public class SmartPlugDevice extends SmartDevice {
    public SmartPlugDevice(String name, boolean online, double watts, Vendor vendor) {
        super(name, online, watts, vendor);
    }

    public SmartPlugDevice(String name, double watts, Vendor vendor) {
        this(name, true, watts, vendor);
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
        return super.toString() + ", PlugOn: " + isPlugOn();
    }
}
