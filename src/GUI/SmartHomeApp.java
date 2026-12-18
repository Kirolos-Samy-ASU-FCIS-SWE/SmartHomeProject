package GUI;

import Alert_Management.AlertSeverity;
import Automation_Management.AutomationRule;
import Automation_Management.Command;
import Automation_Management.Schedule;
import Automation_Management.Scene;
import Automation_Management.SetLightBrightnessCommand;
import Automation_Management.SetThermostatTargetCommand;
import Automation_Management.TurnDeviceOffCommand;
import Automation_Management.TurnDeviceOnCommand;
import Devices_Management.DeviceFactory;
import Devices_Management.DeviceGroup;
import Devices_Management.Dimmable;
import Devices_Management.SensorDevice;
import Devices_Management.SmartDevice;
import Devices_Management.ThermostatDevice;
import Devices_Management.Vendor;
import Energy_Management.AwayPolicy;
import Energy_Management.ComfortPolicy;
import Energy_Management.EcoPolicy;
import Energy_Management.EnergyPolicy;
import Household_Services.HouseholdDirectory;
import User_Household.Floor;
import User_Household.House;
import User_Household.Room;
import User_Household.User;

import javax.swing.DefaultListCellRenderer;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSlider;
import javax.swing.JSpinner;
import javax.swing.JTabbedPane;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.SpinnerNumberModel;
import javax.swing.SwingUtilities;
import javax.swing.WindowConstants;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.awt.event.ActionListener;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.function.Function;

/** Six-tab Swing dashboard; every button delegates through the House facade. */
@SuppressWarnings({"serial", "this-escape"})
public class SmartHomeApp extends JFrame {
    private final Context ctx;
    private final ArrayList<Refreshable> panels = new ArrayList<>();
    private final JLabel identityLabel = new JLabel();
    private final JComboBox<String> userCombo;

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> new SmartHomeApp(DemoData.build()).setVisible(true));
    }

    public SmartHomeApp(DemoData.Result demo) {
        super("Smart Home");
        ctx = new Context(demo);
        userCombo = idCombo(id -> userName(ctx, id));
        setDefaultCloseOperation(WindowConstants.EXIT_ON_CLOSE);
        setLayout(new BorderLayout(8, 8));
        add(buildTopBar(), BorderLayout.NORTH);

        JTabbedPane tabs = new JTabbedPane();
        addTab(tabs, "Overview", new OverviewPanel(ctx));
        addTab(tabs, "Devices", new DevicePanel(ctx));
        addTab(tabs, "Automation", new AutomationPanel(ctx));
        addTab(tabs, "Alerts", new AlertPanel(ctx));
        addTab(tabs, "Energy", new EnergyPanel(ctx));
        addTab(tabs, "Household", new HouseholdPanel(ctx));
        add(tabs, BorderLayout.CENTER);
        setSize(1040, 720);
        setLocationRelativeTo(null);
        refreshAll();
    }

    private JPanel buildTopBar() {
        JPanel bar = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 6));
        bar.add(new JLabel("Smart Home"));
        bar.add(new JLabel("Active user:"));
        bar.add(userCombo);
        bar.add(button("Sign in", event -> {
            User user = ctx.house.findMemberById((String) userCombo.getSelectedItem());
            if (user != null) {
                ctx.activeUser = user;
                refreshAll();
            }
        }));
        bar.add(identityLabel);
        bar.add(button("Reset demo", event -> {
            ctx.reset(DemoData.build());
            refreshAll();
        }));
        return bar;
    }

    private void addTab(JTabbedPane tabs, String title, JPanel panel) {
        panels.add((Refreshable) panel);
        tabs.addTab(title, panel);
    }

    private void refreshAll() {
        fillIds(userCombo, ctx.demo.memberIds());
        userCombo.setSelectedItem(ctx.userId());
        HouseholdDirectory.Role role = ctx.house.getRole(ctx.userId());
        identityLabel.setText(ctx.activeUser.getUser_name() + " (" + role + ")");
        for (Refreshable panel : panels) {
            panel.refresh();
        }
    }

    private interface Refreshable {
        void refresh();
    }

    /** Mutable data shared by the panels; reset replaces the whole demo in place. */
    static final class Context {
        DemoData.Result demo;
        House house;
        User activeUser;
        final javax.swing.DefaultListModel<String> alertLog = new javax.swing.DefaultListModel<>();

        Context(DemoData.Result demo) {
            reset(demo);
        }

        void reset(DemoData.Result result) {
            demo = result;
            house = result.getHouse();
            house.observeSensor(result.getSensor());
            activeUser = result.getOwner();
            alertLog.clear();
            alertLog.addElement("Demo loaded: " + house.getAddress());
        }

        String userId() {
            return activeUser.getUser_id();
        }
    }

    @SuppressWarnings("serial")
    private static class OverviewPanel extends JPanel implements Refreshable {
        private final Context c;
        private final JLabel summary = new JLabel();
        private final JComboBox<String> roomCombo;
        private final JComboBox<String> groupCombo;
        private final JComboBox<String> sceneCombo;
        private final JTextArea details = area();

        OverviewPanel(final Context context) {
            c = context;
            roomCombo = idCombo(id -> roomName(c, id));
            groupCombo = idCombo(id -> groupName(c, id));
            sceneCombo = idCombo(id -> sceneName(c, id));
            setLayout(new BorderLayout(8, 8));
            JPanel controls = new JPanel();
            controls.setLayout(new GridLayout(0, 1, 4, 4));
            controls.add(summary);
            controls.add(row("Room", roomCombo,
                    button("ON", e -> c.house.controlRoom(c.userId(), selected(roomCombo), true)),
                    button("OFF", e -> c.house.controlRoom(c.userId(), selected(roomCombo), false))));
            controls.add(row("Nested group", groupCombo,
                    button("ON", e -> c.house.controlGroup(c.userId(), selected(groupCombo), true)),
                    button("OFF", e -> c.house.controlGroup(c.userId(), selected(groupCombo), false))));
            controls.add(row("Scene", sceneCombo,
                    button("Apply", e -> c.house.applyScene(selected(sceneCombo)))));
            add(controls, BorderLayout.NORTH);
            add(new JScrollPane(details), BorderLayout.CENTER);
        }

        @Override
        public void refresh() {
            fillIds(roomCombo, roomIds(c));
            fillIds(groupCombo, groupIds(c));
            fillIds(sceneCombo, sceneIds(c));
            summary.setText(c.house.getAddress() + " | " + c.house.getAllDevices().size()
                    + " devices | " + String.format("%.1f", c.house.getPowerWatts()) + " W now");
            details.setText(c.house.describeHouse());
        }
    }

    @SuppressWarnings("serial")
    private static class DevicePanel extends JPanel implements Refreshable {
        private final Context c;
        private final DefaultTableModel table = tableModel("Name", "Type", "Room", "State", "Online",
                "Fault", "Reading / target", "Watts");
        private final JComboBox<String> deviceCombo;
        private final JComboBox<String> roomCombo;
        private final JComboBox<String> typeCombo = new JComboBox<>(
                new String[]{"LIGHT", "THERMOSTAT", "PLUG", "SENSOR"});
        private final JComboBox<Vendor> vendorCombo = new JComboBox<>(Vendor.values());
        private final JTextField nameField = new JTextField(12);
        private final JTextField powerField = new JTextField("10", 5);
        private final JSlider brightness = new JSlider(0, 100, 80);
        private final JSpinner target = new JSpinner(new SpinnerNumberModel(24.0, 5.0, 35.0, 0.5));
        private final JLabel status = new JLabel(" ");

        DevicePanel(final Context context) {
            c = context;
            deviceCombo = idCombo(id -> deviceName(c, id));
            roomCombo = idCombo(id -> roomName(c, id));
            setLayout(new BorderLayout(8, 8));
            add(new JScrollPane(new JTable(table)), BorderLayout.CENTER);
            JPanel controls = new JPanel();
            controls.setLayout(new GridLayout(0, 1, 4, 4));
            controls.add(row("Device", deviceCombo,
                    button("ON", e -> c.house.controlDevice(c.userId(), roomOf(c, selected(deviceCombo)),
                            selected(deviceCombo), true)),
                    button("OFF", e -> c.house.controlDevice(c.userId(), roomOf(c, selected(deviceCombo)),
                            selected(deviceCombo), false))));
            controls.add(row("Brightness", brightness,
                    button("Apply", e -> c.house.setBrightness(c.userId(), selected(deviceCombo),
                            brightness.getValue()))));
            controls.add(row("Target C", target,
                    button("Apply", e -> c.house.setTarget(c.userId(), selected(deviceCombo),
                            (Double) target.getValue()))));
            controls.add(row("State", button("Report fault", e -> c.house.setDeviceFault(c.userId(),
                            selected(deviceCombo), true)),
                    button("Clear fault", e -> c.house.setDeviceFault(c.userId(), selected(deviceCombo), false)),
                    button("Offline", e -> c.house.setDeviceOnline(c.userId(), selected(deviceCombo), false)),
                    button("Online", e -> c.house.setDeviceOnline(c.userId(), selected(deviceCombo), true))));
            controls.add(row("Register", typeCombo, vendorCombo, nameField, powerField, roomCombo,
                    button("Create", e -> register())));
            controls.add(status);
            add(controls, BorderLayout.SOUTH);
        }

        private void register() {
            try {
                SmartDevice device = new DeviceFactory().create((String) typeCombo.getSelectedItem(),
                        (Vendor) vendorCombo.getSelectedItem(), nameField.getText(),
                        Double.parseDouble(powerField.getText()));
                boolean ok = c.house.registerDevice(c.userId(), selected(roomCombo), device);
                status.setText(ok ? "Registered " + device.getName() : "Registration denied");
            } catch (RuntimeException ex) {
                status.setText("Error: " + ex.getMessage());
            }
            refresh();
        }

        @Override
        public void refresh() {
            table.setRowCount(0);
            for (SmartDevice device : c.house.getAllDevices()) {
                table.addRow(new Object[]{device.getName(), device.getClass().getSimpleName(),
                        roomName(c, c.house.findRoomIdForDevice(device.getId())),
                        device.isStatus() ? "ON" : "OFF", device.isOnline() ? "YES" : "NO",
                        device.isHasFault() ? "YES" : "NO", reading(device),
                        String.format("%.1f", device.getCurrentPowerUsageWatts())});
            }
            fillIds(deviceCombo, deviceIds(c));
            fillIds(roomCombo, roomIds(c));
        }
    }

    @SuppressWarnings("serial")
    private static class AutomationPanel extends JPanel implements Refreshable {
        private final Context c;
        private final DefaultTableModel rules = tableModel("Rule", "Trigger", "Enabled");
        private final JTable ruleTable = new JTable(rules);
        private final JTextField ruleName = new JTextField(12);
        private final JComboBox<String> sensorCombo;
        private final JComboBox<String> lightCombo;
        private final JComboBox<AutomationRule.Operator> operator =
                new JComboBox<>(AutomationRule.Operator.values());
        private final JSpinner threshold = new JSpinner(new SpinnerNumberModel(0.5, 0.0, 100.0, 0.1));
        private final JTextField timeField = new JTextField("07:30", 5);
        private final JComboBox<String> scheduleDeviceCombo;
        private final JComboBox<String> scheduleAction = new JComboBox<>(new String[]{"ON", "OFF"});
        private final JSlider readingSlider = new JSlider(0, 100, 50);
        private final JTextArea history = area();

        AutomationPanel(final Context context) {
            c = context;
            sensorCombo = idCombo(id -> deviceName(c, id));
            lightCombo = idCombo(id -> deviceName(c, id));
            scheduleDeviceCombo = idCombo(id -> deviceName(c, id));
            setLayout(new BorderLayout(8, 8));
            add(new JScrollPane(ruleTable), BorderLayout.NORTH);
            JPanel controls = new JPanel();
            controls.setLayout(new GridLayout(0, 1, 4, 4));
            controls.add(row("Name", ruleName, "Sensor", sensorCombo, "Light", lightCombo));
            controls.add(row("If reading", operator, threshold,
                    button("Add event rule", e -> addEventRule())));
            controls.add(row("Daily HH:MM", timeField, "Device", scheduleDeviceCombo,
                    scheduleAction, button("Add schedule rule", e -> addScheduleRule())));
            controls.add(row("Selected rule", button("Enable", e -> setRuleEnabled(true)),
                    button("Disable", e -> setRuleEnabled(false))));
            controls.add(row("Reading", readingSlider,
                    button("Publish", e -> publish()),
                    button("Check schedule now", e -> c.house.checkSchedule(LocalTime.now()))));
            add(controls, BorderLayout.CENTER);
            add(new JScrollPane(history), BorderLayout.SOUTH);
        }

        private void addEventRule() {
            SensorDevice sensor = (SensorDevice) c.house.findDeviceById(selected(sensorCombo));
            Command command = new SetLightBrightnessCommand(c.house, c.userId(), selected(lightCombo), 100);
            c.house.addRule(AutomationRule.forEvent(ruleName.getText(),
                    (AutomationRule.Operator) operator.getSelectedItem(),
                    (Double) threshold.getValue(), command));
            if (sensor != null) {
                c.house.observeSensor(sensor);
            }
            refresh();
        }

        private void addScheduleRule() {
            String[] parts = timeField.getText().trim().split(":");
            Schedule schedule = new Schedule(Integer.parseInt(parts[0]), Integer.parseInt(parts[1]));
            String deviceId = selected(scheduleDeviceCombo);
            String roomId = c.house.findRoomIdForDevice(deviceId);
            Command command = "ON".equals(scheduleAction.getSelectedItem())
                    ? new TurnDeviceOnCommand(c.house, c.userId(), roomId, deviceId)
                    : new TurnDeviceOffCommand(c.house, c.userId(), roomId, deviceId);
            c.house.addRule(AutomationRule.forSchedule(ruleName.getText(), schedule, command));
            refresh();
        }

        private void setRuleEnabled(boolean enabled) {
            int index = ruleTable.getSelectedRow();
            if (index >= 0 && index < c.house.getRules().size()) {
                AutomationRule rule = c.house.getRules().get(index);
                if (enabled) {
                    rule.enable();
                } else {
                    rule.disable();
                }
            }
            refresh();
        }

        private void publish() {
            SensorDevice sensor = (SensorDevice) c.house.findDeviceById(selected(sensorCombo));
            if (sensor != null) {
                c.house.publishReading(sensor, readingSlider.getValue());
            }
            refresh();
        }

        @Override
        public void refresh() {
            rules.setRowCount(0);
            for (AutomationRule rule : c.house.getRules()) {
                rules.addRow(new Object[]{rule.getName(), rule.describeCondition(),
                        rule.isEnabled() ? "YES" : "NO"});
            }
            fillIds(sensorCombo, sensorIds(c));
            fillIds(lightCombo, lightIds(c));
            fillIds(scheduleDeviceCombo, deviceIds(c));
            StringBuilder text = new StringBuilder();
            for (String line : c.house.getAutomationHistory()) {
                text.append(line).append(System.lineSeparator());
            }
            history.setText(text.toString());
        }
    }

    @SuppressWarnings("serial")
    private static class AlertPanel extends JPanel implements Refreshable {
        private final Context c;
        private final JComboBox<AlertSeverity> severity = new JComboBox<>(AlertSeverity.values());
        private final JTextField message = new JTextField(24);

        AlertPanel(Context context) {
            c = context;
            setLayout(new BorderLayout(8, 8));
            add(row("Severity", severity, "Message", message,
                    button("Raise", e -> {
                        String routed = c.house.raiseAlert((AlertSeverity) severity.getSelectedItem(),
                                message.getText());
                        c.alertLog.addElement(routed.equals("") ? "Unhandled alert" : routed);
                    }),
                    button("Clear log", e -> c.alertLog.clear())), BorderLayout.NORTH);
            add(new JScrollPane(new JList<>(c.alertLog)), BorderLayout.CENTER);
        }

        @Override
        public void refresh() {
            repaint();
        }
    }

    @SuppressWarnings("serial")
    private static class EnergyPanel extends JPanel implements Refreshable {
        private final Context c;
        private final DefaultTableModel reports = tableModel("Policy", "Total kWh", "Baseline kWh",
                "Saved kWh", "Saved %");
        private final JComboBox<EnergyPolicy> policies = new JComboBox<>(new EnergyPolicy[]{
                new ComfortPolicy(), new EcoPolicy(), new AwayPolicy()});
        private final JLabel active = new JLabel();

        EnergyPanel(Context context) {
            c = context;
            setLayout(new BorderLayout(8, 8));
            JPanel controls = new JPanel();
            controls.setLayout(new GridLayout(0, 1, 4, 4));
            controls.add(active);
            controls.add(row("Policy", policies,
                    button("Apply", e -> c.house.applyEnergyPolicy(
                            (EnergyPolicy) policies.getSelectedItem())),
                    button("Compare 24h", e -> {
                        c.house.compareEnergyPolicies(Arrays.asList(
                                new ComfortPolicy(), new EcoPolicy(), new AwayPolicy()), 24.0);
                        refresh();
                    })));
            add(controls, BorderLayout.NORTH);
            add(new JScrollPane(new JTable(reports)), BorderLayout.CENTER);
        }

        @Override
        public void refresh() {
            active.setText("Active policy: " + c.house.energy().getActivePolicy().getName());
            reports.setRowCount(0);
            for (Energy_Management.EnergyReport report : c.house.getEnergyReports()) {
                reports.addRow(new Object[]{report.getPolicyName(),
                        String.format("%.4f", report.getTotalKwh()),
                        String.format("%.4f", report.getBaselineKwh()),
                        String.format("%.4f", report.getSavingsKwh()),
                        String.format("%.2f", report.getSavingsPercent())});
            }
        }
    }

    @SuppressWarnings("serial")
    private static class HouseholdPanel extends JPanel implements Refreshable {
        private final Context c;
        private final DefaultTableModel members = tableModel("Name", "Email", "Role");
        private final JTextField name = new JTextField(12);
        private final JTextField email = new JTextField(16);
        private final JTextField password = new JTextField(10);
        private final JComboBox<HouseholdDirectory.Role> newRole = new JComboBox<>(
                new HouseholdDirectory.Role[]{HouseholdDirectory.Role.Member, HouseholdDirectory.Role.Guest});
        private final JComboBox<String> memberCombo;
        private final JComboBox<String> guestCombo;
        private final JComboBox<String> roomCombo;
        private final JComboBox<String> deviceCombo;
        private final JLabel status = new JLabel(" ");

        HouseholdPanel(final Context context) {
            c = context;
            memberCombo = idCombo(id -> userName(c, id));
            guestCombo = idCombo(id -> userName(c, id));
            roomCombo = idCombo(id -> roomName(c, id));
            deviceCombo = idCombo(id -> deviceName(c, id));
            setLayout(new BorderLayout(8, 8));
            add(new JScrollPane(new JTable(members)), BorderLayout.NORTH);
            JPanel controls = new JPanel();
            controls.setLayout(new GridLayout(0, 1, 4, 4));
            controls.add(row("Add", name, email, password, newRole,
                    button("Add member", e -> addMember())));
            controls.add(row("Change", memberCombo, newRole,
                    button("Change role", e -> c.house.changeRole(c.userId(),
                            selected(memberCombo), (HouseholdDirectory.Role) newRole.getSelectedItem()))));
            controls.add(row("Guest", guestCombo, roomCombo,
                    button("Grant room", e -> grantRoom(true)),
                    button("Revoke room", e -> grantRoom(false))));
            controls.add(row("Device", deviceCombo,
                    button("Grant device", e -> grantDevice(true)),
                    button("Revoke device", e -> grantDevice(false))));
            controls.add(status);
            add(controls, BorderLayout.CENTER);
        }

        private void addMember() {
            User user = new User(name.getText(), email.getText(), password.getText());
            boolean ok = c.house.addMember(user, (HouseholdDirectory.Role) newRole.getSelectedItem());
            status.setText(ok ? "Added " + user.getUser_name() : "Member already exists");
            refresh();
        }

        private void grantRoom(boolean grant) {
            User guest = c.house.findMemberById(selected(guestCombo));
            boolean ok = guest != null && (grant ? c.house.grantGuestRoom(guest, selected(roomCombo))
                    : c.house.revokeGuestRoom(guest, selected(roomCombo)));
            status.setText(ok ? "Room grant updated" : "Grant update denied");
        }

        private void grantDevice(boolean grant) {
            User guest = c.house.findMemberById(selected(guestCombo));
            boolean ok = guest != null && (grant ? c.house.grantGuestDevice(guest, selected(deviceCombo))
                    : c.house.revokeGuestDevice(guest, selected(deviceCombo)));
            status.setText(ok ? "Device grant updated" : "Grant update denied");
        }

        @Override
        public void refresh() {
            members.setRowCount(0);
            for (User user : c.house.getMembers()) {
                members.addRow(new Object[]{user.getUser_name(), user.getEmail(),
                        c.house.getRole(user.getUser_id())});
            }
            fillIds(memberCombo, c.demo.memberIds());
            fillIds(guestCombo, c.demo.memberIds());
            fillIds(roomCombo, roomIds(c));
            fillIds(deviceCombo, deviceIds(c));
        }
    }

    private static String selected(JComboBox<String> combo) {
        return (String) combo.getSelectedItem();
    }

    private static String reading(SmartDevice device) {
        if (device instanceof ThermostatDevice) {
            ThermostatDevice thermostat = (ThermostatDevice) device;
            return "target " + thermostat.getTargetTemperature()
                    + "C / current " + thermostat.getCurrentTemperature() + "C";
        }
        if (device instanceof SensorDevice) {
            SensorDevice sensor = (SensorDevice) device;
            return sensor.getCurrentReading() + " " + sensor.getUnit();
        }
        if (device instanceof Dimmable) {
            return ((Dimmable) device).getBrightness() + "%";
        }
        return "-";
    }

    private static String roomOf(Context c, String deviceId) {
        return c.house.findRoomIdForDevice(deviceId);
    }

    private static String userName(Context c, String id) {
        User user = c.house.findMemberById(id);
        return user == null ? id : user.getUser_name();
    }

    private static String roomName(Context c, String id) {
        Room room = c.house.findRoomById(id);
        return room == null ? id : room.getRoom_name();
    }

    private static String groupName(Context c, String id) {
        DeviceGroup group = c.house.findGroupById(id);
        return group == null ? id : group.getName();
    }

    private static String sceneName(Context c, String id) {
        Scene scene = c.house.findSceneById(id);
        return scene == null ? id : scene.getName();
    }

    private static String deviceName(Context c, String id) {
        SmartDevice device = c.house.findDeviceById(id);
        return device == null ? id : device.getName();
    }

    private static List<String> roomIds(Context c) {
        ArrayList<String> ids = new ArrayList<>();
        for (Floor floor : c.house.getFloors()) {
            for (Room room : floor.getRooms()) {
                ids.add(room.getRoom_id());
            }
        }
        return ids;
    }

    private static List<String> groupIds(Context c) {
        ArrayList<String> ids = new ArrayList<>();
        for (DeviceGroup group : c.house.getGroups()) {
            ids.add(group.getId());
        }
        return ids;
    }

    private static List<String> sceneIds(Context c) {
        ArrayList<String> ids = new ArrayList<>();
        for (Scene scene : c.house.getScenes()) {
            ids.add(scene.getId());
        }
        return ids;
    }

    private static List<String> deviceIds(Context c) {
        ArrayList<String> ids = new ArrayList<>();
        for (SmartDevice device : c.house.getAllDevices()) {
            ids.add(device.getId());
        }
        return ids;
    }

    private static List<String> sensorIds(Context c) {
        ArrayList<String> ids = new ArrayList<>();
        for (SmartDevice device : c.house.getAllDevices()) {
            if (device instanceof SensorDevice) {
                ids.add(device.getId());
            }
        }
        return ids;
    }

    private static List<String> lightIds(Context c) {
        ArrayList<String> ids = new ArrayList<>();
        for (SmartDevice device : c.house.getAllDevices()) {
            if (device instanceof Dimmable) {
                ids.add(device.getId());
            }
        }
        return ids;
    }

    private static JButton button(String text, ActionListener listener) {
        JButton button = new JButton(text);
        button.addActionListener(listener);
        return button;
    }

    private static JTextArea area() {
        JTextArea area = new JTextArea();
        area.setEditable(false);
        area.setLineWrap(true);
        return area;
    }

    private static JPanel row(Object... parts) {
        JPanel panel = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 3));
        for (Object part : parts) {
            if (part instanceof String) { panel.add(new JLabel((String) part)); }
            else { panel.add((Component) part); }
        }
        return panel;
    }

    private static DefaultTableModel tableModel(String... columns) {
        return new DefaultTableModel(columns, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
    }

    private static JComboBox<String> idCombo(Function<String, String> label) {
        JComboBox<String> combo = new JComboBox<>();
        combo.setRenderer(new DefaultListCellRenderer() {
            @Override
            public Component getListCellRendererComponent(JList<?> list, Object value, int index,
                                                          boolean isSelected, boolean hasFocus) {
                super.getListCellRendererComponent(list, value, index, isSelected, hasFocus);
                if (value != null) {
                    setText(label.apply((String) value));
                }
                return this;
            }
        });
        return combo;
    }

    private static void fillIds(JComboBox<String> combo, List<String> ids) {
        String previous = selected(combo);
        combo.removeAllItems();
        for (String id : ids) {
            combo.addItem(id);
        }
        if (ids.contains(previous)) {
            combo.setSelectedItem(previous);
        }
    }
}
