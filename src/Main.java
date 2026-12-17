import Devices_Management.DeviceFactory;
import Devices_Management.DeviceGroup;
import Devices_Management.LightDevice;
import Devices_Management.SensorDevice;
import Devices_Management.SensorType;
import Devices_Management.SmartDevice;
import Devices_Management.SmartPlugDevice;
import Devices_Management.ThermostatDevice;
import Devices_Management.Vendor;
import Energy_Management.AwayPolicy;
import Energy_Management.ComfortPolicy;
import Energy_Management.EcoPolicy;
import Energy_Management.EnergyPolicy;
import Energy_Management.EnergyReport;
import User_Household.Floor;
import User_Household.House;
import User_Household.Room;
import User_Household.User;

import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.Arrays;
import java.util.List;

/**
 * Deep console test following one realistic user path.
 * It uses assertions, so any broken behavior fails immediately.
 */
public class Main {
    private static final double HOURS_PER_DAY = 24.0;
    private static final double EPSILON = 1e-6;
    private static int checksPassed = 0;

    public static void main(String[] args) {
        printTitle("USER PATH TEST: account -> household -> automation -> energy -> reports");

        // 1. Account + household
        User owner = new User("Kiro123", "kiro@gmail.com", "123");
        check("Correct password accepted", owner.checkPassword("123"));
        check("Wrong password rejected", !owner.checkPassword("wrong"));
        checkThrows("Blank password rejected", () -> new User("x", "x@x.com", " "));

        House house = owner.createHome("24 el tabakh street");
        check("Home attached to owner", owner.getHomes().size() == 1);
        check("Home lookup by id", owner.findHomeById(house.getHouse_id()) == house);
        checkThrows("Blank address rejected", () -> owner.createHome(" "));
        printTitle("1. ACCOUNT + HOUSEHOLD");
        System.out.println(owner);
        System.out.println(house);

        // 2. Vendor catalog + validation
        printTitle("2. DEVICE CATALOG + VALIDATION");
        Vendor vendor = new Vendor("EnergyDemoVendor");
        LightDevice light = vendor.createLightDevice("Living Room Light", true, 9.5, 80, "#FFFFFF");
        ThermostatDevice thermostat = vendor.createThermostatDevice("Main Thermostat", true, 2.0, 24.0);
        SmartPlugDevice plug = vendor.createSmartPlugDevice("TV Plug", true, 120.0);
        SensorDevice sensor = vendor.createSensorDevice("Hall Motion Sensor", true, 0.5, SensorType.Motion);

        check("Vendor catalog has 4 devices", vendor.getSmartDevices().size() == 4);
        check("Duplicate registration rejected", !vendor.addSmartDevice(light));
        checkThrows("Negative power rejected", () -> vendor.createLightDevice("Bad", true, -1, 50, "#FFFFFF"));
        checkThrows("Brightness 150 rejected", () -> vendor.createLightDevice("Bad", true, 1, 150, "#FFFFFF"));
        checkThrows("Bad color hex rejected", () -> vendor.createLightDevice("Bad", true, 1, 50, "white"));
        checkThrows("Target 40 rejected", () -> vendor.createThermostatDevice("Bad", true, 1, 40));
        checkThrows("Null sensor type rejected", () -> vendor.createSensorDevice("Bad", true, 1, null));

        SmartPlugDevice temporaryPlug = vendor.createSmartPlugDevice("Temporary Plug", true, 10.0);
        String temporaryId = temporaryPlug.getId();
        check("Existing device removed", vendor.removeSmartDevice(temporaryId));
        check("Missing device removal rejected", !vendor.removeSmartDevice(temporaryId));
        check("Catalog restored to 4", vendor.getSmartDevices().size() == 4);
        vendor.displayCatalog();

        // 3. Floors, rooms, composite tree
        printTitle("3. FLOORS / ROOMS / COMPOSITE TREE");
        thermostat.updateCurrentTemperature(32.0); // realistic cooling gap
        Room livingRoom = new Room(Arrays.asList(light, thermostat, plug), "LivingRoom");
        Room hall = new Room(Arrays.asList(sensor), "Hall");
        Floor floor = new Floor(Arrays.asList(livingRoom, hall), 0);
        house.addFloor(floor);

        check("House flattens to 4 devices", house.getAllDevices().size() == 4);
        check("Device list is read-only", isUnmodifiable(house.getAllDevices()));
        check("Find device by id", house.findDeviceById(light.getId()) == light);
        check("Find room by id", house.findRoomById(livingRoom.getRoom_id()) == livingRoom);
        house.displayHouse();

        // 4. Status, faults, group actions
        printTitle("4. DEVICE STATUS / FAULTS / GROUP ACTIONS");
        check("Devices start OFF", !light.isStatus() && !plug.isStatus());
        check("Turn ON works", light.turnOn() && light.isStatus());
        check("Turn OFF works", light.turnOff() && !light.isStatus());
        light.turnOn();

        SmartDevice spare = vendor.createSmartPlugDevice("Fault Test Plug", true, 5.0);
        spare.turnOn();
        spare.reportFault("overheat");
        check("Fault stops device", !spare.isStatus() && spare.isHasFault());
        check("Faulted device cannot turn ON", !spare.turnOn());
        spare.clearFault();
        check("Fault cleared", !spare.isHasFault() && spare.isOnlineBoolean());
        vendor.removeSmartDevice(spare.getId());

        DeviceGroup actionGroup = new DeviceGroup("Group Action Test");
        LightDevice offlineLight = new LightDevice("Offline Light", false, 9.5, 100, "#FFFFFF");
        SmartDevice onlinePlug = new SmartPlugDevice("Online Plug", true, 10.0);
        check("Group add works", actionGroup.add(offlineLight) && actionGroup.add(onlinePlug));
        check("Self-add rejected", !actionGroup.add(actionGroup));
        check("Duplicate group member rejected", !actionGroup.add(offlineLight));

        List<SmartDevice> failedOn = actionGroup.groupTurnOn();
        check("Offline device reported on group ON", failedOn.size() == 1 && failedOn.get(0) == offlineLight);
        check("Online device turned ON", onlinePlug.isStatus());

        List<SmartDevice> failedOff = actionGroup.groupTurnOff();
        check("Offline device reported on group OFF", failedOff.size() == 1);
        check("Online device turned OFF", !onlinePlug.isStatus());

        // 5. Roles and guest permissions
        printTitle("5. ROLES + GUEST PERMISSIONS");
        User member = new User("Member", "member@gmail.com", "pw");
        User guest = new User("Guest", "guest@gmail.com", "pw");
        house.addMember(member, House.Role.Member);
        house.addMember(guest, House.Role.Guest);

        check("Owner role kept", house.getRole(owner.getUser_id()) == House.Role.Owner);
        check("Member role assigned", house.getRole(member.getUser_id()) == House.Role.Member);

        house.grantGuestRoomAccess(guest, livingRoom.getRoom_id());
        house.grantGuestDeviceAccess(guest, light.getId());
        check("Guest room allowed", house.canControlRoom(guest.getUser_id(), livingRoom.getRoom_id()));
        check("Guest device allowed",
                house.canControlDevice(guest.getUser_id(), livingRoom.getRoom_id(), light.getId()));
        check("Guest denied other room", !house.canControlRoom(guest.getUser_id(), hall.getRoom_id()));
        check("Member allowed", house.canControlDevice(member.getUser_id(), livingRoom.getRoom_id(), light.getId()));

        check("Guest can turn device OFF",
                house.controlDevice(guest.getUser_id(), livingRoom.getRoom_id(), light.getId(), false)
                        && !light.isStatus());
        check("Guest can turn device ON",
                house.controlDevice(guest.getUser_id(), livingRoom.getRoom_id(), light.getId(), true)
                        && light.isStatus());

        house.changeMemberRole(owner.getUser_id(), member.getUser_id(), House.Role.Admin);
        check("Role change works", house.getRole(member.getUser_id()) == House.Role.Admin);
        house.removeMember(member);
        check("Member removed", house.getRole(member.getUser_id()) == null);


        // 7. Monitoring readings, then restore normal state
        printTitle("7. MONITORING + LIVE READINGS");
        restoreNormalState(light, thermostat, plug, sensor);
        sensor.updateReading(1.0);
        check("Sensor reading stored", close(sensor.getCurrentReading(), 1.0));
        check("Sensor unit derived from type", "Boolean".equals(sensor.getUnit()));
        check("Thermostat current reading", close(thermostat.getCurrentTemperature(), 32.0));
        check("Light live watts", close(light.getCurrentPowerUsageWatts(), 7.6));
        check("Negative hours rejected", throwsIllegalArgument(() -> light.calculateEnergyKwh(-1)));

        // 8. Direct device energy
        printTitle("8. DIRECT 24H DEVICE ENERGY");
        checkClose("Light 24h kWh", light.calculateEnergyKwh(HOURS_PER_DAY), 0.1824);
        checkClose("Thermostat 24h kWh", thermostat.calculateEnergyKwh(HOURS_PER_DAY), 0.04128);
        checkClose("Plug 24h kWh", plug.calculateEnergyKwh(HOURS_PER_DAY), 2.88);
        checkClose("Sensor 24h kWh", sensor.calculateEnergyKwh(HOURS_PER_DAY), 0.012);
        checkClose("Live house total", house.calculateTotalEnergyKwh(HOURS_PER_DAY), 3.11568);

        // 9. Real policy application
        printTitle("9. REAL POLICY APPLICATION");
        testPolicy(house, light, thermostat, plug, sensor, new ComfortPolicy(), 100, 25.0, 3.15792);
        testPolicy(house, light, thermostat, plug, sensor, new EcoPolicy(), 60, 28.0, 3.05664);
        testPolicy(house, light, thermostat, plug, sensor, new AwayPolicy(), -1, 30.0, 0.03312);

        restoreNormalState(light, thermostat, plug, sensor);
        house.setActivePolicy(new EcoPolicy());
        house.applyActivePolicy();
        check("Active policy applied", light.getBrightness() == 60);
        check("Active policy name", "Eco".equals(house.getActivePolicy().getName()));
        checkClose("Active policy live total", house.calculateTotalEnergyKwh(HOURS_PER_DAY), 3.05664);

        // 10. Baseline + read-only comparison
        printTitle("10. INDEPENDENT BASELINE + READ-ONLY COMPARISON");
        restoreNormalState(light, thermostat, plug, sensor);
        EnergyPolicy baseline = house.getBaselinePolicy();
        check("Baseline name", "Normal Baseline".equals(baseline.getName()));
        checkClose("Baseline 24h total", house.calculateTotalEnergyKwh(baseline, HOURS_PER_DAY), 3.15792);
        checkClose("Baseline light estimate", baseline.estimateKwh(light, HOURS_PER_DAY), 0.228);
        checkClose("Baseline thermostat estimate", baseline.estimateKwh(thermostat, HOURS_PER_DAY), 0.03792);

        List<EnergyPolicy> strategies = Arrays.asList(new ComfortPolicy(), new EcoPolicy(), new AwayPolicy());
        String stateBeforeComparison = stateSignature(house);
        EnergyPolicy activeBeforeComparison = house.getActivePolicy();

        List<EnergyReport> reports = house.compareEnergyPolicies(strategies, HOURS_PER_DAY);

        check("Comparison did not change devices", stateBeforeComparison.equals(stateSignature(house)));
        check("Comparison did not change active policy", activeBeforeComparison == house.getActivePolicy());
        check("Three reports created", reports.size() == 3);
        checkClose("Comfort savings", reports.get(0).getSavingsKwh(), 0.0);
        checkClose("Eco savings", reports.get(1).getSavingsKwh(), 0.10128);
        checkClose("Away savings", reports.get(2).getSavingsKwh(), 3.1248);
        check("Reports stored on house", house.getEnergyReports().size() == 3);
        house.displayEnergyReports();

        // 11. Factory / Adapter / Composite smoke test
        printTitle("11. FACTORY + ADAPTER + COMPOSITE");
        DeviceFactory factory = new DeviceFactory();
        SmartDevice hueLight = factory.createDevice("LIGHT", "HUE", "Hue Bulb", 60.0);
        SmartDevice nestThermostat = factory.createDevice("THERMOSTAT", "NEST", "Nest Thermostat", 2000.0);
        check("Factory created Hue light", "Hue Bulb".equals(hueLight.getName()));
        check("Factory created Nest thermostat", "Nest Thermostat".equals(nestThermostat.getName()));
        checkThrows("Unsupported factory combo rejected",
                () -> factory.createDevice("PLUG", "HUE", "Unsupported", 10.0));

        check("Adapter light turns ON", hueLight.turnOn() && hueLight.isStatus());
        check("Adapter thermostat turns ON", nestThermostat.turnOn() && nestThermostat.isStatus());

        DeviceGroup patternGroup = new DeviceGroup("Pattern Demo Group");
        check("Composite added adapter devices", patternGroup.add(hueLight) && patternGroup.add(nestThermostat));
        check("Composite total power", close(patternGroup.getPowerWatts(), 2060.0));
        check("Composite flatten works", patternGroup.getAllDevicesFlattened().size() == 2);

        printTitle("RESULT");
        System.out.println("All " + checksPassed + " checks passed.");
    }

    private static void testPolicy(House house,
                                   LightDevice light,
                                   ThermostatDevice thermostat,
                                   SmartPlugDevice plug,
                                   SensorDevice sensor,
                                   EnergyPolicy policy,
                                   int expectedBrightness,
                                   double expectedTarget,
                                   double expectedTotalKwh) {
        restoreNormalState(light, thermostat, plug, sensor);
        house.applyEnergyPolicy(policy);

        check(policy.getName() + " became active", house.getActivePolicy() == policy);
        if (expectedBrightness < 0) {
            check(policy.getName() + " turned light OFF", !light.isStatus());
            check(policy.getName() + " turned plug OFF", !plug.isStatus());
        } else {
            check(policy.getName() + " light brightness", light.getBrightness() == expectedBrightness);
        }
        checkClose(policy.getName() + " thermostat target", thermostat.getTargetTemperature(), expectedTarget);
        checkClose(policy.getName() + " live total", house.calculateTotalEnergyKwh(HOURS_PER_DAY), expectedTotalKwh);
    }

    private static void restoreNormalState(LightDevice light,
                                           ThermostatDevice thermostat,
                                           SmartPlugDevice plug,
                                           SensorDevice sensor) {
        light.turnOn();
        light.setBrightness(80);
        thermostat.turnOn();
        thermostat.setTargetTemperature(24.0);
        plug.turnOn();
        sensor.turnOn();
    }

    private static String stateSignature(House house) {
        StringBuilder signature = new StringBuilder();
        for (SmartDevice device : house.getAllDevices()) {
            signature.append(device.getId())
                    .append(':').append(device.isStatus())
                    .append(':').append(device.getCurrentPowerUsageWatts());
            if (device instanceof LightDevice) {
                signature.append(':').append(((LightDevice) device).getBrightness());
            }
            if (device instanceof ThermostatDevice) {
                signature.append(':').append(((ThermostatDevice) device).getTargetTemperature());
            }
            signature.append('|');
        }
        return signature.toString();
    }

    private static boolean isUnmodifiable(List<?> list) {
        try {
            list.clear();
            return false;
        } catch (UnsupportedOperationException expected) {
            return true;
        }
    }

    private static boolean throwsIllegalArgument(Runnable action) {
        try {
            action.run();
            return false;
        } catch (IllegalArgumentException expected) {
            return true;
        }
    }

    private static boolean close(double actual, double expected) {
        return Math.abs(actual - expected) <= EPSILON;
    }

    private static void check(String name, boolean condition) {
        checksPassed++;
        if (!condition) {
            throw new AssertionError("FAILED: " + name);
        }
        System.out.println("[PASS] " + name);
    }

    private static void checkClose(String name, double actual, double expected) {
        check(name + " (" + String.format("%.5f", actual) + " kWh)", close(actual, expected));
    }

    private static void checkThrows(String name, Runnable action) {
        checksPassed++;
        try {
            action.run();
            throw new AssertionError("FAILED: " + name + " (expected IllegalArgumentException)");
        } catch (IllegalArgumentException expected) {
            System.out.println("[PASS] " + name);
        }
    }

    private static void printTitle(String title) {
        System.out.println();
        System.out.println("===== " + title + " =====");
    }
}
