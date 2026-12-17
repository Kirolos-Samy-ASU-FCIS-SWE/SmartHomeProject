package Alert_Management;

/** Severity levels used by the Chain of Responsibility escalation routing. */
public enum AlertSeverity {
    INFO(1),
    WARNING(2),
    CRITICAL(3);

    private final int rank;

    AlertSeverity(int rank) {
        this.rank = rank;
    }

    public int getRank() {
        return rank;
    }
}
