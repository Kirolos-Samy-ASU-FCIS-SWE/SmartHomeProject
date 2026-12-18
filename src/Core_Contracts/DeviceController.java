package Core_Contracts;

import Devices_Management.ControlResult;

/**
 * Narrow contract used by commands: the caller supplies the user id so every
 * implementation can enforce household roles. No energy or alert methods here.
 */
public interface DeviceController {
    ControlResult controlDevice(String userId, String roomId, String deviceId, boolean turnOn);

    ControlResult setBrightness(String userId, String deviceId, int brightness);

    ControlResult setTarget(String userId, String deviceId, double target);
}
