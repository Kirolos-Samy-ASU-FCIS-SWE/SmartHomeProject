package Devices_Vendor;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public class Vendor {
    private String vendorID;
    private String vendorName;
    private List<SmartDevice> smartDevices;

    public Vendor(String vendorName, List<SmartDevice> smartDevices) {
        this.vendorID = UUID.randomUUID().toString();
        this.vendorName = vendorName;
        // Defensive copy so the vendor owns its own mutable list
        this.smartDevices = (smartDevices == null) ? new ArrayList<>() : new ArrayList<>(smartDevices);
    }

    public Vendor(String vendorName) {
        this.vendorID = UUID.randomUUID().toString();
        this.vendorName = vendorName;
        this.smartDevices = new ArrayList<>();
    }

    public SmartDevice addSmartDevice(SmartDevice newSmartDevice) {
        if (newSmartDevice == null) {
            System.out.println("Cannot add a null device.");
            return null;
        }
        for (SmartDevice smartDevice : smartDevices) {
            if (smartDevice.getDeviceId().equals(newSmartDevice.getDeviceId())) {
                System.out.println("SmartDevice already exists");
                return smartDevice;
            }
        }
        smartDevices.add(newSmartDevice);
        System.out.println("Added SmartDevice " + newSmartDevice.getDeviceName());
        return newSmartDevice;
    }

    public void removeSmartDevice(String deviceId) {
        if (deviceId == null) {
            System.out.println("Device id is missing.");
            return;
        }
        boolean removed = smartDevices.removeIf(d -> d.getDeviceId().equals(deviceId));
        System.out.println(removed ? "SmartDevice removed from the vendor" : "SmartDevice doesn't exist");
    }

    public void displaySmartDevices() {
        for (SmartDevice smartDevice : smartDevices) {
            System.out.println(smartDevice);
        }
    }

    public String getVendorID() {
        return vendorID;
    }

    public String getVendorName() {
        return vendorName;
    }

    @Override
    public String toString() {
        return "Vendor ID: " + vendorID + ", Name: " + vendorName + ", Devices: " + smartDevices.size();
    }
}
