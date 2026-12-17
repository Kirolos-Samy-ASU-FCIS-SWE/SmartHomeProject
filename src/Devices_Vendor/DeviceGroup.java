package Devices_Vendor;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.UUID;

public class DeviceGroup {
    private final String groupID;
    private String groupName;
    private final List<SmartDevice> smartDevices;
    private final List<DeviceGroup> childGroups; // nested groups

    public DeviceGroup(String groupName, List<SmartDevice> smartDevices) {
        if (groupName == null || groupName.isBlank()) {
            throw new IllegalArgumentException("groupName is required");
        }
        this.groupID = UUID.randomUUID().toString();
        this.groupName = groupName;
        // Defensive copy so the group owns its own mutable list
        this.smartDevices = (smartDevices == null) ? new ArrayList<>() : new ArrayList<>(smartDevices);
        this.childGroups = new ArrayList<>();
    }

    public DeviceGroup(String groupName) {
        this(groupName, new ArrayList<>());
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

    public void addGroup(DeviceGroup group) {
        if (group == null) {
            System.out.println("Cannot add a null group.");
            return;
        }
        if (group == this) {
            System.out.println("A group cannot contain itself.");
            return;
        }
        for (DeviceGroup child : childGroups) {
            if (child.getGroupID().equals(group.getGroupID())) {
                System.out.println("Group already exists");
                return;
            }
        }
        childGroups.add(group);
    }

    public void removeSmartDevice(String deviceId) {
        if (deviceId == null) {
            System.out.println("Device id is missing.");
            return;
        }

        boolean removed = smartDevices.removeIf(d -> d.getDeviceId().equals(deviceId));
        if (!removed) {
            // Try nested groups (so removal works for nested structures too).
            for (DeviceGroup child : childGroups) {
                child.removeSmartDevice(deviceId);
            }
        }

        System.out.println(removed ? "SmartDevice removed from the group" : "SmartDevice not found at this group level");
    }

    public void removeGroup(String groupId) {
        if (groupId == null) {
            return;
        }
        childGroups.removeIf(g -> g.getGroupID().equals(groupId));
        for (DeviceGroup child : childGroups) {
            child.removeGroup(groupId);
        }
    }

    // One action applied to multiple devices (including nested groups).
    public void groupTurnOn() {
        for (SmartDevice smartDevice : smartDevices) {
            boolean turnedOn = smartDevice.turnOn();
            if (!turnedOn) {
                System.out.println(smartDevice.getDeviceName() + " could not be turned ON (offline or fault).");
            }
        }
        for (DeviceGroup child : childGroups) {
            child.groupTurnOn();
        }
    }

    public void groupTurnOff() {
        for (SmartDevice smartDevice : smartDevices) {
            boolean turnedOff = smartDevice.turnOff();
            if (!turnedOff) {
                System.out.println(smartDevice.getDeviceName() + " could not be turned OFF (offline).");
            }
        }
        for (DeviceGroup child : childGroups) {
            child.groupTurnOff();
        }
    }

    public List<SmartDevice> getAllDevicesFlattened() {
        List<SmartDevice> result = new ArrayList<>(smartDevices);
        for (DeviceGroup child : childGroups) {
            result.addAll(child.getAllDevicesFlattened());
        }
        return result;
    }

    public String getGroupID() {
        return groupID;
    }

    public String getGroupName() {
        return groupName;
    }

    public List<SmartDevice> getSmartDevices() {
        return Collections.unmodifiableList(smartDevices);
    }

    public List<DeviceGroup> getChildGroups() {
        return Collections.unmodifiableList(childGroups);
    }

    public void displaySmartDevices() {
        for (SmartDevice smartDevice : smartDevices) {
            System.out.println(smartDevice);
        }
        for (DeviceGroup child : childGroups) {
            System.out.println("  Child Group: " + child.getGroupName());
            child.displaySmartDevices();
        }
    }

    @Override
    public String toString() {
        return "Group ID: " + groupID
                + ", Name: " + groupName
                + ", Devices: " + smartDevices.size()
                + ", ChildGroups: " + childGroups.size();
    }
}
