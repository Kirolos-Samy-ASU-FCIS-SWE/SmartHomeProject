import Devices_Management.Controllable;
import Devices_Management.DeviceGroup;
import Devices_Management.SmartDevice;

public class Room extends DeviceGroup {
    public Room(String groupName) {
        super(groupName);
    }

    public void addDevice(SmartDevice device) {
        add(device);
    }

    public void removeDevice(SmartDevice device) {
        remove(device);
    }


    public void displayDevices() {
        for (Controllable device : getChildren()) {
            System.out.println(device.toString());
        }
    }

}
