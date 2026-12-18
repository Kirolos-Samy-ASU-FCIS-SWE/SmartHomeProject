package Energy_Management;

/** One strategy's daily total and savings against the Comfort baseline. */
public final class EnergyReport {
    private final String policyName;
    private final double totalKwh;
    private final double baselineKwh;
    private final double savingsKwh;
    private final double savingsPercent;

    public EnergyReport(String policyName, double totalKwh, double baselineKwh) {
        if (policyName == null || policyName.equals("")) {
            throw new IllegalArgumentException("policyName is required");
        }
        if (totalKwh < 0 || baselineKwh <= 0) { throw new IllegalArgumentException("kWh values must be positive"); }
        this.policyName = policyName;
        this.totalKwh = totalKwh;
        this.baselineKwh = baselineKwh;
        this.savingsKwh = baselineKwh - totalKwh;
        this.savingsPercent = (savingsKwh / baselineKwh) * 100.0;
    }

    public String getPolicyName() { return policyName; }
    public double getTotalKwh() { return totalKwh; }
    public double getBaselineKwh() { return baselineKwh; }
    public double getSavingsKwh() { return savingsKwh; }
    public double getSavingsPercent() { return savingsPercent; }

    @Override
    public String toString() {
        return "Policy: " + policyName + ", Total: " + String.format("%.4f", totalKwh)
                + " kWh, Baseline: " + String.format("%.4f", baselineKwh)
                + " kWh, Savings: " + String.format("%.4f", savingsKwh)
                + " kWh (" + String.format("%.2f", savingsPercent) + "%)";
    }
}
