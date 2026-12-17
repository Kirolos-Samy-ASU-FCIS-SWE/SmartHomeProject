import Devices_Management.DeviceGroup;
import User_Management.User;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public class House extends DeviceGroup {
    private String house_id;
    private String address;
    private List<User> members = new ArrayList<>();
    private List<User> guests = new ArrayList<>();

    public House(String groupName, String address) {
        super(groupName);
        this.house_id = UUID.randomUUID().toString();
        this.address = address;
        this.members = new ArrayList<>();
        this.guests = new ArrayList<>();
    }

    public void addFloor(Floor floor) {
        add(floor);
    }

    public void removeFloor(Floor floor) {
        remove(floor);
    }

    public void addMember(User member) {
        if (member == null) {
            System.out.println("Cannot add a null member.");
            return;
        }
        if (members.contains(member)) {
            System.out.println("Auth.User: " + member.getUser_id() + " already exists");
        } else {
            members.add(member);
        }
    }

    public void removeMember(User member) {
        if (member == null) {
            System.out.println("Cannot remove a null member.");
            return;
        }
        if (members.contains(member)) {
            members.remove(member);
        } else {
            System.out.println("Auth.User: " + member.getUser_id() + " does not exist");
        }
    }

    public String getAddress() {
        return address;
    }

    public String getHouse_id() {
        return house_id;
    }

    @Override
    public String toString() {
        return "House ID: " + house_id + ", Address: " + address + ", " + super.toString();
    }
}
