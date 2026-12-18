package User_Household;

import Alert_Management.Alert;
import Core_Contracts.DeviceController;
import Devices_Management.DeviceGroup;
import Energy_Management.EnergyPolicy;
import Household_Services.AutomationService;
import Household_Services.DeviceDirectory;
import Household_Services.EnergyService;
import Household_Services.HouseholdDirectory;
import Household_Services.SceneCatalog;

import java.io.Serializable;
import java.util.List;
import java.util.Objects;

/**
 * Thin household facade. It holds the Composite root and five focused services;
 * callers use the service accessors for detailed work. No domain class prints.
 */
// The owner back-reference passed to services is intentional: all final fields are
// initialized before those constructors run, and the services only store the reference.
@SuppressWarnings("this-escape")
public class House extends DeviceGroup implements DeviceController, Serializable {
    private static final long serialVersionUID = 1L;

    // PDF requires owner/member/guest. Admin is an optional extra.
    public enum Role { Owner, Admin, Member, Guest }

    private final HouseholdDirectory household;
    private final DeviceDirectory devices;
    private final SceneCatalog scenes;
    private final AutomationService automation;
    private final EnergyService energy;

    public House(String address, User owner) {
        super("House");
        household = new HouseholdDirectory(this, address, owner);
        devices = new DeviceDirectory(this, household);
        household.setDeviceDirectory(devices);
        scenes = new SceneCatalog();
        automation = new AutomationService();
        energy = new EnergyService(this);
    }

    /** Convenience constructor when floors are known up front. */
    public House(String address, User owner, List<Floor> floors) {
        this(address, owner);
        if (floors != null) {
            for (Floor floor : floors) {
                devices.addFloor(floor);
            }
        }
    }

    public HouseholdDirectory household() {
        return household;
    }

    public DeviceDirectory devices() {
        return devices;
    }

    public SceneCatalog scenes() {
        return scenes;
    }

    public AutomationService automation() {
        return automation;
    }

    public EnergyService energy() {
        return energy;
    }

    // --- DeviceController contract: thin delegation, no duplicated policy logic ---

    @Override
    public boolean controlDevice(String userId, String roomId, String deviceId, boolean turnOn) {
        return devices.controlDevice(userId, roomId, deviceId, turnOn);
    }

    @Override
    public boolean setLightBrightness(String userId, String roomId, String deviceId, int brightness) {
        return devices.setLightBrightness(userId, roomId, deviceId, brightness);
    }

    @Override
    public boolean setThermostatTarget(String userId, String roomId, String deviceId,
                                       double targetTemperature) {
        return devices.setThermostatTarget(userId, roomId, deviceId, targetTemperature);
    }

    @Override
    public void applyEnergyPolicy(EnergyPolicy policy) {
        energy.applyEnergyPolicy(policy);
    }

    @Override
    public boolean raiseAlert(Alert alert) {
        return automation.raiseAlert(alert);
    }

    @Override
    public double getPowerWatts() {
        // De-duplicate devices that are in both a room and a custom group.
        return devices.getPowerWatts();
    }

    // --- Identity conveniences used by login/home selection and headings ---

    public String getHouse_id() {
        return household.getHouseId();
    }

    public User getOwner() {
        return household.getOwner();
    }

    public String getAddress() {
        return household.getAddress();
    }

    public String describeHouse() {
        return toString() + System.lineSeparator()
                + devices.describeFloors() + household.describeMembers();
    }

    // Identity is based on house_id, so duplicate homes cannot be added to a user.
    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof House)) {
            return false;
        }
        return Objects.equals(household.getHouseId(), ((House) o).household.getHouseId());
    }

    @Override
    public int hashCode() {
        return Objects.hash(household.getHouseId());
    }

    @Override
    public String toString() {
        User owner = household.getOwner();
        String ownerInfo = owner == null ? "None" : owner.toString();
        return "House ID: " + household.getHouseId()
                + ", Address: " + household.getAddress()
                + ", Owner: [" + ownerInfo + "]";
    }
}
