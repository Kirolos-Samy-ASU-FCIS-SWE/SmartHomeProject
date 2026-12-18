package Devices_Management;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.UUID;

/**
 * Composite pattern: devices and groups share the Controllable interface.
 * This class performs no printing; callers decide how to present results.
 */
public class DeviceGroup implements Controllable, Serializable {
    private static final long serialVersionUID = 1L;

    private final String groupID;
    private String groupName;
    private final ArrayList<Controllable> children = new ArrayList<>();

    public DeviceGroup(String groupName) {
        if (groupName == null || groupName.isBlank()) {
            throw new IllegalArgumentException("groupName is required");
        }
        this.groupID = UUID.randomUUID().toString();
        this.groupName = groupName;
    }

    public boolean add(Controllable component) {
        if (component == null) {
            throw new IllegalArgumentException("component is required");
        }
        if (component == this) {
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
        if (device == null) {
            throw new IllegalArgumentException("device is required");
        }
        return add(device);
    }

    public boolean addGroup(DeviceGroup group) {
        if (group == null) {
            throw new IllegalArgumentException("group is required");
        }
        return add(group);
    }

    public boolean remove(Controllable component) {
        if (component == null) {
            throw new IllegalArgumentException("component is required");
        }
        return children.remove(component);
    }

    public boolean removeDevice(String deviceId) {
        if (deviceId == null || deviceId.isBlank()) {
            throw new IllegalArgumentException("deviceId is required");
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

    /** Composite action: succeeds only when every child action succeeds. */
    @Override
    public boolean turnOn() {
        return groupTurnOn().isEmpty();
    }

    @Override
    public boolean turnOff() {
        return groupTurnOff().isEmpty();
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
        return Collections.unmodifiableList(failed);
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
        return Collections.unmodifiableList(failed);
    }

    @Override
    public double getPowerWatts() {
        double total = 0.0;
        for (Controllable child : children) {
            total += child.getPowerWatts();
        }
        return total;
    }

    public String describeSmartDevices() {
        StringBuilder text = new StringBuilder();
        for (SmartDevice device : getSmartDevices()) {
            text.append(device).append(System.lineSeparator());
        }
        for (Controllable child : children) {
            if (child instanceof DeviceGroup) {
                text.append("  Child Group: ").append(child.getName()).append(System.lineSeparator());
                text.append(((DeviceGroup) child).describeSmartDevices());
            }
        }
        return text.toString();
    }

    @Override
    public String toString() {
        return "Group ID: " + groupID
                + ", Name: " + groupName
                + ", #Children: " + children.size();
    }
}