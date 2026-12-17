package User_Household;

import Devices_Management.Controllable;
import Devices_Management.DeviceGroup;
import Devices_Management.SmartDevice;
import Energy_Management.BaselinePolicy;
import Energy_Management.EnergyPolicy;
import Energy_Management.EnergyReport;
import Energy_Management.Scene;


import java.util.*;

public class House extends DeviceGroup {
    // PDF requires owner/member/guest. Admin is optional (kept for now).
    public enum Role { Owner, Admin, Member, Guest }

    private final String house_id;
    private String address;
    private User owner;

    private final List<Floor> floors = new ArrayList<>();
    private final Map<String, User> membersById = new HashMap<>();
    private final Map<String, Role> memberRoles = new HashMap<>();

    // Guest access is limited by explicit room/device IDs (per-house permissions).
    private final Map<String, Set<String>> guestAllowedRoomIds = new HashMap<>();
    private final Map<String, Set<String>> guestAllowedDeviceIds = new HashMap<>();

    // Groups and scenes (nested groups + reusable scene actions).
    private final Map<String, DeviceGroup> groupsById = new HashMap<>();
    private final Map<String, Scene> scenesById = new HashMap<>();

    // Energy management (Strategy pattern + simulation/reporting).
    // Baseline is separate from Comfort/Eco/Away and is used only for comparison.
    private final EnergyPolicy baselinePolicy = new BaselinePolicy();
    private EnergyPolicy activePolicy;
    private final List<EnergyReport> energyReports = new ArrayList<>();

    public House(String address, User owner) {
        // Composite pattern: the house is the root group of floors/rooms/devices.
        super("House");
        if (address == null || address.isBlank()) {
            throw new IllegalArgumentException("address is required");
        }

        this.house_id = UUID.randomUUID().toString();
        this.address = address;
        this.owner = owner;

        // Owner is automatically registered as a household member with Owner role.
        if (owner != null) {
            addMemberInternal(owner, Role.Owner);
        }
    }

    // Convenience constructor when floors are known up front.
    public House(String address, User owner, List<Floor> floors) {
        this(address, owner);
        if (floors != null) {
            // Use addFloor so the typed list and Composite children stay in sync.
            for (Floor floor : floors) {
                addFloor(floor);
            }
        }
    }

    public void addFloor(Floor floor) {
        if (floor == null) {
            System.out.println("Cannot add a null floor.");
            return;
        }
        if (floors.contains(floor)) {
            System.out.println("Floor: " + floor.getFloor_id() + " already exists");
            return;
        }

        floors.add(floor);
        add(floor); // Composite child list
    }

    public void removeFloor(Floor floor) {
        if (floor == null) {
            System.out.println("Cannot remove a null floor.");
            return;
        }
        if (!floors.contains(floor)) {
            System.out.println("Floor: " + floor.getFloor_id() + " does not exist");
            return;
        }

        floors.remove(floor);
        remove(floor);
    }

    public void displayFloors() {
        for (Floor floor : floors) {
            System.out.println(floor.toString());
            floor.displayRooms();
        }
    }

    // Convenience overload: default role is Member.
    public void addMember(User member) {
        addMember(member, Role.Member);
    }

    public void addMember(User member, Role role) {
        addMemberInternal(member, (role == null) ? Role.Member : role);
    }

    // Internal helper so constructor and public methods share the same logic.
    private void addMemberInternal(User member, Role role) {
        if (member == null) {
            System.out.println("Cannot add a null member.");
            return;
        }
        if (role == null) {
            System.out.println("Cannot add a member without a role.");
            return;
        }

        String memberId = member.getUser_id();
        if (memberId == null || memberId.isBlank()) {
            System.out.println("Cannot add a member without a valid user id.");
            return;
        }

        // Prevent duplicate membership in the same house.
        if (membersById.containsKey(memberId)) {
            System.out.println("User: " + memberId + " already exists");
            return;
        }

        // Prevent creating a second owner by mistake.
        if (role == Role.Owner && owner != null && !owner.getUser_id().equals(memberId)) {
            System.out.println("House already has an owner.");
            return;
        }

        membersById.put(memberId, member);
        memberRoles.put(memberId, role);

        if (role == Role.Owner) {
            this.owner = member;
        }

        // Keep both sides in sync (User also tracks homes).
        member.addHome(this);
    }

    public void changeMemberRole(String actorUserId, String targetUserId, Role newRole) {
        Role actorRole = memberRoles.get(actorUserId);
        if (actorRole != Role.Owner && actorRole != Role.Admin) {
            System.out.println("Only Owner/Admin can change roles.");
            return;
        }
        if (targetUserId == null || !membersById.containsKey(targetUserId)) {
            System.out.println("Target user is not a member of this house.");
            return;
        }
        if (newRole == null) {
            System.out.println("New role is required.");
            return;
        }
        if (newRole == Role.Owner) {
            System.out.println("Owner transfer is not supported by this simple method.");
            return;
        }
        if (owner != null && owner.getUser_id().equals(targetUserId)) {
            System.out.println("Cannot change the owner's role.");
            return;
        }

        memberRoles.put(targetUserId, newRole);

        // If user is no longer a guest, remove guest-only permission lists.
        if (newRole != Role.Guest) {
            guestAllowedRoomIds.remove(targetUserId);
            guestAllowedDeviceIds.remove(targetUserId);
        }
    }

    public void removeMember(User member) {
        if (member == null) {
            System.out.println("Cannot remove a null member.");
            return;
        }

        String memberId = member.getUser_id();
        if (!membersById.containsKey(memberId)) {
            System.out.println("User: " + memberId + " does not exist");
            return;
        }

        // Owner should not be removed as a normal member.
        Role currentRole = memberRoles.get(memberId);
        if (currentRole == Role.Owner) {
            System.out.println("Cannot remove the house owner.");
            return;
        }

        membersById.remove(memberId);
        memberRoles.remove(memberId);

        // Clean up guest-specific permissions if they existed.
        guestAllowedRoomIds.remove(memberId);
        guestAllowedDeviceIds.remove(memberId);

        // Keep both sides in sync.
        member.removeHome(this);
    }

    public Role getRole(String userId) {
        return memberRoles.get(userId);
    }

    public List<User> getMembers() {
        return new ArrayList<>(membersById.values());
    }

    public void displayMembers() {
        for (User member : membersById.values()) {
            Role role = memberRoles.get(member.getUser_id());
            System.out.println(member.toString() + ", Role: " + role);
        }
    }

    // --- Guest permission management (room/device limits) ---

    public void grantGuestRoomAccess(User guest, String roomId) {
        if (!isGuestMember(guest) || roomId == null || roomId.isBlank()) {
            System.out.println("Cannot grant room access. User must be a Guest member and roomId must be valid.");
            return;
        }
        guestAllowedRoomIds
                .computeIfAbsent(guest.getUser_id(), k -> new HashSet<>())
                .add(roomId);
    }

    public void revokeGuestRoomAccess(User guest, String roomId) {
        if (guest == null || roomId == null) {
            return;
        }
        Set<String> allowedRooms = guestAllowedRoomIds.get(guest.getUser_id());
        if (allowedRooms != null) {
            allowedRooms.remove(roomId);
            if (allowedRooms.isEmpty()) {
                guestAllowedRoomIds.remove(guest.getUser_id());
            }
        }
    }

    public void grantGuestDeviceAccess(User guest, String deviceId) {
        if (!isGuestMember(guest) || deviceId == null || deviceId.isBlank()) {
            System.out.println("Cannot grant device access. User must be a Guest member and deviceId must be valid.");
            return;
        }
        guestAllowedDeviceIds
                .computeIfAbsent(guest.getUser_id(), k -> new HashSet<>())
                .add(deviceId);
    }

    public void revokeGuestDeviceAccess(User guest, String deviceId) {
        if (guest == null || deviceId == null) {
            return;
        }
        Set<String> allowedDevices = guestAllowedDeviceIds.get(guest.getUser_id());
        if (allowedDevices != null) {
            allowedDevices.remove(deviceId);
            if (allowedDevices.isEmpty()) {
                guestAllowedDeviceIds.remove(guest.getUser_id());
            }
        }
    }

    // Permission checks (simple and explicit). Other classes/UI can call these later.
    public boolean canControlRoom(String userId, String roomId) {
        if (userId == null || roomId == null) {
            return false;
        }

        Role role = memberRoles.get(userId);
        if (role == null) {
            return false; // not a member of this house
        }

        // Owner/Admin/Member can control rooms in the house.
        if (role == Role.Owner || role == Role.Admin || role == Role.Member) {
            return true;
        }

        // Guest can control only explicitly allowed rooms.
        Set<String> allowedRooms = guestAllowedRoomIds.get(userId);
        return allowedRooms != null && allowedRooms.contains(roomId);
    }

    public boolean canControlDevice(String userId, String roomId, String deviceId) {
        if (userId == null || roomId == null || deviceId == null) {
            return false;
        }

        Role role = memberRoles.get(userId);
        if (role == null) {
            return false; // not a member of this house
        }

        // Owner/Admin/Member can control devices in the house.
        if (role == Role.Owner || role == Role.Admin || role == Role.Member) {
            return true;
        }

        // Guest needs both: allowed room AND allowed device.
        // (This keeps the "limit rooms and devices" rule explicit.)
        Set<String> allowedRooms = guestAllowedRoomIds.get(userId);
        Set<String> allowedDevices = guestAllowedDeviceIds.get(userId);

        boolean roomAllowed = allowedRooms != null && allowedRooms.contains(roomId);
        boolean deviceAllowed = allowedDevices != null && allowedDevices.contains(deviceId);
        return roomAllowed && deviceAllowed;
    }

    private boolean isGuestMember(User user) {
        if (user == null || user.getUser_id() == null) {
            return false;
        }
        return memberRoles.get(user.getUser_id()) == Role.Guest;
    }

    // --- Lookup helpers (used by enforcement and registration logic) ---

    public Room findRoomById(String roomId) {
        if (roomId == null) {
            return null;
        }
        for (Floor floor : floors) {
            Room room = floor.findRoomById(roomId);
            if (room != null) {
                return room;
            }
        }
        return null;
    }

    public SmartDevice findDeviceById(String deviceId) {
        if (deviceId == null) {
            return null;
        }
        for (Floor floor : floors) {
            for (Room room : floor.getRooms()) {
                SmartDevice device = room.findDeviceById(deviceId);
                if (device != null) {
                    return device;
                }
            }
        }
        return null;
    }

    // --- Enforcement (actual control goes through permission checks) ---

    public boolean controlDevice(String userId, String roomId, String deviceId, boolean turnOn) {
        if (!canControlDevice(userId, roomId, deviceId)) {
            System.out.println("Access denied: user cannot control this device.");
            return false;
        }

        Room room = findRoomById(roomId);
        if (room == null) {
            System.out.println("Room not found.");
            return false;
        }

        SmartDevice device = room.findDeviceById(deviceId);
        if (device == null) {
            System.out.println("Device not found in the selected room.");
            return false;
        }

        return turnOn ? device.turnOn() : device.turnOff();
    }

    public boolean controlRoom(String userId, String roomId, boolean turnOn) {
        if (!canControlRoom(userId, roomId)) {
            System.out.println("Access denied: user cannot control this room.");
            return false;
        }

        Room room = findRoomById(roomId);
        if (room == null) {
            System.out.println("Room not found.");
            return false;
        }

        if (turnOn) {
            room.turnOnAllDevices();
        } else {
            room.turnOffAllDevices();
        }
        return true;
    }

    // --- Device catalog/registration helpers ---

    public boolean registerDeviceToRoom(String roomId, SmartDevice device) {
        if (device == null) {
            System.out.println("Cannot register a null device.");
            return false;
        }
        Room room = findRoomById(roomId);
        if (room == null) {
            System.out.println("Room not found.");
            return false;
        }
        room.addDevice(device);
        return true;
    }

    public void displayDeviceCatalogStatus() {
        for (Floor floor : floors) {
            for (Room room : floor.getRooms()) {
                for (SmartDevice device : room.getDevices()) {
                    System.out.println("Room: " + room.getRoom_name() + " | " + device);
                }
            }
        }
    }

    // --- Groups and scenes ---

    public void addGroup(DeviceGroup group) {
        if (group == null) {
            System.out.println("Cannot add a null group.");
            return;
        }
        groupsById.put(group.getGroupID(), group);
        // Standalone groups are part of the same Composite tree as floors/rooms.
        boolean alreadyAttached = false;
        for (Controllable child : getChildren()) {
            if (child.getId().equals(group.getId())) {
                alreadyAttached = true;
                break;
            }
        }
        if (!alreadyAttached) {
            add(group);
        }
    }

    public DeviceGroup findGroupById(String groupId) {
        if (groupId == null) {
            return null;
        }
        return groupsById.get(groupId);
    }

    public void addScene(Scene scene) {
        if (scene == null) {
            System.out.println("Cannot add a null scene.");
            return;
        }
        scenesById.put(scene.getSceneId(), scene);
    }

    public Scene findSceneById(String sceneId) {
        if (sceneId == null) {
            return null;
        }
        return scenesById.get(sceneId);
    }

    public void applySceneToGroup(String sceneId, String groupId) {
        Scene scene = scenesById.get(sceneId);
        DeviceGroup group = groupsById.get(groupId);
        if (scene == null || group == null) {
            System.out.println("Scene or group not found.");
            return;
        }
        scene.applyToGroup(group);
    }

    // --- Energy management (policies + simulation + reports) ---

    public List<SmartDevice> getAllDevices() {
        // One source of truth: the Composite tree (house -> floors -> rooms -> devices).
        return getAllDevicesFlattened();
    }

    public EnergyPolicy getBaselinePolicy() {
        return baselinePolicy;
    }

    public EnergyPolicy getActivePolicy() {
        return activePolicy;
    }

    public void setActivePolicy(EnergyPolicy policy) {
        this.activePolicy = policy;
    }

    // Real state change: this is the only energy method that modifies devices.
    public void applyEnergyPolicy(EnergyPolicy policy) {
        if (policy == null) {
            System.out.println("Cannot apply a null energy policy.");
            return;
        }

        for (SmartDevice device : getAllDevices()) {
            policy.apply(device);
        }
        this.activePolicy = policy;
    }

    public void applyActivePolicy() {
        if (activePolicy == null) {
            System.out.println("No active policy selected.");
            return;
        }
        applyEnergyPolicy(activePolicy);
    }

    // Real live-state total: uses the device settings as they are right now.
    public double calculateTotalEnergyKwh(double hours) {
        if (hours < 0) {
            throw new IllegalArgumentException("Hours cannot be negative.");
        }

        double totalKwh = 0.0;
        for (SmartDevice device : getAllDevices()) {
            totalKwh += device.calculateEnergyKwh(hours);
        }
        return totalKwh;
    }

    // Policy what-if total: estimates a policy without changing any device.
    public double calculateTotalEnergyKwh(EnergyPolicy policy, double hours) {
        if (policy == null) {
            throw new IllegalArgumentException("Policy is required.");
        }
        if (hours < 0) {
            throw new IllegalArgumentException("Hours cannot be negative.");
        }

        double totalKwh = 0.0;
        for (SmartDevice device : getAllDevices()) {
            totalKwh += policy.estimateKwh(device, hours);
        }
        return totalKwh;
    }

    // Compares strategies against the independent BaselinePolicy only.
    public List<EnergyReport> compareEnergyPolicies(List<EnergyPolicy> policies, double hours) {
        List<EnergyReport> reports = new ArrayList<>();

        if (hours < 0) {
            throw new IllegalArgumentException("Hours cannot be negative.");
        }
        if (policies == null || policies.isEmpty()) {
            System.out.println("Policies list is required.");
            return reports;
        }

        double baselineKwh = calculateTotalEnergyKwh(baselinePolicy, hours);

        for (EnergyPolicy policy : policies) {
            if (policy == null) {
                continue;
            }

            double totalKwh = calculateTotalEnergyKwh(policy, hours);
            reports.add(new EnergyReport(policy.getName(), totalKwh, baselineKwh));
        }

        // Comparison is read-only: device state and active policy are not changed here.
        this.energyReports.clear();
        this.energyReports.addAll(reports);
        return reports;
    }

    public List<EnergyReport> getEnergyReports() {
        return Collections.unmodifiableList(energyReports);
    }

    public void displayEnergyReports() {
        if (energyReports.isEmpty()) {
            System.out.println("No energy reports available.");
            return;
        }

        for (EnergyReport report : energyReports) {
            System.out.println(report);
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

    public List<Floor> getFloors() {
        return Collections.unmodifiableList(floors);
    }

    public Map<String, DeviceGroup> getGroupsById() {
        return Collections.unmodifiableMap(groupsById);
    }

    public Map<String, Scene> getScenesById() {
        return Collections.unmodifiableMap(scenesById);
    }

    // Identity is based on house_id (helps avoid duplicate houses in User.homes).
    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof House)) return false;
        House other = (House) o;
        return Objects.equals(house_id, other.house_id);
    }

    @Override
    public int hashCode() {
        return Objects.hash(house_id);
    }

    @Override
    public String toString() {
        String ownerInfo = (owner == null) ? "None" : owner.toString();
        return "House ID: " + house_id + ", Address: " + address + ", Owner: [" + ownerInfo + "]";
    }
}
