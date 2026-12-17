# SmartHome Project: Fixes

> Historical worksheet. Current implementation status and final verification are in
> [`docs/Verification.md`](docs/Verification.md). Unchecked boxes below are not necessarily
> outstanding; some were superseded by the 2026 PDF requirements.

---

## 1. Quick bug fixes

### 1.1 `LightDevice.toString()` missing separator

```java
@Override
public String toString() {
    return super.toString() + ", Brightness: " + brightness + ", ColorHex: " + colorHex;
}
```

- [ ] Applied

### 1.2 `Main` missing import

```java
import Devices_Vendor.*;
import java.util.Arrays;
```

- [ ] Applied

### 1.3 `Vendor.removeSmartDevice()` wrong message

The message says "group" because it was copied from `DeviceGroup`. This is fixed in section 4.2 below, which also makes the method return a boolean.

- [ ] Applied

---

## 2. Offline handling: return a value instead of printing

### 2.1 `SmartDevice`: boolean return (recommended)

```java
public boolean turnOn() {
    if (!isOnline) {
        return false;
    }
    setStatus(true);
    return true;
}

public boolean turnOff() {
    if (!isOnline) {
        return false;
    }
    setStatus(false);
    return true;
}
```

- [ ] Applied

### 2.2 `DeviceGroup`: remove the duplicate `isOnline()` check and report failures

```java
public List<SmartDevice> groupTurnOn() {
    List<SmartDevice> failed = new ArrayList<>();
    for (SmartDevice device : smartDevices) {
        if (!device.turnOn()) {
            failed.add(device);
        }
    }
    return failed;
}

public List<SmartDevice> groupTurnOff() {
    List<SmartDevice> failed = new ArrayList<>();
    for (SmartDevice device : smartDevices) {
        if (!device.turnOff()) {
            failed.add(device);
        }
    }
    return failed;
}
```

- [ ] Applied

### 2.3 Caller in `Main` decides what to print

```java
List<SmartDevice> failed = goodMorning.groupTurnOn();
for (SmartDevice d : failed) {
    System.out.println(d.getDeviceName() + " is offline");
}
```

- [ ] Applied

### 2.4 Alternative: throw an exception

Use this instead of 2.1 only if you want offline calls to be treated as errors.

```java
public class DeviceOfflineException extends RuntimeException {
    public DeviceOfflineException(String deviceName) {
        super(deviceName + " is offline");
    }
}
```

```java
public void turnOn() {
    if (!isOnline) {
        throw new DeviceOfflineException(deviceName);
    }
    setStatus(true);
}
```

If you use this, `DeviceGroup` must catch the exception inside its loop (`try { device.turnOn(); } catch (DeviceOfflineException e) { ... }`), otherwise one offline device stops the whole group.

- [ ] Not needed / Applied

---

## 3. `SensorDevice`: remove redundant `unit`

```java
public class SensorDevice extends SmartDevice {
    private SensorType type;

    public SensorDevice(String deviceName, boolean isOnline, double powerInWatts, SensorType type) {
        super(deviceName, isOnline, powerInWatts);
        this.type = type;
    }

    public SensorType getType() {
        return type;
    }

    public void setType(SensorType type) {
        this.type = type;
    }

    public String getUnit() {
        return type.getUnit();
    }

    @Override
    public String toString() {
        return super.toString() + ", Type: " + type + ", Unit: " + getUnit();
    }
}
```

Delete the `unit` field and `setUnit()`. The unit can no longer go out of sync.

- [ ] Applied

### 3.1 Add a current reading

```java
private double reading;

public double getReading() {
    return reading;
}

public void setReading(double reading) {
    this.reading = reading;
}
```

- [ ] Applied

---

## 4. `add` / `remove` return results instead of printing

### 4.1 `DeviceGroup`

```java
public boolean addSmartDevice(SmartDevice newDevice) {
    if (newDevice == null) {
        throw new IllegalArgumentException("Device cannot be null");
    }
    boolean exists = smartDevices.stream()
            .anyMatch(d -> d.getDeviceId().equals(newDevice.getDeviceId()));
    if (exists) {
        return false;
    }
    return smartDevices.add(newDevice);
}

public boolean removeSmartDevice(String deviceId) {
    return smartDevices.removeIf(d -> d.getDeviceId().equals(deviceId));
}
```

- [ ] Applied

### 4.2 `Vendor`

`addSmartDevice` currently returns the existing device on duplicates, which is ambiguous. Return a boolean instead.

```java
public boolean addSmartDevice(SmartDevice newDevice) {
    if (newDevice == null) {
        throw new IllegalArgumentException("Device cannot be null");
    }
    boolean exists = smartDevices.stream()
            .anyMatch(d -> d.getDeviceId().equals(newDevice.getDeviceId()));
    if (exists) {
        return false;
    }
    return smartDevices.add(newDevice);
}

public boolean removeSmartDevice(String deviceId) {
    return smartDevices.removeIf(d -> d.getDeviceId().equals(deviceId));
}
```

- [ ] Applied

---

## 5. Naming conventions

| Current | Change to |
|---|---|
| `Devices_Vendor` (package) | `devices` or `smarthome.devices` |
| `ThermoDevice` (variable in `Main`) | `thermoDevice` |
| `status` / `isStatus()` | `isOn` / `isOn()` |
| `SmartPlugDevices` | `SmartPlugDevice` |

Formatting cleanup: `new  DeviceGroup` has a double space, and several places are missing spaces after commas. In IntelliJ use **Code → Reformat Code** (Ctrl+Alt+L).

- [ ] Package renamed
- [ ] Variable renamed
- [ ] `isStatus()` renamed to `isOn()`
- [ ] `SmartPlugDevices` renamed
- [ ] Code reformatted

---

## 6. Validation

### 6.1 `SmartDevice` constructor

```java
public SmartDevice(String deviceName, boolean isOnline, double powerInWatts) {
    if (deviceName == null || deviceName.isBlank()) {
        throw new IllegalArgumentException("Device name cannot be empty");
    }
    if (powerInWatts < 0) {
        throw new IllegalArgumentException("Power cannot be negative");
    }
    this.deviceId = UUID.randomUUID().toString();
    this.deviceName = deviceName;
    this.isOnline = isOnline;
    this.powerInWatts = powerInWatts;
    this.status = false;
}
```

- [ ] Applied

### 6.2 `LightDevice`

Validate in the setters and call the setters from the constructor so the rules apply everywhere.

```java
public LightDevice(String deviceName, boolean isOnline, double powerInWatts,
                   int brightness, String colorHex) {
    super(deviceName, isOnline, powerInWatts);
    setBrightness(brightness);
    setColorHex(colorHex);
}

public void setBrightness(int brightness) {
    if (brightness < 0 || brightness > 100) {
        throw new IllegalArgumentException("Brightness must be between 0 and 100");
    }
    this.brightness = brightness;
}

public void setColorHex(String colorHex) {
    if (colorHex == null || !colorHex.matches("^#[0-9A-Fa-f]{6}$")) {
        throw new IllegalArgumentException("Color must be in #RRGGBB format");
    }
    this.colorHex = colorHex;
}
```

- [ ] Applied

### 6.3 `ThermostatDevice`

Pick a range that makes sense for your project (the numbers below are an example).

```java
public void setTemp(double temp) {
    if (temp < 5 || temp > 35) {
        throw new IllegalArgumentException("Temperature must be between 5 and 35");
    }
    this.temp = temp;
}
```

Use `setTemp(temp)` in the constructor too.

- [ ] Applied

### 6.4 Null checks in constructors

```java
public DeviceGroup(String groupName, List<SmartDevice> smartDevices) {
    if (groupName == null || groupName.isBlank()) {
        throw new IllegalArgumentException("Group name cannot be empty");
    }
    this.groupID = UUID.randomUUID().toString();
    this.groupName = groupName;
    this.smartDevices = new ArrayList<>(smartDevices);
}
```

Do the same in `Vendor`.

- [ ] Applied

---

## 7. Missing getters, setters, and display methods

### 7.1 `SmartDevice`: connectivity setter

```java
public void setOnline(boolean online) {
    this.isOnline = online;
}
```

- [ ] Applied

### 7.2 `DeviceGroup`

```java
public String getGroupID() {
    return groupID;
}

public String getGroupName() {
    return groupName;
}

public List<SmartDevice> getSmartDevices() {
    return Collections.unmodifiableList(smartDevices);
}

@Override
public String toString() {
    return "Group: " + groupName + " (" + smartDevices.size() + " devices)";
}
```

- [ ] Applied

### 7.3 `Vendor`

```java
public String getVendorID() {
    return vendorID;
}

public String getVendorName() {
    return vendorName;
}

public List<SmartDevice> getSmartDevices() {
    return Collections.unmodifiableList(smartDevices);
}
```

Add `import java.util.Collections;`.

- [ ] Applied

### 7.4 `equals()` / `hashCode()` on `SmartDevice` (based on ID)

```java
@Override
public boolean equals(Object o) {
    if (this == o) return true;
    if (!(o instanceof SmartDevice other)) return false;
    return deviceId.equals(other.deviceId);
}

@Override
public int hashCode() {
    return deviceId.hashCode();
}
```

- [ ] Applied

---

## 8. Implement `SmartPlugDevice`

```java
public class SmartPlugDevice extends SmartDevice {
    private double currentConsumptionWatts;

    public SmartPlugDevice(String deviceName, boolean isOnline, double powerInWatts) {
        super(deviceName, isOnline, powerInWatts);
    }

    public double getCurrentConsumptionWatts() {
        return isStatus() ? getPowerInWatts() : 0;
    }

    @Override
    public String toString() {
        return super.toString() + ", Current Consumption: " + getCurrentConsumptionWatts();
    }
}
```

The consumption rule above is a simple example (on = full power, off = 0). Change it to fit your design.

- [ ] Applied

---

## 9. Design improvements (optional, do after everything above)

### 9.1 `Controllable` interface so groups can nest

```java
public interface Controllable {
    boolean turnOn();
    boolean turnOff();
}
```

`SmartDevice implements Controllable`. A `DeviceGroup` can also implement it and hold `List<Controllable>`.

- [ ] Applied

### 9.2 Use a `Map` for lookups

```java
private final Map<String, SmartDevice> smartDevices = new LinkedHashMap<>();

public boolean addSmartDevice(SmartDevice device) {
    return smartDevices.putIfAbsent(device.getDeviceId(), device) == null;
}

public boolean removeSmartDevice(String deviceId) {
    return smartDevices.remove(deviceId) != null;
}
```

`LinkedHashMap` keeps insertion order. This removes the duplicate-check loops.

- [ ] Applied

### 9.3 Link devices to vendors

Add a `Vendor vendor` field to `SmartDevice` (or store the vendor name), set when a device is added to a vendor.

- [ ] Applied

### 9.4 Central `SmartHome` class

A class that owns the vendors, devices, and groups, so `Main` talks to one object instead of wiring everything by hand.

- [ ] Applied

---

## 10. Testing and project hygiene

### 10.1 Expand `Main` (or move to tests)

Cover these cases:

- [ ] Group on/off with an **offline** device (check the returned failed list)
- [ ] Add duplicate device to a group (expect `false`)
- [ ] Remove existing and non-existing device
- [ ] `SensorDevice` creation and `setType()`
- [ ] `Vendor` add, remove, and display
- [ ] Invalid input (brightness 150, bad hex, negative power) throws `IllegalArgumentException`

### 10.2 JUnit example

```java
@Test
void offlineDeviceCannotBeTurnedOn() {
    SmartDevice light = new LightDevice("bulb", false, 1, 100, "#FFFFFF");
    assertFalse(light.turnOn());
    assertFalse(light.isStatus());
}
```

- [ ] JUnit added

### 10.3 `.gitignore`

```
*.class
*.iml
.idea/
out/
```

- [ ] `.gitignore` added

### 10.4 Cleanup

- [ ] Replace `import java.util.*;` in `DeviceGroup` with explicit imports (`ArrayList`, `Collections`, `List`, `UUID`)
- [ ] Remove the `//TIP` comments from `Main`

---

## Suggested order

1. Sections 1 and 2 (quick bugs, offline handling)
2. Section 3 (`SensorDevice`)
3. Section 4 (add/remove)
4. Section 6 (validation)
5. Sections 7 and 8 (getters, `SmartPlugDevice`)
6. Section 5 (renames, best done late so IDE refactoring handles it in one pass)
7. Section 10 (tests and hygiene)
8. Section 9 (design improvements)
