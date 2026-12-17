package Energy_Management;

import Devices_Management.*;

import java.util.List;

public class AwayEnergyPolicy implements EnergyPolicyStrategy {

    @Override
    public String getName() {
        return "Away Energy";
    }

    @Override
    public void applyPolicy(List<SmartDevice> devices) {
        for (SmartDevice d : devices) {
            if (d instanceof LightDevice || d instanceof SmartPlugDevice) {
                d.turnOff(); // Shut down non-essentials
            } else if (d instanceof ThermostatDevice t) {
                t.setTemp(28.0); // Minimal HVAC
            }
        }
    }

    @Override
    public double getConsumptionMultiplier() {
        return 0.35; // 35% of the Daily Consumption Energy
    }
}
