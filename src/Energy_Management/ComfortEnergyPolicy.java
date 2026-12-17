package Energy_Management;

import Devices_Management.LightDevice;
import Devices_Management.SmartDevice;
import Devices_Management.ThermostatDevice;

import java.util.List;

public class ComfortEnergyPolicy implements EnergyPolicyStrategy{

    @Override
    public String getName() {
        return "Comfort Energy";
    }

    @Override
    public void applyPolicy(List<SmartDevice> devices) {
        for (SmartDevice device : devices) {
            if(device instanceof ThermostatDevice t){
                t.setTemp(22.0); // Ideal Temperature
            } else if (device instanceof LightDevice l) {
                l.setBrightness(100);
            }
        }
    }

    @Override
    public double getConsumptionMultiplier() {
        return 1.0; //100% of the Daily Consumption Energy
    }
}
