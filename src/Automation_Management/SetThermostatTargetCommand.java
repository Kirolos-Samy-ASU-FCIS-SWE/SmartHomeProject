package Automation_Management;

import User_Household.House;

/**
 * Concrete Command: stores a thermostat target change and executes it through
 * House, so the acting user's room/device permissions are checked.
 */
public class SetThermostatTargetCommand implements Command {
    private static final long serialVersionUID = 1L;

    private final House house;
    private final String userId;
    private final String roomId;
    private final String deviceId;
    private final double targetTemperature;

    public SetThermostatTargetCommand(House house, String userId, String roomId, String deviceId,
                                      double targetTemperature) {
        if (house == null || userId == null || userId.isBlank()
                || roomId == null || roomId.isBlank()
                || deviceId == null || deviceId.isBlank()) {
            throw new IllegalArgumentException("house, userId, roomId and deviceId are required");
        }
        if (!Double.isFinite(targetTemperature) || targetTemperature < 5.0 || targetTemperature > 35.0) {
            throw new IllegalArgumentException("targetTemperature must be between 5 and 35");
        }
        this.house = house;
        this.userId = userId;
        this.roomId = roomId;
        this.deviceId = deviceId;
        this.targetTemperature = targetTemperature;
    }

    @Override
    public void execute() {
        if (!house.setThermostatTarget(userId, roomId, deviceId, targetTemperature)) {
            throw new IllegalStateException("Could not set thermostat target for device: " + deviceId);
        }
    }

    @Override
    public String getDescription() {
        return "Set thermostat " + deviceId + " target to " + targetTemperature + "C";
    }
}
