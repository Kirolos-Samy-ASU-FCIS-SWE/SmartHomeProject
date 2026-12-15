import Devices_Vendor.LightDevice;
import Devices_Vendor.SensorDevice;
import Devices_Vendor.SensorType;
import Devices_Vendor.SmartDevice;
import Devices_Vendor.ThermostatDevice;

import java.util.Arrays;

public class Main {
    public static void main(String[] args) {
        // 1. Create a user and a house
        User kiro = new User("123", "kiro@gmail.com", "Kiro123");
        House house = kiro.createHome("24 el tabakh street");

        // 2. Create concrete smart devices (SmartDevice is abstract now, so we use the device types)
        SmartDevice livingRoomLight = new LightDevice("Living Room Light", true, 9.5, 80, "#FFFFFF");
        SmartDevice thermostat = new ThermostatDevice("Main Thermostat", true, 2.0, 24.0);
        SmartDevice motionSensor = new SensorDevice("Hall Motion Sensor", true, 0.5, SensorType.MOTION);

        // 3. Create rooms and add devices
        Room livingRoom = new Room(Arrays.asList(livingRoomLight, thermostat), "LivingRoom");
        Room bathRoom = new Room(Arrays.asList(motionSensor), "BathRoom");

        // 4. Build the floor and attach it to the house
        Floor floor = new Floor(Arrays.asList(livingRoom, bathRoom), 0);
        house.addFloor(floor);

        // 5. Print the full house structure
        house.displayHouse();
    }
}
