package Alert_Management;

/** Second link: WARNING alerts notify household members. */
public final class WarningAlertHandler extends AlertHandler {
    @Override
    protected boolean canHandle(AlertSeverity severity) {
        return severity == AlertSeverity.WARNING;
    }

    @Override
    protected String process(String message) {
        return "Notified household members: " + message;
    }
}
