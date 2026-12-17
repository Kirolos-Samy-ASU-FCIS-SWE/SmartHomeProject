package Energy_Management;

import Devices_Management.DeviceGroup;
import Devices_Management.LightDevice;
import Devices_Management.SmartDevice;
import Devices_Management.SmartPlugDevice;
import Devices_Management.ThermostatDevice;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class Scene {
    public static class DeviceAction {
        public Boolean turnOn;           // null = no change
        public Integer brightness;       // for lights
        public Double targetTemperature; // for thermostats
        public Boolean plugOn;           // for plugs

        public DeviceAction() {
        }

        public DeviceAction(Boolean turnOn) {
            this.turnOn = turnOn;
        }
    }

    private final String sceneId;
    private final String name;
    private final Map<String, DeviceAction> actionsByDeviceId = new HashMap<>();

    public Scene(String name) {
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("Scene name is required");
        }
        this.sceneId = UUID.randomUUID().toString();
        this.name = name;
    }

    public void addDeviceAction(String deviceId, DeviceAction action) {
        if (deviceId == null || deviceId.isBlank() || action == null) {
            return;
        }
        actionsByDeviceId.put(deviceId, action);
    }

    // Apply scene by matching device IDs from a group/room.
    public void applyToGroup(DeviceGroup group) {
        if (group == null) {
            return;
        }
        for (SmartDevice device : group.getAllDevicesFlattened()) {
            applyToDevice(device);
        }
    }

    public void applyToDevice(SmartDevice device) {
        if (device == null) {
            return;
        }

        DeviceAction action = actionsByDeviceId.get(device.getDeviceId());
        if (action == null) {
            return;
        }

        // Basic reusable action logic (can become Command pattern later).
        if (action.turnOn != null) {
            if (action.turnOn) {
                device.turnOn();
            } else {
                device.turnOff();
            }
        }

        if (device instanceof LightDevice && action.brightness != null) {
            ((LightDevice) device).setBrightness(action.brightness);
        }

        if (device instanceof ThermostatDevice && action.targetTemperature != null) {
            ((ThermostatDevice) device).setTargetTemperature(action.targetTemperature);
        }

        if (device instanceof SmartPlugDevice && action.plugOn != null) {
            ((SmartPlugDevice) device).setPlugOn(action.plugOn);
        }
    }

    public String getSceneId() {
        return sceneId;
    }

    public String getName() {
        return name;
    }

    public Map<String, DeviceAction> getActionsByDeviceId() {
        return new HashMap<>(actionsByDeviceId);
    }

    @Override
    public String toString() {
        return "Scene ID: " + sceneId + ", Name: " + name + ", Actions: " + actionsByDeviceId.size();
    }
}
