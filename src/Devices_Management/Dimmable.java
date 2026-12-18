package Devices_Management;

/** Capability for devices whose brightness can be changed. */
public interface Dimmable {
    void setBrightness(int brightness);

    int getBrightness();
}
