package Alert_Management;

/** Handles CRITICAL alerts and escalates them to the owner. */
public final class CriticalAlertHandler extends AlertHandler {
    private static final long serialVersionUID = 1L;

    private final AlertHistory history;

    public CriticalAlertHandler(AlertHistory history) {
        if (history == null) {
            throw new IllegalArgumentException("history is required");
        }
        this.history = history;
    }

    @Override
    protected boolean canHandle(Alert alert) {
        return alert.getSeverity() == AlertSeverity.CRITICAL;
    }

    @Override
    protected void process(Alert alert) {
        history.add(alert, getClass().getSimpleName(), "Escalated to house owner");
    }
}