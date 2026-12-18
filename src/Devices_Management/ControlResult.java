package Devices_Management;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Result of a room-wide control request.
 * It separates permission/not-found failures from individual device failures,
 * so callers can show the right message instead of domain classes printing it.
 */
public final class ControlResult implements Serializable {
    private static final long serialVersionUID = 1L;

    public enum Status { SUCCESS, ACCESS_DENIED, NOT_FOUND }

    private final Status status;
    private final ArrayList<SmartDevice> failedDevices;

    private ControlResult(Status status, List<SmartDevice> failedDevices) {
        this.status = status;
        // Store a serializable concrete list; callers still receive an unmodifiable view.
        this.failedDevices = new ArrayList<>(failedDevices);
    }

    public static ControlResult success(List<SmartDevice> failedDevices) {
        if (failedDevices == null) {
            throw new IllegalArgumentException("failedDevices is required");
        }
        return new ControlResult(Status.SUCCESS, failedDevices);
    }

    public static ControlResult denied() {
        return new ControlResult(Status.ACCESS_DENIED, new ArrayList<>());
    }

    public static ControlResult notFound() {
        return new ControlResult(Status.NOT_FOUND, new ArrayList<>());
    }

    public Status getStatus() {
        return status;
    }

    public boolean isAllowed() {
        return status == Status.SUCCESS;
    }

    public boolean isFullySuccessful() {
        return isAllowed() && failedDevices.isEmpty();
    }

    public List<SmartDevice> getFailedDevices() {
        return Collections.unmodifiableList(failedDevices);
    }
}