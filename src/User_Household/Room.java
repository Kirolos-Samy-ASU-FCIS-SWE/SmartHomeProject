package User_Household;

import Core_Contracts.IdGenerator;
import Devices_Management.DeviceGroup;
import Devices_Management.SmartDevice;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/** Composite room: a group of devices with UUID-based lookup. */
public class Room extends DeviceGroup {
    private final String roomId = IdGenerator.newId();
    private String roomName;
    private final ArrayList<SmartDevice> devices = new ArrayList<>();

    @SuppressWarnings("this-escape")
    public Room(List<SmartDevice> devices, String roomName) {
        super(roomName);
        if (devices == null) { throw new IllegalArgumentException("devices are required"); }
        setRoom_name(roomName);
        for (SmartDevice device : devices) {
            if (!addDevice(device)) { throw new IllegalArgumentException("duplicate device"); }
        }
    }

    public Room(String roomName) { this(new ArrayList<SmartDevice>(), roomName); }

    public boolean addDevice(SmartDevice device) {
        if (device == null || findDeviceById(device.getId()) != null) { return false; }
        devices.add(device);
        add(device);
        return true;
    }

    public boolean removeDevice(SmartDevice device) {
        if (device == null || findDeviceById(device.getId()) == null) { return false; }
        devices.remove(device);
        remove(device);
        return true;
    }

    /** Returns the UUIDs of devices that refused the group action. */
    public List<String> turnOnAllDevices() {
        List<String> failed = new ArrayList<>();
        for (SmartDevice device : devices) { if (!device.turnOn()) { failed.add(device.getId()); } }
        return failed;
    }

    public List<String> turnOffAllDevices() {
        List<String> failed = new ArrayList<>();
        for (SmartDevice device : devices) { if (!device.turnOff()) { failed.add(device.getId()); } }
        return failed;
    }

    public SmartDevice findDeviceById(String deviceId) {
        if (deviceId == null) { return null; }
        for (SmartDevice device : devices) { if (deviceId.equals(device.getId())) { return device; } }
        return null;
    }

    public String describeDevices() {
        StringBuilder text = new StringBuilder();
        for (SmartDevice device : devices) { text.append(device).append(System.lineSeparator()); }
        return text.toString();
    }

    public String getRoom_id() { return roomId; }
    public String getRoom_name() { return roomName; }
    public final void setRoom_name(String roomName) {
        if (roomName == null || roomName.equals("")) { throw new IllegalArgumentException("roomName is required"); }
        this.roomName = roomName;
    }
    public List<SmartDevice> getDevices() { return devices; }

    @Override
    public boolean equals(Object other) {
        if (this == other) { return true; }
        if (!(other instanceof Room)) { return false; }
        return Objects.equals(roomId, ((Room) other).roomId);
    }

    @Override
    public int hashCode() { return Objects.hash(roomId); }

    @Override
    public String toString() { return "Room ID: " + roomId + ", Name: " + roomName; }
}
