package Devices_Management;

/** Data-only description of a proposed device state; null means "unchanged". */
public final class DeviceSettings {
    public final Integer brightness;
    public final Double targetTemperature;
    public final boolean switchOff;

    public DeviceSettings(Integer brightness, Double targetTemperature, boolean switchOff) {
        if (brightness != null && (brightness < 0 || brightness > 100)) {
            throw new IllegalArgumentException("brightness must be 0-100");
        }
        if (targetTemperature != null && (targetTemperature < 5 || targetTemperature > 35)) {
            throw new IllegalArgumentException("temperature must be 5-35");
        }
        this.brightness = brightness;
        this.targetTemperature = targetTemperature;
        this.switchOff = switchOff;
    }
}
