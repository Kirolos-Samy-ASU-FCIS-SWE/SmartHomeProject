package User_Household;

import Devices_Management.DeviceGroup;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.UUID;

/**
 * Composite pattern: a floor is a group of rooms.
 * Invalid required inputs throw; expected rejections return false.
 */
public class Floor extends DeviceGroup implements Serializable {
    private static final long serialVersionUID = 1L;

    private final String floor_id;
    private int floor_order;
    private final ArrayList<Room> rooms;

    // Duplicate checks read only the final fields initialized above; no subclass state is used.
    @SuppressWarnings("this-escape")
    public Floor(List<Room> rooms, int floor_order) {
        super("Floor " + floor_order);
        if (rooms == null) {
            throw new IllegalArgumentException("rooms is required");
        }
        this.floor_id = UUID.randomUUID().toString();
        this.floor_order = floor_order;
        this.rooms = new ArrayList<>();
        for (Room room : rooms) {
            if (!addRoom(room)) {
                throw new IllegalArgumentException("rooms contains a duplicate room");
            }
        }
    }

    public Floor(int floor_order) {
        this(new ArrayList<>(), floor_order);
    }

    public final boolean addRoom(Room room) {
        if (room == null) {
            throw new IllegalArgumentException("room is required");
        }
        if (findRoomById(room.getRoom_id()) != null) {
            return false;
        }
        rooms.add(room);
        add(room); // keep the Composite children in sync with the typed list
        return true;
    }

    public boolean removeRoom(Room room) {
        if (room == null) {
            throw new IllegalArgumentException("room is required");
        }
        Room existing = findRoomById(room.getRoom_id());
        if (existing == null) {
            return false;
        }
        rooms.remove(existing);
        remove(existing);
        return true;
    }

    public Room findRoomById(String roomId) {
        if (roomId == null) {
            return null;
        }
        for (Room room : rooms) {
            if (roomId.equals(room.getRoom_id())) {
                return room;
            }
        }
        return null;
    }

    public String describeRooms() {
        StringBuilder text = new StringBuilder();
        for (Room room : rooms) {
            text.append(room).append(System.lineSeparator());
            text.append(room.describeDevices());
        }
        return text.toString();
    }

    public String getFloor_id() {
        return floor_id;
    }

    public int getFloor_order() {
        return floor_order;
    }

    public List<Room> getRooms() {
        return Collections.unmodifiableList(rooms);
    }

    @Override
    public String toString() {
        return "Floor ID: " + floor_id + ", Order: " + floor_order;
    }
}