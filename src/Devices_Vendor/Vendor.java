package Devices_Vendor;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.UUID;

public class Vendor {
    private final String vendorID;
    private final String vendorName;
    private final List<SmartDevice> smartDevices;

    public Vendor(String vendorName) {
        if (vendorName == null || vendorName.isBlank()) {
            throw new IllegalArgumentException("vendorName is required");
        }
        this.vendorID = UUID.randomUUID().toString();
        this.vendorName = vendorName;
        this.smartDevices = new ArrayList<>();
    }

    public Vendor(String vendorName, List<SmartDevice> smartDevices) {
        this(vendorName);
        if (smartDevices != null) {
            for (SmartDevice device : smartDevices) {
                addSmartDevice(device); // reuse validation + vendor stamping
            }
        }
    }

    // Vendor-specific registration/creation methods (simulated devices).
    public LightDevice createLightDevice(String name, boolean isOnline, double watts, int brightness, String colorHex) {
        LightDevice device = new LightDevice(name, isOnline, watts, brightness, colorHex);
        device.setVendorName(this.vendorName);
        smartDevices.add(device);
        System.out.println("Registered light device: " + device.getDeviceName());
        return device;
    }

    public ThermostatDevice createThermostatDevice(String name, boolean isOnline, double watts, double targetTemp) {
        ThermostatDevice device = new ThermostatDevice(name, isOnline, watts, targetTemp);
        device.setVendorName(this.vendorName);
        smartDevices.add(device);
        System.out.println("Registered thermostat device: " + device.getDeviceName());
        return device;
    }

    public SmartPlugDevice createSmartPlugDevice(String name, boolean isOnline, double watts) {
        SmartPlugDevice device = new SmartPlugDevice(name, isOnline, watts);
        device.setVendorName(this.vendorName);
        smartDevices.add(device);
        System.out.println("Registered smart plug device: " + device.getDeviceName());
        return device;
    }

    public SensorDevice createSensorDevice(String name, boolean isOnline, double watts, SensorType type) {
        SensorDevice device = new SensorDevice(name, isOnline, watts, type);
        device.setVendorName(this.vendorName);
        smartDevices.add(device);
        System.out.println("Registered sensor device: " + device.getDeviceName());
        return device;
    }

    // Still useful when a device object already exists.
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

        // Stamp vendor name so device/catalog shows where it came from.
        if (newSmartDevice.getVendorName() == null || newSmartDevice.getVendorName().isBlank()
                || "Unknown".equals(newSmartDevice.getVendorName())) {
            newSmartDevice.setVendorName(this.vendorName);
        }

        smartDevices.add(newSmartDevice);
        System.out.println("Added SmartDevice " + newSmartDevice.getDeviceName());
        return newSmartDevice;
    }

    public SmartDevice findDeviceById(String deviceId) {
        if (deviceId == null) {
            return null;
        }
        for (SmartDevice device : smartDevices) {
            if (deviceId.equals(device.getDeviceId())) {
                return device;
            }
        }
        return null;
    }

    public void removeSmartDevice(String deviceId) {
        if (deviceId == null) {
            System.out.println("Device id is missing.");
            return;
        }
        boolean removed = smartDevices.removeIf(d -> d.getDeviceId().equals(deviceId));
        System.out.println(removed ? "SmartDevice removed from the vendor" : "SmartDevice doesn't exist");
    }

    public void displayCatalog() {
        System.out.println("Vendor Catalog: " + vendorName);
        for (SmartDevice smartDevice : smartDevices) {
            // toString() already shows connection/fault status
            System.out.println(smartDevice);
        }
    }

    public void displaySmartDevices() {
        displayCatalog();
    }

    public List<SmartDevice> getSmartDevices() {
        return Collections.unmodifiableList(smartDevices);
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
