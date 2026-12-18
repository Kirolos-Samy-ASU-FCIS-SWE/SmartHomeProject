package GUI;

import Alert_Management.Alert;
import Alert_Management.AlertSeverity;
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
import Devices_Management.DeviceGroup;
import Devices_Management.LightDevice;
import Devices_Management.SensorDevice;
import Devices_Management.SensorType;
import Devices_Management.SmartPlugDevice;
import Devices_Management.ThermostatDevice;
import Devices_Management.Vendor;
import User_Household.Floor;
import User_Household.House;
import User_Household.Room;
import User_Household.User;

import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.Arrays;

/**
 * Builds the simulated smart home used by the GUI.
 * It is deliberately separate from domain classes so the app can start with
 * realistic data without putting demo setup inside the business model.
 */
public final class DemoData {
    private DemoData() {
    }

    public static Result build() {
        User owner = new User("owner", "owner@smarthome.demo", "demo123");
        House house = owner.createHome("12 Smart Street, Cairo");

        Vendor vendor = new Vendor("DemoVendor");
        LightDevice light = vendor.createLightDevice("Living Room Light", true, 9.5, 80, "#FFFFFF");
        ThermostatDevice thermostat = vendor.createThermostatDevice("Main Thermostat", true, 2.0, 24.0);
        SmartPlugDevice plug = vendor.createSmartPlugDevice("TV Plug", true, 120.0);
        SensorDevice motionSensor = vendor.createSensorDevice("Motion Sensor", true, 0.5, SensorType.Motion);

        Room livingRoom = new Room(Arrays.asList(light, thermostat, plug), "Living Room");
        Room hall = new Room(Arrays.asList(motionSensor), "Hall");
        Floor floor = new Floor(Arrays.asList(livingRoom, hall), 0);
        house.devices().addFloor(floor);

        User member = new User("member", "member@smarthome.demo", "pw");
        User guest = new User("guest", "guest@smarthome.demo", "pw");
        house.household().addMember(member, House.Role.Member);
        house.household().addMember(guest, House.Role.Guest);
        house.household().grantGuestRoomAccess(guest, livingRoom.getRoom_id());
        house.household().grantGuestDeviceAccess(guest, light.getId());

        // Nested Composite group: lighting is a child of the living-zone group.
        // The same devices also belong to rooms, so House.getAllDevices() de-duplicates by ID.
        DeviceGroup lighting = new DeviceGroup("Lighting Group");
        lighting.addDevice(light);
        DeviceGroup livingZone = new DeviceGroup("Living Zone");
        livingZone.addGroup(lighting);
        livingZone.addDevice(plug);
        house.devices().addGroup(livingZone);

        Scene goodNight = new Scene("Good Night");
        goodNight.addCommand("light-off",
                new TurnDeviceOffCommand(house, owner.getUser_id(), livingRoom.getRoom_id(), light.getId()));
        goodNight.addCommand("plug-off",
                new TurnDeviceOffCommand(house, owner.getUser_id(), livingRoom.getRoom_id(), plug.getId()));
        goodNight.addCommand("thermostat-night",
                new SetThermostatTargetCommand(house, owner.getUser_id(), livingRoom.getRoom_id(),
                        thermostat.getId(), 22.0));
        house.scenes().addScene(goodNight);

        Scene away = new Scene("Away");
        away.addCommand("away-light-off",
                new TurnDeviceOffCommand(house, owner.getUser_id(), livingRoom.getRoom_id(), light.getId()));
        away.addCommand("away-plug-off",
                new TurnDeviceOffCommand(house, owner.getUser_id(), livingRoom.getRoom_id(), plug.getId()));
        away.addCommand("away-thermostat",
                new SetThermostatTargetCommand(house, owner.getUser_id(), livingRoom.getRoom_id(),
                        thermostat.getId(), 30.0));
        house.scenes().addScene(away);

        AutomationEngine engine = house.automation().getAutomationEngine();
        motionSensor.addObserver(engine);
        engine.registerRule(AutomationRule.forEvent(
                "DEMO-MOTION",
                "Brighten on motion",
                ConditionOperator.GREATER_THAN,
                0.5,
                new SetLightBrightnessCommand(house, owner.getUser_id(), livingRoom.getRoom_id(),
                        light.getId(), 100)));
        engine.registerRule(AutomationRule.forEvent(
                "DEMO-HIGH-TEMP",
                "Alert on high temperature",
                ConditionOperator.GREATER_THAN,
                30.0,
                new RaiseAlertCommand(house,
                        new Alert(AlertSeverity.WARNING, thermostat.getId(), thermostat.getName(),
                                "TEMPERATURE", 31.0, "Temperature exceeded 30C"))));

        long demoDueMillis = ZonedDateTime
                .of(2026, 12, 18, 7, 30, 0, 0, ZoneId.of("Africa/Cairo"))
                .toInstant().toEpochMilli();
        Schedule morning = Schedule.daily(7, 30, ZoneId.of("Africa/Cairo"));
        engine.registerRule(AutomationRule.forSchedule(
                "DEMO-MORNING",
                "Morning plug ON",
                morning,
                new TurnDeviceOnCommand(house, owner.getUser_id(), livingRoom.getRoom_id(), plug.getId())));

        house.automation().raiseAlert(new Alert(AlertSeverity.INFO, motionSensor.getId(), motionSensor.getName(),
                "SYSTEM", null, "Demo household loaded"));

        return new Result(owner, house, motionSensor, goodNight, away, demoDueMillis);
    }

    public static final class Result {
        private final User owner;
        private final House house;
        private final SensorDevice sensor;
        private final Scene goodNightScene;
        private final Scene awayScene;
        private final long demoDueMillis;

        public Result(User owner, House house, SensorDevice sensor, Scene goodNightScene, long demoDueMillis) {
            this(owner, house, sensor, goodNightScene, null, demoDueMillis);
        }

        public Result(User owner, House house, SensorDevice sensor, Scene goodNightScene,
                      Scene awayScene, long demoDueMillis) {
            this.owner = owner;
            this.house = house;
            this.sensor = sensor;
            this.goodNightScene = goodNightScene;
            this.awayScene = awayScene;
            this.demoDueMillis = demoDueMillis;
        }

        public User getOwner() {
            return owner;
        }

        public House getHouse() {
            return house;
        }

        public SensorDevice getSensor() {
            return sensor;
        }

        /** Kept for the original Good Night smoke test. */
        public Scene getScene() {
            return goodNightScene;
        }

        public Scene getGoodNightScene() {
            return goodNightScene;
        }

        public Scene getAwayScene() {
            return awayScene;
        }

        public long getDemoDueMillis() {
            return demoDueMillis;
        }
    }
}
