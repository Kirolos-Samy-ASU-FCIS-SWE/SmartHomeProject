package Automation_Management;

import Core_Contracts.DeviceController;
import Energy_Management.EnergyPolicy;

/** Concrete Command: applies an energy policy as a real, permission-aware state change. */
public class ApplyEnergyPolicyCommand implements Command {
    private static final long serialVersionUID = 1L;

    private final DeviceController controller;
    private final EnergyPolicy policy;

    public ApplyEnergyPolicyCommand(DeviceController controller, EnergyPolicy policy) {
        if (controller == null || policy == null) {
            throw new IllegalArgumentException("controller and policy are required");
        }
        this.controller = controller;
        this.policy = policy;
    }

    @Override
    public void execute() {
        controller.applyEnergyPolicy(policy);
    }

    @Override
    public String getDescription() {
        return "Apply energy policy: " + policy.getName();
    }
}
