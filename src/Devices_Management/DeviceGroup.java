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

    /**
     * Composite pattern: a group can contain devices and other groups.
     * Returns false for null/self/duplicate instead of silently printing.
     */
    public boolean add(Controllable component) {
        if (component == null || component == this) {
            return false;
        }
        for (Controllable child : children) {
            if (child.getId().equals(component.getId())) {
                return false;
            }
        }
        return children.add(component);
    }

    public boolean addDevice(SmartDevice device) {
        return add(device);
    }

    public boolean addGroup(DeviceGroup group) {
        return add(group);
    }

    public boolean remove(Controllable component) {
        return component != null && children.remove(component);
    }

    public boolean removeDevice(String deviceId) {
        if (deviceId == null) {
            return false;
        }
        boolean removed = children.removeIf(child -> child.getId().equals(deviceId));
        for (Controllable child : children) {
            if (child instanceof DeviceGroup) {
                removed |= ((DeviceGroup) child).removeDevice(deviceId);
            }
        }
        return removed;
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

    // Alias kept for the household model.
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

    /**
     * Group action that reports which devices failed (offline/fault).
     * This keeps the caller in control of messaging.
     */
    public List<SmartDevice> groupTurnOn() {
        List<SmartDevice> failed = new ArrayList<>();
        for (Controllable child : children) {
            if (child instanceof DeviceGroup) {
                failed.addAll(((DeviceGroup) child).groupTurnOn());
            } else if (!child.turnOn()) {
                failed.add((SmartDevice) child);
            }
        }
        return failed;
    }

    public List<SmartDevice> groupTurnOff() {
        List<SmartDevice> failed = new ArrayList<>();
        for (Controllable child : children) {
            if (child instanceof DeviceGroup) {
                failed.addAll(((DeviceGroup) child).groupTurnOff());
            } else if (!child.turnOff()) {
                failed.add((SmartDevice) child);
            }
        }
        return failed;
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
