import Alert_Management.AlertSeverity;
import Automation_Management.AutomationRule;
import Automation_Management.Schedule;
import Automation_Management.Scene;
import Automation_Management.SetLightBrightnessCommand;
import Devices_Management.ControlResult;
import Devices_Management.DeviceFactory;
import Devices_Management.DeviceGroup;
import Devices_Management.LightDevice;
import Devices_Management.SensorDevice;
import Devices_Management.SmartDevice;
import Devices_Management.SmartPlugDevice;
import Devices_Management.ThermostatDevice;
import Devices_Management.Vendor;
import Devices_Management.Vendors.HueLightAdapter;
import Devices_Management.Vendors.NestThermostatAdapter;
import Energy_Management.AwayPolicy;
import Energy_Management.ComfortPolicy;
import Energy_Management.EcoPolicy;
import Energy_Management.EnergyReport;
import GUI.DemoData;
import Household_Services.HouseholdDirectory;
import User_Household.House;
import User_Household.User;

import java.time.LocalTime;
import java.util.Arrays;
import java.util.List;

/** Reduced assertion scenario: one realistic path covering all six PDF modules. */
public final class Main {
    private static final double EPSILON = 1e-6;
    private static int checksPassed;

    public static void main(String[] args) {
        title("BASIC SMART HOME: identity -> household -> automation -> energy");
        DemoData.Result demo = DemoData.build();
        House house = demo.getHouse();
        User owner = demo.getOwner();
        String ownerId = owner.getUser_id();
        String roomId = demo.getRoomId();
        User member = member(house, "member");
        User guest = member(house, "guest");
        LightDevice light = (LightDevice) house.findDeviceById(demo.getLightId());
        ThermostatDevice thermostat = (ThermostatDevice) house.findDeviceById(demo.getThermostatId());
        SmartPlugDevice plug = (SmartPlugDevice) house.findDeviceById(demo.getPlugId());
        SensorDevice sensor = demo.getSensor();

        title("1. UUID IDENTITY + ACCOUNTS");
        check("[UUID] owner id is a UUID string", isUuid(ownerId));
        check("[UUID] home id is a UUID string", isUuid(house.getHouseId()));
        check("[UUID] home found by UUID", owner.findHomeById(house.getHouseId()) == house);
        check("Password accepted and rejected", owner.checkPassword("demo123") && !owner.checkPassword("bad"));
        checkThrows("Blank user rejected", () -> new User("", "a@b.c", "pw"));
        pattern("[UUID] IdGenerator is the only UUID source");

        title("2. ROLES + GUEST UUID GRANTS");
        check("Owner / member / guest roles assigned", house.getRole(ownerId) == HouseholdDirectory.Role.Owner
                && house.getRole(member.getUser_id()) == HouseholdDirectory.Role.Member
                && house.getRole(guest.getUser_id()) == HouseholdDirectory.Role.Guest);
        check("Guest controls granted room+device",
                house.controlDevice(guest.getUser_id(), roomId, light.getId(), false).isOk());
        check("Guest denied ungranted device",
                !house.controlDevice(guest.getUser_id(), roomId, plug.getId(), true).isOk());
        check("Member controls device", house.controlDevice(member.getUser_id(), roomId, plug.getId(), true).isOk());
        check("Revoked grant is enforced", house.revokeGuestDevice(guest, light.getId())
                && !house.controlDevice(guest.getUser_id(), roomId, light.getId(), true).isOk());
        // The guest stays revoked so the Command section can prove denial.

        title("3. FACTORY + ADAPTER");
        DeviceFactory factory = new DeviceFactory();
        check("Four device families registered", factory.getSupportedTypes().size() == 4);
        SmartDevice hue = factory.create("LIGHT", Vendor.HUE, "Hue Bulb", 60.0);
        SmartDevice nest = factory.create("THERMOSTAT", Vendor.NEST, "Nest Thermostat", 2000.0);
        check("[Factory Method] registry creates family devices",
                hue instanceof HueLightAdapter && nest instanceof NestThermostatAdapter);
        check("[Adapter] Hue light responded to turnOn()", hue.turnOn() && hue.isStatus());
        check("[Adapter] Nest thermostat responded to turnOn()", nest.turnOn() && nest.isStatus());
        checkThrows("Unknown device type rejected",
                () -> factory.create("CAMERA", Vendor.GENERIC, "Camera", 1.0));

        title("4. COMPOSITE + CONTROLRESULT");
        check("Composite exposes four demo devices", house.getAllDevices().size() == 4);
        ControlResult roomResult = house.controlRoom(ownerId, roomId, false);
        check("[Composite] room action reached every device",
                roomResult.isOk() && roomResult.getFailedDeviceIds().isEmpty());
        ControlResult groupResult = house.controlGroup(ownerId, demo.getGroupId(), false);
        check("[Composite] nested group action succeeded", groupResult.isOk() && !plug.isStatus());
        check("[Composite] guest denied atomically",
                !house.controlGroup(guest.getUser_id(), demo.getGroupId(), true).isOk());
        SmartDevice offline = factory.create("PLUG", "Offline Plug", 5.0);
        offline.setOnline(false);
        DeviceGroup testGroup = new DeviceGroup("Offline Test");
        testGroup.add(offline);
        check("[Composite] failed UUID reported", testGroup.groupTurnOn().contains(offline.getId()));
        check("Room and device UUID lookups", house.findRoomById(roomId) != null
                && house.findDeviceById(light.getId()) == light);

        title("5. SCENE + COMMAND VIA DEVICECONTROLLER");
        Scene goodNight = house.findSceneById(demo.getGoodNightId());
        check("Scene found by UUID", goodNight != null && goodNight.getCommandCount() == 3);
        light.turnOn();
        plug.turnOn();
        check("[Command] Good Night scene applied", house.applyScene(goodNight.getId()));
        check("[Command] scene switched devices OFF", !light.isStatus() && !plug.isStatus());
        check("[Command] brightness routed through controller",
                house.setBrightness(ownerId, light.getId(), 45).isOk() && light.getBrightness() == 45);
        check("[Command] guest brightness denied",
                !house.setBrightness(guest.getUser_id(), light.getId(), 90).isOk());
        checkThrows("Command throws when denied",
                () -> new SetLightBrightnessCommand(house, guest.getUser_id(), light.getId(), 90).execute());

        title("6. OBSERVER + MATCHES(DOUBLE)");
        light.turnOn();
        check("Sensor accepts observer", house.observeSensor(sensor));
        check("Duplicate observer rejected", !house.observeSensor(sensor));
        house.automation().clearHistory();
        light.setBrightness(10);
        house.publishReading(sensor, 1.0);
        check("[Observer] reading triggered rule", light.getBrightness() == 100);
        check("[Observer] execution history recorded", house.getAutomationHistory().size() == 1);
        AutomationRule motionRule = house.getRules().get(0);
        check("[Observer] matches above threshold", motionRule.matches(2.0));
        check("[Observer] rejects below threshold", !motionRule.matches(0.1));
        motionRule.disable();
        check("Disabled rule never matches", !motionRule.matches(2.0));

        title("7. DAILY SCHEDULE");
        Schedule schedule = new Schedule(7, 30);
        check("[Schedule] due at 07:30", schedule.isDue(LocalTime.of(7, 30)));
        check("[Schedule] not due at 07:31", !schedule.isDue(LocalTime.of(7, 31)));
        plug.turnOff();
        house.checkSchedule(LocalTime.of(7, 30));
        check("[Schedule] rule fired once", plug.isStatus() && house.getAutomationHistory().size() == 2);
        plug.turnOff();
        house.checkSchedule(LocalTime.of(7, 30));
        check("[Schedule] duplicate firing prevented", !plug.isStatus());
        checkThrows("Invalid daily time rejected", () -> new Schedule(25, 0));
        pattern("[Observer] SensorDevice published a reading to AutomationEngine");

        title("8. ENERGY REPORT");
        light.turnOn();
        light.setBrightness(100);
        thermostat.turnOn();
        plug.turnOn();
        sensor.turnOn();
        house.applyEnergyPolicy(new ComfortPolicy());
        check("[Strategy] Comfort applied", light.getBrightness() == 100);
        house.applyEnergyPolicy(new EcoPolicy());
        check("[Strategy] Eco applied", light.getBrightness() == 60);
        double beforeCompare = house.getPowerWatts();
        List<EnergyReport> reports = house.compareEnergyPolicies(
                Arrays.asList(new ComfortPolicy(), new EcoPolicy(), new AwayPolicy()), 24.0);
        check("[Strategy] three daily reports", reports.size() == 3);
        check("[Strategy] Comfort is the baseline", close(reports.get(0).getSavingsKwh(), 0.0));
        check("[Strategy] Eco and Away save energy",
                reports.get(1).getSavingsKwh() > 0 && reports.get(2).getSavingsKwh() > 0);
        check("[Strategy] comparison is read-only", close(beforeCompare, house.getPowerWatts()));

        title("9. ALERT CHAIN");
        check("Severity levels ordered", AlertSeverity.INFO.getRank() < AlertSeverity.WARNING.getRank()
                && AlertSeverity.WARNING.getRank() < AlertSeverity.CRITICAL.getRank());
        String info = house.raiseAlert(AlertSeverity.INFO, "Motion detected");
        String warning = house.raiseAlert(AlertSeverity.WARNING, "Temperature high");
        String critical = house.raiseAlert(AlertSeverity.CRITICAL, "Power spike");
        check("[Chain] INFO logged", info.contains("Logged for monitoring"));
        check("[Chain] WARNING notified", warning.contains("Notified household members"));
        check("[Chain] CRITICAL escalated", critical.contains("Escalated to house owner"));
        check("Three distinct routes", !info.equals(warning) && !warning.equals(critical));
        pattern("[Chain] INFO -> WARNING -> CRITICAL handlers");

        title("RESULT");
        System.out.println("All " + checksPassed + " checks passed.");
    }

    private static User member(House house, String name) {
        for (User user : house.getMembers()) {
            if (name.equals(user.getUser_name())) {
                return user;
            }
        }
        throw new AssertionError("Missing demo member: " + name);
    }

    private static boolean isUuid(String value) {
        return value != null && value.matches("[0-9a-f]{8}(-[0-9a-f]{4}){3}-[0-9a-f]{12}");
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

    private static void checkThrows(String name, Runnable action) {
        checksPassed++;
        try {
            action.run();
            throw new AssertionError("FAILED: " + name);
        } catch (RuntimeException expected) {
            System.out.println("[PASS] " + name);
        }
    }

    private static void title(String text) {
        System.out.println();
        System.out.println("===== " + text + " =====");
    }

    private static void pattern(String label) {
        System.out.println(label);
    }
}
