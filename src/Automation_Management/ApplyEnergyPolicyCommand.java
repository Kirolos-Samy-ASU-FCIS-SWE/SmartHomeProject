package Automation_Management;

import Energy_Management.EnergyPolicy;
import User_Household.House;

/**
 * Concrete Command: applies an Energy Policy as a real state change.
 */
public class ApplyEnergyPolicyCommand implements Command {
    private static final long serialVersionUID = 1L;

    private final House house;
    private final EnergyPolicy policy;

    public ApplyEnergyPolicyCommand(House house, EnergyPolicy policy) {
        if (house == null || policy == null) {
            throw new IllegalArgumentException("house and policy are required");
        }
        this.house = house;
        this.policy = policy;
    }

    @Override
    public void execute() {
        house.applyEnergyPolicy(policy);
    }

    @Override
    public String getDescription() {
        return "Apply energy policy: " + policy.getName();
    }
}