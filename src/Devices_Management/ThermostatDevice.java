package Devices_Management;

public class ThermostatDevice extends SmartDevice {
    private double temp;

    public ThermostatDevice(String deviceName, double powerInWatts, double temp) {
        super(deviceName, powerInWatts);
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
