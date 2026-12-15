import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public class Floor {
    private String floor_id;
    private int floor_order;
    private List<Room> rooms;

    public Floor(List<Room> rooms, int floor_order) {
        this.floor_id = UUID.randomUUID().toString();
        this.floor_order = floor_order;
        this.rooms = new ArrayList<>(rooms);
    }

    public Floor(int floor_order) {
        this.floor_id = UUID.randomUUID().toString();
        this.floor_order = floor_order;
        this.rooms = new ArrayList<>();
    }

    public void addRoom (Room room) {
        if(rooms.contains(room)){
            System.out.println("Room:" + room.getRoom_id() + " already exists");
        }
        else{
            rooms.add(room);
        }
    }

    public void removeRoom (Room room) {
        if(rooms.contains(room)){
            rooms.remove(room);
        }
        else{
            System.out.println("Room:" + room.getRoom_id() + " does not exist");
        }
    }

    public void displayRooms(){
        for(Room room : rooms){
            System.out.println(room.toString());
            room.displayDevices();
        }
    }


    public String getFloor_id() {
        return floor_id;
    }

    @Override
    public String toString() {
        return "Floor ID: "+ floor_id;
    }
}
