package User_Household;

import Alert_Management.AlertManager;
import Alert_Management.AlertSeverity;
import Automation_Management.AutomationEngine;
import Automation_Management.AutomationRule;
import Automation_Management.Scene;
import Core_Contracts.DeviceController;
import Devices_Management.ControlResult;
import Devices_Management.DeviceGroup;
import Devices_Management.SensorDevice;
import Devices_Management.SmartDevice;
import Energy_Management.EnergyPolicy;
import Energy_Management.EnergyReport;
import Household_Services.DeviceDirectory;
import Household_Services.EnergyService;
import Household_Services.HouseholdDirectory;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Thin facade over five focused collaborators; implements the command contract.
 */
public class House extends DeviceGroup implements DeviceController {
    private final String address;
    private final HouseholdDirectory household;
    private final DeviceDirectory devices;
    private final AutomationEngine automation;
    private final EnergyService energy;
    private final AlertManager alerts = new AlertManager();

    // Collaborators only store this facade reference; all fields are assigned
    // first.
    @SuppressWarnings("this-escape")
    public House(String address, User owner) {
        super("House");
        if (address == null || address.equals("") || owner == null) {
            throw new IllegalArgumentException("address and owner are required");
        }
        this.address = address;
        household = new HouseholdDirectory(this, owner);
        devices = new DeviceDirectory(this, household);
        automation = new AutomationEngine();
        energy = new EnergyService(devices);
    }

    public HouseholdDirectory household() {
        return household;
    }

    public DeviceDirectory devices() {
        return devices;
    }

    public AutomationEngine automation() {
        return automation;
    }

    public EnergyService energy() {
        return energy;
    }

    public AlertManager alerts() {
        return alerts;
    }

    public String getHouseId() {
        return getId();
    }

    public String getAddress() {
        return address;
    }

    public User getOwner() {
        return household.getOwner();
    }

    public String describeHouse() {
        return toString() + System.lineSeparator() + devices.describeFloors() + household.describeMembers();
    }

    @Override
    public ControlResult controlDevice(String userId, String roomId, String deviceId, boolean turnOn) {
        return devices.controlDevice(userId, roomId, deviceId, turnOn);
    }

    @Override
    public ControlResult setBrightness(String userId, String deviceId, int brightness) {
        return devices.setBrightness(userId, deviceId, brightness);
    }

    @Override
    public ControlResult setTarget(String userId, String deviceId, double target) {
        return devices.setTarget(userId, deviceId, target);
    }

    public boolean addFloor(Floor floor) {
        return devices.addFloor(floor);
    }

    public boolean addFloor(String userId, Floor floor) {
        return household.canManageState(userId) && devices.addFloor(floor);
    }

    public boolean addRoom(String userId, String floorId, Room room) {
        return household.canManageState(userId) && devices.addRoom(floorId, room);
    }

    public boolean addGroup(DeviceGroup group) {
        return devices.addGroup(group);
    }

    public boolean registerDevice(String userId, String roomId, SmartDevice device) {
        return household.canManageState(userId) && devices.registerDevice(roomId, device);
    }

    public boolean setDeviceFault(String userId, String deviceId, boolean fault) {
        return devices.setFault(userId, deviceId, fault);
    }

    public boolean setDeviceOnline(String userId, String deviceId, boolean online) {
        return devices.setOnline(userId, deviceId, online);
    }

    public ControlResult controlRoom(String userId, String roomId, boolean turnOn) {
        return devices.controlRoom(userId, roomId, turnOn);
    }

    public ControlResult controlGroup(String userId, String groupId, boolean turnOn) {
        return devices.controlGroup(userId, groupId, turnOn);
    }

    public List<SmartDevice> getAllDevices() {
        return devices.getAllDevices();
    }

    public List<Floor> getFloors() {
        return devices.getFloors();
    }

    public List<DeviceGroup> getGroups() {
        return new ArrayList<>(devices.getGroupsById().values());
    }

    public List<Scene> getScenes() {
        return new ArrayList<>(automation.getScenesById().values());
    }

    public String findRoomIdForDevice(String deviceId) {
        Room room = devices.findRoomForDevice(deviceId);
        return room == null ? null : room.getRoom_id();
    }

    public Room findRoomById(String roomId) {
        return devices.findRoomById(roomId);
    }

    public SmartDevice findDeviceById(String deviceId) {
        return devices.findDeviceById(deviceId);
    }

    public DeviceGroup findGroupById(String groupId) {
        return devices.findGroupById(groupId);
    }

    public boolean addMember(User member, HouseholdDirectory.Role role) {
        return household.addMember(member, role);
    }

    public boolean changeRole(String actorId, String targetId, HouseholdDirectory.Role role) {
        return household.changeRole(actorId, targetId, role);
    }

    public User findMemberById(String userId) {
        return household.findMemberById(userId);
    }

    public List<User> getMembers() {
        return household.getMembers();
    }

    public HouseholdDirectory.Role getRole(String userId) {
        return household.getRole(userId);
    }

    public boolean grantGuestRoom(User guest, String roomId) {
        return household.grantRoom(guest, roomId);
    }

    public boolean revokeGuestRoom(User guest, String roomId) {
        return household.revokeRoom(guest, roomId);
    }

    public boolean grantGuestDevice(User guest, String deviceId) {
        return household.grantDevice(guest, deviceId);
    }

    public boolean revokeGuestDevice(User guest, String deviceId) {
        return household.revokeDevice(guest, deviceId);
    }

    public boolean addRule(AutomationRule rule) {
        return automation.registerRule(rule);
    }

    public boolean addScene(Scene scene) {
        return automation.addScene(scene);
    }

    public Scene findSceneById(String sceneId) {
        return automation.findSceneById(sceneId);
    }

    public boolean removeScene(String sceneId) {
        return automation.removeScene(sceneId);
    }

    public boolean applyScene(String sceneId) {
        return automation.applyScene(sceneId);
    }

    public boolean observeSensor(SensorDevice sensor) {
        return sensor.addObserver(automation);
    }

    public void publishReading(SensorDevice sensor, double reading) {
        sensor.updateReading(reading);
    }

    public void checkSchedule(LocalTime now) {
        automation.processSchedules(now);
    }

    public List<String> getAutomationHistory() {
        return automation.getHistory();
    }

    public List<AutomationRule> getRules() {
        return automation.getRules();
    }

    public void applyEnergyPolicy(EnergyPolicy policy) {
        energy.apply(policy);
    }

    public List<EnergyReport> compareEnergyPolicies(List<EnergyPolicy> policies, double hours) {
        return energy.compare(policies, hours);
    }

    public List<EnergyReport> getEnergyReports() {
        return energy.getReports();
    }

    public String raiseAlert(AlertSeverity severity, String message) {
        return alerts.raiseAlert(severity, message);
    }

    @Override
    public double getPowerWatts() {
        return devices.getPowerWatts();
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) {
            return true;
        }
        if (!(other instanceof House)) {
            return false;
        }
        return Objects.equals(getId(), ((House) other).getId());
    }

    @Override
    public int hashCode() {
        return Objects.hash(getId());
    }

    @Override
    public String toString() {
        return "House ID: " + getHouseId() + ", Address: " + address
                + ", Owner: " + (getOwner() == null ? "None" : getOwner());
    }
}
