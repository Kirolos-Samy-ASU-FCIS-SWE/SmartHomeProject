import Devices_Management.Controllable;
import Devices_Management.DeviceGroup;

public class Floor extends DeviceGroup {
    public Floor(String groupName) {
        super(groupName);
    }

    public void addRoom (Room room) {
        add(room);
    }

    public void removeRoom (Room room) {
        remove(room);
    }

    public void displayRooms(){
        for(Controllable room : getChildren()){
            System.out.println(room.toString());
        }
    }
}
