package User_Household;

import Core_Contracts.IdGenerator;
import Devices_Management.DeviceGroup;
import java.util.ArrayList;
import java.util.List;

/** Composite floor: a typed list of rooms, also kept in the Composite tree. */
public class Floor extends DeviceGroup {
    private final String floorId = IdGenerator.newId();
    private final int floorOrder;
    private final ArrayList<Room> rooms = new ArrayList<>();

    @SuppressWarnings("this-escape")
    public Floor(List<Room> rooms, int floorOrder) {
        super("Floor " + floorOrder);
        if (rooms == null) { throw new IllegalArgumentException("rooms are required"); }
        this.floorOrder = floorOrder;
        for (Room room : rooms) { if (!addRoom(room)) { throw new IllegalArgumentException("duplicate room"); } }
    }

    public Floor(int floorOrder) { this(new ArrayList<Room>(), floorOrder); }

    public boolean addRoom(Room room) {
        if (room == null || findRoomById(room.getRoom_id()) != null) { return false; }
        rooms.add(room);
        add(room);
        return true;
    }

    public boolean removeRoom(Room room) {
        if (room == null || findRoomById(room.getRoom_id()) == null) { return false; }
        rooms.remove(room);
        remove(room);
        return true;
    }

    public Room findRoomById(String roomId) {
        if (roomId == null) { return null; }
        for (Room room : rooms) { if (roomId.equals(room.getRoom_id())) { return room; } }
        return null;
    }

    public String describeRooms() {
        StringBuilder text = new StringBuilder();
        for (Room room : rooms) { text.append(room).append(System.lineSeparator()).append(room.describeDevices()); }
        return text.toString();
    }

    public String getFloor_id() { return floorId; }
    public int getFloor_order() { return floorOrder; }
    public List<Room> getRooms() { return rooms; }

    @Override
    public String toString() { return "Floor ID: " + floorId + ", Order: " + floorOrder; }
}
