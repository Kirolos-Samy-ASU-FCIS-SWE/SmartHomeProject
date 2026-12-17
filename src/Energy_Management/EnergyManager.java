package Energy_Management;

import java.time.LocalDate;
import java.util.HashMap;
import java.util.Map;

public class EnergyManager {
    private EnergyPolicyStrategy currentStrategy;
    private final Map<LocalDate, Double> dailyConsumptionLog;
    private double baseDailyKwh =24.0;

    public EnergyManager(EnergyPolicyStrategy strategy) {
        this(strategy, new HashMap<>());
    }

    public EnergyManager(EnergyPolicyStrategy strategy, Map<LocalDate, Double> initialLog) {
        this.currentStrategy = strategy;
        this.dailyConsumptionLog = new HashMap<>(initialLog);
        recordTodayConsumption();
    }

    public void setCurrentStrategy(EnergyPolicyStrategy currentStrategy) {
        this.currentStrategy = currentStrategy;
        recordTodayConsumption();
    }


    public EnergyPolicyStrategy getCurrentStrategy() {
        return currentStrategy;
    }

    public double calculateDailySavingsVsBaseline() {
        return Math.max(0.0, baseDailyKwh - calculateDailyKwh());
    }

    public double calculateDailyKwh() {
        return baseDailyKwh * currentStrategy.getConsumptionMultiplier();
    }

    private void recordTodayConsumption() {
        this.dailyConsumptionLog.put(LocalDate.now(), calculateDailyKwh());
    }

}
