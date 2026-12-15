import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public class House {
    private String house_id;
    private String address;
    private User owner;
    private List<User> members;
    private List<Floor> floors;

    public House(String address, User owner, List<User> members, List<Floor> floors) {
        this.house_id = UUID.randomUUID().toString();
        this.owner = owner;
        this.address = address;
        // Defensive copy so add/remove works even if a fixed-size list (e.g. Arrays.asList) was passed in
        this.members = (members == null) ? new ArrayList<>() : new ArrayList<>(members);
        this.floors = (floors == null) ? new ArrayList<>() : new ArrayList<>(floors);
    }

    public House(String address, User owner) {
        this.house_id = UUID.randomUUID().toString();
        this.address = address;
        this.owner = owner;
        this.members = new ArrayList<>();
        this.floors = new ArrayList<>();
    }

    public void addFloor(Floor floor) {
        if (floor == null) {
            System.out.println("Cannot add a null floor.");
            return;
        }
        if (floors.contains(floor)) {
            System.out.println("Floor: " + floor.getFloor_id() + " already exists");
        } else {
            floors.add(floor);
        }
    }

    public void removeFloor(Floor floor) {
        if (floor == null) {
            System.out.println("Cannot remove a null floor.");
            return;
        }
        if (floors.contains(floor)) {
            floors.remove(floor);
        } else {
            System.out.println("Floor: " + floor.getFloor_id() + " does not exist");
        }
    }

    public void displayFloors() {
        for (Floor floor : floors) {
            System.out.println(floor.toString());
            floor.displayRooms();
        }
    }

    public void addMember(User member) {
        if (member == null) {
            System.out.println("Cannot add a null member.");
            return;
        }
        if (members.contains(member)) {
            System.out.println("User: " + member.getUser_id() + " already exists");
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
            System.out.println("User: " + member.getUser_id() + " does not exist");
        }
    }

    public void displayMembers() {
        for (User member : members) {
            System.out.println(member.toString());
        }
    }

    // Displays this single house and its contents
    public void displayHouse() {
        System.out.println(this.toString());
        displayFloors();
        displayMembers();
    }

    public User getOwner() {
        return owner;
    }

    public String getAddress() {
        return address;
    }

    public String getHouse_id() {
        return house_id;
    }

    @Override
    public String toString() {
        String ownerInfo = (owner == null) ? "None" : owner.toString();
        return "House ID: " + house_id + ", Address: " + address + ", Owner: [" + ownerInfo + "]";
    }
}
