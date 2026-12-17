package User_Household;

import Devices_Management.DeviceGroup;
import Devices_Management.SmartDevice;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

public class Room extends DeviceGroup {
    private final String room_id;
    private String room_name;
    private final List<SmartDevice> devices;

    public Room(List<SmartDevice> devices, String room_name) {
        // Composite pattern: a room is a group of devices.
        super(room_name);
        this.room_id = UUID.randomUUID().toString();
        setRoom_name(room_name);
        // Defensive copy so add/remove works even if a fixed-size list (e.g. Arrays.asList) was passed in.
        this.devices = (devices == null) ? new ArrayList<>() : new ArrayList<>(devices);
        for (SmartDevice device : this.devices) {
            add(device);
        }
    }

    public Room(String room_name) {
        this(new ArrayList<>(), room_name);
    }

    public void addDevice(SmartDevice device) {
        if (device == null) {
            System.out.println("Cannot add a null device.");
            return;
        }
        if (devices.contains(device)) {
            System.out.println("Device: " + device.getDeviceId() + " already exists");
            return;
        }

        devices.add(device);
        add(device); // keep the Composite child list in sync
    }

    public void removeDevice(SmartDevice device) {
        if (device == null) {
            System.out.println("Cannot remove a null device.");
            return;
        }
        if (!devices.contains(device)) {
            System.out.println("Device: " + device.getDeviceId() + " does not exist");
            return;
        }

        devices.remove(device);
        remove(device);
    }

    // Room-wide action: apply one action to multiple devices.
    public void turnOnAllDevices() {
        for (SmartDevice device : devices) {
            boolean turnedOn = device.turnOn();
            if (!turnedOn) {
                System.out.println(device.getDeviceName() + " could not be turned ON (offline or fault).");
            }
        }
    }

    public void turnOffAllDevices() {
        for (SmartDevice device : devices) {
            boolean turnedOff = device.turnOff();
            if (!turnedOff) {
                System.out.println(device.getDeviceName() + " could not be turned OFF (offline).");
            }
        }
    }

    public SmartDevice findDeviceById(String deviceId) {
        if (deviceId == null) {
            return null;
        }
        for (SmartDevice device : devices) {
            if (deviceId.equals(device.getDeviceId())) {
                return device;
            }
        }
        return null;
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

    public void setRoom_name(String room_name) {
        if (room_name == null || room_name.isBlank()) {
            throw new IllegalArgumentException("room_name is required");
        }
        this.room_name = room_name;
    }

    public List<SmartDevice> getDevices() {
        return Collections.unmodifiableList(devices);
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof Room)) return false;
        Room other = (Room) o;
        return Objects.equals(room_id, other.room_id);
    }

    @Override
    public int hashCode() {
        return Objects.hash(room_id);
    }

    @Override
    public String toString() {
        return "Room ID: " + room_id + ", Name: " + room_name;
    }
}
