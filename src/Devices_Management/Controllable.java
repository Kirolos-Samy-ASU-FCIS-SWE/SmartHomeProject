package Devices_Management;

public interface Controllable {
    String getId();
    String getName();
    boolean turnOn();
    boolean turnOff();
    double getPowerWatts();
}
