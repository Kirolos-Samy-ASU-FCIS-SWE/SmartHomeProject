package Devices_Management.Vendors;

// Vendor 1: Philips Hue Light (uses switchPower(boolean) & brightness 0-100)
public class PhilipsHueLightAPI {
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
