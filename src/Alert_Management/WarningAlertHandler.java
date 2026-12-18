package Alert_Management;

/** Handles WARNING alerts and marks them for notification. */
public final class WarningAlertHandler extends AlertHandler {
    private static final long serialVersionUID = 1L;

    private final AlertHistory history;

    public WarningAlertHandler(AlertHistory history) {
        if (history == null) {
            throw new IllegalArgumentException("history is required");
        }
        this.history = history;
    }

    @Override
    protected boolean canHandle(Alert alert) {
        return alert.getSeverity() == AlertSeverity.WARNING;
    }

    @Override
    protected void process(Alert alert) {
        history.add(alert, getClass().getSimpleName(), "Notified household members");
    }
}