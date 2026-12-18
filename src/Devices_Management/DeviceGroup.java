package Devices_Management;

import Core_Contracts.IdGenerator;
import java.util.ArrayList;
import java.util.List;

/** Composite: a group contains devices or other groups, all as Controllable. */
public class DeviceGroup implements Controllable {
    private final String groupId = IdGenerator.newId();
    private final String name;
    private final List<Controllable> children = new ArrayList<>();

    public DeviceGroup(String name) {
        if (name == null || name.equals("")) { throw new IllegalArgumentException("name is required"); }
        this.name = name;
    }

    public boolean add(Controllable component) {
        if (component == null || component == this) { return false; }
        for (Controllable child : children) { if (child.getId().equals(component.getId())) { return false; } }
        return children.add(component);
    }

    public boolean remove(Controllable component) { return component != null && children.remove(component); }
    public List<Controllable> getChildren() { return children; }

    /** Recursive flattening: the same device in two groups appears once here. */
    public List<SmartDevice> getAllDevicesFlattened() {
        List<SmartDevice> result = new ArrayList<>();
        for (Controllable child : children) {
            if (child instanceof SmartDevice) { result.add((SmartDevice) child); }
            else if (child instanceof DeviceGroup) { result.addAll(((DeviceGroup) child).getAllDevicesFlattened()); }
        }
        return result;
    }

    @Override
    public String getId() { return groupId; }
    public String getGroupID() { return groupId; }
    @Override
    public String getName() { return name; }
    public String getGroupName() { return name; }
    @Override
    public boolean turnOn() { return groupTurnOn().isEmpty(); }
    @Override
    public boolean turnOff() { return groupTurnOff().isEmpty(); }

    /** Group action reporting the UUIDs of devices that could not switch. */
    public List<String> groupTurnOn() {
        List<String> failed = new ArrayList<>();
        for (Controllable child : children) {
            if (child instanceof DeviceGroup) { failed.addAll(((DeviceGroup) child).groupTurnOn()); }
            else if (!child.turnOn()) { failed.add(child.getId()); }
        }
        return failed;
    }

    public List<String> groupTurnOff() {
        List<String> failed = new ArrayList<>();
        for (Controllable child : children) {
            if (child instanceof DeviceGroup) { failed.addAll(((DeviceGroup) child).groupTurnOff()); }
            else if (!child.turnOff()) { failed.add(child.getId()); }
        }
        return failed;
    }

    @Override
    public double getPowerWatts() {
        double total = 0.0;
        for (Controllable child : children) { total += child.getPowerWatts(); }
        return total;
    }

    public String describeSmartDevices() {
        StringBuilder text = new StringBuilder();
        for (SmartDevice device : getAllDevicesFlattened()) { text.append(device).append(System.lineSeparator()); }
        return text.toString();
    }

    @Override
    public String toString() { return "Group ID: " + groupId + ", Name: " + name + ", #Children: " + children.size(); }
}
