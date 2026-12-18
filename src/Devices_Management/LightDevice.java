package Devices_Management;

public class LightDevice extends SmartDevice implements Dimmable {
    private static final long serialVersionUID = 1L;

    private int brightness; // 0-100
    private String colorHex;

    // Adapters override setBrightness but null-check their vendor API before using it,
    // so this constructor call cannot observe uninitialized subclass state.
    @SuppressWarnings("this-escape")
    public LightDevice(String deviceName, boolean isOnline, double powerInWatts, int brightness, String colorHex) {
        super(deviceName, isOnline, powerInWatts);
        setBrightness(brightness);
        setColorHex(colorHex);
    }

    // Constructor used by the GitHub factory/adapter side of the project.
    public LightDevice(String deviceName, double powerInWatts, int brightness, String colorHex) {
        this(deviceName, true, powerInWatts, brightness, colorHex);
    }

    @Override
    public double getCurrentPowerUsageWatts() {
        if (!isStatus()) {
            return 0.0;
        }
        return getPowerInWatts() * (brightness / 100.0);
    }

    // What-if calculation: uses a proposed brightness without changing this device.
    public double calculateEnergyKwhForBrightness(int brightness, double hours) {
        if (!Double.isFinite(hours) || hours < 0) {
            throw new IllegalArgumentException("hours cannot be negative");
        }
        if (brightness < 0 || brightness > 100) {
            throw new IllegalArgumentException("brightness must be between 0 and 100");
        }
        if (!isStatus()) {
            return 0.0;
        }

        double watts = getPowerInWatts() * (brightness / 100.0);
        return (watts * hours) / 1000.0;
    }

    @Override
    public void applySettings(DeviceSettings settings) {
        if (settings == null) {
            return;
        }
        super.applySettings(settings); // handles switchOff
        if (!settings.isSwitchOff() && settings.getBrightness() != null && isStatus()) {
            setBrightness(settings.getBrightness());
        }
    }

    @Override
    public double estimateKwh(DeviceSettings settings, double hours) {
        if (!Double.isFinite(hours) || hours < 0) {
            throw new IllegalArgumentException("hours cannot be negative");
        }
        if (!isStatus() || settings == null || settings.isSwitchOff()) {
            return 0.0;
        }
        if (settings.getBrightness() != null) {
            return calculateEnergyKwhForBrightness(settings.getBrightness(), hours);
        }
        return calculateEnergyKwh(hours);
    }

    public int getBrightness() {
        return brightness;
    }

    public void setBrightness(int brightness) {
        if (brightness < 0 || brightness > 100) {
            throw new IllegalArgumentException("brightness must be between 0 and 100");
        }
        this.brightness = brightness;
    }

    public String getColorHex() {
        return colorHex;
    }

    public void setColorHex(String colorHex) {
        if (colorHex == null || !colorHex.matches("^#[0-9A-Fa-f]{6}$")) {
            throw new IllegalArgumentException("colorHex must be in #RRGGBB format");
        }
        this.colorHex = colorHex;
    }

    @Override
    public String toString() {
        return super.toString() + ", Brightness: " + brightness + ", ColorHex: " + colorHex;
    }
}