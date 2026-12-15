package Devices_Vendor;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public class DeviceGroup {
    private String groupID;
    private String groupName;
    private List<SmartDevice> smartDevices;

    public DeviceGroup(String groupName, List<SmartDevice> smartDevices) {
        this.groupID = UUID.randomUUID().toString();
        this.groupName = groupName;
        // Defensive copy so the group owns its own mutable list
        this.smartDevices = (smartDevices == null) ? new ArrayList<>() : new ArrayList<>(smartDevices);
    }

    public DeviceGroup(String groupName) {
        this.groupID = UUID.randomUUID().toString();
        this.groupName = groupName;
        this.smartDevices = new ArrayList<>();
    }

    public void addSmartDevice(SmartDevice newSmartDevice) {
        if (newSmartDevice == null) {
            System.out.println("Cannot add a null device.");
            return;
        }
        for (SmartDevice smartDevice : smartDevices) {
            if (newSmartDevice.getDeviceId().equals(smartDevice.getDeviceId())) {
                System.out.println("SmartDevice already exists");
                return;
            }
        }
        smartDevices.add(newSmartDevice);
        System.out.println("SmartDevice added to the group");
    }

    public void removeSmartDevice(String deviceId) {
        if (deviceId == null) {
            System.out.println("Device id is missing.");
            return;
        }
        boolean removed = smartDevices.removeIf(d -> d.getDeviceId().equals(deviceId));
        System.out.println(removed ? "SmartDevice removed from the group" : "SmartDevice doesn't exist");
    }

    public void groupTurnOn() {
        for (SmartDevice smartDevice : smartDevices) {
            boolean turnedOn = smartDevice.turnOn();
            if (!turnedOn) {
                System.out.println(smartDevice.getDeviceName() + " is offline");
            }
        }
    }

    public void groupTurnOff() {
        for (SmartDevice smartDevice : smartDevices) {
            boolean turnedOff = smartDevice.turnOff();
            if (!turnedOff) {
                System.out.println(smartDevice.getDeviceName() + " is offline");
            }
        }
    }

    public String getGroupID() {
        return groupID;
    }

    public String getGroupName() {
        return groupName;
    }

    public void displaySmartDevices() {
        for (SmartDevice smartDevice : smartDevices) {
            System.out.println(smartDevice);
        }
    }

    @Override
    public String toString() {
        return "Group ID: " + groupID + ", Name: " + groupName + ", Devices: " + smartDevices.size();
    }
}
