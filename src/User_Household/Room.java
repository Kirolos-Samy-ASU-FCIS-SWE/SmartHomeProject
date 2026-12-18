package User_Household;

import Devices_Management.DeviceGroup;
import Devices_Management.SmartDevice;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

/**
 * A room is a Composite group of devices. Group actions return failed devices
 * instead of printing, matching DeviceGroup's failure-reporting style.
 */
public class Room extends DeviceGroup implements Serializable {
    private static final long serialVersionUID = 1L;

    private final String room_id;
    private String room_name;
    private final ArrayList<SmartDevice> devices;

    // Duplicate checks read only the final fields initialized above; no subclass state is used.
    @SuppressWarnings("this-escape")
    public Room(List<SmartDevice> devices, String room_name) {
        super(room_name);
        this.room_id = UUID.randomUUID().toString();
        setRoom_name(room_name);
        if (devices == null) {
            throw new IllegalArgumentException("devices is required");
        }
        this.devices = new ArrayList<>();
        for (SmartDevice device : devices) {
            if (!addDevice(device)) {
                throw new IllegalArgumentException("devices contains a duplicate device");
            }
        }
    }

    public Room(String room_name) {
        this(new ArrayList<>(), room_name);
    }

    public boolean addDevice(SmartDevice device) {
        if (device == null) {
            throw new IllegalArgumentException("device is required");
        }
        if (findDeviceById(device.getDeviceId()) != null) {
            return false;
        }
        devices.add(device);
        add(device); // keep the Composite child list in sync
        return true;
    }

    public boolean removeDevice(SmartDevice device) {
        if (device == null) {
            throw new IllegalArgumentException("device is required");
        }
        SmartDevice existing = findDeviceById(device.getDeviceId());
        if (existing == null) {
            return false;
        }
        devices.remove(existing);
        remove(existing);
        return true;
    }

    /** Applies the action to every device and returns the ones that failed. */
    public List<SmartDevice> turnOnAllDevices() {
        List<SmartDevice> failed = new ArrayList<>();
        for (SmartDevice device : devices) {
            if (!device.turnOn()) {
                failed.add(device);
            }
        }
        return Collections.unmodifiableList(failed);
    }

    public List<SmartDevice> turnOffAllDevices() {
        List<SmartDevice> failed = new ArrayList<>();
        for (SmartDevice device : devices) {
            if (!device.turnOff()) {
                failed.add(device);
            }
        }
        return Collections.unmodifiableList(failed);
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

    public String describeDevices() {
        StringBuilder text = new StringBuilder();
        for (SmartDevice device : devices) {
            text.append(device).append(System.lineSeparator());
        }
        return text.toString();
    }

    public String getRoom_id() {
        return room_id;
    }

    public String getRoom_name() {
        return room_name;
    }

    public final void setRoom_name(String room_name) {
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