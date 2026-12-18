package Household_Services;

import Alert_Management.Alert;
import Alert_Management.AlertHistory;
import Alert_Management.AlertManager;
import Automation_Management.AutomationEngine;

import java.io.Serializable;

/** Owns automation rules and the alert classification/routing chain. */
public class AutomationService implements Serializable {
    private static final long serialVersionUID = 1L;

    private final AutomationEngine automationEngine = new AutomationEngine();
    private final AlertManager alertManager = new AlertManager();

    public AutomationEngine getAutomationEngine() {
        return automationEngine;
    }

    public boolean raiseAlert(Alert alert) {
        return alertManager.raiseAlert(alert);
    }

    public AlertHistory getAlertHistory() {
        return alertManager.getHistory();
    }
}
