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
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;

/** UUID maps for rooms, devices and groups, plus permission-checked control. */
public final class DeviceDirectory {
    private final House house;
    private final HouseholdDirectory household;
    private final ArrayList<Floor> floors = new ArrayList<>();
    private final HashMap<String, Room> roomsById = new HashMap<>();
    private final HashMap<String, SmartDevice> devicesById = new HashMap<>();
    private final HashMap<String, DeviceGroup> groupsById = new HashMap<>();

    public DeviceDirectory(House house, HouseholdDirectory household) {
        this.house = house;
        this.household = household;
    }

    public boolean addFloor(Floor floor) {
        if (floor == null || floors.contains(floor))
            return false;
        floors.add(floor);
        for (Room room : floor.getRooms()) {
            roomsById.put(room.getRoom_id(), room);
            for (SmartDevice device : room.getDevices())
                devicesById.put(device.getId(), device);
        }
        house.add(floor);
        return true;
    }

    public Floor findFloorById(String id) {
        if (id == null)
            return null;
        for (Floor floor : floors)
            if (id.equals(floor.getFloor_id()))
                return floor;
        return null;
    }

    public boolean addRoom(String floorId, Room room) {
        Floor floor = findFloorById(floorId);
        if (floor == null || room == null || roomsById.containsKey(room.getRoom_id()) || !floor.addRoom(room))
            return false;
        roomsById.put(room.getRoom_id(), room);
        for (SmartDevice device : room.getDevices())
            devicesById.put(device.getId(), device);
        return true;
    }

    public boolean registerDevice(String roomId, SmartDevice device) {
        Room room = findRoomById(roomId);
        if (room == null || device == null || devicesById.containsKey(device.getId()))
            return false;
        devicesById.put(device.getId(), device);
        return room.addDevice(device);
    }

    public boolean addGroup(DeviceGroup group) {
        if (group == null || groupsById.containsKey(group.getId()))
            return false;
        registerTree(group);
        house.add(group);
        return true;
    }

    private void registerTree(DeviceGroup group) {
        groupsById.put(group.getId(), group);
        for (Controllable child : group.getChildren())
            if (child instanceof DeviceGroup)
                registerTree((DeviceGroup) child);
    }

    public Room findRoomById(String id) {
        return id == null ? null : roomsById.get(id);
    }

    public SmartDevice findDeviceById(String id) {
        return id == null ? null : devicesById.get(id);
    }

    public DeviceGroup findGroupById(String id) {
        return id == null ? null : groupsById.get(id);
    }

    public HashMap<String, DeviceGroup> getGroupsById() {
        return groupsById;
    }

    public List<Floor> getFloors() {
        return floors;
    }

    public Room findRoomForDevice(String deviceId) {
        for (Floor floor : floors)
            for (Room room : floor.getRooms())
                if (room.findDeviceById(deviceId) != null)
                    return room;
        return null;
    }

    public List<SmartDevice> getAllDevices() {
        return Collections.unmodifiableList(new ArrayList<>(devicesById.values()));
    }

    public ControlResult controlDevice(String userId, String roomId, String deviceId, boolean turnOn) {
        Room room = findRoomById(roomId);
        SmartDevice device = devicesById.get(deviceId);
        if (!household.canControlDevice(userId, roomId, deviceId) || room == null
                || device == null || room.findDeviceById(deviceId) == null)
            return ControlResult.failure();
        return (turnOn ? device.turnOn() : device.turnOff()) ? ControlResult.success() : ControlResult.failure();
    }

    public ControlResult controlRoom(String userId, String roomId, boolean turnOn) {
        Room room = findRoomById(roomId);
        if (!household.canControlRoom(userId, roomId) || room == null)
            return ControlResult.failure();
        return ControlResult.success(turnOn ? room.turnOnAllDevices() : room.turnOffAllDevices());
    }

    /** Every leaf permission is checked before any state changes. */
    public ControlResult controlGroup(String userId, String groupId, boolean turnOn) {
        DeviceGroup group = findGroupById(groupId);
        if (group == null)
            return ControlResult.failure();
        for (SmartDevice device : group.getAllDevicesFlattened()) {
            Room room = findRoomForDevice(device.getId());
            if (!household.canControlDevice(userId, room == null ? null : room.getRoom_id(), device.getId()))
                return ControlResult.failure();
        }
        return ControlResult.success(turnOn ? group.groupTurnOn() : group.groupTurnOff());
    }

    public ControlResult setBrightness(String userId, String deviceId, int brightness) {
        SmartDevice device = devicesById.get(deviceId);
        Room room = findRoomForDevice(deviceId);
        if (brightness < 0 || brightness > 100 || !(device instanceof Dimmable) || room == null
                || !household.canControlDevice(userId, room.getRoom_id(), deviceId))
            return ControlResult.failure();
        ((Dimmable) device).setBrightness(brightness);
        return ControlResult.success();
    }

    public ControlResult setTarget(String userId, String deviceId, double target) {
        SmartDevice device = devicesById.get(deviceId);
        Room room = findRoomForDevice(deviceId);
        if (target < 5 || target > 35 || !(device instanceof TemperatureControllable) || room == null
                || !household.canControlDevice(userId, room.getRoom_id(), deviceId))
            return ControlResult.failure();
        ((TemperatureControllable) device).setTargetTemperature(target);
        return ControlResult.success();
    }

    public boolean setFault(String userId, String deviceId, boolean fault) {
        SmartDevice device = devicesById.get(deviceId);
        if (!household.canManageState(userId) || device == null)
            return false;
        if (fault)
            device.reportFault("reported from dashboard");
        else
            device.clearFault();
        return true;
    }

    public boolean setOnline(String userId, String deviceId, boolean online) {
        SmartDevice device = devicesById.get(deviceId);
        if (!household.canManageState(userId) || device == null)
            return false;
        device.setOnline(online);
        return true;
    }

    public double getPowerWatts() {
        double total = 0.0;
        for (SmartDevice device : getAllDevices())
            total += device.getCurrentPowerUsageWatts();
        return total;
    }

    public String describeFloors() {
        StringBuilder text = new StringBuilder();
        for (Floor floor : floors)
            text.append(floor).append(System.lineSeparator()).append(floor.describeRooms());
        return text.toString();
    }
}
