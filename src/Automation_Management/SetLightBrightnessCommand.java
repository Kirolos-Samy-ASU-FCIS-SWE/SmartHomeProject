package Automation_Management;

import Core_Contracts.DeviceController;

/** Concrete Command: stores a brightness change and executes it through the controller. */
public class SetLightBrightnessCommand implements Command {
    private static final long serialVersionUID = 1L;

    private final DeviceController controller;
    private final String userId;
    private final String roomId;
    private final String deviceId;
    private final int brightness;

    public SetLightBrightnessCommand(DeviceController controller, String userId, String roomId,
                                     String deviceId, int brightness) {
        if (controller == null || userId == null || userId.isBlank()
                || roomId == null || roomId.isBlank()
                || deviceId == null || deviceId.isBlank()) {
            throw new IllegalArgumentException("controller, userId, roomId and deviceId are required");
        }
        if (brightness < 0 || brightness > 100) {
            throw new IllegalArgumentException("brightness must be between 0 and 100");
        }
        this.controller = controller;
        this.userId = userId;
        this.roomId = roomId;
        this.deviceId = deviceId;
        this.brightness = brightness;
    }

    @Override
    public void execute() {
        if (!controller.setLightBrightness(userId, roomId, deviceId, brightness)) {
            throw new IllegalStateException("Could not set brightness for device: " + deviceId);
        }
    }

    @Override
    public String getDescription() {
        return "Set light " + deviceId + " brightness to " + brightness + "%";
    }
}
