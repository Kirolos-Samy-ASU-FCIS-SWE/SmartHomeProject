package Devices_Management;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.UUID;

public class DeviceGroup implements Controllable{
    private String groupID;
    private String groupName;
    private List<Controllable> children = new ArrayList<>();

    public DeviceGroup(String groupName) {
        this.groupID = UUID.randomUUID().toString();
        this.groupName = groupName;
    }


    public void add(Controllable component) {
        children.add(component);
    }

    public void remove(Controllable component) {
        children.remove(component);
    }

    public List<Controllable> getChildren() {
        return Collections.unmodifiableList(children);
    }

    @Override
    public String getId() {
        return groupID;
    }

    @Override
    public String getName() {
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

    @Override
    public String toString() {
        return "Group ID: " + groupID + ", Name: " + groupName + ", #Childrens: " + children.size();
    }
}
