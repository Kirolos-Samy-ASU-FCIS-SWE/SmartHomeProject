package Alert_Management;

/** Ordered severity levels used by the Chain of Responsibility. */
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
