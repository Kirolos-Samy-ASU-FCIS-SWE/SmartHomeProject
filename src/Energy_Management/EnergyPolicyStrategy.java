package Energy_Management;

import Devices_Management.SmartDevice;

import java.util.List;


public interface EnergyPolicyStrategy {
    String getName();
    void applyPolicy(List<SmartDevice> devices);
    double getConsumptionMultiplier(); // Used to simulate kWh usage

}