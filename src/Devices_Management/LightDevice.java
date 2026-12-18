package Devices_Management;

/** Dimmable light. Power scales linearly with brightness. */
public class LightDevice extends SmartDevice implements Dimmable {
    private int brightness;
    private String colorHex;

    // Adapters override setBrightness but null-check their API until it is assigned.
    @SuppressWarnings("this-escape")
    public LightDevice(String name, boolean online, double watts, int brightness,
                       String colorHex, Vendor vendor) {
        super(name, online, watts, vendor);
        setBrightness(brightness);
        setColorHex(colorHex);
    }

    public LightDevice(String name, double watts, int brightness, String colorHex, Vendor vendor) {
        this(name, true, watts, brightness, colorHex, vendor);
    }

    @Override
    public double getCurrentPowerUsageWatts() {
        return isStatus() ? getPowerInWatts() * (brightness / 100.0) : 0.0;
    }

    /** What-if estimate for a proposed brightness; does not change this device. */
    public double calculateEnergyKwhForBrightness(int proposedBrightness, double hours) {
        if (proposedBrightness < 0 || proposedBrightness > 100) {
            throw new IllegalArgumentException("brightness must be 0-100");
        }
        if (hours < 0) { throw new IllegalArgumentException("hours cannot be negative"); }
        return isStatus() ? (getPowerInWatts() * (proposedBrightness / 100.0) * hours) / 1000.0 : 0.0;
    }

    @Override
    public void applySettings(DeviceSettings settings) {
        if (settings == null) { return; }
        super.applySettings(settings);
        if (!settings.switchOff && settings.brightness != null && isStatus()) {
            setBrightness(settings.brightness);
        }
    }

    @Override
    public double estimateKwh(DeviceSettings settings, double hours) {
        if (hours < 0) { throw new IllegalArgumentException("hours cannot be negative"); }
        if (settings == null || settings.switchOff || !isStatus()) { return 0.0; }
        if (settings.brightness != null) { return calculateEnergyKwhForBrightness(settings.brightness, hours); }
        return calculateEnergyKwh(hours);
    }

    @Override
    public void setBrightness(int brightness) {
        if (brightness < 0 || brightness > 100) { throw new IllegalArgumentException("brightness must be 0-100"); }
        this.brightness = brightness;
    }

    @Override
    public int getBrightness() { return brightness; }
    public String getColorHex() { return colorHex; }
    public void setColorHex(String colorHex) {
        if (colorHex == null || !colorHex.matches("^#[0-9A-Fa-f]{6}$")) {
            throw new IllegalArgumentException("colorHex must be #RRGGBB");
        }
        this.colorHex = colorHex;
    }

    @Override
    public String toString() { return super.toString() + ", Brightness: " + brightness + ", ColorHex: " + colorHex; }
}
