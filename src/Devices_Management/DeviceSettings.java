package Devices_Management;

import java.io.Serializable;

/**
 * A policy's proposed settings, expressed as data instead of device-type checks.
 * Energy policies only describe what they want; each device decides how to apply
 * and estimate those settings. This keeps policies open to new device families.
 */
public class DeviceSettings implements Serializable {
    private static final long serialVersionUID = 1L;

    private final Integer brightness;        // null = no brightness change
    private final Double targetTemperature;  // null = no temperature change
    private final boolean switchOff;         // switchable loads turn OFF

    public DeviceSettings(Integer brightness, Double targetTemperature, boolean switchOff) {
        if (brightness != null && (brightness < 0 || brightness > 100)) {
            throw new IllegalArgumentException("brightness must be between 0 and 100");
        }
        if (targetTemperature != null
                && (!Double.isFinite(targetTemperature) || targetTemperature < 5.0 || targetTemperature > 35.0)) {
            throw new IllegalArgumentException("targetTemperature must be between 5 and 35");
        }
        this.brightness = brightness;
        this.targetTemperature = targetTemperature;
        this.switchOff = switchOff;
    }

    /** Baseline-style settings: only a what-if target, never applied to real devices. */
    public static DeviceSettings baselineSettings() {
        return new DeviceSettings(100, 25.0, false);
    }

    /** Comfort settings: full brightness and a comfortable target. */
    public static DeviceSettings comfortSettings() {
        return new DeviceSettings(100, 25.0, false);
    }

    /** Eco settings: dimmed light and a higher target. */
    public static DeviceSettings ecoSettings() {
        return new DeviceSettings(60, 28.0, false);
    }

    /** Away settings: switchable loads off, thermostat set back, sensors left on. */
    public static DeviceSettings awaySettings() {
        return new DeviceSettings(null, 30.0, true);
    }

    public Integer getBrightness() {
        return brightness;
    }

    public Double getTargetTemperature() {
        return targetTemperature;
    }

    public boolean isSwitchOff() {
        return switchOff;
    }
}
