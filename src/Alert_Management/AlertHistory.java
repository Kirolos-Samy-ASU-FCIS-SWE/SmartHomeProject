package Alert_Management;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** Read-only-to-callers history of routed alerts. */
public final class AlertHistory implements Serializable {
    private static final long serialVersionUID = 1L;

    private final ArrayList<AlertRecord> records = new ArrayList<>();

    void add(Alert alert, String handlerName, String action) {
        records.add(new AlertRecord(alert, handlerName, action));
    }

    public int size() {
        return records.size();
    }

    public List<AlertRecord> getRecords() {
        return Collections.unmodifiableList(records);
    }

    public void clear() {
        records.clear();
    }
}