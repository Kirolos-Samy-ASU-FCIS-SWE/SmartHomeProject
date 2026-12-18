package Devices_Management;

/** Composite component shared by devices, groups, rooms, floors and the house. */
public interface Controllable {
    String getId();

    String getName();

    boolean turnOn();

    boolean turnOff();

    double getPowerWatts();
}
