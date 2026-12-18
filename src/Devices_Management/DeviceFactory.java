package Devices_Management;

import Devices_Management.Creators.DeviceCreator;
import Devices_Management.Creators.GenericLightCreator;
import Devices_Management.Creators.GenericPlugCreator;
import Devices_Management.Creators.GenericThermostatCreator;
import Devices_Management.Creators.HueLightCreator;
import Devices_Management.Creators.MotionSensorCreator;
import Devices_Management.Creators.NestThermostatCreator;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;

/**
 * Factory Method client: keeps a registry of concrete creators and delegates
 * the actual object construction to them. New device families can be added
 * with registerCreator(...) instead of editing this class again.
 */
public class DeviceFactory {
    private final Map<String, DeviceCreator> creators = new HashMap<>();

    public DeviceFactory() {
        registerCreator("LIGHT", "HUE", new HueLightCreator());
        registerCreator("THERMOSTAT", "NEST", new NestThermostatCreator());
        registerCreator("LIGHT", "GENERIC", new GenericLightCreator());
        registerCreator("THERMOSTAT", "GENERIC", new GenericThermostatCreator());
        registerCreator("PLUG", "GENERIC", new GenericPlugCreator());
        registerCreator("SENSOR", "GENERIC", new MotionSensorCreator());
    }

    public final boolean registerCreator(String type, String vendor, DeviceCreator creator) {
        if (type == null || type.isBlank() || vendor == null || vendor.isBlank() || creator == null) {
            throw new IllegalArgumentException("type, vendor and creator are required");
        }
        creators.put(key(type, vendor), creator);
        return true;
    }

    public DeviceCreator getCreator(String type, String vendor) {
        if (type == null || type.isBlank() || vendor == null || vendor.isBlank()) {
            return null;
        }
        return creators.get(key(type, vendor));
    }

    public SmartDevice createDevice(String type, String vendor, String name, double powerInWatts) {
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("name is required");
        }
        if (!Double.isFinite(powerInWatts) || powerInWatts <= 0) {
            throw new IllegalArgumentException("powerInWatts must be > 0");
        }

        DeviceCreator creator = getCreator(type, vendor);
        if (creator == null) {
            throw new IllegalArgumentException(
                    "Unsupported device combination: " + type + " / " + vendor
            );
        }
        return creator.create(name, powerInWatts);
    }

    public Set<String> getSupportedCombinations() {
        Set<String> combinations = new TreeSet<>();
        for (String key : creators.keySet()) {
            String[] parts = key.split("\\|");
            combinations.add(parts[0] + "/" + parts[1]);
        }
        return combinations;
    }

    private static String key(String type, String vendor) {
        return type.trim().toUpperCase(Locale.ROOT) + "|" + vendor.trim().toUpperCase(Locale.ROOT);
    }
}
