package Energy_Management;

public class EnergyReport {
    private final String policyName;
    private final double totalKwh;
    private final double baselineKwh;
    private final double savingsKwh;
    private final double savingsPercent;

    public EnergyReport(String policyName, double totalKwh, double baselineKwh){
        if(policyName == null || policyName.isBlank()){
            throw new IllegalArgumentException("policyName is required");
        }

        if(totalKwh < 0 || baselineKwh < 0){
            throw new IllegalArgumentException("energy values cannot be negative");
        }

        this.policyName = policyName;
        this.totalKwh = totalKwh;
        this.baselineKwh = baselineKwh;
        this.savingsKwh = baselineKwh - totalKwh;
        this.savingsPercent = (baselineKwh == 0.0) ? 0.0 : (this.savingsKwh / baselineKwh) * 100.0;
    }

    public String getPolicyName() {
        return policyName;
    }

    public double getTotalKwh() {
        return totalKwh;
    }

    public double getBaselineKwh() {
        return baselineKwh;
    }

    public double getSavingsKwh() {
        return savingsKwh;
    }

    public double getSavingsPercent() {
        return savingsPercent;
    }

    @Override
    public String toString() {
        return "Policy Name: " + policyName
               + ", Total(kWh): " + String.format("%.4f",totalKwh)
               + ", Baseline(kWh): " + String.format("%.4f",baselineKwh)
               + ", Savings(kWh): " + String.format("%.4f",savingsKwh)
               + ", Savings(%): " + String.format("%.2f",savingsPercent);
    }
}
