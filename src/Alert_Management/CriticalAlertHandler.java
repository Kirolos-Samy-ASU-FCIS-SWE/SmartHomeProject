package Alert_Management;

/** Last link: CRITICAL alerts escalate to the house owner. */
public final class CriticalAlertHandler extends AlertHandler {
    @Override
    protected boolean canHandle(AlertSeverity severity) {
        return severity == AlertSeverity.CRITICAL;
    }

    @Override
    protected String process(String message) {
        return "Escalated to house owner: " + message;
    }
}
