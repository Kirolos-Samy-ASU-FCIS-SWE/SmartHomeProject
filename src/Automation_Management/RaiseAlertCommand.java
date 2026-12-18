package Automation_Management;

import Alert_Management.Alert;
import Alert_Management.AlertManager;
import User_Household.House;

/**
 * Concrete Command: raises a classified alert through the house alert chain.
 * This makes alert generation a real automation action, not just a log string.
 */
public class RaiseAlertCommand implements Command {
    private static final long serialVersionUID = 1L;

    private final House house;
    private final Alert alert;

    public RaiseAlertCommand(House house, Alert alert) {
        if (house == null || alert == null) {
            throw new IllegalArgumentException("house and alert are required");
        }
        this.house = house;
        this.alert = alert;
    }

    @Override
    public void execute() {
        if (!house.raiseAlert(alert)) {
            throw new IllegalStateException("Alert was not handled: " + alert.getAlertId());
        }
    }

    @Override
    public String getDescription() {
        return "Raise " + alert.getSeverity() + " alert: " + alert.getMessage();
    }
}