import Devices_Management.*;

public class Main {
    public static void main(String[] args) {
        House h1 = new House("My House","24 El Tabahk street");
        Floor f1 = new Floor("h1 Floor 1");
        Room room1 = new Room("h1 f1 Room 1");
        Room room2 = new Room("h1 f1 Room 2");
        SmartDevice bulb = new LightDevice("Light Bulb",1.4,100,"#FFFFFF");
        SmartDevice sensor = new SensorDevice("Heat Sensor",1.5,SensorType.HEAT);


        room1.addDevice(bulb);
        room1.addDevice(sensor);
        f1.addRoom(room1);
        f1.addRoom(room2);
        h1.addFloor(f1);

        System.out.println(h1.toString());
        System.out.println(room1.toString());
        System.out.println(f1.toString());
        System.out.println(bulb.toString());
    }
}
