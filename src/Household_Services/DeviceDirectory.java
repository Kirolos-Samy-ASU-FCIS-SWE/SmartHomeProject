package Household_Services;

import Devices_Management.Controllable;
import Devices_Management.ControlResult;
import Devices_Management.DeviceGroup;
import Devices_Management.Dimmable;
import Devices_Management.SmartDevice;
import Devices_Management.TemperatureControllable;
import User_Household.Floor;
import User_Household.House;
import User_Household.Room;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Owns rooms, devices, groups and every permission-checked control action.
 * It reads the Composite tree from House but does not own user/role state.
 */
public class DeviceDirectory implements Serializable {
    private static final long serialVersionUID = 1L;

    private final House house;
    private final HouseholdDirectory household;
    private final ArrayList<Floor> floors = new ArrayList<>();
    private final HashMap<String, DeviceGroup> groupsById = new HashMap<>();

    public DeviceDirectory(House house, HouseholdDirectory household) {
        if (house == null || household == null) {
            throw new IllegalArgumentException("house and household are required");
        }
        this.house = house;
        this.household = household;
    }

    public boolean addFloor(Floor floor) {
        if (floor == null) {
            throw new IllegalArgumentException("floor is required");
        }
        if (floors.contains(floor)) {
            return false;
        }
        floors.add(floor);
        house.add(floor); // keep the Composite tree in sync with the typed floor list
        return true;
    }

    public boolean removeFloor(Floor floor) {
        if (floor == null) {
            throw new IllegalArgumentException("floor is required");
        }
        if (!floors.contains(floor)) {
            return false;
        }
        floors.remove(floor);
        house.remove(floor);
        return true;
    }

    public String describeFloors() {
        StringBuilder text = new StringBuilder();
        for (Floor floor : floors) {
            text.append(floor).append(System.lineSeparator());
            text.append(floor.describeRooms());
        }
        return text.toString();
    }

    public List<Floor> getFloors() {
        return Collections.unmodifiableList(floors);
    }

    public Room findRoomById(String roomId) {
        if (roomId == null) {
            return null;
        }
        for (Floor floor : floors) {
            Room room = floor.findRoomById(roomId);
            if (room != null) {
                return room;
            }
        }
        return null;
    }

    public SmartDevice findDeviceById(String deviceId) {
        if (deviceId == null) {
            return null;
        }
        for (Floor floor : floors) {
            for (Room room : floor.getRooms()) {
                SmartDevice device = room.findDeviceById(deviceId);
                if (device != null) {
                    return device;
                }
            }
        }
        return null;
    }

    private SmartDevice findRoomDevice(String roomId, String deviceId) {
        Room room = findRoomById(roomId);
        return room == null ? null : room.findDeviceById(deviceId);
    }

    private Room findRoomForDevice(String deviceId) {
        for (Floor floor : floors) {
            for (Room room : floor.getRooms()) {
                if (room.findDeviceById(deviceId) != null) {
                    return room;
                }
            }
        }
        return null;
    }

    public boolean controlDevice(String userId, String roomId, String deviceId, boolean turnOn) {
        requireIdentifier(userId, "userId");
        requireIdentifier(roomId, "roomId");
        requireIdentifier(deviceId, "deviceId");
        if (!household.canControlDevice(userId, roomId, deviceId)) {
            return false;
        }
        SmartDevice device = findRoomDevice(roomId, deviceId);
        if (device == null) {
            return false;
        }
        return turnOn ? device.turnOn() : device.turnOff();
    }

    public ControlResult controlRoom(String userId, String roomId, boolean turnOn) {
        requireIdentifier(userId, "userId");
        requireIdentifier(roomId, "roomId");
        if (!household.canControlRoom(userId, roomId)) {
            return ControlResult.denied();
        }
        Room room = findRoomById(roomId);
        if (room == null) {
            return ControlResult.notFound();
        }
        List<SmartDevice> failed = turnOn ? room.turnOnAllDevices() : room.turnOffAllDevices();
        return ControlResult.success(failed);
    }

    /** A group can span rooms, so every leaf is checked before any state changes. */
    public ControlResult controlGroup(String userId, String groupId, boolean turnOn) {
        requireIdentifier(userId, "userId");
        requireIdentifier(groupId, "groupId");
        DeviceGroup group = findGroupById(groupId);
        if (group == null) {
            return ControlResult.notFound();
        }
        for (SmartDevice device : group.getAllDevicesFlattened()) {
            Room deviceRoom = findRoomForDevice(device.getId());
            if (deviceRoom == null
                    || !household.canControlDevice(userId, deviceRoom.getRoom_id(), device.getId())) {
                return ControlResult.denied();
            }
        }
        List<SmartDevice> failed = turnOn ? group.groupTurnOn() : group.groupTurnOff();
        return ControlResult.success(failed);
    }

    public boolean setLightBrightness(String userId, String roomId, String deviceId, int brightness) {
        requireIdentifier(userId, "userId");
        requireIdentifier(roomId, "roomId");
        requireIdentifier(deviceId, "deviceId");
        if (brightness < 0 || brightness > 100) {
            throw new IllegalArgumentException("brightness must be between 0 and 100");
        }
        if (!household.canControlDevice(userId, roomId, deviceId)) {
            return false;
        }
        SmartDevice device = findRoomDevice(roomId, deviceId);
        if (!(device instanceof Dimmable)) {
            return false;
        }
        ((Dimmable) device).setBrightness(brightness);
        return true;
    }

    public boolean setThermostatTarget(String userId, String roomId, String deviceId, double targetTemperature) {
        requireIdentifier(userId, "userId");
        requireIdentifier(roomId, "roomId");
        requireIdentifier(deviceId, "deviceId");
        if (!Double.isFinite(targetTemperature) || targetTemperature < 5.0 || targetTemperature > 35.0) {
            throw new IllegalArgumentException("targetTemperature must be between 5 and 35");
        }
        if (!household.canControlDevice(userId, roomId, deviceId)) {
            return false;
        }
        SmartDevice device = findRoomDevice(roomId, deviceId);
        if (!(device instanceof TemperatureControllable)) {
            return false;
        }
        ((TemperatureControllable) device).setTargetTemperature(targetTemperature);
        return true;
    }

    public boolean reportDeviceFault(String userId, String roomId, String deviceId, String message) {
        requireIdentifier(userId, "userId");
        requireIdentifier(roomId, "roomId");
        requireIdentifier(deviceId, "deviceId");
        if (!household.canManageDeviceState(userId)) {
            return false;
        }
        SmartDevice device = findRoomDevice(roomId, deviceId);
        if (device == null) {
            return false;
        }
        device.reportFault(message);
        return true;
    }

    public boolean clearDeviceFault(String userId, String roomId, String deviceId) {
        requireIdentifier(userId, "userId");
        requireIdentifier(roomId, "roomId");
        requireIdentifier(deviceId, "deviceId");
        if (!household.canManageDeviceState(userId)) {
            return false;
        }
        SmartDevice device = findRoomDevice(roomId, deviceId);
        if (device == null) {
            return false;
        }
        device.clearFault();
        return true;
    }

    public boolean setDeviceOnline(String userId, String roomId, String deviceId, boolean online) {
        requireIdentifier(userId, "userId");
        requireIdentifier(roomId, "roomId");
        requireIdentifier(deviceId, "deviceId");
        if (!household.canManageDeviceState(userId)) {
            return false;
        }
        SmartDevice device = findRoomDevice(roomId, deviceId);
        if (device == null) {
            return false;
        }
        device.setOnline(online);
        return true;
    }

    public boolean registerDeviceToRoom(String userId, String roomId, SmartDevice device) {
        requireIdentifier(userId, "userId");
        if (!household.canManageDeviceState(userId)) {
            return false;
        }
        return registerDeviceToRoom(roomId, device);
    }

    public boolean registerDeviceToRoom(String roomId, SmartDevice device) {
        requireIdentifier(roomId, "roomId");
        if (device == null) {
            throw new IllegalArgumentException("device is required");
        }
        Room room = findRoomById(roomId);
        if (room == null || findDeviceById(device.getDeviceId()) != null) {
            return false;
        }
        return room.addDevice(device);
    }

    public String describeDeviceCatalogStatus() {
        StringBuilder text = new StringBuilder();
        for (Floor floor : floors) {
            for (Room room : floor.getRooms()) {
                for (SmartDevice device : room.getDevices()) {
                    text.append("Room: ").append(room.getRoom_name()).append(" | ")
                            .append(device).append(System.lineSeparator());
                }
            }
        }
        return text.toString();
    }

    public boolean addGroup(DeviceGroup group) {
        if (group == null) {
            throw new IllegalArgumentException("group is required");
        }
        if (groupsById.containsKey(group.getGroupID())) {
            return false;
        }
        registerGroupTree(group); // child groups become targetable too
        boolean alreadyAttached = false;
        for (Controllable child : house.getChildren()) {
            if (child.getId().equals(group.getId())) {
                alreadyAttached = true;
                break;
            }
        }
        if (!alreadyAttached) {
            house.add(group);
        }
        return true;
    }

    private void registerGroupTree(DeviceGroup group) {
        groupsById.put(group.getGroupID(), group);
        for (Controllable child : group.getChildren()) {
            if (child instanceof DeviceGroup) {
                registerGroupTree((DeviceGroup) child);
            }
        }
    }

    public DeviceGroup findGroupById(String groupId) {
        return groupId == null ? null : groupsById.get(groupId);
    }

    public Map<String, DeviceGroup> getGroupsById() {
        return Collections.unmodifiableMap(groupsById);
    }

    /** One source of truth: the Composite tree, de-duplicated because groups share devices. */
    public List<SmartDevice> getAllDevices() {
        Map<String, SmartDevice> uniqueById = new LinkedHashMap<>();
        for (SmartDevice device : house.getAllDevicesFlattened()) {
            uniqueById.putIfAbsent(device.getId(), device);
        }
        return Collections.unmodifiableList(new ArrayList<>(uniqueById.values()));
    }

    public double getPowerWatts() {
        double total = 0.0;
        for (SmartDevice device : getAllDevices()) {
            total += device.getCurrentPowerUsageWatts();
        }
        return total;
    }

    private static void requireIdentifier(String value, String name) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(name + " is required");
        }
    }
}
