package Devices_Management;

import java.util.ArrayList;
import java.util.List;

/** Permission result plus the UUIDs of devices that failed a group action. */
public final class ControlResult {
    private final boolean ok;
    private final List<String> failedDeviceIds;

    public ControlResult(boolean ok, List<String> failedDeviceIds) {
        this.ok = ok;
        this.failedDeviceIds = new ArrayList<>(failedDeviceIds);
    }

    public static ControlResult success() {
        return new ControlResult(true, new ArrayList<String>());
    }

    public static ControlResult success(List<String> failedDeviceIds) {
        return new ControlResult(true, failedDeviceIds);
    }

    public static ControlResult failure() {
        return new ControlResult(false, new ArrayList<String>());
    }

    public boolean isOk() {
        return ok;
    }

    public List<String> getFailedDeviceIds() {
        return failedDeviceIds;
    }
}
