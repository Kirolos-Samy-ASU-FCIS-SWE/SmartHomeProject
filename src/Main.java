import Devices_Management.DeviceFactory;
import Devices_Management.DeviceGroup;
import Devices_Management.LightDevice;
import Devices_Management.SensorDevice;
import Devices_Management.SensorType;
import Devices_Management.SmartDevice;
import Devices_Management.SmartPlugDevice;
import Devices_Management.ThermostatDevice;
import Devices_Management.Vendor;
import Energy_Management.AwayPolicy;
import Energy_Management.BaselinePolicy;
import Energy_Management.ComfortPolicy;
import Energy_Management.EcoPolicy;
import Energy_Management.EnergyPolicy;
import Energy_Management.EnergyReport;
import User_Household.Floor;
import User_Household.House;
import User_Household.Room;
import User_Household.User;

import java.util.Arrays;
import java.util.List;

public class Main {
    private static final double HOURS_PER_DAY = 24.0;

    public static void main(String[] args) {
        // 1. Basic house setup
        User owner = new User("Kiro123", "kiro@gmail.com", "123");
        House house = owner.createHome("24 el tabakh street");

        Vendor vendor = new Vendor("EnergyDemoVendor");
        LightDevice livingRoomLight = vendor.createLightDevice("Living Room Light", true, 9.5, 80, "#FFFFFF");
        ThermostatDevice thermostat = vendor.createThermostatDevice("Main Thermostat", true, 2.0, 24.0);
        SmartPlugDevice tvPlug = vendor.createSmartPlugDevice("TV Plug", true, 120.0);
        SensorDevice motionSensor = vendor.createSensorDevice("Hall Motion Sensor", true, 0.5, SensorType.Motion);

        // This gives thermostat policies a realistic gap to simulate against.
        thermostat.updateCurrentTemperature(32.0);

        Room livingRoom = new Room(Arrays.asList(livingRoomLight, thermostat, tvPlug), "LivingRoom");
        Room hall = new Room(Arrays.asList(motionSensor), "Hall");
        Floor floor = new Floor(Arrays.asList(livingRoom, hall), 0);
        house.addFloor(floor);

        printTitle("1. HOUSE SETUP");
        house.displayHouse();

        // Devices start OFF in SmartDevice, so turn them ON for the energy test.
        livingRoomLight.turnOn();
        thermostat.turnOn();
        tvPlug.turnOn();
        motionSensor.turnOn();

        printTitle("2. READY STATE (devices ON)");
        printEnergySnapshot(house);

        printTitle("3. DIRECT PER-DEVICE 24H CONSUMPTION");
        for (SmartDevice device : house.getAllDevices()) {
            System.out.printf("  %-20s : %.4f kWh%n",
                    device.getDeviceName(),
                    device.calculateEnergyKwh(HOURS_PER_DAY));
        }
        System.out.printf("  %-20s : %.4f kWh%n",
                "House live total",
                house.calculateTotalEnergyKwh(HOURS_PER_DAY));

        printTitle("4. REAL POLICY SWITCHING (applyEnergyPolicy)");
        testPolicy(house, new ComfortPolicy());
        testPolicy(house, new EcoPolicy());
        testPolicy(house, new AwayPolicy());

        // Restore a normal ON state first because Eco adjusts settings but does not turn devices ON.
        livingRoomLight.turnOn();
        livingRoomLight.setBrightness(80);
        thermostat.turnOn();
        thermostat.setTargetTemperature(24.0);
        tvPlug.turnOn();
        motionSensor.turnOn();

        printTitle("5. setActivePolicy + applyActivePolicy");
        house.setActivePolicy(new EcoPolicy());
        house.applyActivePolicy();
        System.out.println("Active policy: " + house.getActivePolicy().getName());
        printEnergySnapshot(house);
        System.out.printf("Live 24h total after applyActivePolicy: %.4f kWh%n",
                house.calculateTotalEnergyKwh(HOURS_PER_DAY));

        String activePolicyBeforeComparison = house.getActivePolicy().getName();

        printTitle("6. INDEPENDENT BASELINE + POLICY WHAT-IF TOTALS");
        EnergyPolicy baselinePolicy = house.getBaselinePolicy();
        double baselineKwh = house.calculateTotalEnergyKwh(baselinePolicy, HOURS_PER_DAY);

        System.out.println("Baseline policy: " + baselinePolicy.getName());
        System.out.printf("Baseline 24h total: %.4f kWh%n%n", baselineKwh);

        List<EnergyPolicy> strategies = Arrays.asList(
                new ComfortPolicy(),
                new EcoPolicy(),
                new AwayPolicy()
        );

        for (EnergyPolicy policy : strategies) {
            double policyKwh = house.calculateTotalEnergyKwh(policy, HOURS_PER_DAY);
            System.out.printf("What-if %-8s 24h total: %.4f kWh%n",
                    policy.getName(),
                    policyKwh);
        }

        printTitle("7. READ-ONLY COMPARISON (must not change devices)");
        System.out.println("State before comparison:");
        printEnergySnapshot(house);

        List<EnergyReport> reports = house.compareEnergyPolicies(strategies, HOURS_PER_DAY);

        System.out.println("State after comparison:");
        printEnergySnapshot(house);
        System.out.println("Active policy before comparison: " + activePolicyBeforeComparison);
        System.out.println("Active policy after comparison:  " + house.getActivePolicy().getName());
        System.out.println("Reports created: " + reports.size());

        printTitle("8. ENERGY REPORTS + SAVINGS SUMMARY");
        house.displayEnergyReports();

        System.out.println();
        for (EnergyReport report : house.getEnergyReports()) {
            System.out.printf("%s saved %.4f kWh (%.2f%%) vs Normal Baseline%n",
                    report.getPolicyName(),
                    report.getSavingsKwh(),
                    report.getSavingsPercent());
        }

        printTitle("9. EXTRA BASELINE CLASS TEST");
        BaselinePolicy directBaseline = new BaselinePolicy();
        System.out.println("Direct baseline name: " + directBaseline.getName());
        System.out.printf("Direct baseline estimate for living room light: %.4f kWh%n",
                directBaseline.estimateKwh(livingRoomLight, HOURS_PER_DAY));
        System.out.printf("Direct baseline estimate for thermostat: %.4f kWh%n",
                directBaseline.estimateKwh(thermostat, HOURS_PER_DAY));

        printTitle("10. GITHUB PATTERNS SMOKE TEST (Factory + Adapter + Composite)");
        DeviceFactory factory = new DeviceFactory();
        SmartDevice hueLight = factory.createDevice("LIGHT", "HUE", "Hue Bulb", 60.0);
        SmartDevice nestThermostat = factory.createDevice("THERMOSTAT", "NEST", "Nest Thermostat", 2000.0);

        hueLight.turnOn();
        nestThermostat.turnOn();

        DeviceGroup demoGroup = new DeviceGroup("GitHub Pattern Demo Group");
        demoGroup.add(hueLight);
        demoGroup.add(nestThermostat);

        System.out.println("Factory/Adapter device: " + hueLight.getName());
        System.out.println("Factory/Adapter device: " + nestThermostat.getName());
        System.out.printf("Composite group power: %.2f W%n", demoGroup.getPowerWatts());
    }

    private static void testPolicy(House house, EnergyPolicy policy) {
        System.out.println("Applying policy: " + policy.getName());
        house.applyEnergyPolicy(policy);
        System.out.println("Active policy: " + house.getActivePolicy().getName());
        printEnergySnapshot(house);

        double liveTotal = house.calculateTotalEnergyKwh(HOURS_PER_DAY);
        System.out.printf("Live 24h total after %s: %.4f kWh%n%n", policy.getName(), liveTotal);
    }

    private static void printEnergySnapshot(House house) {
        for (SmartDevice device : house.getAllDevices()) {
            System.out.printf("  %-20s ON=%-5s Current=%.2f W%n",
                    device.getDeviceName(),
                    device.isStatus(),
                    device.getCurrentPowerUsageWatts());
        }
    }

    private static void printTitle(String title) {
        System.out.println();
        System.out.println("===== " + title + " =====");
    }
}
