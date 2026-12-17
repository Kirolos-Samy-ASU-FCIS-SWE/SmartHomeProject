package Devices_Management;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.UUID;

public class DeviceGroup implements Controllable {
    private final String groupID;
    private String groupName;
    private final List<Controllable> children = new ArrayList<>();

    public DeviceGroup(String groupName) {
        if (groupName == null || groupName.isBlank()) {
            throw new IllegalArgumentException("groupName is required");
        }
        this.groupID = UUID.randomUUID().toString();
        this.groupName = groupName;
    }

    // Composite pattern: a group can contain devices and other groups.
    public void add(Controllable component) {
        if (component == null) {
            System.out.println("Cannot add a null component.");
            return;
        }
        if (component == this) {
            System.out.println("A group cannot contain itself.");
            return;
        }
        for (Controllable child : children) {
            if (child.getId().equals(component.getId())) {
                System.out.println("Component already exists");
                return;
            }
        }
        children.add(component);
    }

    public void addDevice(SmartDevice device) {
        add(device);
    }

    public void addGroup(DeviceGroup group) {
        add(group);
    }

    public void remove(Controllable component) {
        children.remove(component);
    }

    public void removeDevice(String deviceId) {
        if (deviceId == null) {
            return;
        }
        children.removeIf(child -> child.getId().equals(deviceId));
        for (Controllable child : children) {
            if (child instanceof DeviceGroup) {
                ((DeviceGroup) child).removeDevice(deviceId);
            }
        }
    }

    public List<Controllable> getChildren() {
        return Collections.unmodifiableList(children);
    }

    public List<SmartDevice> getAllDevicesFlattened() {
        List<SmartDevice> result = new ArrayList<>();
        for (Controllable child : children) {
            if (child instanceof SmartDevice) {
                result.add((SmartDevice) child);
            } else if (child instanceof DeviceGroup) {
                result.addAll(((DeviceGroup) child).getAllDevicesFlattened());
            }
        }
        return result;
    }

    public List<SmartDevice> getSmartDevices() {
        List<SmartDevice> result = new ArrayList<>();
        for (Controllable child : children) {
            if (child instanceof SmartDevice) {
                result.add((SmartDevice) child);
            }
        }
        return Collections.unmodifiableList(result);
    }

    @Override
    public String getId() {
        return groupID;
    }

    // Backward-friendly alias for our previous group code.
    public String getGroupID() {
        return groupID;
    }

    @Override
    public String getName() {
        return groupName;
    }

    public String getGroupName() {
        return groupName;
    }

    @Override
    public boolean turnOn() {
        for (Controllable child : children) {
            child.turnOn();
        }
        return true;
    }

    @Override
    public boolean turnOff() {
        for (Controllable child : children) {
            child.turnOff();
        }
        return true;
    }

    @Override
    public double getPowerWatts() {
        double total = 0.0;
        for (Controllable child : children) {
            total += child.getPowerWatts();
        }
        return total;
    }

    public void displaySmartDevices() {
        for (SmartDevice device : getSmartDevices()) {
            System.out.println(device);
        }
        for (Controllable child : children) {
            if (child instanceof DeviceGroup) {
                System.out.println("  Child Group: " + child.getName());
                ((DeviceGroup) child).displaySmartDevices();
            }
        }
    }

    @Override
    public String toString() {
        return "Group ID: " + groupID
                + ", Name: " + groupName
                + ", #Children: " + children.size();
    }
}
