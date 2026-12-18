package Automation_Management;

import Core_Contracts.DeviceController;

/** Concrete Command: turns a device OFF through the controller so roles stay enforced. */
public class TurnDeviceOffCommand implements Command {
    private static final long serialVersionUID = 1L;

    private final DeviceController controller;
    private final String userId;
    private final String roomId;
    private final String deviceId;

    public TurnDeviceOffCommand(DeviceController controller, String userId, String roomId, String deviceId) {
        if (controller == null || userId == null || userId.isBlank()
                || roomId == null || roomId.isBlank()
                || deviceId == null || deviceId.isBlank()) {
            throw new IllegalArgumentException("controller, userId, roomId and deviceId are required");
        }
        this.controller = controller;
        this.userId = userId;
        this.roomId = roomId;
        this.deviceId = deviceId;
    }

    @Override
    public void execute() {
        if (!controller.controlDevice(userId, roomId, deviceId, false)) {
            throw new IllegalStateException("Could not turn OFF device: " + deviceId);
        }
    }

    @Override
    public String getDescription() {
        return "Turn OFF device " + deviceId;
    }
}
