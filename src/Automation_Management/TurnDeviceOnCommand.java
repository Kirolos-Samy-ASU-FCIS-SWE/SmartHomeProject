package Automation_Management;

import Core_Contracts.DeviceController;

/** Concrete Command: turn one device ON through the controller's role checks. */
public final class TurnDeviceOnCommand implements Command {
    private final DeviceController controller;
    private final String userId;
    private final String roomId;
    private final String deviceId;

    public TurnDeviceOnCommand(DeviceController controller, String userId, String roomId, String deviceId) {
        if (controller == null || userId == null || roomId == null || deviceId == null) {
            throw new IllegalArgumentException("controller, userId, roomId and deviceId are required");
        }
        this.controller = controller;
        this.userId = userId;
        this.roomId = roomId;
        this.deviceId = deviceId;
    }

    @Override
    public void execute() {
        if (!controller.controlDevice(userId, roomId, deviceId, true).isOk()) {
            throw new IllegalStateException("Could not turn ON device " + deviceId);
        }
    }

    @Override
    public String getDescription() { return "Turn ON device " + deviceId; }
}
