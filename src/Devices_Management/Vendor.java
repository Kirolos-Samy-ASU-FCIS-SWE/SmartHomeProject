package Devices_Management;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.UUID;

/**
 * Device catalog vendor. It owns devices but never prints messages.
 */
public class Vendor implements Serializable {
    private static final long serialVersionUID = 1L;

    private final String vendorID;
    private final String vendorName;
    private final ArrayList<SmartDevice> smartDevices;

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
        if (smartDevices == null) {
            throw new IllegalArgumentException("smartDevices is required");
        }
        for (SmartDevice device : smartDevices) {
            if (!addSmartDevice(device)) {
                throw new IllegalArgumentException("smartDevices contains a duplicate device");
            }
        }
    }

    // Vendor-specific registration/creation methods (simulated devices).
    public LightDevice createLightDevice(String name, boolean isOnline, double watts, int brightness, String colorHex) {
        LightDevice device = new LightDevice(name, isOnline, watts, brightness, colorHex);
        register(device);
        return device;
    }

    public ThermostatDevice createThermostatDevice(String name, boolean isOnline, double watts, double targetTemp) {
        ThermostatDevice device = new ThermostatDevice(name, isOnline, watts, targetTemp);
        register(device);
        return device;
    }

    public SmartPlugDevice createSmartPlugDevice(String name, boolean isOnline, double watts) {
        SmartPlugDevice device = new SmartPlugDevice(name, isOnline, watts);
        register(device);
        return device;
    }

    public SensorDevice createSensorDevice(String name, boolean isOnline, double watts, SensorType type) {
        SensorDevice device = new SensorDevice(name, isOnline, watts, type);
        register(device);
        return device;
    }

    private void register(SmartDevice device) {
        device.setVendorName(this.vendorName);
        addSmartDevice(device);
    }

    /** Adds a device once; returns false for duplicate ID. */
    public final boolean addSmartDevice(SmartDevice newSmartDevice) {
        if (newSmartDevice == null) {
            throw new IllegalArgumentException("newSmartDevice is required");
        }
        for (SmartDevice smartDevice : smartDevices) {
            if (smartDevice.getId().equals(newSmartDevice.getId())) {
                return false;
            }
        }

        if ("Unknown".equals(newSmartDevice.getVendorName())) {
            newSmartDevice.setVendorName(this.vendorName);
        }
        return smartDevices.add(newSmartDevice);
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

    public boolean removeSmartDevice(String deviceId) {
        if (deviceId == null || deviceId.isBlank()) {
            throw new IllegalArgumentException("deviceId is required");
        }
        return smartDevices.removeIf(d -> d.getId().equals(deviceId));
    }

    public String describeCatalog() {
        StringBuilder text = new StringBuilder("Vendor Catalog: ").append(vendorName).append(System.lineSeparator());
        for (SmartDevice smartDevice : smartDevices) {
            text.append(smartDevice).append(System.lineSeparator());
        }
        return text.toString();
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