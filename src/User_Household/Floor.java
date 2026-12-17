package User_Household;

import Devices_Management.DeviceGroup;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.UUID;

public class Floor extends DeviceGroup {
    private final String floor_id;
    private int floor_order;
    private final List<Room> rooms;

    public Floor(List<Room> rooms, int floor_order) {
        // Composite pattern: a floor is a group of rooms.
        super("Floor " + floor_order);
        this.floor_id = UUID.randomUUID().toString();
        this.floor_order = floor_order;
        // Defensive copy so add/remove works even if a fixed-size list was passed in.
        this.rooms = (rooms == null) ? new ArrayList<>() : new ArrayList<>(rooms);
        for (Room room : this.rooms) {
            add(room);
        }
    }

    public Floor(int floor_order) {
        this(new ArrayList<>(), floor_order);
    }

    public void addRoom(Room room) {
        if (room == null) {
            System.out.println("Cannot add a null room.");
            return;
        }
        if (rooms.contains(room)) {
            System.out.println("Room: " + room.getRoom_id() + " already exists");
            return;
        }

        rooms.add(room);
        add(room); // keep the Composite children in sync with the typed list
    }

    public void removeRoom(Room room) {
        if (room == null) {
            System.out.println("Cannot remove a null room.");
            return;
        }
        if (!rooms.contains(room)) {
            System.out.println("Room: " + room.getRoom_id() + " does not exist");
            return;
        }

        rooms.remove(room);
        remove(room);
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

    public void displayRooms() {
        for (Room room : rooms) {
            System.out.println(room.toString());
            room.displayDevices();
        }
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
