package Devices_Management.Creators;

import Devices_Management.SensorDevice;
import Devices_Management.SensorType;
import Devices_Management.SmartDevice;

/** Concrete Factory Method for a motion sensor. */
public class MotionSensorCreator extends DeviceCreator {
    @Override
    public SmartDevice create(String name, double powerInWatts) {
        validate(name, powerInWatts);
        return new SensorDevice(name, true, powerInWatts, SensorType.Motion);
    }
}
