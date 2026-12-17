package Devices_Management;

import java.io.Serializable;

public interface Controllable extends Serializable {
    String getId();
    String getName();
    boolean turnOn();
    boolean turnOff();
    double getPowerWatts();
}
