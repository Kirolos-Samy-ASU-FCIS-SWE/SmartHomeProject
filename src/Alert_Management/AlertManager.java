package Alert_Management;

import java.io.Serializable;

/**
 * Client of the Chain of Responsibility. It builds the handler chain and
 * exposes one raiseAlert entry point to the rest of the application.
 */
public final class AlertManager implements Serializable {
    private static final long serialVersionUID = 1L;

    private final AlertHistory history = new AlertHistory();
    private final AlertHandler chain;

    public AlertManager() {
        InfoAlertHandler info = new InfoAlertHandler(history);
        WarningAlertHandler warning = new WarningAlertHandler(history);
        CriticalAlertHandler critical = new CriticalAlertHandler(history);

        info.setNext(warning);
        warning.setNext(critical);
        this.chain = info;
    }

    /** Returns true when a handler in the chain accepted the alert. */
    public boolean raiseAlert(Alert alert) {
        int before = history.size();
        chain.handle(alert);
        return history.size() > before;
    }

    public AlertHistory getHistory() {
        return history;
    }
}