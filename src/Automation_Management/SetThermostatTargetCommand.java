package Automation_Management;

import Core_Contracts.DeviceController;

/** Concrete Command: store and execute a thermostat target change. */
public final class SetThermostatTargetCommand implements Command {
    private final DeviceController controller;
    private final String userId;
    private final String deviceId;
    private final double target;

    public SetThermostatTargetCommand(DeviceController controller, String userId, String deviceId, double target) {
        if (controller == null || userId == null || deviceId == null) {
            throw new IllegalArgumentException("controller, userId and deviceId are required");
        }
        if (target < 5 || target > 35) { throw new IllegalArgumentException("temperature must be 5-35"); }
        this.controller = controller;
        this.userId = userId;
        this.deviceId = deviceId;
        this.target = target;
    }

    @Override
    public void execute() {
        if (!controller.setTarget(userId, deviceId, target).isOk()) {
            throw new IllegalStateException("Could not set thermostat target for device " + deviceId);
        }
    }

    @Override
    public String getDescription() { return "Set thermostat " + deviceId + " target to " + target + "C"; }
}
