package Automation_Management;

import Core_Contracts.DeviceController;

/** Concrete Command: store and execute a brightness change. */
public final class SetLightBrightnessCommand implements Command {
    private final DeviceController controller; // ControlDevice, setBrightness, setTarget
    private final String userId;
    private final String deviceId;
    private final int brightness;

    public SetLightBrightnessCommand(DeviceController controller, String userId, String deviceId, int brightness) {
        if (controller == null || userId == null || deviceId == null) {
            throw new IllegalArgumentException("controller, userId and deviceId are required");
        }
        if (brightness < 0 || brightness > 100) { throw new IllegalArgumentException("brightness must be 0-100"); }
        this.controller = controller;
        this.userId = userId;
        this.deviceId = deviceId;
        this.brightness = brightness;
    }

    @Override
    public void execute() {
        if (!controller.setBrightness(userId, deviceId, brightness).isOk()) {
            throw new IllegalStateException("Could not set brightness for device " + deviceId);
        }
    }

    @Override
    public String getDescription() { return "Set light " + deviceId + " brightness to " + brightness + "%"; }
}
