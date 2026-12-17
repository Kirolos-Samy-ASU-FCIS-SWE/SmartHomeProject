package Energy_Management;

import Devices_Management.SmartDevice;

import java.io.Serializable;

public interface EnergyPolicy extends Serializable {
    String getName();

    // Changes the real device state when the policy is selected.
    void apply(SmartDevice device);

    // Read-only "what if" calculation. It must not change the device.
    double estimateKwh(SmartDevice device, double hours);
}
