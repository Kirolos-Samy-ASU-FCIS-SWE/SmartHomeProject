import Alert_Management.Alert;
import Alert_Management.AlertRecord;
import Alert_Management.AlertSeverity;
import Automation_Management.ApplyEnergyPolicyCommand;
import Automation_Management.AutomationEngine;
import Automation_Management.AutomationRule;
import Automation_Management.ConditionOperator;
import Automation_Management.RaiseAlertCommand;
import Automation_Management.Schedule;
import Automation_Management.Scene;
import Automation_Management.SetLightBrightnessCommand;
import Automation_Management.SetThermostatTargetCommand;
import Automation_Management.TurnDeviceOffCommand;
import Automation_Management.TurnDeviceOnCommand;
import Devices_Management.DeviceFactory;
import Devices_Management.DeviceGroup;
import Devices_Management.ControlResult;
import Devices_Management.Creators.DeviceCreator;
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
import GUI.DemoData;
import Persistence_Management.PersistenceManager;
import User_Household.Floor;
import User_Household.House;
import User_Household.Room;
import User_Household.User;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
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
        System.out.print(vendor.describeCatalog());

        // 3. Floors, rooms, composite tree
        printTitle("3. FLOORS / ROOMS / COMPOSITE TREE");
        thermostat.updateCurrentTemperature(32.0); // realistic cooling gap
        Room livingRoom = new Room(Arrays.asList(light, thermostat, plug), "LivingRoom");
        Room hall = new Room(Arrays.asList(sensor), "Hall");
        Floor floor = new Floor(Arrays.asList(livingRoom, hall), 0);
        house.devices().addFloor(floor);

        check("House flattens to 4 devices", house.devices().getAllDevices().size() == 4);
        check("Device list is read-only", isUnmodifiable(house.devices().getAllDevices()));
        check("Find device by id", house.devices().findDeviceById(light.getId()) == light);
        check("Find room by id", house.devices().findRoomById(livingRoom.getRoom_id()) == livingRoom);
        System.out.print(house.describeHouse());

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

        Room standaloneRoom = new Room("Standalone Fault Room");
        SmartDevice roomOfflinePlug = new SmartPlugDevice("Room Offline Plug", false, 5.0);
        check("Room add works", standaloneRoom.addDevice(roomOfflinePlug));
        check("Room duplicate rejected", !standaloneRoom.addDevice(roomOfflinePlug));
        List<SmartDevice> roomFailures = standaloneRoom.turnOnAllDevices();
        check("Room reports failed device", roomFailures.size() == 1 && roomFailures.get(0) == roomOfflinePlug);
        check("Room remove works", standaloneRoom.removeDevice(roomOfflinePlug));
        check("Room remove missing device fails", !standaloneRoom.removeDevice(roomOfflinePlug));

        check("House records device fault with permission",
                house.devices().reportDeviceFault(owner.getUser_id(), livingRoom.getRoom_id(), plug.getId(), "demo fault"));
        check("Reported fault visible", plug.isHasFault());
        check("House clears device fault",
                house.devices().clearDeviceFault(owner.getUser_id(), livingRoom.getRoom_id(), plug.getId()));
        check("Fault cleared through House", !plug.isHasFault());
        check("House simulates offline device",
                house.devices().setDeviceOnline(owner.getUser_id(), livingRoom.getRoom_id(), plug.getId(), false)
                        && !plug.isOnlineBoolean());
        check("House restores online device",
                house.devices().setDeviceOnline(owner.getUser_id(), livingRoom.getRoom_id(), plug.getId(), true)
                        && plug.isOnlineBoolean());

        // 5. Roles and guest permissions
        printTitle("5. ROLES + GUEST PERMISSIONS");
        User member = new User("Member", "member@gmail.com", "pw");
        User guest = new User("Guest", "guest@gmail.com", "pw");
        house.household().addMember(member, House.Role.Member);
        house.household().addMember(guest, House.Role.Guest);

        check("Owner role kept", house.household().getRole(owner.getUser_id()) == House.Role.Owner);
        check("Member role assigned", house.household().getRole(member.getUser_id()) == House.Role.Member);

        house.household().grantGuestRoomAccess(guest, livingRoom.getRoom_id());
        house.household().grantGuestDeviceAccess(guest, light.getId());
        check("Guest room allowed", house.household().canControlRoom(guest.getUser_id(), livingRoom.getRoom_id()));
        check("Guest device allowed",
                house.household().canControlDevice(guest.getUser_id(), livingRoom.getRoom_id(), light.getId()));
        check("Guest denied other room", !house.household().canControlRoom(guest.getUser_id(), hall.getRoom_id()));
        check("Member allowed", house.household().canControlDevice(member.getUser_id(), livingRoom.getRoom_id(), light.getId()));

        check("Temporary hall grant works", house.household().grantGuestRoomAccess(guest, hall.getRoom_id()));
        check("Room/device mismatch denied",
                !house.setLightBrightness(guest.getUser_id(), hall.getRoom_id(), light.getId(), 50));
        check("Temporary hall grant revoked", house.household().revokeGuestRoomAccess(guest, hall.getRoom_id()));

        check("Guest can turn device OFF",
                house.controlDevice(guest.getUser_id(), livingRoom.getRoom_id(), light.getId(), false)
                        && !light.isStatus());
        check("Guest can turn device ON",
                house.controlDevice(guest.getUser_id(), livingRoom.getRoom_id(), light.getId(), true)
                        && light.isStatus());
        checkThrowsIllegalState("Guest brightness command on ungranted device denied",
                () -> new SetLightBrightnessCommand(
                        house, guest.getUser_id(), livingRoom.getRoom_id(), plug.getId(), 100).execute());
        checkThrowsIllegalState("Guest ON command on ungranted device denied",
                () -> new TurnDeviceOnCommand(
                        house, guest.getUser_id(), livingRoom.getRoom_id(), plug.getId()).execute());

        house.household().changeMemberRole(owner.getUser_id(), member.getUser_id(), House.Role.Admin);
        check("Role change works", house.household().getRole(member.getUser_id()) == House.Role.Admin);
        house.household().removeMember(member);
        check("Member removed", house.household().getRole(member.getUser_id()) == null);

        checkThrows("Null guest rejected", () -> house.household().grantGuestRoomAccess(null, livingRoom.getRoom_id()));
        checkThrows("Blank guest room id rejected", () -> house.household().grantGuestRoomAccess(guest, " "));
        check("Revoking an ungranted room fails", !house.household().revokeGuestRoomAccess(guest, hall.getRoom_id()));

        User successor = new User("Successor", "successor@gmail.com", "pw");
        check("Successor added", house.household().addMember(successor, House.Role.Member));
        check("Owner transfer works", house.household().transferOwnership(owner.getUser_id(), successor.getUser_id()));
        check("Previous owner became Admin", house.household().getRole(owner.getUser_id()) == House.Role.Admin);
        check("New owner assigned", house.getOwner() == successor
                && house.household().getRole(successor.getUser_id()) == House.Role.Owner);
        check("Non-owner cannot transfer", !house.household().transferOwnership(owner.getUser_id(), successor.getUser_id()));
        check("Role change to Owner transfers ownership",
                house.household().changeMemberRole(successor.getUser_id(), owner.getUser_id(), House.Role.Owner));
        check("Original owner restored", house.getOwner() == owner
                && house.household().getRole(owner.getUser_id()) == House.Role.Owner);

        // 6. Scenes, schedules, Observer and Command integration
        printTitle("6. SCENES / SCHEDULES / AUTOMATION");
        Scene goodNight = new Scene("Good Night");
        check("Scene command added", goodNight.addCommand("living-light-off",
                new TurnDeviceOffCommand(house, owner.getUser_id(), livingRoom.getRoom_id(), light.getId())));
        check("Duplicate scene command rejected", !goodNight.addCommand("living-light-off",
                new TurnDeviceOffCommand(house, owner.getUser_id(), livingRoom.getRoom_id(), light.getId())));
        goodNight.addCommand("tv-plug-off",
                new TurnDeviceOffCommand(house, owner.getUser_id(), livingRoom.getRoom_id(), plug.getId()));
        goodNight.addCommand("thermostat-night", new SetThermostatTargetCommand(
                house, owner.getUser_id(), livingRoom.getRoom_id(), thermostat.getId(), 22.0));

        check("Scene registered", house.scenes().addScene(goodNight));
        check("Duplicate scene rejected", !house.scenes().addScene(goodNight));
        check("Scene found by id", house.scenes().findSceneById(goodNight.getSceneId()) == goodNight);
        check("Scene applied", house.scenes().applyScene(goodNight.getSceneId()));
        check("Scene turned light OFF", !light.isStatus());
        check("Scene turned plug OFF", !plug.isStatus());
        check("Scene set thermostat target", close(thermostat.getTargetTemperature(), 22.0));

        Schedule morning = new Schedule("30 7 * * *", "Africa/Cairo");
        check("Schedule description", "Every day at 07:30 (Africa/Cairo)".equals(morning.getDescription()));
        long dueTime = ZonedDateTime.of(2026, 12, 17, 7, 30, 0, 0, ZoneId.of("Africa/Cairo"))
                .toInstant().toEpochMilli();
        check("Schedule is due at 07:30", morning.isDue(dueTime));
        check("Schedule not due one minute later", !morning.isDue(dueTime + 60_000));
        checkThrows("Bad schedule rejected", () -> new Schedule("bad", "Africa/Cairo"));
        checkThrows("Invalid timezone rejected", () -> new Schedule("30 7 * * *", "Mars/Olympus"));

        Schedule every15 = Schedule.every(15, ZoneId.of("UTC"));
        check("Interval schedule description", "Every 15 minutes (UTC)".equals(every15.getDescription()));
        check("Interval schedule is due on its boundary", every15.isDue(900_000L));
        check("Interval schedule not due off-boundary", !every15.isDue(900_001L));
        Schedule once = Schedule.once(Instant.ofEpochMilli(dueTime), ZoneId.of("Africa/Cairo"));
        check("One-time schedule is due once", once.isDue(dueTime) && !once.isDue(dueTime + 1));
        checkThrows("Zero interval rejected", () -> Schedule.every(0, ZoneId.of("UTC")));
        checkThrows("Null one-time instant rejected", () -> Schedule.once(null, ZoneId.of("UTC")));

        AutomationEngine engine = house.automation().getAutomationEngine();
        check("Sensor accepts Observer", sensor.addObserver(engine));
        check("Duplicate Observer rejected", !sensor.addObserver(engine));
        check("Null Observer rejected", !sensor.addObserver(null));

        AutomationRule motionRule = AutomationRule.forEvent(
                "R-MOTION",
                "Motion raises brightness",
                ConditionOperator.GREATER_THAN,
                0.5,
                new SetLightBrightnessCommand(
                        house, owner.getUser_id(), livingRoom.getRoom_id(), light.getId(), 100));
        check("Event rule registered", engine.registerRule(motionRule));
        check("Duplicate rule rejected", !engine.registerRule(motionRule));
        check("Null rule rejected", !engine.registerRule(null));

        restoreNormalState(light, thermostat, plug, sensor);
        light.setBrightness(30);
        sensor.updateReading(1.0);
        check("Observer event triggered rule", light.getBrightness() == 100);
        check("History records event trigger", engine.getExecutionHistory().size() == 1
                && engine.getExecutionHistory().get(0).contains("Motion raises brightness"));
        check("History list is read-only", isUnmodifiable(engine.getExecutionHistory()));

        motionRule.disable();
        light.setBrightness(30);
        sensor.updateReading(1.0);
        check("Disabled rule does not trigger", light.getBrightness() == 30);
        motionRule.enable();
        light.setBrightness(30);
        sensor.updateReading(1.0);
        check("Re-enabled rule triggers again", light.getBrightness() == 100);
        motionRule.disable(); // keep later monitoring deterministic

        new ApplyEnergyPolicyCommand(house, new ComfortPolicy()).execute();
        check("Energy Command applied", "Comfort".equals(house.energy().getActivePolicy().getName())
                && light.getBrightness() == 100);

        AutomationRule scheduleRule = AutomationRule.forSchedule(
                "R-SCHEDULE",
                "Morning plug ON",
                morning,
                new TurnDeviceOnCommand(house, owner.getUser_id(), livingRoom.getRoom_id(), plug.getId()));
        check("Schedule rule registered", engine.registerRule(scheduleRule));
        plug.turnOff();
        engine.processSchedules(dueTime);
        check("Schedule rule executed command", plug.isStatus());
        check("History records schedule trigger", engine.getExecutionHistory().size() == 3
                && engine.getExecutionHistory().get(2).contains("Morning plug ON"));

        plug.turnOff();
        engine.processSchedules(dueTime + 60_000);
        check("Schedule rule ignored at wrong time", !plug.isStatus());
        check("Schedule rule history unchanged", engine.getExecutionHistory().size() == 3);

        restoreNormalState(light, thermostat, plug, sensor);

        // 6A. Alerts and Chain of Responsibility
        printTitle("6A. ALERTS / CHAIN OF RESPONSIBILITY");
        check("Alert severity is ordered",
                AlertSeverity.INFO.getRank() < AlertSeverity.WARNING.getRank()
                        && AlertSeverity.WARNING.getRank() < AlertSeverity.CRITICAL.getRank());
        Alert infoAlert = new Alert(AlertSeverity.INFO, sensor.getId(), sensor.getName(),
                "MOTION", 1.0, "Motion detected");
        Alert warningAlert = new Alert(AlertSeverity.WARNING, thermostat.getId(), thermostat.getName(),
                "TEMPERATURE", 31.5, "Temperature above comfort range");
        Alert criticalAlert = new Alert(AlertSeverity.CRITICAL, plug.getId(), plug.getName(),
                "POWER", 950.0, "Power spike detected");

        check("INFO alert routed", house.automation().raiseAlert(infoAlert));
        check("WARNING alert routed", house.automation().raiseAlert(warningAlert));
        check("CRITICAL alert routed", house.automation().raiseAlert(criticalAlert));
        check("Three alert records stored", house.automation().getAlertHistory().size() == 3);
        AlertRecord firstRecord = house.automation().getAlertHistory().getRecords().get(0);
        check("INFO handled by InfoAlertHandler", "InfoAlertHandler".equals(firstRecord.getHandlerName()));
        check("WARNING handled by WarningAlertHandler",
                "WarningAlertHandler".equals(house.automation().getAlertHistory().getRecords().get(1).getHandlerName()));
        check("CRITICAL escalated by CriticalAlertHandler",
                "Escalated to house owner".equals(house.automation().getAlertHistory().getRecords().get(2).getAction()));
        check("Alert history is read-only", isUnmodifiable(house.automation().getAlertHistory().getRecords()));
        checkThrows("Non-finite alert value rejected",
                () -> new Alert(AlertSeverity.INFO, "s", "Sensor", "READING",
                        Double.NaN, "Bad reading"));

        RaiseAlertCommand alertCommand = new RaiseAlertCommand(
                house, new Alert(AlertSeverity.WARNING, light.getId(), light.getName(),
                "LIGHT", 100.0, "Brightness at maximum"));
        alertCommand.execute();
        check("Alert command routed through chain", house.automation().getAlertHistory().size() == 4);
        check("Alert command describes its action", alertCommand.getDescription().contains("WARNING"));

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
        checkClose("Live house total", house.energy().calculateTotalEnergyKwh(HOURS_PER_DAY), 3.11568);

        // 9. Real policy application
        printTitle("9. REAL POLICY APPLICATION");
        testPolicy(house, light, thermostat, plug, sensor, new ComfortPolicy(), 100, 25.0, 3.15792);
        testPolicy(house, light, thermostat, plug, sensor, new EcoPolicy(), 60, 28.0, 3.05664);
        testPolicy(house, light, thermostat, plug, sensor, new AwayPolicy(), -1, 30.0, 0.03312);

        restoreNormalState(light, thermostat, plug, sensor);
        house.energy().setActivePolicy(new EcoPolicy());
        house.energy().applyActivePolicy();
        check("Active policy applied", light.getBrightness() == 60);
        check("Active policy name", "Eco".equals(house.energy().getActivePolicy().getName()));
        checkClose("Active policy live total", house.energy().calculateTotalEnergyKwh(HOURS_PER_DAY), 3.05664);

        // 10. Baseline + read-only comparison
        printTitle("10. INDEPENDENT BASELINE + READ-ONLY COMPARISON");
        restoreNormalState(light, thermostat, plug, sensor);
        EnergyPolicy baseline = house.energy().getBaselinePolicy();
        check("Baseline name", "Normal Baseline".equals(baseline.getName()));
        checkClose("Baseline 24h total", house.energy().calculateTotalEnergyKwh(baseline, HOURS_PER_DAY), 3.15792);
        checkClose("Baseline light estimate", baseline.estimateKwh(light, HOURS_PER_DAY), 0.228);
        checkClose("Baseline thermostat estimate", baseline.estimateKwh(thermostat, HOURS_PER_DAY), 0.03792);

        List<EnergyPolicy> strategies = Arrays.asList(new ComfortPolicy(), new EcoPolicy(), new AwayPolicy());
        String stateBeforeComparison = stateSignature(house);
        EnergyPolicy activeBeforeComparison = house.energy().getActivePolicy();

        List<EnergyReport> reports = house.energy().compareEnergyPolicies(strategies, HOURS_PER_DAY);

        check("Comparison did not change devices", stateBeforeComparison.equals(stateSignature(house)));
        check("Comparison did not change active policy", activeBeforeComparison == house.energy().getActivePolicy());
        check("Three reports created", reports.size() == 3);
        checkClose("Comfort savings", reports.get(0).getSavingsKwh(), 0.0);
        checkClose("Eco savings", reports.get(1).getSavingsKwh(), 0.10128);
        checkClose("Away savings", reports.get(2).getSavingsKwh(), 3.1248);
        check("Reports stored on house", house.energy().getEnergyReports().size() == 3);
        System.out.print(house.energy().describeEnergyReports());

        // 11. Factory / Adapter / Composite smoke test
        printTitle("11. FACTORY + ADAPTER + COMPOSITE");
        DeviceFactory factory = new DeviceFactory();
        DeviceCreator hueCreator = factory.getCreator("LIGHT", "HUE");
        check("Factory Method creator found", hueCreator != null);
        check("Factory Method creates adapter", hueCreator.create("Direct Hue Bulb", 60.0) instanceof LightDevice);
        SmartDevice hueLight = factory.createDevice("LIGHT", "HUE", "Hue Bulb", 60.0);
        SmartDevice nestThermostat = factory.createDevice("THERMOSTAT", "NEST", "Nest Thermostat", 2000.0);
        SmartDevice genericPlug = factory.createDevice("PLUG", "GENERIC", "Factory Plug", 10.0);
        SmartDevice factorySensor = factory.createDevice("SENSOR", "GENERIC", "Factory Sensor", 0.5);
        check("Factory created Hue light", "Hue Bulb".equals(hueLight.getName()));
        check("Factory created Nest thermostat", "Nest Thermostat".equals(nestThermostat.getName()));
        check("Factory created generic plug", genericPlug instanceof SmartPlugDevice);
        check("Factory created generic sensor", factorySensor instanceof SensorDevice);
        check("Factory exposes supported combinations", factory.getSupportedCombinations().contains("LIGHT/HUE"));
        checkThrows("Unsupported factory combo rejected",
                () -> factory.createDevice("PLUG", "HUE", "Unsupported", 10.0));
        checkThrows("Null factory creator rejected", () -> factory.registerCreator("X", "Y", null));

        check("Adapter light turns ON", hueLight.turnOn() && hueLight.isStatus());
        check("Adapter thermostat turns ON", nestThermostat.turnOn() && nestThermostat.isStatus());

        // Adapter + Energy integration: factory-created adapters must react to policies.
        check("Adapter is LightDevice", hueLight instanceof LightDevice);
        check("Adapter is ThermostatDevice", nestThermostat instanceof ThermostatDevice);
        LightDevice adapterLight = (LightDevice) hueLight;
        ThermostatDevice adapterThermostat = (ThermostatDevice) nestThermostat;
        adapterThermostat.updateCurrentTemperature(32.0);

        new EcoPolicy().apply(hueLight);
        new EcoPolicy().apply(nestThermostat);
        check("Eco policy sets adapter light brightness", adapterLight.getBrightness() == 60);
        check("Eco policy sets adapter thermostat target", close(adapterThermostat.getTargetTemperature(), 28.0));
        check("Adapter light energy uses brightness", close(adapterLight.calculateEnergyKwh(HOURS_PER_DAY), 0.864));

        new AwayPolicy().apply(hueLight);
        new AwayPolicy().apply(nestThermostat);
        check("Away policy turns adapter light OFF", !hueLight.isStatus());
        check("Away policy sets adapter thermostat away target", close(adapterThermostat.getTargetTemperature(), 30.0));

        DeviceGroup patternGroup = new DeviceGroup("Pattern Demo Group");
        check("Composite added adapter devices", patternGroup.add(hueLight) && patternGroup.add(nestThermostat));
        check("Composite flatten works", patternGroup.getAllDevicesFlattened().size() == 2);
        check("Composite power reflects adapter states", close(patternGroup.getPowerWatts(), 880.0));

        // Numeric validation hardening (NaN/Infinity must not pass).
        checkThrows("NaN hours rejected (device)", () -> hueLight.calculateEnergyKwh(Double.NaN));
        checkThrows("Infinite hours rejected (house)", () -> house.energy().calculateTotalEnergyKwh(Double.POSITIVE_INFINITY));
        checkThrows("NaN hours rejected (policy compare)", () -> house.energy().compareEnergyPolicies(Arrays.asList(new EcoPolicy()), Double.NaN));
        checkThrows("NaN power rejected", () -> new SmartPlugDevice("Bad", true, Double.NaN));

        printTitle("12. PERSISTENCE ROUND TRIP");
        Path persistenceFile = Path.of(System.getProperty("java.io.tmpdir"),
                "smarthome-main-serialization.ser");
        try {
            Files.deleteIfExists(persistenceFile);
            check("Users saved", PersistenceManager.saveUsers(List.of(owner), persistenceFile));
            List<User> loadedUsers = PersistenceManager.loadUsers(persistenceFile);
            check("One user loaded", loadedUsers.size() == 1);
            User loadedOwner = loadedUsers.get(0);
            check("Loaded username preserved", "Kiro123".equals(loadedOwner.getUser_name()));
            check("Loaded password hash verifies", loadedOwner.checkPassword("123"));
            check("Password never exposed", "********".equals(loadedOwner.getPassword()));
            check("Loaded homes preserved", loadedOwner.getHomes().size() == 1);
            House loadedHouse = loadedOwner.getHomes().get(0);
            check("Loaded house points back to loaded owner",
                    loadedHouse.getOwner().equals(loadedOwner));
            check("Loaded device graph preserved", loadedHouse.devices().getAllDevices().size() == 4);
            check("Loaded alert history preserved", loadedHouse.automation().getAlertHistory().size() == 4);
            check("Loaded scenes preserved", loadedHouse.scenes().getScenesById().size() == 1);
        } catch (Exception e) {
            throw new AssertionError("FAILED: persistence round trip - " + e.getMessage(), e);
        } finally {
            try {
                Files.deleteIfExists(persistenceFile);
            } catch (Exception ignored) {
                // Temporary test file cleanup is best-effort.
            }
        }

        printTitle("13. GUI DEMO DATA SMOKE TEST");
        DemoData.Result guiDemo = DemoData.build();
        House guiHouse = guiDemo.getHouse();
        check("GUI demo has four devices", guiHouse.devices().getAllDevices().size() == 4);
        check("GUI demo has three members", guiHouse.household().getMembers().size() == 3);
        check("GUI demo scene has three commands", guiDemo.getScene().getCommandCount() == 3);
        check("GUI demo has three automation rules", guiHouse.automation().getAutomationEngine().getRules().size() == 3);
        check("GUI demo starts with an alert", guiHouse.automation().getAlertHistory().size() == 1);

        LightDevice guiLight = null;
        for (SmartDevice device : guiHouse.devices().getAllDevices()) {
            if ("Living Room Light".equals(device.getName()) && device instanceof LightDevice) {
                guiLight = (LightDevice) device;
                break;
            }
        }
        check("GUI demo light found", guiLight != null);
        guiLight.setBrightness(30);
        guiDemo.getSensor().updateReading(1.0);
        check("GUI demo observer/rule works", guiLight.getBrightness() == 100);

        printTitle("14. GUI WORKFLOWS: SCENES, NESTED GROUPS AND READINGS");
        User guiOwner = guiDemo.getOwner();
        Room guiLivingRoom = guiHouse.devices().getFloors().get(0).getRooms().get(0);
        SmartPlugDevice guiPlug = null;
        ThermostatDevice guiThermostat = null;
        for (SmartDevice device : guiHouse.devices().getAllDevices()) {
            if (device instanceof SmartPlugDevice && "TV Plug".equals(device.getName())) {
                guiPlug = (SmartPlugDevice) device;
            } else if (device instanceof ThermostatDevice && "Main Thermostat".equals(device.getName())) {
                guiThermostat = (ThermostatDevice) device;
            }
        }
        check("GUI demo plug found", guiPlug != null);
        check("GUI demo thermostat found", guiThermostat != null);

        // The device table's Reading/Temp column is backed by these live domain values.
        guiThermostat.updateCurrentTemperature(29.5);
        guiDemo.getSensor().updateReading(0.75);
        check("Thermostat live temperature available", close(guiThermostat.getCurrentTemperature(), 29.5));
        check("Sensor live reading available", close(guiDemo.getSensor().getCurrentReading(), 0.75));
        check("Sensor unit available", "Boolean".equals(guiDemo.getSensor().getUnit()));

        // Both DemoData scenes are real Command invokers with distinct targets.
        Scene guiAway = guiDemo.getAwayScene();
        Scene guiGoodNight = guiDemo.getGoodNightScene();
        check("GUI demo has two distinct scenes",
                guiHouse.scenes().getScenesById().size() == 2 && guiAway != null && guiGoodNight != null
                        && !guiAway.getSceneId().equals(guiGoodNight.getSceneId()));
        check("Away scene has three commands", guiAway.getCommandCount() == 3);
        check("Away scene applied", guiHouse.scenes().applyScene(guiAway.getSceneId()));
        check("Away scene turns devices OFF", !guiLight.isStatus() && !guiPlug.isStatus());
        check("Away scene thermostat target", close(guiThermostat.getTargetTemperature(), 30.0));
        check("Good Night scene applied", guiHouse.scenes().applyScene(guiGoodNight.getSceneId()));
        check("Good Night scene thermostat target", close(guiThermostat.getTargetTemperature(), 22.0));

        // Nested Composite group: a child group plus a device, exposed by the overview tab.
        DeviceGroup livingZone = null;
        DeviceGroup lightingGroup = null;
        for (DeviceGroup group : guiHouse.devices().getGroupsById().values()) {
            if ("Living Zone".equals(group.getName())) {
                livingZone = group;
            }
            if ("Lighting Group".equals(group.getName())) {
                lightingGroup = group;
            }
        }
        check("Nested groups registered", livingZone != null && lightingGroup != null);
        check("Nested group flattens without duplicate devices",
                livingZone.getAllDevicesFlattened().size() == 2);
        double groupWatts = guiLight.getCurrentPowerUsageWatts() + guiPlug.getCurrentPowerUsageWatts();
        check("Nested group power equals its leaf devices", close(livingZone.getPowerWatts(), groupWatts));

        ControlResult groupOff = guiHouse.devices().controlGroup(guiOwner.getUser_id(), livingZone.getGroupID(), false);
        check("Owner can turn nested group OFF", groupOff.isAllowed() && groupOff.isFullySuccessful());
        check("Nested group OFF reached both leaves", !guiLight.isStatus() && !guiPlug.isStatus());

        ControlResult childOn = guiHouse.devices().controlGroup(guiOwner.getUser_id(), lightingGroup.getGroupID(), true);
        check("Owner can turn child group ON", childOn.isAllowed() && childOn.isFullySuccessful());
        check("Child group affects only its own device", guiLight.isStatus() && !guiPlug.isStatus());

        User guiGuest = null;
        for (User candidate : guiHouse.household().getMembers()) {
            if (guiHouse.household().getRole(candidate.getUser_id()) == House.Role.Guest) {
                guiGuest = candidate;
                break;
            }
        }
        check("Guest account available for sign-in", guiGuest != null && guiGuest.checkPassword("pw"));
        ControlResult guestGroupAttempt = guiHouse.devices().controlGroup(
                guiGuest.getUser_id(), livingZone.getGroupID(), true);
        check("Guest denied on nested group atomically",
                !guestGroupAttempt.isAllowed() && guiLight.isStatus() && !guiPlug.isStatus());

        // The Devices tab registers devices through the factory and House permission wrapper.
        SmartDevice ownerAdded = new DeviceFactory().createDevice("PLUG", "GENERIC", "Owner Added Plug", 5.0);
        check("Owner registers a device in a room",
                guiHouse.devices().registerDeviceToRoom(guiOwner.getUser_id(), guiLivingRoom.getRoom_id(), ownerAdded));
        check("Registered device visible in house", guiHouse.devices().findDeviceById(ownerAdded.getId()) == ownerAdded);
        SmartDevice guestAdded = new DeviceFactory().createDevice("PLUG", "GENERIC", "Guest Added Plug", 5.0);
        check("Guest cannot register a device",
                !guiHouse.devices().registerDeviceToRoom(guiGuest.getUser_id(), guiLivingRoom.getRoom_id(), guestAdded));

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

        check(policy.getName() + " became active", house.energy().getActivePolicy() == policy);
        if (expectedBrightness < 0) {
            check(policy.getName() + " turned light OFF", !light.isStatus());
            check(policy.getName() + " turned plug OFF", !plug.isStatus());
        } else {
            check(policy.getName() + " light brightness", light.getBrightness() == expectedBrightness);
        }
        checkClose(policy.getName() + " thermostat target", thermostat.getTargetTemperature(), expectedTarget);
        checkClose(policy.getName() + " live total", house.energy().calculateTotalEnergyKwh(HOURS_PER_DAY), expectedTotalKwh);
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
        for (SmartDevice device : house.devices().getAllDevices()) {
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

    private static void checkThrowsIllegalState(String name, Runnable action) {
        checksPassed++;
        try {
            action.run();
            throw new AssertionError("FAILED: " + name + " (expected IllegalStateException)");
        } catch (IllegalStateException expected) {
            System.out.println("[PASS] " + name);
        }
    }

    private static void printTitle(String title) {
        System.out.println();
        System.out.println("===== " + title + " =====");
    }
}
