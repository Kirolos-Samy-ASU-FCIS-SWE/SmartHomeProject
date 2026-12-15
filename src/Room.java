import Devices_Vendor.SmartDevice;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public class Room {
    private String room_id;
    private String room_name;
    private List<SmartDevice> devices;

    public Room(List<SmartDevice> devices, String room_name) {
        this.room_id = UUID.randomUUID().toString();
        this.room_name = room_name;
        // Defensive copy so add/remove works even if a fixed-size list (e.g. Arrays.asList) was passed in
        this.devices = (devices == null) ? new ArrayList<>() : new ArrayList<>(devices);
    }

    public Room(String room_name) {
        this.room_name = room_name;
        this.room_id = UUID.randomUUID().toString();
        this.devices = new ArrayList<>();
    }

    public void addDevice(SmartDevice device) {
        if (device == null) {
            System.out.println("Cannot add a null device.");
            return;
        }
        if (devices.contains(device)) {
            System.out.println("Device: " + device.getDeviceId() + " already exists");
        } else {
            devices.add(device);
        }
    }

    public void removeDevice(SmartDevice device) {
        if (device == null) {
            System.out.println("Cannot remove a null device.");
            return;
        }
        if (devices.contains(device)) {
            devices.remove(device);
        } else {
            System.out.println("Device: " + device.getDeviceId() + " does not exist");
        }
    }

    public void displayDevices() {
        for (SmartDevice device : devices) {
            System.out.println(device.toString());
        }
    }

    public String getRoom_id() {
        return room_id;
    }

    public String getRoom_name() {
        return room_name;
    }

    @Override
    public String toString() {
        return "Room ID: " + room_id + ", Name: " + room_name;
    }
}
