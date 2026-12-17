package Devices_Management.Creators;

import Devices_Management.SmartDevice;

/**
 * Factory Method participant: declares the creation operation.
 * Concrete creators decide which concrete SmartDevice to build.
 */
public abstract class DeviceCreator {
    public abstract SmartDevice create(String name, double powerInWatts);

    protected void validate(String name, double powerInWatts) {
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("name is required");
        }
        if (!Double.isFinite(powerInWatts) || powerInWatts <= 0) {
            throw new IllegalArgumentException("powerInWatts must be > 0");
        }
    }
}
