package Alert_Management;

/** Chain client: builds INFO -> WARNING -> CRITICAL and exposes one entry point. */
public final class AlertManager {
    private final AlertHandler chain;

    public AlertManager() {
        AlertHandler info = new InfoAlertHandler();
        AlertHandler warning = new WarningAlertHandler();
        AlertHandler critical = new CriticalAlertHandler();
        info.setNext(warning);
        warning.setNext(critical);
        chain = info;
    }

    /** Returns the handler's routing message, or an empty string if unhandled. */
    public String raiseAlert(AlertSeverity severity, String message) {
        if (severity == null) { return ""; }
        String action = chain.handle(severity, message);
        return action.equals("") ? "" : "[" + severity + "] " + action;
    }
}
