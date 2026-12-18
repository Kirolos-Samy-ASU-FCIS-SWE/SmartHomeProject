package Devices_Management;

/** Capability interface for devices whose brightness can be changed. */
public interface Dimmable {
    void setBrightness(int brightness);

    int getBrightness();
}
