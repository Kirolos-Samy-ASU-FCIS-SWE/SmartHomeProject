package Devices_Management;

public class LightDevice extends SmartDevice {
    private int brightness;
    private String colorHex;

    public LightDevice(String deviceName, double powerInWatts, int brightness, String colorHex) {
        super(deviceName, powerInWatts);
        this.brightness = brightness;
        this.colorHex = colorHex;
    }

    public int getBrightness() {
        return brightness;
    }

    public void setBrightness(int brightness) {
        this.brightness = brightness;
    }

    public String getColorHex() {
        return colorHex;
    }

    public void setColorHex(String colorHex) {
        this.colorHex = colorHex;
    }

    @Override
    public String toString() {
        return super.toString() + ", Brightness: " + brightness + ", ColorHex: " + colorHex;
    }
}
