package Core_Contracts;

import Alert_Management.Alert;
import Energy_Management.EnergyPolicy;

import java.io.Serializable;

/**
 * The small contract commands actually need from the house.
 * Commands depend on this abstraction instead of the concrete House, so the
 * automation layer can be tested or reused with any controller that enforces
 * the same permission rules.
 */
public interface DeviceController extends Serializable {
    boolean controlDevice(String userId, String roomId, String deviceId, boolean turnOn);

    boolean setLightBrightness(String userId, String roomId, String deviceId, int brightness);

    boolean setThermostatTarget(String userId, String roomId, String deviceId, double targetTemperature);

    void applyEnergyPolicy(EnergyPolicy policy);

    boolean raiseAlert(Alert alert);
}
