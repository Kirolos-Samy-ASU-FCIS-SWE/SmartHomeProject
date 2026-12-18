package Automation_Management;

import User_Household.House;

/**
 * Concrete Command: turns a device ON through House so roles/permissions stay enforced.
 */
public class TurnDeviceOnCommand implements Command {
    private static final long serialVersionUID = 1L;

    private final House house;
    private final String userId;
    private final String roomId;
    private final String deviceId;

    public TurnDeviceOnCommand(House house, String userId, String roomId, String deviceId) {
        if (house == null || userId == null || userId.isBlank()
                || roomId == null || roomId.isBlank()
                || deviceId == null || deviceId.isBlank()) {
            throw new IllegalArgumentException("house, userId, roomId and deviceId are required");
        }
        this.house = house;
        this.userId = userId;
        this.roomId = roomId;
        this.deviceId = deviceId;
    }

    @Override
    public void execute() {
        boolean turnedOn = house.controlDevice(userId, roomId, deviceId, true);
        if (!turnedOn) {
            throw new IllegalStateException("Could not turn ON device: " + deviceId);
        }
    }

    @Override
    public String getDescription() {
        return "Turn ON device " + deviceId;
    }
}