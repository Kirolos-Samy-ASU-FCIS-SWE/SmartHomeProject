package Alert_Management;

import java.io.Serializable;

/** One entry in the alert history after a Chain of Responsibility handler processed it. */
public final class AlertRecord implements Serializable {
    private static final long serialVersionUID = 1L;

    private final Alert alert;
    private final String handlerName;
    private final String action;

    public AlertRecord(Alert alert, String handlerName, String action) {
        if (alert == null || handlerName == null || handlerName.isBlank() || action == null || action.isBlank()) {
            throw new IllegalArgumentException("alert, handlerName and action are required");
        }
        this.alert = alert;
        this.handlerName = handlerName;
        this.action = action;
    }

    public Alert getAlert() {
        return alert;
    }

    public String getHandlerName() {
        return handlerName;
    }

    public String getAction() {
        return action;
    }

    public String describe() {
        return alert.describe() + " | handled by " + handlerName + " -> " + action;
    }
}