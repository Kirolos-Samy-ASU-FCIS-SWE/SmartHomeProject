package Automation_Management;

import Core_Contracts.DeviceController;

/** Concrete Command: turn one device OFF through the controller's role checks. */
public final class TurnDeviceOffCommand implements Command {
    private final DeviceController controller;
    private final String userId;
    private final String roomId;
    private final String deviceId;

    public TurnDeviceOffCommand(DeviceController controller, String userId, String roomId, String deviceId) {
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
        if (!controller.controlDevice(userId, roomId, deviceId, false).isOk()) {
            throw new IllegalStateException("Could not turn OFF device " + deviceId);
        }
    }

    @Override
    public String getDescription() { return "Turn OFF device " + deviceId; }
}
