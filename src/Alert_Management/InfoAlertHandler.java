package Alert_Management;

/** Handles INFO alerts without escalating them. */
public final class InfoAlertHandler extends AlertHandler {
    private static final long serialVersionUID = 1L;

    private final AlertHistory history;

    public InfoAlertHandler(AlertHistory history) {
        if (history == null) {
            throw new IllegalArgumentException("history is required");
        }
        this.history = history;
    }

    @Override
    protected boolean canHandle(Alert alert) {
        return alert.getSeverity() == AlertSeverity.INFO;
    }

    @Override
    protected void process(Alert alert) {
        history.add(alert, getClass().getSimpleName(), "Logged for monitoring");
    }
}