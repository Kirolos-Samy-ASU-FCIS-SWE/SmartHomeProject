package Devices_Management.Vendors;

import java.io.Serializable;

// Vendor 1: Philips Hue Light (uses switchPower(boolean) & brightness 0-100)
public class PhilipsHueLightAPI implements Serializable {
    private static final long serialVersionUID = 1L;

    private boolean powered;
    private int level = 100;

    public void switchPower(boolean on) {
        this.powered = on;
    }

    public void adjustDimmer(int level) {
        this.level = Math.clamp(level, 0, 100);
    }

    public boolean isPowered() { return powered; }
    public int getLevel() { return level; }
}