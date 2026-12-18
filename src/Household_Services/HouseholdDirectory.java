package Household_Services;

import User_Household.House;
import User_Household.User;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Owns household identity, membership, roles and guest permissions.
 * Kept separate from device control so each service has one reason to change.
 */
public class HouseholdDirectory implements Serializable {
    private static final long serialVersionUID = 1L;

    private final House house;
    private final String houseId;
    private String address;
    private User owner;

    private final HashMap<String, User> membersById = new HashMap<>();
    private final HashMap<String, House.Role> memberRoles = new HashMap<>();
    private final HashMap<String, Set<String>> guestAllowedRoomIds = new HashMap<>();
    private final HashMap<String, Set<String>> guestAllowedDeviceIds = new HashMap<>();

    // Set by House after the device service exists; grants must point to real rooms/devices.
    private DeviceDirectory devices;

    public HouseholdDirectory(House house, String address, User owner) {
        if (house == null) {
            throw new IllegalArgumentException("house is required");
        }
        if (address == null || address.isBlank()) {
            throw new IllegalArgumentException("address is required");
        }
        if (owner == null) {
            throw new IllegalArgumentException("owner is required");
        }

        this.house = house;
        this.houseId = UUID.randomUUID().toString();
        this.address = address;
        this.owner = owner;
        addMemberInternal(owner, House.Role.Owner);
    }

    public boolean addMember(User member) {
        return addMember(member, House.Role.Member);
    }

    public boolean addMember(User member, House.Role role) {
        if (role == null) {
            throw new IllegalArgumentException("role is required");
        }
        return addMemberInternal(member, role);
    }

    private boolean addMemberInternal(User member, House.Role role) {
        if (member == null) {
            throw new IllegalArgumentException("member is required");
        }
        String memberId = member.getUser_id();
        if (memberId == null || memberId.isBlank()) {
            throw new IllegalArgumentException("member must have a valid user id");
        }
        if (membersById.containsKey(memberId)) {
            return false;
        }
        if (role == House.Role.Owner && owner != null && !owner.getUser_id().equals(memberId)) {
            return false;
        }

        membersById.put(memberId, member);
        memberRoles.put(memberId, role);
        if (role == House.Role.Owner) {
            this.owner = member;
        }
        member.addHome(house); // keep both sides of the relationship in sync
        return true;
    }

    public boolean changeMemberRole(String actorUserId, String targetUserId, House.Role newRole) {
        requireIdentifier(actorUserId, "actorUserId");
        requireIdentifier(targetUserId, "targetUserId");
        if (newRole == null) {
            throw new IllegalArgumentException("newRole is required");
        }
        if (newRole == House.Role.Owner) {
            return transferOwnership(actorUserId, targetUserId);
        }

        House.Role actorRole = memberRoles.get(actorUserId);
        if (actorRole != House.Role.Owner && actorRole != House.Role.Admin) {
            return false;
        }
        if (!membersById.containsKey(targetUserId)) {
            return false;
        }
        if (owner != null && owner.getUser_id().equals(targetUserId)) {
            return false;
        }

        memberRoles.put(targetUserId, newRole);
        if (newRole != House.Role.Guest) {
            clearGuestPermissions(targetUserId);
        }
        return true;
    }

    public boolean transferOwnership(String actorUserId, String targetUserId) {
        requireIdentifier(actorUserId, "actorUserId");
        requireIdentifier(targetUserId, "targetUserId");
        if (owner == null || !owner.getUser_id().equals(actorUserId)) {
            return false;
        }
        if (!membersById.containsKey(targetUserId) || targetUserId.equals(owner.getUser_id())) {
            return false;
        }

        memberRoles.put(actorUserId, House.Role.Admin); // previous owner stays Admin
        memberRoles.put(targetUserId, House.Role.Owner);
        owner = membersById.get(targetUserId);
        clearGuestPermissions(targetUserId);
        return true;
    }

    public boolean removeMember(User member) {
        if (member == null) {
            throw new IllegalArgumentException("member is required");
        }
        String memberId = member.getUser_id();
        if (!membersById.containsKey(memberId) || memberRoles.get(memberId) == House.Role.Owner) {
            return false;
        }

        membersById.remove(memberId);
        memberRoles.remove(memberId);
        clearGuestPermissions(memberId);
        member.removeHome(house);
        return true;
    }

    public House.Role getRole(String userId) {
        return memberRoles.get(userId);
    }

    public List<User> getMembers() {
        return new ArrayList<>(membersById.values());
    }

    public String describeMembers() {
        StringBuilder text = new StringBuilder();
        for (User member : membersById.values()) {
            text.append(member).append(", Role: ").append(memberRoles.get(member.getUser_id()))
                    .append(System.lineSeparator());
        }
        return text.toString();
    }

    /** Wired once by House so guest grants can verify that the target exists. */
    public void setDeviceDirectory(DeviceDirectory devices) {
        this.devices = devices;
    }

    public boolean grantGuestRoomAccess(User guest, String roomId) {
        requireUser(guest, "guest");
        requireIdentifier(roomId, "roomId");
        if (memberRoles.get(guest.getUser_id()) != House.Role.Guest) {
            return false;
        }
        if (devices == null || devices.findRoomById(roomId) == null) {
            return false;
        }
        guestAllowedRoomIds.computeIfAbsent(guest.getUser_id(), k -> new HashSet<>()).add(roomId);
        return true;
    }

    public boolean revokeGuestRoomAccess(User guest, String roomId) {
        requireUser(guest, "guest");
        requireIdentifier(roomId, "roomId");
        Set<String> allowedRooms = guestAllowedRoomIds.get(guest.getUser_id());
        if (allowedRooms == null || !allowedRooms.remove(roomId)) {
            return false;
        }
        if (allowedRooms.isEmpty()) {
            guestAllowedRoomIds.remove(guest.getUser_id());
        }
        return true;
    }

    public boolean grantGuestDeviceAccess(User guest, String deviceId) {
        requireUser(guest, "guest");
        requireIdentifier(deviceId, "deviceId");
        if (memberRoles.get(guest.getUser_id()) != House.Role.Guest) {
            return false;
        }
        if (devices == null || devices.findDeviceById(deviceId) == null) {
            return false;
        }
        guestAllowedDeviceIds.computeIfAbsent(guest.getUser_id(), k -> new HashSet<>()).add(deviceId);
        return true;
    }

    public boolean revokeGuestDeviceAccess(User guest, String deviceId) {
        requireUser(guest, "guest");
        requireIdentifier(deviceId, "deviceId");
        Set<String> allowedDevices = guestAllowedDeviceIds.get(guest.getUser_id());
        if (allowedDevices == null || !allowedDevices.remove(deviceId)) {
            return false;
        }
        if (allowedDevices.isEmpty()) {
            guestAllowedDeviceIds.remove(guest.getUser_id());
        }
        return true;
    }

    public boolean canControlRoom(String userId, String roomId) {
        House.Role role = userId == null ? null : memberRoles.get(userId);
        if (role == null || roomId == null) {
            return false;
        }
        if (role == House.Role.Owner || role == House.Role.Admin || role == House.Role.Member) {
            return true;
        }
        Set<String> allowedRooms = guestAllowedRoomIds.get(userId);
        return allowedRooms != null && allowedRooms.contains(roomId);
    }

    public boolean canControlDevice(String userId, String roomId, String deviceId) {
        House.Role role = userId == null ? null : memberRoles.get(userId);
        if (role == null || roomId == null || deviceId == null) {
            return false;
        }
        if (role == House.Role.Owner || role == House.Role.Admin || role == House.Role.Member) {
            return true;
        }
        // A guest needs BOTH the allowed room and the allowed device.
        Set<String> allowedRooms = guestAllowedRoomIds.get(userId);
        Set<String> allowedDevices = guestAllowedDeviceIds.get(userId);
        return allowedRooms != null && allowedRooms.contains(roomId)
                && allowedDevices != null && allowedDevices.contains(deviceId);
    }

    public boolean canManageDeviceState(String userId) {
        House.Role role = memberRoles.get(userId);
        return role == House.Role.Owner || role == House.Role.Admin;
    }

    private void clearGuestPermissions(String userId) {
        guestAllowedRoomIds.remove(userId);
        guestAllowedDeviceIds.remove(userId);
    }

    private static void requireUser(User user, String name) {
        if (user == null || user.getUser_id() == null || user.getUser_id().isBlank()) {
            throw new IllegalArgumentException(name + " is required");
        }
    }

    private static void requireIdentifier(String value, String name) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(name + " is required");
        }
    }

    public String getHouseId() {
        return houseId;
    }

    public String getAddress() {
        return address;
    }

    public User getOwner() {
        return owner;
    }

    /** Unmodifiable role view; useful for GUI renderers that must not mutate policy. */
    public Map<String, House.Role> getMemberRoles() {
        return java.util.Collections.unmodifiableMap(memberRoles);
    }
}
