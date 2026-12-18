package Alert_Management;

import java.io.Serializable;

/**
 * Chain of Responsibility participant. A handler either processes the alert
 * or forwards it to the next handler.
 */
public abstract class AlertHandler implements Serializable {
    private static final long serialVersionUID = 1L;

    private AlertHandler next;

    public AlertHandler setNext(AlertHandler next) {
        if (next == null) {
            throw new IllegalArgumentException("next handler is required");
        }
        this.next = next;
        return next;
    }

    public final void handle(Alert alert) {
        if (alert == null) {
            throw new IllegalArgumentException("alert is required");
        }
        if (canHandle(alert)) {
            process(alert);
            return;
        }
        if (next != null) {
            next.handle(alert);
        }
    }

    protected abstract boolean canHandle(Alert alert);

    protected abstract void process(Alert alert);
}