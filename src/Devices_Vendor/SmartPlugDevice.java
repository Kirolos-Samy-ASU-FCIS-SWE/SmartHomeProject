package Devices_Vendor;

public class SmartPlugDevice extends SmartDevice {
    private boolean plugOn;

    public SmartPlugDevice(String deviceName, boolean isOnline, double powerInWatts) {
        super(deviceName, isOnline, powerInWatts);
        this.plugOn = false;
    }

    public boolean isPlugOn() {
        return plugOn;
    }

    public void setPlugOn(boolean plugOn) {
        this.plugOn = plugOn;
    }

    @Override
    public String toString() {
        return super.toString() + ", PlugOn: " + plugOn;
    }
}
