package Devices_Management.Vendors;

/** Simulated vendor API with its own method names. */
public class PhilipsHueLightAPI {
    private boolean powered;
    private int level = 100;

    public void switchPower(boolean on) {
        powered = on;
    }

    public void adjustDimmer(int level) {
        this.level = level;
    }

    public boolean isPowered() {
        return powered;
    }

    public int getLevel() {
        return level;
    }
}
