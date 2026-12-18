package Household_Services;

import Devices_Management.SmartDevice;
import Energy_Management.ComfortPolicy;
import Energy_Management.EnergyPolicy;
import Energy_Management.EnergyReport;
import java.util.ArrayList;
import java.util.List;

/** Strategy owner: applies settings, estimates kWh and builds comparison reports. */
public final class EnergyService {
    private final DeviceDirectory devices;
    private final ArrayList<EnergyReport> reports = new ArrayList<>();
    private EnergyPolicy activePolicy = new ComfortPolicy();

    public EnergyService(DeviceDirectory devices) { this.devices = devices; }
    public EnergyPolicy getActivePolicy() { return activePolicy; }
    public List<EnergyReport> getReports() { return reports; }

    /** The only method here that mutates real device state. */
    public void apply(EnergyPolicy policy) {
        if (policy == null) { throw new IllegalArgumentException("policy is required"); }
        for (SmartDevice device : devices.getAllDevices()) { device.applySettings(policy.settings()); }
        activePolicy = policy;
    }

    /** Read-only what-if estimate; Comfort is the documented baseline. */
    public double estimate(EnergyPolicy policy, double hours) {
        if (policy == null) { throw new IllegalArgumentException("policy is required"); }
        if (hours < 0) { throw new IllegalArgumentException("hours cannot be negative"); }
        double total = 0.0;
        for (SmartDevice device : devices.getAllDevices()) { total += device.estimateKwh(policy.settings(), hours); }
        return total;
    }

    public List<EnergyReport> compare(List<EnergyPolicy> policies, double hours) {
        if (policies == null) { throw new IllegalArgumentException("policies are required"); }
        double baseline = estimate(new ComfortPolicy(), hours);
        reports.clear();
        for (EnergyPolicy policy : policies) {
            reports.add(new EnergyReport(policy.getName(), estimate(policy, hours), baseline));
        }
        return reports;
    }
}
