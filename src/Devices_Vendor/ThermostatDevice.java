package Devices_Vendor;

public class ThermostatDevice extends SmartDevice {
    private double temp;

    public ThermostatDevice(String deviceName, boolean isOnline, double powerInWatts, double temp) {
        super(deviceName, isOnline, powerInWatts);
        this.temp = temp;
    }

    public double getTemp() {
        return temp;
    }

    public void setTemp(double temp) {
        this.temp = temp;
    }

    @Override
    public String toString() {
        return super.toString() + ", Temperature: " + temp;
    }
}
