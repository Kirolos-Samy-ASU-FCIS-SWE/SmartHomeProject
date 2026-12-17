package Devices_Vendor;

public interface EnergyPolicy {
    String getName();

    // Changes the real device state when the policy is selected.
    void apply(SmartDevice device);

    // Read-only "what if" calculation. It must not change the device.
    double estimateKwh(SmartDevice device, double hours);
}
