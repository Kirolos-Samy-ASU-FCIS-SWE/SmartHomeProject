package GUI;

import Alert_Management.AlertSeverity;
import Automation_Management.AutomationRule;
import Automation_Management.Scene;
import Automation_Management.Schedule;
import Automation_Management.SetThermostatTargetCommand;
import Automation_Management.TurnDeviceOffCommand;
import Automation_Management.TurnDeviceOnCommand;
import Devices_Management.DeviceFactory;
import Devices_Management.DeviceGroup;
import Devices_Management.LightDevice;
import Devices_Management.SensorDevice;
import Devices_Management.SmartPlugDevice;
import Devices_Management.ThermostatDevice;
import Devices_Management.Vendor;
import Household_Services.HouseholdDirectory;
import User_Household.Floor;
import User_Household.House;
import User_Household.Room;
import User_Household.User;
import java.util.ArrayList;
import java.util.Arrays;

/** Builds the UUID-based demo household used by the dashboard and Main. */
public final class DemoData {
    private DemoData() {}

    public static Result build() {
        User owner = new User("owner", "owner@smarthome.demo", "demo123");
        House house = owner.createHome("12 Smart Street, Cairo");
        DeviceFactory factory = new DeviceFactory();
        LightDevice light = (LightDevice) factory.create("LIGHT", Vendor.HUE, "Living Room Light", 9.5);
        ThermostatDevice thermostat = (ThermostatDevice) factory.create(
                "THERMOSTAT", Vendor.NEST, "Main Thermostat", 2.0);
        SmartPlugDevice plug = (SmartPlugDevice) factory.create("PLUG", Vendor.GENERIC, "TV Plug", 120.0);
        SensorDevice sensor = (SensorDevice) factory.create("SENSOR", Vendor.GENERIC, "Motion Sensor", 0.5);
        thermostat.updateCurrentTemperature(30.0);
        light.turnOn();
        light.setBrightness(80);
        thermostat.turnOn();
        plug.turnOn();
        sensor.turnOn();

        Room living = new Room(Arrays.asList(light, thermostat, plug), "Living Room");
        Room hall = new Room(Arrays.asList(sensor), "Hall");
        house.addFloor(new Floor(Arrays.asList(living, hall), 0));

        User member = new User("member", "member@smarthome.demo", "pw");
        User guest = new User("guest", "guest@smarthome.demo", "pw");
        house.addMember(member, HouseholdDirectory.Role.Member);
        house.addMember(guest, HouseholdDirectory.Role.Guest);
        house.grantGuestRoom(guest, living.getRoom_id());
        house.grantGuestDevice(guest, light.getId());

        DeviceGroup lighting = new DeviceGroup("Lighting Group");
        lighting.add(light);
        DeviceGroup livingZone = new DeviceGroup("Living Zone");
        livingZone.add(lighting);
        livingZone.add(plug);
        house.devices().addGroup(livingZone);

        String userId = owner.getUser_id();
        String roomId = living.getRoom_id();
        Scene goodNight = new Scene("Good Night");
        goodNight.addCommand(new TurnDeviceOffCommand(house, userId, roomId, light.getId()));
        goodNight.addCommand(new TurnDeviceOffCommand(house, userId, roomId, plug.getId()));
        goodNight.addCommand(new SetThermostatTargetCommand(house, userId, thermostat.getId(), 22.0));
        house.addScene(goodNight);

        Scene away = new Scene("Away");
        away.addCommand(new TurnDeviceOffCommand(house, userId, roomId, light.getId()));
        away.addCommand(new TurnDeviceOffCommand(house, userId, roomId, plug.getId()));
        away.addCommand(new SetThermostatTargetCommand(house, userId, thermostat.getId(), 30.0));
        house.addScene(away);

        house.addRule(AutomationRule.forEvent("Brighten on motion",
                AutomationRule.Operator.GREATER_THAN, 0.5,
                new Automation_Management.SetLightBrightnessCommand(house, userId, light.getId(), 100)));
        house.addRule(AutomationRule.forEvent("Cool down on high temperature",
                AutomationRule.Operator.GREATER_THAN, 30.0,
                new TurnDeviceOffCommand(house, userId, roomId, plug.getId())));
        house.addRule(AutomationRule.forSchedule("Morning plug ON", new Schedule(7, 30),
                new TurnDeviceOnCommand(house, userId, roomId, plug.getId())));
        house.raiseAlert(AlertSeverity.INFO, "Demo household loaded");

        return new Result(owner, house, sensor, roomId, light.getId(), plug.getId(), thermostat.getId(),
                livingZone.getId(), lighting.getId(), goodNight.getId(), away.getId());
    }

    public static final class Result {
        private final User owner;
        private final House house;
        private final SensorDevice sensor;
        private final String roomId;
        private final String lightId;
        private final String plugId;
        private final String thermostatId;
        private final String groupId;
        private final String childGroupId;
        private final String goodNightId;
        private final String awayId;

        Result(User owner, House house, SensorDevice sensor, String roomId, String lightId,
               String plugId, String thermostatId, String groupId, String childGroupId,
               String goodNightId, String awayId) {
            this.owner = owner;
            this.house = house;
            this.sensor = sensor;
            this.roomId = roomId;
            this.lightId = lightId;
            this.plugId = plugId;
            this.thermostatId = thermostatId;
            this.groupId = groupId;
            this.childGroupId = childGroupId;
            this.goodNightId = goodNightId;
            this.awayId = awayId;
        }

        public User getOwner() { return owner; }
        public House getHouse() { return house; }
        public SensorDevice getSensor() { return sensor; }
        public String getRoomId() { return roomId; }
        public String getLightId() { return lightId; }
        public String getPlugId() { return plugId; }
        public String getThermostatId() { return thermostatId; }
        public String getGroupId() { return groupId; }
        public String getChildGroupId() { return childGroupId; }
        public String getGoodNightId() { return goodNightId; }
        public String getAwayId() { return awayId; }

        public ArrayList<String> memberIds() {
            ArrayList<String> ids = new ArrayList<>();
            for (User member : house.getMembers()) { ids.add(member.getUser_id()); }
            return ids;
        }
    }
}
