package Household_Services;

import Devices_Management.SmartDevice;
import Energy_Management.BaselinePolicy;
import Energy_Management.EnergyPolicy;
import Energy_Management.EnergyReport;
import User_Household.House;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Owns the selected Strategy, simulated kWh totals and the independent baseline
 * comparison. Applying a policy is the only method here that mutates devices.
 */
public class EnergyService implements Serializable {
    private static final long serialVersionUID = 1L;

    private final House house;
    private final EnergyPolicy baselinePolicy = new BaselinePolicy();
    private EnergyPolicy activePolicy;
    private final ArrayList<EnergyReport> energyReports = new ArrayList<>();

    public EnergyService(House house) {
        if (house == null) {
            throw new IllegalArgumentException("house is required");
        }
        this.house = house;
    }

    public EnergyPolicy getBaselinePolicy() {
        return baselinePolicy;
    }

    public EnergyPolicy getActivePolicy() {
        return activePolicy;
    }

    public void setActivePolicy(EnergyPolicy policy) {
        if (policy == null) {
            throw new IllegalArgumentException("policy is required");
        }
        activePolicy = policy;
    }

    public void applyEnergyPolicy(EnergyPolicy policy) {
        if (policy == null) {
            throw new IllegalArgumentException("policy is required");
        }
        for (SmartDevice device : house.devices().getAllDevices()) {
            policy.apply(device);
        }
        activePolicy = policy;
    }

    public void applyActivePolicy() {
        if (activePolicy == null) {
            throw new IllegalStateException("No active policy selected.");
        }
        applyEnergyPolicy(activePolicy);
    }

    public double calculateTotalEnergyKwh(double hours) {
        requireHours(hours);
        double totalKwh = 0.0;
        for (SmartDevice device : house.devices().getAllDevices()) {
            totalKwh += device.calculateEnergyKwh(hours);
        }
        return totalKwh;
    }

    /** Read-only what-if estimate: never changes device state or the active policy. */
    public double calculateTotalEnergyKwh(EnergyPolicy policy, double hours) {
        if (policy == null) {
            throw new IllegalArgumentException("Policy is required.");
        }
        requireHours(hours);
        double totalKwh = 0.0;
        for (SmartDevice device : house.devices().getAllDevices()) {
            totalKwh += policy.estimateKwh(device, hours);
        }
        return totalKwh;
    }

    public List<EnergyReport> compareEnergyPolicies(List<EnergyPolicy> policies, double hours) {
        requireHours(hours);
        if (policies == null || policies.isEmpty()) {
            throw new IllegalArgumentException("Policies list is required.");
        }
        for (EnergyPolicy policy : policies) {
            if (policy == null) {
                throw new IllegalArgumentException("Policies list cannot contain null.");
            }
        }

        double baselineKwh = calculateTotalEnergyKwh(baselinePolicy, hours);
        List<EnergyReport> reports = new ArrayList<>();
        for (EnergyPolicy policy : policies) {
            reports.add(new EnergyReport(policy.getName(),
                    calculateTotalEnergyKwh(policy, hours), baselineKwh));
        }
        energyReports.clear();
        energyReports.addAll(reports);
        return reports;
    }

    public List<EnergyReport> getEnergyReports() {
        return Collections.unmodifiableList(energyReports);
    }

    public String describeEnergyReports() {
        if (energyReports.isEmpty()) {
            return "No energy reports available." + System.lineSeparator();
        }
        StringBuilder text = new StringBuilder();
        for (EnergyReport report : energyReports) {
            text.append(report).append(System.lineSeparator());
        }
        return text.toString();
    }

    private static void requireHours(double hours) {
        if (!Double.isFinite(hours) || hours < 0) {
            throw new IllegalArgumentException("Hours cannot be negative.");
        }
    }
}
