package Automation_Management;

import Alert_Management.Alert;
import Core_Contracts.DeviceController;

/**
 * Concrete Command: raises a classified alert through the controller's chain.
 * This makes alert generation a real automation action, not just a log string.
 */
public class RaiseAlertCommand implements Command {
    private static final long serialVersionUID = 1L;

    private final DeviceController controller;
    private final Alert alert;

    public RaiseAlertCommand(DeviceController controller, Alert alert) {
        if (controller == null || alert == null) {
            throw new IllegalArgumentException("controller and alert are required");
        }
        this.controller = controller;
        this.alert = alert;
    }

    @Override
    public void execute() {
        if (!controller.raiseAlert(alert)) {
            throw new IllegalStateException("Alert was not handled: " + alert.getAlertId());
        }
    }

    @Override
    public String getDescription() {
        return "Raise " + alert.getSeverity() + " alert: " + alert.getMessage();
    }
}
