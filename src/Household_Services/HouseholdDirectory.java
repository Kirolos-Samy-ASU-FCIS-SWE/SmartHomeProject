package Household_Services;

import User_Household.House;
import User_Household.User;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** Roles and guest UUID grants. Owner is the administrator. */
public final class HouseholdDirectory {
    public enum Role { Owner, Member, Guest }

    private final House house;
    private User owner;
    private final HashMap<String, User> membersById = new HashMap<>();
    private final HashMap<String, Role> rolesByUserId = new HashMap<>();
    private final HashMap<String, HashSet<String>> guestRoomsByUserId = new HashMap<>();
    private final HashMap<String, HashSet<String>> guestDevicesByUserId = new HashMap<>();

    public HouseholdDirectory(House house, User owner) {
        this.house = house;
        addMember(owner, Role.Owner);
    }

    public boolean addMember(User member, Role role) {
        if (member == null || role == null || membersById.containsKey(member.getUser_id())) { return false; }
        if (role == Role.Owner && owner != null) { return false; }
        membersById.put(member.getUser_id(), member);
        rolesByUserId.put(member.getUser_id(), role);
        if (role == Role.Owner) { owner = member; }
        member.addHome(house);
        return true;
    }

    public boolean changeRole(String actorId, String targetId, Role role) {
        if (role == null || rolesByUserId.get(actorId) != Role.Owner
                || rolesByUserId.get(targetId) == Role.Owner || !membersById.containsKey(targetId)) {
            return false;
        }
        rolesByUserId.put(targetId, role);
        if (role != Role.Guest) {
            guestRoomsByUserId.remove(targetId);
            guestDevicesByUserId.remove(targetId);
        }
        return true;
    }

    public boolean grantRoom(User guest, String roomId) {
        return isGuest(guest) && roomId != null
                && guestRoomsByUserId.computeIfAbsent(guest.getUser_id(), key -> new HashSet<>()).add(roomId);
    }

    public boolean revokeRoom(User guest, String roomId) { return removeGrant(guestRoomsByUserId, guest, roomId); }
    public boolean grantDevice(User guest, String deviceId) {
        return isGuest(guest) && deviceId != null
                && guestDevicesByUserId.computeIfAbsent(guest.getUser_id(), key -> new HashSet<>()).add(deviceId);
    }
    public boolean revokeDevice(User guest, String deviceId) { return removeGrant(guestDevicesByUserId, guest, deviceId); }

    public boolean canControlRoom(String userId, String roomId) {
        Role role = rolesByUserId.get(userId);
        return role != null && roomId != null && (role != Role.Guest || allowed(guestRoomsByUserId, userId, roomId));
    }

    /** A guest needs BOTH the allowed room and the allowed device UUID. */
    public boolean canControlDevice(String userId, String roomId, String deviceId) {
        Role role = rolesByUserId.get(userId);
        return role != null && roomId != null && deviceId != null
                && (role != Role.Guest || (allowed(guestRoomsByUserId, userId, roomId)
                    && allowed(guestDevicesByUserId, userId, deviceId)));
    }

    public boolean canManageState(String userId) {
        Role role = rolesByUserId.get(userId);
        return role == Role.Owner || role == Role.Member;
    }

    public Role getRole(String userId) { return rolesByUserId.get(userId); }
    public User findMemberById(String userId) { return userId == null ? null : membersById.get(userId); }
    public List<User> getMembers() { return new ArrayList<>(membersById.values()); }
    public User getOwner() { return owner; }

    public String describeMembers() {
        StringBuilder text = new StringBuilder();
        for (User member : membersById.values()) {
            text.append(member).append(", Role: ").append(rolesByUserId.get(member.getUser_id()))
                    .append(System.lineSeparator());
        }
        return text.toString();
    }

    private boolean isGuest(User guest) { return guest != null && getRole(guest.getUser_id()) == Role.Guest; }

    private static boolean allowed(HashMap<String, HashSet<String>> grants, String userId, String id) {
        Set<String> ids = grants.get(userId);
        return ids != null && ids.contains(id);
    }

    private static boolean removeGrant(HashMap<String, HashSet<String>> grants, User guest, String id) {
        if (guest == null || id == null) { return false; }
        Set<String> ids = grants.get(guest.getUser_id());
        return ids != null && ids.remove(id);
    }
}
