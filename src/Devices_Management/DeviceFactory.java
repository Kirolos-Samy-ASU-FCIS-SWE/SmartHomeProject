package Devices_Management;

import Devices_Management.Creators.DeviceCreator;
import Devices_Management.Creators.LightCreator;
import Devices_Management.Creators.PlugCreator;
import Devices_Management.Creators.SensorCreator;
import Devices_Management.Creators.ThermostatCreator;
import java.util.HashMap;
import java.util.Locale;
import java.util.Set;
import java.util.TreeSet;

/** Factory Method client: a registry keyed by type; vendor is passed separately. */
public class DeviceFactory {
    private final HashMap<String, DeviceCreator> creators = new HashMap<>();

    public DeviceFactory() {
        registerCreator("LIGHT", new LightCreator());
        registerCreator("THERMOSTAT", new ThermostatCreator());
        registerCreator("PLUG", new PlugCreator());
        registerCreator("SENSOR", new SensorCreator());
    }

    public final boolean registerCreator(String type, DeviceCreator creator) {
        if (type == null || type.equals("") || creator == null) {
            throw new IllegalArgumentException("type and creator are required");
        }
        creators.put(normalize(type), creator);
        return true;
    }

    public DeviceCreator getCreator(String type) { return type == null ? null : creators.get(normalize(type)); }
    public SmartDevice create(String type, Vendor vendor, String name, double watts) {
        DeviceCreator creator = getCreator(type);
        if (creator == null) { throw new IllegalArgumentException("Unsupported device type: " + type); }
        return creator.create(name, watts, vendor);
    }
    public SmartDevice create(String type, String name, double watts) { return create(type, Vendor.GENERIC, name, watts); }
    public Set<String> getSupportedTypes() { return new TreeSet<>(creators.keySet()); }

    private static String normalize(String type) { return type.trim().toUpperCase(Locale.ROOT); }
}
