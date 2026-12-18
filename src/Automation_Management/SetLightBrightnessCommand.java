package Automation_Management;

import User_Household.House;

/**
 * Concrete Command: stores a brightness change and executes it through House,
 * so the acting user's room/device permissions are checked.
 */
public class SetLightBrightnessCommand implements Command {
    private static final long serialVersionUID = 1L;

    private final House house;
    private final String userId;
    private final String roomId;
    private final String deviceId;
    private final int brightness;

    public SetLightBrightnessCommand(House house, String userId, String roomId, String deviceId, int brightness) {
        if (house == null || userId == null || userId.isBlank()
                || roomId == null || roomId.isBlank()
                || deviceId == null || deviceId.isBlank()) {
            throw new IllegalArgumentException("house, userId, roomId and deviceId are required");
        }
        if (brightness < 0 || brightness > 100) {
            throw new IllegalArgumentException("brightness must be between 0 and 100");
        }
        this.house = house;
        this.userId = userId;
        this.roomId = roomId;
        this.deviceId = deviceId;
        this.brightness = brightness;
    }

    @Override
    public void execute() {
        if (!house.setLightBrightness(userId, roomId, deviceId, brightness)) {
            throw new IllegalStateException("Could not set brightness for device: " + deviceId);
        }
    }

    @Override
    public String getDescription() {
        return "Set light " + deviceId + " brightness to " + brightness + "%";
    }
}