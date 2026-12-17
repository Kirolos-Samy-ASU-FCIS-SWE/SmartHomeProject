package Devices_Management;

public class SmartPlugDevice extends SmartDevice {
    private boolean plugOn;

    public SmartPlugDevice(String deviceName, double powerInWatts) {
        super(deviceName,powerInWatts);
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
