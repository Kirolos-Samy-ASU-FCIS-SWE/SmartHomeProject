package Alert_Management;

/** First link: INFO alerts are logged for monitoring. */
public final class InfoAlertHandler extends AlertHandler {
    @Override
    protected boolean canHandle(AlertSeverity severity) {
        return severity == AlertSeverity.INFO;
    }

    @Override
    protected String process(String message) {
        return "Logged for monitoring: " + message;
    }
}
