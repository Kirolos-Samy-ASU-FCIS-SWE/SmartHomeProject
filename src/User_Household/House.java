package User_Household;

import Alert_Management.Alert;
import Alert_Management.AlertHistory;
import Alert_Management.AlertManager;
import Automation_Management.AutomationEngine;
import Automation_Management.Scene;
import Core_Contracts.DeviceController;
import Devices_Management.Controllable;
import Devices_Management.ControlResult;
import Devices_Management.DeviceGroup;
import Devices_Management.LightDevice;
import Devices_Management.SmartDevice;
import Devices_Management.ThermostatDevice;
import Energy_Management.BaselinePolicy;
import Energy_Management.EnergyPolicy;
import Energy_Management.EnergyReport;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

/**
 * Household root. It owns membership, rooms/devices, groups, scenes, automation,
 * alerts and energy policies. It never prints: callers render returned data.
 */
// The owner back-reference added in the constructor is intentional: all final fields are
// initialized first, and addHome only stores the reference, so no subclass state is read.
@SuppressWarnings("this-escape")
public class House extends DeviceGroup implements DeviceController, Serializable {
    private static final long serialVersionUID = 1L;

    // PDF requires owner/member/guest. Admin is an optional extra.
    public enum Role { Owner, Admin, Member, Guest }

    private final String house_id;
    private String address;
    private User owner;

    // Concrete serializable collections keep the save/load graph lint-clean.
    private final ArrayList<Floor> floors = new ArrayList<>();
    private final HashMap<String, User> membersById = new HashMap<>();
    private final HashMap<String, Role> memberRoles = new HashMap<>();

    // Guest access is limited by explicit room/device IDs (per-house permissions).
    private final HashMap<String, Set<String>> guestAllowedRoomIds = new HashMap<>();
    private final HashMap<String, Set<String>> guestAllowedDeviceIds = new HashMap<>();

    // Groups and scenes (nested groups + reusable Command-backed scenes).
    private final HashMap<String, DeviceGroup> groupsById = new HashMap<>();
    private final LinkedHashMap<String, Scene> scenesById = new LinkedHashMap<>();

    // Automation and monitoring.
    private final AutomationEngine automationEngine = new AutomationEngine();
    private final AlertManager alertManager = new AlertManager();

    // Energy management (Strategy pattern + simulation/reporting).
    // Baseline is separate from Comfort/Eco/Away and is used only for comparison.
    private final EnergyPolicy baselinePolicy = new BaselinePolicy();
    private EnergyPolicy activePolicy;
    private final ArrayList<EnergyReport> energyReports = new ArrayList<>();

    public House(String address, User owner) {
        super("House");
        if (address == null || address.isBlank()) {
            throw new IllegalArgumentException("address is required");
        }
        if (owner == null) {
            throw new IllegalArgumentException("owner is required");
        }

        this.house_id = UUID.randomUUID().toString();
        this.address = address;
        this.owner = owner;

        // Owner is automatically registered as a household member with Owner role.
        addMemberInternal(owner, Role.Owner);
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

    // --- Floors ---

    public boolean addFloor(Floor floor) {
        if (floor == null) {
            throw new IllegalArgumentException("floor is required");
        }
        if (floors.contains(floor)) {
            return false;
        }
        floors.add(floor);
        add(floor); // Composite child list
        return true;
    }

    public boolean removeFloor(Floor floor) {
        if (floor == null) {
            throw new IllegalArgumentException("floor is required");
        }
        if (!floors.contains(floor)) {
            return false;
        }
        floors.remove(floor);
        remove(floor);
        return true;
    }

    public String describeFloors() {
        StringBuilder text = new StringBuilder();
        for (Floor floor : floors) {
            text.append(floor).append(System.lineSeparator());
            text.append(floor.describeRooms());
        }
        return text.toString();
    }

    // --- Members and roles ---

    // Convenience overload: default role is Member.
    public boolean addMember(User member) {
        return addMember(member, Role.Member);
    }

    public boolean addMember(User member, Role role) {
        if (role == null) {
            throw new IllegalArgumentException("role is required");
        }
        return addMemberInternal(member, role);
    }

    private boolean addMemberInternal(User member, Role role) {
        if (member == null) {
            throw new IllegalArgumentException("member is required");
        }
        if (role == null) {
            throw new IllegalArgumentException("role is required");
        }

        String memberId = member.getUser_id();
        if (memberId == null || memberId.isBlank()) {
            throw new IllegalArgumentException("member must have a valid user id");
        }

        // Prevent duplicate membership and a second owner by mistake.
        if (membersById.containsKey(memberId)) {
            return false;
        }
        if (role == Role.Owner && owner != null && !owner.getUser_id().equals(memberId)) {
            return false;
        }

        membersById.put(memberId, member);
        memberRoles.put(memberId, role);
        if (role == Role.Owner) {
            this.owner = member;
        }

        // Keep both sides in sync (User also tracks homes).
        member.addHome(this);
        return true;
    }

    /** Changes a member's role. Owner promotion goes through transferOwnership. */
    public boolean changeMemberRole(String actorUserId, String targetUserId, Role newRole) {
        requireIdentifier(actorUserId, "actorUserId");
        requireIdentifier(targetUserId, "targetUserId");
        if (newRole == null) {
            throw new IllegalArgumentException("newRole is required");
        }

        if (newRole == Role.Owner) {
            return transferOwnership(actorUserId, targetUserId);
        }

        Role actorRole = memberRoles.get(actorUserId);
        if (actorRole != Role.Owner && actorRole != Role.Admin) {
            return false;
        }
        if (!membersById.containsKey(targetUserId)) {
            return false;
        }
        if (owner != null && owner.getUser_id().equals(targetUserId)) {
            return false;
        }

        memberRoles.put(targetUserId, newRole);
        if (newRole != Role.Guest) {
            clearGuestPermissions(targetUserId);
        }
        return true;
    }

    /** Only the current owner can transfer ownership to another existing member. */
    public boolean transferOwnership(String actorUserId, String targetUserId) {
        requireIdentifier(actorUserId, "actorUserId");
        requireIdentifier(targetUserId, "targetUserId");

        if (owner == null || !owner.getUser_id().equals(actorUserId)) {
            return false;
        }
        if (!membersById.containsKey(targetUserId)) {
            return false;
        }
        if (targetUserId.equals(owner.getUser_id())) {
            return false;
        }

        memberRoles.put(actorUserId, Role.Admin);   // previous owner remains Admin
        memberRoles.put(targetUserId, Role.Owner);
        owner = membersById.get(targetUserId);
        clearGuestPermissions(targetUserId);
        return true;
    }

    public boolean removeMember(User member) {
        if (member == null) {
            throw new IllegalArgumentException("member is required");
        }
        String memberId = member.getUser_id();
        if (!membersById.containsKey(memberId)) {
            return false;
        }

        // Owner should not be removed as a normal member.
        if (memberRoles.get(memberId) == Role.Owner) {
            return false;
        }

        membersById.remove(memberId);
        memberRoles.remove(memberId);
        clearGuestPermissions(memberId);
        member.removeHome(this);
        return true;
    }

    public Role getRole(String userId) {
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

    // --- Guest permission management (room/device limits) ---

    public boolean grantGuestRoomAccess(User guest, String roomId) {
        requireUser(guest, "guest");
        requireIdentifier(roomId, "roomId");
        if (memberRoles.get(guest.getUser_id()) != Role.Guest) {
            return false;
        }
        if (findRoomById(roomId) == null) {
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
        if (memberRoles.get(guest.getUser_id()) != Role.Guest) {
            return false;
        }
        if (findDeviceById(deviceId) == null) {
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

    // Permission checks (simple and explicit). Commands must call these via House.
    public boolean canControlRoom(String userId, String roomId) {
        if (userId == null || roomId == null) {
            return false;
        }
        Role role = memberRoles.get(userId);
        if (role == null) {
            return false; // not a member of this house
        }
        if (role == Role.Owner || role == Role.Admin || role == Role.Member) {
            return true;
        }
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
        if (role == Role.Owner || role == Role.Admin || role == Role.Member) {
            return true;
        }

        // Guest needs both: allowed room AND allowed device.
        Set<String> allowedRooms = guestAllowedRoomIds.get(userId);
        Set<String> allowedDevices = guestAllowedDeviceIds.get(userId);
        boolean roomAllowed = allowedRooms != null && allowedRooms.contains(roomId);
        boolean deviceAllowed = allowedDevices != null && allowedDevices.contains(deviceId);
        return roomAllowed && deviceAllowed;
    }

    private static void requireUser(User user, String name) {
        if (user == null || user.getUser_id() == null || user.getUser_id().isBlank()) {
            throw new IllegalArgumentException(name + " is required");
        }
    }

    private void clearGuestPermissions(String userId) {
        guestAllowedRoomIds.remove(userId);
        guestAllowedDeviceIds.remove(userId);
    }

    private static void requireIdentifier(String value, String name) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(name + " is required");
        }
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
        requireIdentifier(userId, "userId");
        requireIdentifier(roomId, "roomId");
        requireIdentifier(deviceId, "deviceId");

        if (!canControlDevice(userId, roomId, deviceId)) {
            return false;
        }
        Room room = findRoomById(roomId);
        if (room == null) {
            return false;
        }
        SmartDevice device = room.findDeviceById(deviceId);
        if (device == null) {
            return false;
        }
        return turnOn ? device.turnOn() : device.turnOff();
    }

    /** Room-wide control returns a result object instead of printing. */
    public ControlResult controlRoom(String userId, String roomId, boolean turnOn) {
        requireIdentifier(userId, "userId");
        requireIdentifier(roomId, "roomId");

        if (!canControlRoom(userId, roomId)) {
            return ControlResult.denied();
        }
        Room room = findRoomById(roomId);
        if (room == null) {
            return ControlResult.notFound();
        }
        List<SmartDevice> failed = turnOn ? room.turnOnAllDevices() : room.turnOffAllDevices();
        return ControlResult.success(failed);
    }

    /**
     * Group-wide control. A group can span rooms, so a guest must be allowed on
     * every device in the flattened group; Owner/Admin/Member pass naturally.
     */
    public ControlResult controlGroup(String userId, String groupId, boolean turnOn) {
        requireIdentifier(userId, "userId");
        requireIdentifier(groupId, "groupId");

        DeviceGroup group = findGroupById(groupId);
        if (group == null) {
            return ControlResult.notFound();
        }

        // Check all devices before changing any of them, so access denial is atomic.
        for (SmartDevice device : group.getAllDevicesFlattened()) {
            Room deviceRoom = findRoomForDevice(device.getId());
            if (deviceRoom == null
                    || !canControlDevice(userId, deviceRoom.getRoom_id(), device.getId())) {
                return ControlResult.denied();
            }
        }

        List<SmartDevice> failed = turnOn ? group.groupTurnOn() : group.groupTurnOff();
        return ControlResult.success(failed);
    }

    /** Permission-checked brightness change for scene/rule commands. */
    public boolean setLightBrightness(String userId, String roomId, String deviceId, int brightness) {
        requireIdentifier(userId, "userId");
        requireIdentifier(roomId, "roomId");
        requireIdentifier(deviceId, "deviceId");
        if (brightness < 0 || brightness > 100) {
            throw new IllegalArgumentException("brightness must be between 0 and 100");
        }
        if (!canControlDevice(userId, roomId, deviceId)) {
            return false;
        }
        // The device must actually belong to the room that was permission-checked.
        SmartDevice device = findRoomDevice(roomId, deviceId);
        if (!(device instanceof LightDevice)) {
            return false;
        }
        ((LightDevice) device).setBrightness(brightness);
        return true;
    }

    /** Permission-checked thermostat target change for scene/rule commands. */
    public boolean setThermostatTarget(String userId, String roomId, String deviceId, double targetTemperature) {
        requireIdentifier(userId, "userId");
        requireIdentifier(roomId, "roomId");
        requireIdentifier(deviceId, "deviceId");
        if (!Double.isFinite(targetTemperature) || targetTemperature < 5.0 || targetTemperature > 35.0) {
            throw new IllegalArgumentException("targetTemperature must be between 5 and 35");
        }
        if (!canControlDevice(userId, roomId, deviceId)) {
            return false;
        }
        // The device must actually belong to the room that was permission-checked.
        SmartDevice device = findRoomDevice(roomId, deviceId);
        if (!(device instanceof ThermostatDevice)) {
            return false;
        }
        ((ThermostatDevice) device).setTargetTemperature(targetTemperature);
        return true;
    }

    /** Owner/Admin can mark a device as faulty; expected business failure returns false. */
    public boolean reportDeviceFault(String userId, String roomId, String deviceId, String message) {
        requireIdentifier(userId, "userId");
        requireIdentifier(roomId, "roomId");
        requireIdentifier(deviceId, "deviceId");
        if (!canManageDeviceState(userId)) {
            return false;
        }
        SmartDevice device = findRoomDevice(roomId, deviceId);
        if (device == null) {
            return false;
        }
        device.reportFault(message);
        return true;
    }

    /** Owner/Admin can clear a reported fault. */
    public boolean clearDeviceFault(String userId, String roomId, String deviceId) {
        requireIdentifier(userId, "userId");
        requireIdentifier(roomId, "roomId");
        requireIdentifier(deviceId, "deviceId");
        if (!canManageDeviceState(userId)) {
            return false;
        }
        SmartDevice device = findRoomDevice(roomId, deviceId);
        if (device == null) {
            return false;
        }
        device.clearFault();
        return true;
    }

    /** Simulates a device going offline/online without physical hardware. */
    public boolean setDeviceOnline(String userId, String roomId, String deviceId, boolean online) {
        requireIdentifier(userId, "userId");
        requireIdentifier(roomId, "roomId");
        requireIdentifier(deviceId, "deviceId");
        if (!canManageDeviceState(userId)) {
            return false;
        }
        SmartDevice device = findRoomDevice(roomId, deviceId);
        if (device == null) {
            return false;
        }
        device.setOnline(online);
        return true;
    }

    private boolean canManageDeviceState(String userId) {
        Role role = memberRoles.get(userId);
        return role == Role.Owner || role == Role.Admin;
    }

    private SmartDevice findRoomDevice(String roomId, String deviceId) {
        Room room = findRoomById(roomId);
        if (room == null) {
            return null;
        }
        return room.findDeviceById(deviceId);
    }

    private Room findRoomForDevice(String deviceId) {
        for (Floor floor : floors) {
            for (Room room : floor.getRooms()) {
                if (room.findDeviceById(deviceId) != null) {
                    return room;
                }
            }
        }
        return null;
    }

    // --- Device catalog/registration helpers ---

    /** Owner/Admin registration wrapper so the GUI cannot bypass role limits. */
    public boolean registerDeviceToRoom(String userId, String roomId, SmartDevice device) {
        requireIdentifier(userId, "userId");
        if (!canManageDeviceState(userId)) {
            return false;
        }
        return registerDeviceToRoom(roomId, device);
    }

    public boolean registerDeviceToRoom(String roomId, SmartDevice device) {
        requireIdentifier(roomId, "roomId");
        if (device == null) {
            throw new IllegalArgumentException("device is required");
        }
        Room room = findRoomById(roomId);
        if (room == null) {
            return false;
        }
        // Prevent the same physical device (same ID) from being registered twice.
        if (findDeviceById(device.getDeviceId()) != null) {
            return false;
        }
        return room.addDevice(device);
    }

    public String describeDeviceCatalogStatus() {
        StringBuilder text = new StringBuilder();
        for (Floor floor : floors) {
            for (Room room : floor.getRooms()) {
                for (SmartDevice device : room.getDevices()) {
                    text.append("Room: ").append(room.getRoom_name()).append(" | ")
                            .append(device).append(System.lineSeparator());
                }
            }
        }
        return text.toString();
    }

    // --- Groups, scenes and automation ---

    public boolean addGroup(DeviceGroup group) {
        if (group == null) {
            throw new IllegalArgumentException("group is required");
        }
        if (groupsById.containsKey(group.getGroupID())) {
            return false;
        }
        // Register nested groups too: the GUI and House.controlGroup can then target
        // a child group directly without losing the outer group's flattened actions.
        registerGroupTree(group);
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
        return true;
    }

    private void registerGroupTree(DeviceGroup group) {
        groupsById.put(group.getGroupID(), group);
        for (Controllable child : group.getChildren()) {
            if (child instanceof DeviceGroup) {
                registerGroupTree((DeviceGroup) child);
            }
        }
    }

    public DeviceGroup findGroupById(String groupId) {
        if (groupId == null) {
            return null;
        }
        return groupsById.get(groupId);
    }

    public boolean addScene(Scene scene) {
        if (scene == null) {
            throw new IllegalArgumentException("scene is required");
        }
        if (scenesById.containsKey(scene.getSceneId())) {
            return false;
        }
        scenesById.put(scene.getSceneId(), scene);
        return true;
    }

    public Scene findSceneById(String sceneId) {
        if (sceneId == null) {
            return null;
        }
        return scenesById.get(sceneId);
    }

    public boolean applyScene(String sceneId) {
        requireIdentifier(sceneId, "sceneId");
        Scene scene = findSceneById(sceneId);
        if (scene == null) {
            return false;
        }
        scene.apply();
        return true;
    }

    public Map<String, Scene> getScenesById() {
        return Collections.unmodifiableMap(scenesById);
    }

    public AutomationEngine getAutomationEngine() {
        return automationEngine;
    }

    public boolean raiseAlert(Alert alert) {
        return alertManager.raiseAlert(alert);
    }

    public AlertHistory getAlertHistory() {
        return alertManager.getHistory();
    }

    // --- Energy management (policies + simulation + reports) ---

    public List<SmartDevice> getAllDevices() {
        // One source of truth: the Composite tree (house -> floors/groups -> rooms -> devices).
        // A device can belong to both a room and a nested group, so de-duplicate by ID.
        List<SmartDevice> flattened = getAllDevicesFlattened();
        Map<String, SmartDevice> uniqueById = new LinkedHashMap<>();
        for (SmartDevice device : flattened) {
            uniqueById.putIfAbsent(device.getId(), device);
        }
        return Collections.unmodifiableList(new ArrayList<>(uniqueById.values()));
    }

    @Override
    public double getPowerWatts() {
        // Do not double-count devices that are in both a room and a custom group.
        double total = 0.0;
        for (SmartDevice device : getAllDevices()) {
            total += device.getCurrentPowerUsageWatts();
        }
        return total;
    }

    public EnergyPolicy getBaselinePolicy() {
        return baselinePolicy;
    }

    public EnergyPolicy getActivePolicy() {
        return activePolicy;
    }

    public void setActivePolicy(EnergyPolicy policy) {
        if (policy == null) {
            throw new IllegalArgumentException("policy is required");
        }
        this.activePolicy = policy;
    }

    // Real state change: this is the only energy method that modifies devices.
    public void applyEnergyPolicy(EnergyPolicy policy) {
        if (policy == null) {
            throw new IllegalArgumentException("policy is required");
        }
        for (SmartDevice device : getAllDevices()) {
            policy.apply(device);
        }
        this.activePolicy = policy;
    }

    public void applyActivePolicy() {
        if (activePolicy == null) {
            throw new IllegalStateException("No active policy selected.");
        }
        applyEnergyPolicy(activePolicy);
    }

    // Real live-state total: uses the device settings as they are right now.
    public double calculateTotalEnergyKwh(double hours) {
        if (!Double.isFinite(hours) || hours < 0) {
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
        if (!Double.isFinite(hours) || hours < 0) {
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
        if (!Double.isFinite(hours) || hours < 0) {
            throw new IllegalArgumentException("Hours cannot be negative.");
        }
        if (policies == null || policies.isEmpty()) {
            throw new IllegalArgumentException("Policies list is required.");
        }
        for (EnergyPolicy policy : policies) {
            if (policy == null) {
                throw new IllegalArgumentException("Policies list cannot contain null.");
            }
        }

        double baselineKwh = calculateTotalEnergyKwh(baselinePolicy, hours);
        List<EnergyReport> reports = new ArrayList<>();
        for (EnergyPolicy policy : policies) {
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

    public String describeEnergyReports() {
        if (energyReports.isEmpty()) {
            return "No energy reports available." + System.lineSeparator();
        }
        StringBuilder text = new StringBuilder();
        for (EnergyReport report : energyReports) {
            text.append(report).append(System.lineSeparator());
        }
        return text.toString();
    }

    public String describeHouse() {
        StringBuilder text = new StringBuilder(toString()).append(System.lineSeparator());
        text.append(describeFloors());
        text.append(describeMembers());
        return text.toString();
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