package Energy_Management;

import Devices_Management.LightDevice;
import Devices_Management.SmartDevice;
import Devices_Management.ThermostatDevice;

import java.util.List;

public class EcoEnergyPolicy implements EnergyPolicyStrategy {

    @Override
    public String getName() {
        return "Eco Energy";
    }

    @Override
    public void applyPolicy(List<SmartDevice> devices) {
        for (SmartDevice device : devices) {
            if(device instanceof ThermostatDevice t){
                t.setTemp(25.0); //Saving Cooling Energy
            } else if (device instanceof LightDevice l) {
                l.setBrightness(60);
            }
        }
    }


    @Override
    public double getConsumptionMultiplier() {
        return 0.7; //70% of the Daily Consumption Energy
    }


}
