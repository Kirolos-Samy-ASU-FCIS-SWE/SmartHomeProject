package Alert_Management;

/** Chain participant: handle a severity or forward it to the next handler. */
public abstract class AlertHandler {
    private AlertHandler next;

    public void setNext(AlertHandler next) {
        this.next = next;
    }

    public final String handle(AlertSeverity severity , String message) { //AlertSeverity INFO, WARNING, CRITICAL
        if (canHandle(severity)) {
            return process(message);
        }
        return next == null ? "" : next.handle(severity, message);
    }

    protected abstract boolean canHandle(AlertSeverity severity);

    protected abstract String process(String message);
}
