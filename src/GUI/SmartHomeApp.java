package GUI;

import Alert_Management.Alert;
import Alert_Management.AlertRecord;
import Alert_Management.AlertSeverity;
import Automation_Management.AutomationEngine;
import Automation_Management.AutomationRule;
import Automation_Management.ConditionOperator;
import Automation_Management.Schedule;
import Automation_Management.Scene;
import Automation_Management.SetLightBrightnessCommand;
import Automation_Management.TurnDeviceOnCommand;
import Devices_Management.ControlResult;
import Devices_Management.DeviceFactory;
import Devices_Management.DeviceGroup;
import Devices_Management.LightDevice;
import Devices_Management.SensorDevice;
import Devices_Management.SmartDevice;
import Devices_Management.SmartPlugDevice;
import Devices_Management.ThermostatDevice;
import Energy_Management.AwayPolicy;
import Energy_Management.ComfortPolicy;
import Energy_Management.EcoPolicy;
import Energy_Management.EnergyPolicy;
import Energy_Management.EnergyReport;
import Persistence_Management.PersistenceManager;
import User_Household.House;
import User_Household.Room;
import User_Household.User;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.DefaultComboBoxModel;
import javax.swing.DefaultListCellRenderer;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JFrame;
import javax.swing.JList;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JScrollPane;
import javax.swing.JSlider;
import javax.swing.JSpinner;
import javax.swing.JSplitPane;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.SpinnerNumberModel;
import javax.swing.SwingUtilities;
import javax.swing.UIManager;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridLayout;
import java.awt.Insets;
import java.awt.LayoutManager;
import java.nio.file.Path;
import java.time.Instant;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * Swing dashboard for the simulated smart home.
 * The GUI is intentionally thin: every action calls a domain method on House,
 * so permissions, validation, automation and energy rules stay in one place.
 */
public class SmartHomeApp extends JFrame {
    private static final long serialVersionUID = 1L;

    private static final Color NAVY = new Color(19, 32, 55);
    private static final Color NAVY_LIGHT = new Color(34, 52, 82);
    private static final Color ACCENT = new Color(37, 99, 235);
    private static final Color ACCENT_DARK = new Color(29, 78, 216);
    private static final Color BG = new Color(244, 247, 251);
    private static final Color CARD = Color.WHITE;
    private static final Color BORDER = new Color(224, 231, 240);
    private static final Color TEXT = new Color(31, 41, 55);
    private static final Color MUTED = new Color(107, 114, 128);
    private static final Color SUCCESS = new Color(22, 132, 87);
    private static final Color DANGER = new Color(190, 45, 55);
    private static final ZoneId GUI_ZONE = ZoneId.of("Africa/Cairo");

    private static final Font FONT = new Font("Segoe UI", Font.PLAIN, 13);
    private static final Font FONT_BOLD = new Font("Segoe UI", Font.BOLD, 13);
    private static final Font TITLE_FONT = new Font("Segoe UI", Font.BOLD, 24);
    private static final Font SUBTITLE_FONT = new Font("Segoe UI", Font.PLAIN, 13);
    private static final Font METRIC_FONT = new Font("Segoe UI", Font.BOLD, 22);

    // Swing state is never serialized; transient also keeps the JFrame lint-clean.
    private transient DemoData.Result demo;
    private User currentUser;
    private House house;
    private SensorDevice sensor;

    private final CardLayout cards = new CardLayout();
    private final JPanel contentPanel = new JPanel(cards);
    private final transient java.util.Map<String, JButton> navButtons = new java.util.LinkedHashMap<>();

    private final DefaultTableModel deviceModel = tableModel(
            "Name", "Type", "Room", "Vendor", "Status", "Online", "Fault", "Watts", "Reading/Temp");
    private final JTable deviceTable = new JTable(deviceModel);
    private final transient List<SmartDevice> visibleDevices = new ArrayList<>();
    private SmartDevice selectedDevice;

    private final DefaultTableModel ruleModel = tableModel(
            "Rule ID", "Name", "Type", "Enabled", "Triggers");
    private final JTable ruleTable = new JTable(ruleModel);
    private final transient List<AutomationRule> visibleRules = new ArrayList<>();

    private final DefaultTableModel alertModel = tableModel(
            "Time", "Severity", "Source", "Event", "Message", "Handler", "Action");
    private final JTable alertTable = new JTable(alertModel);

    private final DefaultTableModel reportModel = tableModel(
            "Policy", "Total kWh", "Baseline kWh", "Savings kWh", "Savings %");
    private final JTable reportTable = new JTable(reportModel);

    private final DefaultTableModel memberModel = tableModel("Name", "Email", "Role");
    private final JTable memberTable = new JTable(memberModel);

    private final JComboBox<Room> roomCombo = new JComboBox<>();
    private final JComboBox<Room> createDeviceRoomCombo = new JComboBox<>();
    private final JComboBox<User> memberCombo = new JComboBox<>();
    private final JComboBox<User> guestCombo = new JComboBox<>();
    private final JComboBox<Room> permissionRoomCombo = new JComboBox<>();
    private final JComboBox<SmartDevice> permissionDeviceCombo = new JComboBox<>();
    private final JComboBox<AlertSeverity> alertSeverityCombo = new JComboBox<>(AlertSeverity.values());
    private final JComboBox<SmartDevice> alertSourceCombo = new JComboBox<>();
    private final JComboBox<House.Role> newMemberRoleCombo = new JComboBox<>(new House.Role[]{
            House.Role.Member, House.Role.Guest, House.Role.Admin});
    private final JComboBox<House.Role> changeRoleCombo = new JComboBox<>(new House.Role[]{
            House.Role.Member, House.Role.Guest, House.Role.Admin, House.Role.Owner});
    private final JComboBox<EnergyPolicy> policyCombo = new JComboBox<>(new EnergyPolicy[]{
            new ComfortPolicy(), new EcoPolicy(), new AwayPolicy()});
    private final JComboBox<User> activeUserCombo = new JComboBox<>();
    private final JComboBox<Scene> sceneCombo = new JComboBox<>();
    private final JComboBox<DeviceGroup> groupCombo = new JComboBox<>();

    private final JComboBox<String> deviceTypeCombo = new JComboBox<>(new String[]{
            "LIGHT", "THERMOSTAT", "PLUG", "SENSOR"});
    private final JComboBox<String> deviceVendorCombo = new JComboBox<>(new String[]{
            "GENERIC", "HUE", "NEST"});
    private final JTextField deviceNameField = new JTextField();
    private final JTextField devicePowerField = new JTextField("10");

    private final JTextField ruleIdField = new JTextField();
    private final JTextField ruleNameField = new JTextField();
    private final JComboBox<ConditionOperator> ruleOperatorCombo = new JComboBox<>(ConditionOperator.values());
    private final JSpinner ruleThresholdSpinner = new JSpinner(new SpinnerNumberModel(0.5, 0.0, 100.0, 0.1));
    private final JComboBox<SensorDevice> ruleSensorCombo = new JComboBox<>();
    private final JComboBox<LightDevice> ruleLightCombo = new JComboBox<>();
    private final JTextField scheduleRuleIdField = new JTextField();
    private final JTextField scheduleClockField = new JTextField("07:30");
    private final JComboBox<SmartDevice> scheduleDeviceCombo = new JComboBox<>();

    private final JSlider brightnessSlider = new JSlider(0, 100, 80);
    private final JSlider sensorSlider = new JSlider(0, 100, 50);
    private final JSpinner targetSpinner = new JSpinner(new SpinnerNumberModel(24.0, 5.0, 35.0, 0.5));
    private final JTextField scheduleTimeField = new JTextField();
    private final JTextField alertEventField = new JTextField("MANUAL");
    private final JTextField alertValueField = new JTextField();
    private final JTextField alertMessageField = new JTextField();
    private final JTextField memberNameField = new JTextField();
    private final JTextField memberEmailField = new JTextField();
    private final JTextField memberPasswordField = new JTextField();

    private final JTextArea historyArea = new JTextArea();
    private final JTextArea energySummaryArea = new JTextArea();
    private JLabel statusLabel;
    private JLabel userCardLabel;
    private JLabel overviewMessageLabel;
    private JLabel groupMessageLabel;
    private JLabel selectedDeviceLabel;
    private JLabel readingDetailLabel;
    private JLabel brightnessValueLabel;
    private JLabel sensorLiveLabel;
    private JLabel sensorReadingLabel;
    private JLabel devicesMetric;
    private JLabel roomsMetric;
    private JLabel membersMetric;
    private JLabel alertsMetric;
    private JLabel policyMetric;
    private JLabel wattsMetric;

    private JButton turnOnButton;
    private JButton turnOffButton;
    private JButton applyBrightnessButton;
    private JButton applyTargetButton;
    private JButton reportFaultButton;
    private JButton clearFaultButton;
    private JButton goOfflineButton;
    private JButton goOnlineButton;
    private JButton enableRuleButton;
    private JButton disableRuleButton;
    private JButton switchUserButton;

    public static void main(String[] args) {
        try {
            UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
        } catch (Exception ignored) {
            // The system look-and-feel is a nicety; the app runs with the default if unavailable.
        }
        SwingUtilities.invokeLater(() -> {
            DemoData.Result demo = DemoData.build();
            User signedInUser = showLoginDialog(demo);
            if (signedInUser == null) {
                return; // The user cancelled sign-in; nothing else should start.
            }
            new SmartHomeApp(demo, signedInUser).setVisible(true);
        });
    }

    /** Convenience constructor used by automated smoke tests. */
    public SmartHomeApp(DemoData.Result demo) {
        this(demo, demo.getOwner());
    }

    // JFrame setup calls inherited setters while this window is still under construction;
    // none of them reads subclass state, so the theoretical this-escape is safe here.
    @SuppressWarnings("this-escape")
    public SmartHomeApp(DemoData.Result demo, User initialUser) {
        applyDemo(demo);
        if (initialUser != null && demo.getHouse().household().getRole(initialUser.getUser_id()) != null) {
            this.currentUser = initialUser;
        }
        initComponents();

        setTitle("SmartHome Control Center");
        setSize(1280, 820);
        setMinimumSize(new Dimension(1080, 700));
        setLocationRelativeTo(null);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLayout(new BorderLayout());

        add(buildSidebar(), BorderLayout.WEST);
        add(buildContent(), BorderLayout.CENTER);
        add(buildStatusBar(), BorderLayout.SOUTH);

        refreshAll();
        setStatus("Signed in as " + currentUser.getUser_name() + " (" + roleOf(currentUser) + ").");
    }

    // ---------- Construction ----------

    private void applyDemo(DemoData.Result data) {
        applyDemo(data, data.getOwner());
    }

    private void applyDemo(DemoData.Result data, User activeUser) {
        this.demo = data;
        this.currentUser = activeUser;
        this.house = data.getHouse();
        this.sensor = data.getSensor();
        this.selectedDevice = null;
    }

    private void refreshIdentityCard() {
        if (userCardLabel == null) {
            return;
        }
        userCardLabel.setText("<html><b>" + currentUser.getUser_name()
                + "</b><br/><font color='#9CB2D6'>" + roleOf(currentUser) + "</font></html>");
    }

    private void switchActiveUser() {
        User target = (User) activeUserCombo.getSelectedItem();
        if (target == null) {
            showError("Select an account to switch to.");
            return;
        }
        if (target.equals(currentUser)) {
            setStatus("Already acting as " + target.getUser_name() + ".");
            return;
        }

        JPasswordField password = new JPasswordField();
        JPanel panel = new JPanel(new BorderLayout(6, 6));
        panel.add(new JLabel("Password for " + target.getUser_name() + ":"), BorderLayout.NORTH);
        panel.add(password, BorderLayout.CENTER);
        int result = JOptionPane.showConfirmDialog(this, panel, "SmartHome sign in",
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
        if (result != JOptionPane.OK_OPTION) {
            activeUserCombo.setSelectedItem(currentUser);
            return;
        }
        if (!target.checkPassword(new String(password.getPassword()))) {
            activeUserCombo.setSelectedItem(currentUser);
            showError("Wrong password. Active user was not changed.");
            return;
        }

        currentUser = target;
        refreshIdentityCard();
        refreshAll();
        setStatus("Acting as " + target.getUser_name() + " (" + roleOf(target) + ").");
    }

    private static User showLoginDialog(DemoData.Result demo) {
        JComboBox<User> accounts = new JComboBox<>();
        accounts.addItem(demo.getOwner());
        for (User member : demo.getHouse().household().getMembers()) {
            if (!member.equals(demo.getOwner())) {
                accounts.addItem(member);
            }
        }
        accounts.setRenderer(new DefaultListCellRenderer() {
            @Override
            public Component getListCellRendererComponent(JList<?> list, Object value, int index,
                                                          boolean selected, boolean focused) {
                super.getListCellRendererComponent(list, value, index, selected, focused);
                if (value instanceof User) {
                    User user = (User) value;
                    setText(user.getUser_name() + " (" + demo.getHouse().household().getRole(user.getUser_id()) + ")");
                }
                return this;
            }
        });

        JPasswordField password = new JPasswordField(14);
        JPanel panel = new JPanel(new GridLayout(3, 2, 8, 8));
        panel.add(new JLabel("Account:"));
        panel.add(accounts);
        panel.add(new JLabel("Password:"));
        panel.add(password);
        panel.add(new JLabel("<html>Demo passwords:<br>owner = demo123<br>others = pw</html>"));
        panel.add(new JLabel("Save/Load keeps the whole household graph."));

        Object[] options = {"Sign in", "Create account", "Cancel"};
        while (true) {
            int choice = JOptionPane.showOptionDialog(null, panel, "SmartHome sign in",
                    JOptionPane.DEFAULT_OPTION, JOptionPane.QUESTION_MESSAGE, null, options, options[0]);
            if (choice == JOptionPane.CLOSED_OPTION || choice == 2) {
                return null;
            }
            if (choice == 0) {
                User selected = (User) accounts.getSelectedItem();
                if (selected == null || !selected.checkPassword(new String(password.getPassword()))) {
                    JOptionPane.showMessageDialog(null, "Invalid password. Try again.",
                            "SmartHome", JOptionPane.ERROR_MESSAGE);
                    password.setText("");
                    continue;
                }
                return selected;
            }

            User created = showCreateAccountDialog(demo.getHouse());
            if (created != null) {
                accounts.addItem(created);
                accounts.setSelectedItem(created);
                password.setText("");
                JOptionPane.showMessageDialog(null,
                        "Account created for " + created.getUser_name() + ". Enter its password to sign in.",
                        "SmartHome", JOptionPane.INFORMATION_MESSAGE);
            }
        }
    }

    private static User showCreateAccountDialog(House house) {
        JTextField name = new JTextField();
        JTextField email = new JTextField();
        JPasswordField password = new JPasswordField();
        JComboBox<House.Role> role = new JComboBox<>(new House.Role[]{
                House.Role.Member, House.Role.Guest, House.Role.Admin});
        JPanel panel = new JPanel(new GridLayout(4, 2, 8, 8));
        panel.add(new JLabel("Username:"));
        panel.add(name);
        panel.add(new JLabel("Email:"));
        panel.add(email);
        panel.add(new JLabel("Password:"));
        panel.add(password);
        panel.add(new JLabel("Household role:"));
        panel.add(role);

        int result = JOptionPane.showConfirmDialog(null, panel, "Create a SmartHome account",
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
        if (result != JOptionPane.OK_OPTION) {
            return null;
        }
        try {
            User user = new User(name.getText().trim(), email.getText().trim(),
                    new String(password.getPassword()));
            if (!house.household().addMember(user, (House.Role) role.getSelectedItem())) {
                throw new IllegalArgumentException("That account could not be added to the household.");
            }
            return user;
        } catch (IllegalArgumentException ex) {
            JOptionPane.showMessageDialog(null, ex.getMessage(), "SmartHome", JOptionPane.ERROR_MESSAGE);
            return null;
        }
    }

    private void initComponents() {
        styleTable(deviceTable);
        styleTable(ruleTable);
        styleTable(alertTable);
        styleTable(reportTable);
        styleTable(memberTable);

        brightnessSlider.setMajorTickSpacing(25);
        brightnessSlider.setPaintTicks(true);
        brightnessSlider.setPaintLabels(true);
        sensorSlider.setMajorTickSpacing(25);
        sensorSlider.setPaintTicks(true);
        sensorSlider.setPaintLabels(true);

        historyArea.setEditable(false);
        historyArea.setLineWrap(true);
        historyArea.setWrapStyleWord(true);
        historyArea.setFont(FONT);
        historyArea.setBackground(new Color(250, 251, 253));

        energySummaryArea.setEditable(false);
        energySummaryArea.setLineWrap(true);
        energySummaryArea.setWrapStyleWord(true);
        energySummaryArea.setFont(FONT);
        energySummaryArea.setBackground(new Color(250, 251, 253));

        scheduleTimeField.setText(String.valueOf(demo.getDemoDueMillis()));

        deviceTable.getSelectionModel().addListSelectionListener(event -> {
            if (!event.getValueIsAdjusting()) {
                int row = deviceTable.getSelectedRow();
                selectedDevice = (row >= 0 && row < visibleDevices.size()) ? visibleDevices.get(row) : null;
                updateControlForm();
            }
        });

        installRenderers();
    }

    private JPanel buildSidebar() {
        JPanel sidebar = new JPanel(new BorderLayout());
        sidebar.setBackground(NAVY);
        sidebar.setPreferredSize(new Dimension(232, 0));

        JPanel top = new JPanel();
        top.setOpaque(false);
        top.setLayout(new BoxLayout(top, BoxLayout.Y_AXIS));
        top.setBorder(BorderFactory.createEmptyBorder(26, 18, 16, 18));

        JLabel brand = new JLabel("SMARTHOME");
        brand.setFont(new Font("Segoe UI", Font.BOLD, 18));
        brand.setForeground(CARD);
        brand.setAlignmentX(LEFT_ALIGNMENT);
        top.add(brand);

        JLabel tagline = new JLabel("Automation & Energy");
        tagline.setFont(FONT);
        tagline.setForeground(new Color(156, 178, 214));
        tagline.setAlignmentX(LEFT_ALIGNMENT);
        top.add(tagline);

        top.add(Box.createVerticalStrut(30));
        top.add(navButton("Overview", "overview"));
        top.add(Box.createVerticalStrut(6));
        top.add(navButton("Devices", "devices"));
        top.add(Box.createVerticalStrut(6));
        top.add(navButton("Automation", "automation"));
        top.add(Box.createVerticalStrut(6));
        top.add(navButton("Alerts", "alerts"));
        top.add(Box.createVerticalStrut(6));
        top.add(navButton("Energy", "energy"));
        top.add(Box.createVerticalStrut(6));
        top.add(navButton("Household", "household"));
        top.add(Box.createVerticalGlue());

        sidebar.add(top, BorderLayout.CENTER);

        userCardLabel = new JLabel();
        userCardLabel.setFont(FONT);
        userCardLabel.setForeground(CARD);
        userCardLabel.setBorder(BorderFactory.createEmptyBorder(14, 18, 14, 18));
        sidebar.add(userCardLabel, BorderLayout.NORTH);
        refreshIdentityCard();

        JPanel bottom = new JPanel(new GridLayout(4, 1, 8, 8));
        bottom.setOpaque(false);
        bottom.setBorder(BorderFactory.createEmptyBorder(8, 18, 22, 18));

        JPanel identityRow = new JPanel(new BorderLayout(4, 4));
        identityRow.setOpaque(false);
        identityRow.add(activeUserCombo, BorderLayout.CENTER);
        switchUserButton = smallButton("Switch user", NAVY_LIGHT, CARD);
        switchUserButton.addActionListener(event -> switchActiveUser());
        identityRow.add(switchUserButton, BorderLayout.SOUTH);

        JButton save = smallButton("Save state", NAVY_LIGHT, CARD);
        JButton load = smallButton("Load state", NAVY_LIGHT, CARD);
        JButton reset = smallButton("Reset demo", NAVY_LIGHT, CARD);
        save.addActionListener(event -> saveState());
        load.addActionListener(event -> loadState());
        reset.addActionListener(event -> {
            DemoData.Result freshDemo = DemoData.build();
            applyDemo(freshDemo, freshDemo.getOwner());
            scheduleTimeField.setText(String.valueOf(demo.getDemoDueMillis()));
            refreshAll();
            setStatus("Demo household reset and signed in as owner.");
        });
        bottom.add(identityRow);
        bottom.add(save);
        bottom.add(load);
        bottom.add(reset);
        sidebar.add(bottom, BorderLayout.SOUTH);

        return sidebar;
    }

    private JPanel buildContent() {
        contentPanel.setBackground(BG);
        contentPanel.add(createCard("Household overview",
                "Live status for the whole home", buildOverview()), "overview");
        contentPanel.add(createCard("Devices & rooms",
                "Control lights, thermostats, plugs and sensors", buildDevices()), "devices");
        contentPanel.add(createCard("Automation",
                "Rules, sensor events, schedules and execution history", buildAutomation()), "automation");
        contentPanel.add(createCard("Monitoring & alerts",
                "Classify problems and route them by urgency", buildAlerts()), "alerts");
        contentPanel.add(createCard("Energy policies",
                "Compare Comfort, Eco and Away against the baseline", buildEnergy()), "energy");
        contentPanel.add(createCard("Household members",
                "Roles, guest limits and account management", buildHousehold()), "household");
        return contentPanel;
    }

    private JPanel buildStatusBar() {
        JPanel bar = new JPanel(new BorderLayout());
        bar.setBorder(BorderFactory.createEmptyBorder(8, 20, 8, 20));
        bar.setBackground(CARD);
        statusLabel = new JLabel("Ready");
        statusLabel.setFont(FONT);
        statusLabel.setForeground(MUTED);
        bar.add(statusLabel, BorderLayout.WEST);
        return bar;
    }

    private JPanel createCard(String title, String subtitle, JComponent body) {
        JPanel wrapper = new JPanel(new BorderLayout(0, 18));
        wrapper.setBackground(BG);
        wrapper.setBorder(BorderFactory.createEmptyBorder(24, 28, 24, 28));

        JPanel header = new JPanel();
        header.setOpaque(false);
        header.setLayout(new BoxLayout(header, BoxLayout.Y_AXIS));
        JLabel titleLabel = new JLabel(title);
        titleLabel.setFont(TITLE_FONT);
        titleLabel.setForeground(TEXT);
        titleLabel.setAlignmentX(LEFT_ALIGNMENT);
        JLabel subtitleLabel = new JLabel(subtitle);
        subtitleLabel.setFont(SUBTITLE_FONT);
        subtitleLabel.setForeground(MUTED);
        subtitleLabel.setAlignmentX(LEFT_ALIGNMENT);
        header.add(titleLabel);
        header.add(Box.createVerticalStrut(3));
        header.add(subtitleLabel);

        wrapper.add(header, BorderLayout.NORTH);
        wrapper.add(body, BorderLayout.CENTER);
        return wrapper;
    }

    // ---------- Overview ----------

    private JPanel buildOverview() {
        JPanel outer = new JPanel(new BorderLayout(0, 16));
        outer.setOpaque(false);

        devicesMetric = new JLabel("0");
        roomsMetric = new JLabel("0");
        membersMetric = new JLabel("0");
        alertsMetric = new JLabel("0");
        policyMetric = new JLabel("None");
        wattsMetric = new JLabel("0.0 W");

        JPanel metrics = new JPanel(new GridLayout(2, 3, 12, 12));
        metrics.setOpaque(false);
        metrics.add(metricCard("Registered devices", devicesMetric));
        metrics.add(metricCard("Rooms", roomsMetric));
        metrics.add(metricCard("Household members", membersMetric));
        metrics.add(metricCard("Alerts routed", alertsMetric));
        metrics.add(metricCard("Active policy", policyMetric));
        metrics.add(metricCard("Live power", wattsMetric));
        outer.add(metrics, BorderLayout.NORTH);

        JPanel lower = new JPanel(new GridLayout(3, 1, 14, 14));
        lower.setOpaque(false);
        lower.add(buildRoomActions());
        lower.add(buildGroupActions());
        lower.add(buildSceneActions());
        outer.add(lower, BorderLayout.CENTER);
        return outer;
    }

    private JPanel buildRoomActions() {
        JPanel panel = whitePanel(new BorderLayout(10, 10));
        JLabel title = sectionLabel("Room-wide actions");
        title.setBorder(BorderFactory.createEmptyBorder(0, 0, 4, 0));
        panel.add(title, BorderLayout.NORTH);

        JPanel row = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 6));
        row.setOpaque(false);
        row.add(mutedLabel("Room:"));
        row.add(roomCombo);
        JButton roomOn = primary("Turn room ON");
        JButton roomOff = secondary("Turn room OFF");
        roomOn.addActionListener(event -> applyRoomAction(true));
        roomOff.addActionListener(event -> applyRoomAction(false));
        row.add(roomOn);
        row.add(roomOff);
        panel.add(row, BorderLayout.CENTER);

        overviewMessageLabel = mutedLabel("Choose a room, then apply one action to every device in it.");
        overviewMessageLabel.setBorder(BorderFactory.createEmptyBorder(0, 4, 4, 4));
        panel.add(overviewMessageLabel, BorderLayout.SOUTH);
        return panel;
    }

    private JPanel buildGroupActions() {
        JPanel panel = whitePanel(new BorderLayout(10, 10));
        panel.add(sectionLabel("Nested groups (Composite)"), BorderLayout.NORTH);
        JPanel row = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 6));
        row.setOpaque(false);
        row.add(mutedLabel("Group:"));
        row.add(groupCombo);
        JButton groupOn = primary("Turn group ON");
        JButton groupOff = secondary("Turn group OFF");
        groupOn.addActionListener(event -> applyGroupAction(true));
        groupOff.addActionListener(event -> applyGroupAction(false));
        row.add(groupOn);
        row.add(groupOff);
        panel.add(row, BorderLayout.CENTER);

        groupMessageLabel = mutedLabel("Living Zone contains a child Lighting group and the TV plug.");
        groupMessageLabel.setBorder(BorderFactory.createEmptyBorder(0, 4, 4, 4));
        panel.add(groupMessageLabel, BorderLayout.SOUTH);
        return panel;
    }

    private JPanel buildSceneActions() {
        JPanel panel = whitePanel(new BorderLayout(10, 10));
        panel.add(sectionLabel("Reusable scenes (Command)"), BorderLayout.NORTH);
        JPanel row = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 6));
        row.setOpaque(false);
        row.add(mutedLabel("Scene:"));
        row.add(sceneCombo);
        JButton applyScene = primary("Apply scene");
        applyScene.addActionListener(event -> {
            Scene scene = (Scene) sceneCombo.getSelectedItem();
            if (scene == null || !house.scenes().applyScene(scene.getSceneId())) {
                showError("Select an available scene.");
                return;
            }
            setStatus(scene.getName() + " scene applied.");
            overviewMessageLabel.setText(scene.getName() + " scene applied.");
            refreshAll();
        });
        row.add(applyScene);
        panel.add(row, BorderLayout.CENTER);
        return panel;
    }

    // ---------- Devices ----------

    private JPanel buildDevices() {
        JPanel outer = new JPanel(new BorderLayout(0, 10));
        outer.setOpaque(false);
        JSplitPane split = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT,
                tableScroll(deviceTable), buildDeviceControls());
        split.setResizeWeight(0.62);
        split.setDividerLocation(730);
        split.setBorder(null);
        split.setBackground(BG);
        outer.add(split, BorderLayout.CENTER);
        outer.add(buildDeviceRegistrationPanel(), BorderLayout.SOUTH);
        return outer;
    }

    private JPanel buildDeviceRegistrationPanel() {
        JPanel panel = whitePanel(new BorderLayout(8, 8));
        panel.setBorder(BorderFactory.createCompoundBorder(
                cardBorder(), BorderFactory.createEmptyBorder(10, 12, 10, 12)));
        JPanel fields = new JPanel(new GridLayout(1, 5, 8, 8));
        fields.setOpaque(false);
        fields.add(labeledField("Type", deviceTypeCombo));
        fields.add(labeledField("Vendor", deviceVendorCombo));
        fields.add(labeledField("Name", deviceNameField));
        fields.add(labeledField("Power (W)", devicePowerField));
        fields.add(labeledField("Room", createDeviceRoomCombo));
        panel.add(fields, BorderLayout.CENTER);

        JButton register = successButton("Register device");
        register.addActionListener(event -> registerDevice());
        JPanel footer = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        footer.setOpaque(false);
        footer.add(mutedLabel("Factory Method creates the device; House registers it (Owner/Admin only)."));
        footer.add(register);
        panel.add(footer, BorderLayout.SOUTH);
        return panel;
    }

    private JPanel buildDeviceControls() {
        JPanel panel = whitePanel(null);
        panel.setLayout(new BoxLayout(panel, BoxLayout.Y_AXIS));
        panel.setBorder(BorderFactory.createCompoundBorder(
                cardBorder(), BorderFactory.createEmptyBorder(16, 16, 16, 16)));

        selectedDeviceLabel = new JLabel("Select a device in the table");
        selectedDeviceLabel.setFont(FONT_BOLD);
        selectedDeviceLabel.setForeground(TEXT);
        addLeft(panel, selectedDeviceLabel);
        readingDetailLabel = mutedLabel("No live reading selected");
        addLeft(panel, readingDetailLabel);
        addLeft(panel, Box.createVerticalStrut(12));

        turnOnButton = successButton("Turn ON");
        turnOffButton = secondary("Turn OFF");
        turnOnButton.addActionListener(event -> setSelectedPower(true));
        turnOffButton.addActionListener(event -> setSelectedPower(false));
        addLeft(panel, buttonRow(turnOnButton, turnOffButton));
        addLeft(panel, Box.createVerticalStrut(16));

        addLeft(panel, sectionLabel("Light brightness"));
        addLeft(panel, brightnessSlider);
        brightnessValueLabel = mutedLabel("80%");
        brightnessSlider.addChangeListener(event -> brightnessValueLabel.setText(brightnessSlider.getValue() + "%"));
        applyBrightnessButton = primary("Apply brightness");
        applyBrightnessButton.addActionListener(event -> applyBrightness());
        addLeft(panel, buttonRow(brightnessValueLabel, applyBrightnessButton));
        addLeft(panel, Box.createVerticalStrut(16));

        addLeft(panel, sectionLabel("Thermostat target"));
        addLeft(panel, targetSpinner);
        applyTargetButton = primary("Apply target");
        applyTargetButton.addActionListener(event -> applyTarget());
        addLeft(panel, buttonRow(applyTargetButton));
        addLeft(panel, Box.createVerticalStrut(16));

        addLeft(panel, sectionLabel("Connection & faults"));
        reportFaultButton = secondary("Report fault");
        clearFaultButton = secondary("Clear fault");
        goOfflineButton = secondary("Go offline");
        goOnlineButton = secondary("Go online");
        reportFaultButton.addActionListener(event -> setSelectedFault(true));
        clearFaultButton.addActionListener(event -> setSelectedFault(false));
        goOfflineButton.addActionListener(event -> setSelectedOnline(false));
        goOnlineButton.addActionListener(event -> setSelectedOnline(true));
        addLeft(panel, buttonRow(reportFaultButton, clearFaultButton));
        addLeft(panel, buttonRow(goOfflineButton, goOnlineButton));
        addLeft(panel, Box.createVerticalGlue());
        return panel;
    }

    // ---------- Automation ----------

    private JPanel buildAutomation() {
        JPanel outer = new JPanel(new BorderLayout(0, 14));
        outer.setOpaque(false);

        JSplitPane split = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT,
                tableScroll(ruleTable), buildAutomationControls());
        split.setResizeWeight(0.62);
        split.setDividerLocation(730);
        split.setBorder(null);
        split.setBackground(BG);

        JPanel historyPanel = whitePanel(new BorderLayout(8, 8));
        historyPanel.setBorder(BorderFactory.createCompoundBorder(
                cardBorder(), BorderFactory.createEmptyBorder(12, 12, 12, 12)));
        historyPanel.add(sectionLabel("Execution history (read-only)"), BorderLayout.NORTH);
        historyPanel.add(new JScrollPane(historyArea), BorderLayout.CENTER);

        outer.add(split, BorderLayout.CENTER);
        outer.add(historyPanel, BorderLayout.SOUTH);
        return outer;
    }

    private JPanel buildAutomationControls() {
        JPanel panel = whitePanel(null);
        panel.setLayout(new BoxLayout(panel, BoxLayout.Y_AXIS));
        panel.setBorder(BorderFactory.createCompoundBorder(
                cardBorder(), BorderFactory.createEmptyBorder(16, 16, 16, 16)));

        addLeft(panel, sectionLabel("Event rules"));
        enableRuleButton = primary("Enable selected rule");
        disableRuleButton = secondary("Disable selected rule");
        enableRuleButton.addActionListener(event -> setRuleEnabled(true));
        disableRuleButton.addActionListener(event -> setRuleEnabled(false));
        addLeft(panel, buttonRow(enableRuleButton, disableRuleButton));
        addLeft(panel, Box.createVerticalStrut(10));

        addLeft(panel, sectionLabel("Configure a rule"));
        addLeft(panel, labeledField("Rule ID", ruleIdField));
        addLeft(panel, labeledField("Rule name", ruleNameField));
        addLeft(panel, labeledField("Sensor source", ruleSensorCombo));
        addLeft(panel, labeledField("Operator", ruleOperatorCombo));
        addLeft(panel, labeledField("Threshold", ruleThresholdSpinner));
        addLeft(panel, labeledField("Target light", ruleLightCombo));
        JButton addRule = successButton("Add event rule");
        addRule.addActionListener(event -> addEventRule());
        addLeft(panel, buttonRow(addRule));
        addLeft(panel, Box.createVerticalStrut(14));

        addLeft(panel, sectionLabel("Add a daily schedule rule"));
        addLeft(panel, labeledField("Schedule rule ID", scheduleRuleIdField));
        addLeft(panel, labeledField("Time HH:MM (Africa/Cairo)", scheduleClockField));
        addLeft(panel, labeledField("Turn ON device", scheduleDeviceCombo));
        JButton addSchedule = successButton("Add daily schedule");
        addSchedule.addActionListener(event -> addDailyScheduleRule());
        addLeft(panel, buttonRow(addSchedule));
        addLeft(panel, Box.createVerticalStrut(14));

        addLeft(panel, sectionLabel("Publish a sensor reading"));
        sensorLiveLabel = mutedLabel("No sensor selected");
        addLeft(panel, sensorLiveLabel);
        sensorReadingLabel = mutedLabel("0.50");
        sensorSlider.addChangeListener(event ->
                sensorReadingLabel.setText(String.format("%.2f", sensorSlider.getValue() / 100.0)));
        addLeft(panel, sensorSlider);
        JButton publish = primary("Publish reading");
        publish.addActionListener(event -> {
            if (sensor == null) {
                showError("No sensor is available in this household.");
                return;
            }
            double value = sensorSlider.getValue() / 100.0;
            sensor.updateReading(value);
            setStatus("Published sensor reading " + String.format("%.2f", value)
                    + " from " + sensor.getName());
            refreshAll();
        });
        addLeft(panel, buttonRow(sensorReadingLabel, publish));
        addLeft(panel, Box.createVerticalStrut(14));

        addLeft(panel, sectionLabel("Schedules"));
        addLeft(panel, mutedLabel("Epoch milliseconds for one schedule check:"));
        addLeft(panel, scheduleTimeField);
        JButton useDemoTime = secondary("Use demo 07:30");
        JButton runSchedules = primary("Run schedules");
        useDemoTime.addActionListener(event ->
                scheduleTimeField.setText(String.valueOf(demo.getDemoDueMillis())));
        runSchedules.addActionListener(event -> {
            try {
                long time = Long.parseLong(scheduleTimeField.getText().trim());
                house.automation().getAutomationEngine().processSchedules(time);
                setStatus("Checked schedules at " + time);
                refreshAll();
            } catch (NumberFormatException ex) {
                showError("Enter a valid epoch-millisecond timestamp.");
            } catch (IllegalArgumentException ex) {
                showError(ex.getMessage());
            }
        });
        addLeft(panel, buttonRow(useDemoTime, runSchedules));
        addLeft(panel, Box.createVerticalGlue());
        return panel;
    }

    // ---------- Alerts ----------

    private JPanel buildAlerts() {
        JPanel outer = new JPanel(new BorderLayout(0, 14));
        outer.setOpaque(false);

        JPanel form = whitePanel(new GridLayout(2, 4, 10, 10));
        form.setBorder(BorderFactory.createCompoundBorder(
                cardBorder(), BorderFactory.createEmptyBorder(14, 14, 14, 14)));
        form.add(fieldBox("Severity", alertSeverityCombo));
        form.add(fieldBox("Source device", alertSourceCombo));
        form.add(labeledField("Event type", alertEventField));
        form.add(labeledField("Value (optional)", alertValueField));
        form.add(labeledField("Message", alertMessageField));
        JButton raise = primary("Raise alert");
        raise.addActionListener(event -> raiseAlert());
        form.add(buttonRow(raise));

        JPanel history = whitePanel(new BorderLayout(8, 8));
        history.setBorder(BorderFactory.createCompoundBorder(
                cardBorder(), BorderFactory.createEmptyBorder(12, 12, 12, 12)));
        history.add(sectionLabel("Routed alerts"), BorderLayout.NORTH);
        history.add(tableScroll(alertTable), BorderLayout.CENTER);
        JButton clear = secondary("Clear history");
        clear.addActionListener(event -> {
            house.automation().getAlertHistory().clear();
            setStatus("Alert history cleared.");
            refreshAll();
        });
        JPanel footer = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        footer.setOpaque(false);
        footer.add(mutedLabel("History is read-only to callers; this button is an explicit UI command."));
        footer.add(clear);
        history.add(footer, BorderLayout.SOUTH);

        outer.add(form, BorderLayout.NORTH);
        outer.add(history, BorderLayout.CENTER);
        return outer;
    }

    private void raiseAlert() {
        SmartDevice source = (SmartDevice) alertSourceCombo.getSelectedItem();
        if (source == null) {
            showError("Select a source device.");
            return;
        }
        String eventType = alertEventField.getText().trim();
        if (eventType.isBlank()) {
            eventType = "MANUAL";
        }
        String message = alertMessageField.getText().trim();
        if (message.isBlank()) {
            showError("Enter an alert message.");
            return;
        }

        AlertSeverity severity = (AlertSeverity) alertSeverityCombo.getSelectedItem();
        String valueText = alertValueField.getText().trim();
        Alert alert;
        try {
            if (valueText.isEmpty()) {
                alert = new Alert(severity, source.getId(), source.getName(), eventType, message);
            } else {
                double value = Double.parseDouble(valueText);
                alert = new Alert(severity, source.getId(), source.getName(), eventType, value, message);
            }
        } catch (IllegalArgumentException ex) {
            showError("Invalid alert: " + ex.getMessage());
            return;
        }

        if (!house.automation().raiseAlert(alert)) {
            showError("No handler accepted that alert.");
            return;
        }
        alertMessageField.setText("");
        setStatus(severity + " alert raised and routed.");
        refreshAll();
    }

    // ---------- Energy ----------

    private JPanel buildEnergy() {
        JPanel outer = new JPanel(new BorderLayout(0, 14));
        outer.setOpaque(false);

        JPanel top = whitePanel(new BorderLayout(10, 10));
        top.setBorder(BorderFactory.createCompoundBorder(
                cardBorder(), BorderFactory.createEmptyBorder(14, 14, 14, 14)));
        JPanel controls = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 6));
        controls.setOpaque(false);
        controls.add(mutedLabel("Strategy:"));
        controls.add(policyCombo);
        JButton apply = primary("Apply to devices");
        JButton compare = secondary("Compare 24h reports");
        JButton refresh = secondary("Refresh");
        apply.addActionListener(event -> {
            EnergyPolicy policy = (EnergyPolicy) policyCombo.getSelectedItem();
            house.applyEnergyPolicy(policy);
            setStatus(policy.getName() + " policy applied to all devices.");
            refreshAll();
        });
        compare.addActionListener(event -> {
            List<EnergyPolicy> strategies = Arrays.asList(new ComfortPolicy(), new EcoPolicy(), new AwayPolicy());
            house.energy().compareEnergyPolicies(strategies, 24.0);
            setStatus("24-hour comparison refreshed against the baseline.");
            refreshEnergy();
            refreshOverview();
        });
        refresh.addActionListener(event -> refreshEnergy());
        controls.add(apply);
        controls.add(compare);
        controls.add(refresh);
        top.add(controls, BorderLayout.NORTH);
        top.add(new JScrollPane(energySummaryArea), BorderLayout.CENTER);

        JPanel reports = whitePanel(new BorderLayout(8, 8));
        reports.setBorder(BorderFactory.createCompoundBorder(
                cardBorder(), BorderFactory.createEmptyBorder(12, 12, 12, 12)));
        reports.add(sectionLabel("Savings reports"), BorderLayout.NORTH);
        reports.add(tableScroll(reportTable), BorderLayout.CENTER);

        outer.add(top, BorderLayout.NORTH);
        outer.add(reports, BorderLayout.CENTER);
        return outer;
    }

    // ---------- Household ----------

    private JPanel buildHousehold() {
        JPanel outer = new JPanel(new BorderLayout(0, 14));
        outer.setOpaque(false);

        JPanel members = whitePanel(new BorderLayout(8, 8));
        members.setBorder(BorderFactory.createCompoundBorder(
                cardBorder(), BorderFactory.createEmptyBorder(12, 12, 12, 12)));
        members.add(sectionLabel("Members and roles"), BorderLayout.NORTH);
        members.add(tableScroll(memberTable), BorderLayout.CENTER);

        JPanel forms = new JPanel(new GridLayout(1, 2, 14, 14));
        forms.setOpaque(false);
        forms.add(buildAddMemberPanel());
        forms.add(buildPermissionPanel());

        outer.add(members, BorderLayout.NORTH);
        outer.add(forms, BorderLayout.CENTER);
        return outer;
    }

    private JPanel buildAddMemberPanel() {
        JPanel panel = whitePanel(new GridLayout(5, 2, 8, 8));
        panel.setBorder(BorderFactory.createCompoundBorder(
                cardBorder(), BorderFactory.createEmptyBorder(14, 14, 14, 14)));
        panel.add(sectionLabel("Add a member"));
        panel.add(new JLabel());
        panel.add(labeledField("Username", memberNameField));
        panel.add(labeledField("Email", memberEmailField));
        panel.add(labeledField("Password", memberPasswordField));
        panel.add(fieldBox("Role", newMemberRoleCombo));
        panel.add(labeledField("Change role of", memberCombo));
        panel.add(fieldBox("New role", changeRoleCombo));
        JButton add = primary("Add member");
        JButton change = secondary("Change role");
        add.addActionListener(event -> addMember());
        change.addActionListener(event -> changeRole());
        panel.add(add);
        panel.add(change);
        return panel;
    }

    private JPanel buildPermissionPanel() {
        JPanel panel = whitePanel(new GridLayout(3, 2, 8, 8));
        panel.setBorder(BorderFactory.createCompoundBorder(
                cardBorder(), BorderFactory.createEmptyBorder(14, 14, 14, 14)));
        panel.add(sectionLabel("Guest permissions"));
        panel.add(new JLabel());
        panel.add(labeledField("Guest", guestCombo));
        panel.add(new JLabel());
        panel.add(labeledField("Room", permissionRoomCombo));
        panel.add(labeledField("Device", permissionDeviceCombo));
        JButton grantRoom = successButton("Grant room");
        JButton revokeRoom = secondary("Revoke room");
        JButton grantDevice = successButton("Grant device");
        JButton revokeDevice = secondary("Revoke device");
        grantRoom.addActionListener(event -> changeGuestPermission(true, true));
        revokeRoom.addActionListener(event -> changeGuestPermission(false, true));
        grantDevice.addActionListener(event -> changeGuestPermission(true, false));
        revokeDevice.addActionListener(event -> changeGuestPermission(false, false));
        JPanel roomButtons = buttonRow(grantRoom, revokeRoom);
        JPanel deviceButtons = buttonRow(grantDevice, revokeDevice);
        panel.add(roomButtons);
        panel.add(deviceButtons);
        return panel;
    }

    private void addMember() {
        String name = memberNameField.getText().trim();
        String email = memberEmailField.getText().trim();
        String password = memberPasswordField.getText();
        House.Role role = (House.Role) newMemberRoleCombo.getSelectedItem();
        if (name.isEmpty() || email.isEmpty() || password.isEmpty()) {
            showError("Username, email and password are required.");
            return;
        }
        try {
            User user = new User(name, email, password);
            if (!house.household().addMember(user, role)) {
                showError("That user is already a member or would create a second owner.");
                return;
            }
        } catch (IllegalArgumentException ex) {
            showError(ex.getMessage());
            return;
        }
        memberNameField.setText("");
        memberEmailField.setText("");
        memberPasswordField.setText("");
        setStatus(name + " added as " + role + ".");
        refreshAll();
    }

    private void changeRole() {
        User target = (User) memberCombo.getSelectedItem();
        House.Role newRole = (House.Role) changeRoleCombo.getSelectedItem();
        if (target == null) {
            showError("Select a member first.");
            return;
        }
        boolean changed = house.household().changeMemberRole(
                currentUser.getUser_id(), target.getUser_id(), newRole);
        if (!changed) {
            showError("Role change denied. Only the owner/admin can change roles, and only the owner can transfer ownership.");
            return;
        }
        if (target.equals(currentUser) && newRole != House.Role.Owner) {
            currentUser = target;
        }
        setStatus(target.getUser_name() + " is now " + newRole + ".");
        refreshAll();
    }

    private void changeGuestPermission(boolean grant, boolean room) {
        User guest = (User) guestCombo.getSelectedItem();
        boolean changed;
        if (room) {
            Room selectedRoom = (Room) permissionRoomCombo.getSelectedItem();
            if (guest == null || selectedRoom == null) {
                showError("Select a guest and a room.");
                return;
            }
            changed = grant
                    ? house.household().grantGuestRoomAccess(guest, selectedRoom.getRoom_id())
                    : house.household().revokeGuestRoomAccess(guest, selectedRoom.getRoom_id());
        } else {
            SmartDevice device = (SmartDevice) permissionDeviceCombo.getSelectedItem();
            if (guest == null || device == null) {
                showError("Select a guest and a device.");
                return;
            }
            changed = grant
                    ? house.household().grantGuestDeviceAccess(guest, device.getId())
                    : house.household().revokeGuestDeviceAccess(guest, device.getId());
        }
        setStatus((grant ? "Granted " : "Revoked ") + (room ? "room" : "device")
                + " access: " + (changed ? "done" : "no change"));
        refreshAll();
    }

    // ---------- Domain action helpers ----------

    private void applyGroupAction(boolean turnOn) {
        DeviceGroup group = (DeviceGroup) groupCombo.getSelectedItem();
        if (group == null) {
            showError("Select a group.");
            return;
        }
        ControlResult result = house.devices().controlGroup(currentUser.getUser_id(), group.getGroupID(), turnOn);
        String action = turnOn ? "ON" : "OFF";
        if (!result.isAllowed()) {
            groupMessageLabel.setText("Access denied for group " + group.getName() + ".");
            setStatus("Access denied for group " + group.getName() + ".");
            return;
        }
        if (result.getStatus() == ControlResult.Status.NOT_FOUND) {
            groupMessageLabel.setText("Group no longer exists.");
            return;
        }
        if (result.isFullySuccessful()) {
            groupMessageLabel.setText("All devices in " + group.getName() + " are " + action + ".");
        } else {
            List<String> names = new ArrayList<>();
            for (SmartDevice device : result.getFailedDevices()) {
                names.add(device.getName());
            }
            groupMessageLabel.setText(action + " applied; failed: " + String.join(", ", names));
        }
        setStatus("Group action completed for " + group.getName() + ".");
        refreshAll();
    }

    private void registerDevice() {
        Room room = (Room) createDeviceRoomCombo.getSelectedItem();
        if (room == null) {
            showError("Select a room for the new device.");
            return;
        }
        String type = (String) deviceTypeCombo.getSelectedItem();
        String vendor = (String) deviceVendorCombo.getSelectedItem();
        String name = deviceNameField.getText().trim();
        String powerText = devicePowerField.getText().trim();
        if (name.isEmpty()) {
            showError("Enter a device name.");
            return;
        }
        double power;
        try {
            power = Double.parseDouble(powerText);
        } catch (NumberFormatException ex) {
            showError("Enter a valid numeric power value.");
            return;
        }
        try {
            SmartDevice device = new DeviceFactory().createDevice(type, vendor, name, power);
            boolean registered = house.devices().registerDeviceToRoom(currentUser.getUser_id(), room.getRoom_id(), device);
            if (!registered) {
                showError("Device was not registered. Only Owner/Admin can register devices, and room/device must be valid.");
                return;
            }
            deviceNameField.setText("");
            setStatus("Registered " + device.getName() + " in " + room.getRoom_name() + ".");
            refreshAll();
        } catch (IllegalArgumentException ex) {
            showError(ex.getMessage());
        }
    }

    private void addEventRule() {
        String ruleId = ruleIdField.getText().trim();
        String name = ruleNameField.getText().trim();
        SensorDevice source = (SensorDevice) ruleSensorCombo.getSelectedItem();
        LightDevice light = (LightDevice) ruleLightCombo.getSelectedItem();
        ConditionOperator operator = (ConditionOperator) ruleOperatorCombo.getSelectedItem();
        if (ruleId.isEmpty() || name.isEmpty() || source == null || light == null || operator == null) {
            showError("Rule ID, name, sensor, operator and light are required.");
            return;
        }
        Room room = findRoomForDevice(light);
        if (room == null) {
            showError("Selected light is not assigned to a room.");
            return;
        }
        try {
            double threshold = ((Number) ruleThresholdSpinner.getValue()).doubleValue();
            AutomationRule rule = AutomationRule.forEvent(ruleId, name, operator, threshold,
                    new SetLightBrightnessCommand(house, currentUser.getUser_id(),
                            room.getRoom_id(), light.getId(), 100));
            if (!house.automation().getAutomationEngine().registerRule(rule)) {
                showError("A rule with that ID already exists.");
                return;
            }
            source.addObserver(house.automation().getAutomationEngine());
            ruleIdField.setText("");
            ruleNameField.setText("");
            setStatus("Rule '" + name + "' registered.");
            refreshAll();
        } catch (IllegalArgumentException ex) {
            showError(ex.getMessage());
        }
    }

    private void addDailyScheduleRule() {
        String ruleId = scheduleRuleIdField.getText().trim();
        String clock = scheduleClockField.getText().trim();
        SmartDevice device = (SmartDevice) scheduleDeviceCombo.getSelectedItem();
        if (ruleId.isEmpty() || clock.isEmpty() || device == null) {
            showError("Schedule rule ID, time, and device are required.");
            return;
        }
        Room room = findRoomForDevice(device);
        if (room == null) {
            showError("Selected device is not assigned to a room.");
            return;
        }
        String[] parts = clock.split(":");
        if (parts.length != 2) {
            showError("Use HH:MM (24-hour) format.");
            return;
        }
        try {
            int hour = Integer.parseInt(parts[0].trim());
            int minute = Integer.parseInt(parts[1].trim());
            Schedule schedule = Schedule.daily(hour, minute, GUI_ZONE);
            AutomationRule rule = AutomationRule.forSchedule(ruleId,
                    "Daily ON " + device.getName() + " at " + clock,
                    schedule,
                    new TurnDeviceOnCommand(house, currentUser.getUser_id(),
                            room.getRoom_id(), device.getId()));
            if (!house.automation().getAutomationEngine().registerRule(rule)) {
                showError("A rule with that ID already exists.");
                return;
            }
            scheduleRuleIdField.setText("");
            setStatus("Schedule rule registered for " + clock + ".");
            refreshAll();
        } catch (NumberFormatException ex) {
            showError("Use numeric HH:MM values.");
        } catch (IllegalArgumentException ex) {
            showError(ex.getMessage());
        }
    }

    private void applyRoomAction(boolean turnOn) {
        Room room = (Room) roomCombo.getSelectedItem();
        if (room == null) {
            showError("Select a room.");
            return;
        }
        ControlResult result = house.devices().controlRoom(currentUser.getUser_id(), room.getRoom_id(), turnOn);
        String action = turnOn ? "ON" : "OFF";
        if (!result.isAllowed()) {
            overviewMessageLabel.setText("Access denied for " + room.getRoom_name() + ".");
            setStatus("Access denied for room " + room.getRoom_name() + ".");
            return;
        }
        if (result.getStatus() == ControlResult.Status.NOT_FOUND) {
            overviewMessageLabel.setText("Room no longer exists.");
            return;
        }
        if (result.isFullySuccessful()) {
            overviewMessageLabel.setText("All devices in " + room.getRoom_name() + " are " + action + ".");
        } else {
            List<String> names = new ArrayList<>();
            for (SmartDevice device : result.getFailedDevices()) {
                names.add(device.getName());
            }
            overviewMessageLabel.setText(action + " applied; failed: " + String.join(", ", names));
        }
        setStatus("Room action completed for " + room.getRoom_name() + ".");
        refreshAll();
    }

    private void setSelectedPower(boolean turnOn) {
        Room room = findRoomForDevice(selectedDevice);
        if (room == null) {
            showError("Select a device that belongs to a room.");
            return;
        }
        boolean ok = house.controlDevice(currentUser.getUser_id(), room.getRoom_id(),
                selectedDevice.getId(), turnOn);
        setStatus(ok ? selectedDevice.getName() + " turned " + (turnOn ? "ON" : "OFF") + "."
                : "Could not change device power (permission, offline or fault).");
        refreshAll();
    }

    private void applyBrightness() {
        Room room = findRoomForDevice(selectedDevice);
        if (room == null || !(selectedDevice instanceof LightDevice)) {
            showError("Select a light device.");
            return;
        }
        int brightness = brightnessSlider.getValue();
        boolean ok = house.setLightBrightness(currentUser.getUser_id(), room.getRoom_id(),
                selectedDevice.getId(), brightness);
        setStatus(ok ? "Brightness set to " + brightness + "%." : "Brightness change denied.");
        refreshAll();
    }

    private void applyTarget() {
        Room room = findRoomForDevice(selectedDevice);
        if (room == null || !(selectedDevice instanceof ThermostatDevice)) {
            showError("Select a thermostat device.");
            return;
        }
        double target = (Double) targetSpinner.getValue();
        boolean ok = house.setThermostatTarget(currentUser.getUser_id(), room.getRoom_id(),
                selectedDevice.getId(), target);
        setStatus(ok ? "Thermostat target set to " + target + "C." : "Thermostat change denied.");
        refreshAll();
    }

    private void setSelectedFault(boolean report) {
        Room room = findRoomForDevice(selectedDevice);
        if (room == null) {
            showError("Select a device that belongs to a room.");
            return;
        }
        boolean ok = report
                ? house.devices().reportDeviceFault(currentUser.getUser_id(), room.getRoom_id(),
                        selectedDevice.getId(), "Reported from dashboard")
                : house.devices().clearDeviceFault(currentUser.getUser_id(), room.getRoom_id(), selectedDevice.getId());
        setStatus(ok ? (report ? "Fault reported." : "Fault cleared.")
                : "Only the owner/admin can manage faults.");
        refreshAll();
    }

    private void setSelectedOnline(boolean online) {
        Room room = findRoomForDevice(selectedDevice);
        if (room == null) {
            showError("Select a device that belongs to a room.");
            return;
        }
        boolean ok = house.devices().setDeviceOnline(currentUser.getUser_id(), room.getRoom_id(),
                selectedDevice.getId(), online);
        setStatus(ok ? (online ? "Device simulated online." : "Device simulated offline.")
                : "Only the owner/admin can change connection state.");
        refreshAll();
    }

    private void setRuleEnabled(boolean enabled) {
        AutomationRule rule = selectedRule();
        if (rule == null) {
            showError("Select a rule first.");
            return;
        }
        if (enabled) {
            rule.enable();
        } else {
            rule.disable();
        }
        setStatus(rule.getName() + (enabled ? " enabled." : " disabled."));
        refreshAutomation();
    }

    private AutomationRule selectedRule() {
        int row = ruleTable.getSelectedRow();
        return (row >= 0 && row < visibleRules.size()) ? visibleRules.get(row) : null;
    }

    // ---------- Persistence ----------

    private Path savePath() {
        return Path.of(System.getProperty("user.home"), "SmartHome", "smarthome-demo.ser");
    }

    private void saveState() {
        try {
            PersistenceManager.saveUsers(List.of(currentUser), savePath());
            setStatus("State saved to " + savePath());
        } catch (Exception ex) {
            showError("Save failed: " + ex.getMessage());
        }
    }

    private void loadState() {
        try {
            List<User> users = PersistenceManager.loadUsers(savePath());
            if (users.isEmpty()) {
                showError("No saved state found. Save the demo first.");
                return;
            }
            User loadedOwner = users.get(0);
            if (loadedOwner.getHomes().isEmpty()) {
                showError("Saved user has no household.");
                return;
            }
            House loadedHouse = loadedOwner.getHomes().get(0);
            DemoData.Result loadedDemo = new DemoData.Result(loadedOwner, loadedHouse,
                    findSensor(loadedHouse), findScene(loadedHouse, "Good Night"),
                    findScene(loadedHouse, "Away"), demo.getDemoDueMillis());
            applyDemo(loadedDemo, loadedOwner);
            scheduleTimeField.setText(String.valueOf(demo.getDemoDueMillis()));
            refreshAll();
            setStatus("State loaded from " + savePath() + " as " + loadedOwner.getUser_name() + ".");
        } catch (Exception ex) {
            showError("Load failed: " + ex.getMessage());
        }
    }

    private static SensorDevice findSensor(House targetHouse) {
        for (SmartDevice device : targetHouse.devices().getAllDevices()) {
            if (device instanceof SensorDevice) {
                return (SensorDevice) device;
            }
        }
        return null;
    }

    private static Scene findScene(House targetHouse, String sceneName) {
        for (Scene scene : targetHouse.scenes().getScenesById().values()) {
            if (sceneName.equals(scene.getName())) {
                return scene;
            }
        }
        return null;
    }

    // ---------- Refresh ----------

    private void refreshAll() {
        refreshOverview();
        refreshDevices();
        refreshAutomation();
        refreshAlerts();
        refreshEnergy();
        refreshHousehold();
        updateControlForm();
    }

    private void refreshOverview() {
        if (devicesMetric == null) {
            return;
        }
        int roomCount = 0;
        for (User_Household.Floor floor : house.devices().getFloors()) {
            roomCount += floor.getRooms().size();
        }
        double liveWatts = house.devices().getPowerWatts();
        devicesMetric.setText(String.valueOf(house.devices().getAllDevices().size()));
        roomsMetric.setText(String.valueOf(roomCount));
        membersMetric.setText(String.valueOf(house.household().getMembers().size()));
        alertsMetric.setText(String.valueOf(house.automation().getAlertHistory().size()));
        policyMetric.setText(house.energy().getActivePolicy() == null ? "None" : house.energy().getActivePolicy().getName());
        wattsMetric.setText(String.format("%.1f W", liveWatts));

        Room selectedRoom = (Room) roomCombo.getSelectedItem();
        fillCombo(roomCombo, allRooms());
        if (selectedRoom != null && allRooms().contains(selectedRoom)) {
            roomCombo.setSelectedItem(selectedRoom);
        }

        DeviceGroup selectedGroup = (DeviceGroup) groupCombo.getSelectedItem();
        fillCombo(groupCombo, new ArrayList<>(house.devices().getGroupsById().values()));
        if (selectedGroup != null && house.devices().getGroupsById().containsKey(selectedGroup.getGroupID())) {
            groupCombo.setSelectedItem(selectedGroup);
        }

        Scene selectedScene = (Scene) sceneCombo.getSelectedItem();
        fillCombo(sceneCombo, new ArrayList<>(house.scenes().getScenesById().values()));
        if (selectedScene != null && house.scenes().getScenesById().containsKey(selectedScene.getSceneId())) {
            sceneCombo.setSelectedItem(selectedScene);
        }

        refreshIdentityCard();
    }

    private void refreshDevices() {
        String selectedId = selectedDevice == null ? null : selectedDevice.getId();
        visibleDevices.clear();
        deviceModel.setRowCount(0);
        for (SmartDevice device : house.devices().getAllDevices()) {
            visibleDevices.add(device);
            deviceModel.addRow(new Object[]{
                    device.getName(),
                    deviceType(device),
                    roomNameForDevice(device),
                    device.getVendorName(),
                    device.isStatus() ? "ON" : "OFF",
                    device.isOnline().name(),
                    device.isHasFault() ? device.getFaultMessage() : "No",
                    String.format("%.2f", device.getCurrentPowerUsageWatts()),
                    readingFor(device)
            });
        }
        if (selectedId != null) {
            for (int i = 0; i < visibleDevices.size(); i++) {
                if (selectedId.equals(visibleDevices.get(i).getId())) {
                    deviceTable.setRowSelectionInterval(i, i);
                    break;
                }
            }
        }
    }

    private void refreshAutomation() {
        visibleRules.clear();
        ruleModel.setRowCount(0);
        AutomationEngine engine = house.automation().getAutomationEngine();
        for (AutomationRule rule : engine.getRules()) {
            visibleRules.add(rule);
            ruleModel.addRow(new Object[]{
                    rule.getRuleId(), rule.getName(), rule.getTriggerType().name(),
                    rule.isEnabled() ? "Yes" : "No", rule.getTriggerCount()
            });
        }
        List<String> history = engine.getExecutionHistory();
        historyArea.setText(history.isEmpty()
                ? "No executions yet. Publish a sensor reading or run the schedules."
                : String.join(System.lineSeparator(), history));

        SensorDevice selectedSensor = (SensorDevice) ruleSensorCombo.getSelectedItem();
        fillCombo(ruleSensorCombo, allSensors());
        if (selectedSensor != null && allSensors().contains(selectedSensor)) {
            ruleSensorCombo.setSelectedItem(selectedSensor);
        }
        if (ruleSensorCombo.getSelectedItem() instanceof SensorDevice) {
            sensor = (SensorDevice) ruleSensorCombo.getSelectedItem();
        } else {
            sensor = allSensors().isEmpty() ? null : allSensors().get(0);
        }

        if (sensor != null) {
            sensorReadingLabel.setText(String.format("%.2f", sensorSlider.getValue() / 100.0));
            sensorLiveLabel.setText("Current reading: " + readingFor(sensor)
                    + " (source: " + sensor.getName() + ")");
        } else {
            sensorLiveLabel.setText("No sensor available");
        }
    }

    private void refreshAlerts() {
        alertModel.setRowCount(0);
        for (AlertRecord record : house.automation().getAlertHistory().getRecords()) {
            Alert alert = record.getAlert();
            alertModel.addRow(new Object[]{
                    Instant.ofEpochMilli(alert.getTimestampEpochMillis()).toString(),
                    alert.getSeverity().name(),
                    alert.getSourceName(),
                    alert.getEventType(),
                    alert.getMessage(),
                    record.getHandlerName(),
                    record.getAction()
            });
        }
        SmartDevice selectedSource = (SmartDevice) alertSourceCombo.getSelectedItem();
        fillCombo(alertSourceCombo, house.devices().getAllDevices());
        if (selectedSource != null && house.devices().getAllDevices().contains(selectedSource)) {
            alertSourceCombo.setSelectedItem(selectedSource);
        }
    }

    private void refreshEnergy() {
        reportModel.setRowCount(0);
        for (EnergyReport report : house.energy().getEnergyReports()) {
            reportModel.addRow(new Object[]{
                    report.getPolicyName(),
                    String.format("%.5f", report.getTotalKwh()),
                    String.format("%.5f", report.getBaselineKwh()),
                    String.format("%.5f", report.getSavingsKwh()),
                    String.format("%.2f", report.getSavingsPercent())
            });
        }
        String active = house.energy().getActivePolicy() == null ? "None" : house.energy().getActivePolicy().getName();
        double liveKwh = house.energy().calculateTotalEnergyKwh(24.0);
        double baselineKwh = house.energy().calculateTotalEnergyKwh(house.energy().getBaselinePolicy(), 24.0);
        energySummaryArea.setText(
                "Active policy: " + active + System.lineSeparator()
                        + "Live 24h total: " + String.format("%.5f", liveKwh) + " kWh" + System.lineSeparator()
                        + "Baseline 24h total: " + String.format("%.5f", baselineKwh) + " kWh"
                        + System.lineSeparator() + System.lineSeparator()
                        + "BaselinePolicy is independent and read-only. Compare never changes device state."
        );
    }

    private void refreshHousehold() {
        memberModel.setRowCount(0);
        for (User user : house.household().getMembers()) {
            memberModel.addRow(new Object[]{
                    user.getUser_name(), user.getEmail(), roleOf(user)
            });
        }

        User selectedMember = (User) memberCombo.getSelectedItem();
        fillCombo(memberCombo, house.household().getMembers());
        if (selectedMember != null && house.household().getMembers().contains(selectedMember)) {
            memberCombo.setSelectedItem(selectedMember);
        }

        User selectedActive = (User) activeUserCombo.getSelectedItem();
        fillCombo(activeUserCombo, house.household().getMembers());
        if (currentUser != null && house.household().getMembers().contains(currentUser)) {
            activeUserCombo.setSelectedItem(currentUser);
        } else if (selectedActive != null && house.household().getMembers().contains(selectedActive)) {
            activeUserCombo.setSelectedItem(selectedActive);
        }

        List<User> guests = new ArrayList<>();
        for (User user : house.household().getMembers()) {
            if (house.household().getRole(user.getUser_id()) == House.Role.Guest) {
                guests.add(user);
            }
        }
        User selectedGuest = (User) guestCombo.getSelectedItem();
        fillCombo(guestCombo, guests);
        if (selectedGuest != null && guests.contains(selectedGuest)) {
            guestCombo.setSelectedItem(selectedGuest);
        }

        Room selectedPermissionRoom = (Room) permissionRoomCombo.getSelectedItem();
        fillCombo(permissionRoomCombo, allRooms());
        if (selectedPermissionRoom != null && allRooms().contains(selectedPermissionRoom)) {
            permissionRoomCombo.setSelectedItem(selectedPermissionRoom);
        }

        Room selectedCreateRoom = (Room) createDeviceRoomCombo.getSelectedItem();
        fillCombo(createDeviceRoomCombo, allRooms());
        if (selectedCreateRoom != null && allRooms().contains(selectedCreateRoom)) {
            createDeviceRoomCombo.setSelectedItem(selectedCreateRoom);
        }

        SmartDevice selectedPermissionDevice = (SmartDevice) permissionDeviceCombo.getSelectedItem();
        fillCombo(permissionDeviceCombo, house.devices().getAllDevices());
        if (selectedPermissionDevice != null && house.devices().getAllDevices().contains(selectedPermissionDevice)) {
            permissionDeviceCombo.setSelectedItem(selectedPermissionDevice);
        }

        SmartDevice selectedScheduleDevice = (SmartDevice) scheduleDeviceCombo.getSelectedItem();
        fillCombo(scheduleDeviceCombo, house.devices().getAllDevices());
        if (selectedScheduleDevice != null && house.devices().getAllDevices().contains(selectedScheduleDevice)) {
            scheduleDeviceCombo.setSelectedItem(selectedScheduleDevice);
        }

        LightDevice selectedRuleLight = (LightDevice) ruleLightCombo.getSelectedItem();
        fillCombo(ruleLightCombo, allLights());
        if (selectedRuleLight != null && allLights().contains(selectedRuleLight)) {
            ruleLightCombo.setSelectedItem(selectedRuleLight);
        }
    }

    private void updateControlForm() {
        if (turnOnButton == null) {
            return;
        }
        boolean hasDevice = selectedDevice != null;
        turnOnButton.setEnabled(hasDevice);
        turnOffButton.setEnabled(hasDevice);
        reportFaultButton.setEnabled(hasDevice && canManageState());
        clearFaultButton.setEnabled(hasDevice && canManageState());
        goOfflineButton.setEnabled(hasDevice && canManageState());
        goOnlineButton.setEnabled(hasDevice && canManageState());
        enableRuleButton.setEnabled(!visibleRules.isEmpty());
        disableRuleButton.setEnabled(!visibleRules.isEmpty());

        if (!hasDevice) {
            selectedDeviceLabel.setText("Select a device in the table");
            readingDetailLabel.setText("No live reading selected");
            brightnessSlider.setEnabled(false);
            applyBrightnessButton.setEnabled(false);
            targetSpinner.setEnabled(false);
            applyTargetButton.setEnabled(false);
            brightnessValueLabel.setText("N/A");
            return;
        }

        Room room = findRoomForDevice(selectedDevice);
        selectedDeviceLabel.setText(selectedDevice.getName()
                + " - " + (room == null ? "no room" : room.getRoom_name())
                + " - " + deviceType(selectedDevice));
        readingDetailLabel.setText("Live reading: " + readingFor(selectedDevice));

        boolean isLight = selectedDevice instanceof LightDevice;
        brightnessSlider.setEnabled(isLight);
        applyBrightnessButton.setEnabled(isLight);
        if (isLight) {
            brightnessSlider.setValue(((LightDevice) selectedDevice).getBrightness());
            brightnessValueLabel.setText(brightnessSlider.getValue() + "%");
        } else {
            brightnessValueLabel.setText("N/A");
        }

        boolean isThermostat = selectedDevice instanceof ThermostatDevice;
        targetSpinner.setEnabled(isThermostat);
        applyTargetButton.setEnabled(isThermostat);
        if (isThermostat) {
            ThermostatDevice thermostat = (ThermostatDevice) selectedDevice;
            targetSpinner.setValue(thermostat.getTargetTemperature());
            readingDetailLabel.setText("Live temperature: " + String.format("%.1f C", thermostat.getCurrentTemperature())
                    + " | target: " + String.format("%.1f C", thermostat.getTargetTemperature()));
        }
    }

    // ---------- Small helpers ----------

    private boolean canManageState() {
        House.Role role = house.household().getRole(currentUser.getUser_id());
        return role == House.Role.Owner || role == House.Role.Admin;
    }

    private String roleOf(User user) {
        House.Role role = house.household().getRole(user.getUser_id());
        return role == null ? "Non-member" : role.name();
    }

    private List<Room> allRooms() {
        List<Room> rooms = new ArrayList<>();
        for (User_Household.Floor floor : house.devices().getFloors()) {
            rooms.addAll(floor.getRooms());
        }
        return rooms;
    }

    private List<SensorDevice> allSensors() {
        List<SensorDevice> sensors = new ArrayList<>();
        for (SmartDevice device : house.devices().getAllDevices()) {
            if (device instanceof SensorDevice) {
                sensors.add((SensorDevice) device);
            }
        }
        return sensors;
    }

    private List<LightDevice> allLights() {
        List<LightDevice> lights = new ArrayList<>();
        for (SmartDevice device : house.devices().getAllDevices()) {
            if (device instanceof LightDevice) {
                lights.add((LightDevice) device);
            }
        }
        return lights;
    }

    private static String readingFor(SmartDevice device) {
        if (device instanceof ThermostatDevice) {
            ThermostatDevice thermostat = (ThermostatDevice) device;
            return String.format("%.1f C (target %.1f C)",
                    thermostat.getCurrentTemperature(), thermostat.getTargetTemperature());
        }
        if (device instanceof SensorDevice) {
            SensorDevice sensorDevice = (SensorDevice) device;
            return String.format("%.2f %s", sensorDevice.getCurrentReading(), sensorDevice.getUnit());
        }
        if (device instanceof LightDevice) {
            return ((LightDevice) device).getBrightness() + "% brightness";
        }
        if (device instanceof SmartPlugDevice) {
            return String.format("%.1f W", device.getCurrentPowerUsageWatts());
        }
        return String.format("%.2f W", device.getCurrentPowerUsageWatts());
    }

    private Room findRoomForDevice(SmartDevice device) {
        if (device == null) {
            return null;
        }
        for (Room room : allRooms()) {
            if (room.findDeviceById(device.getId()) != null) {
                return room;
            }
        }
        return null;
    }

    private String roomNameForDevice(SmartDevice device) {
        Room room = findRoomForDevice(device);
        return room == null ? "Unassigned" : room.getRoom_name();
    }

    private static String deviceType(SmartDevice device) {
        if (device instanceof LightDevice) {
            return "Light";
        }
        if (device instanceof ThermostatDevice) {
            return "Thermostat";
        }
        if (device instanceof SensorDevice) {
            return "Sensor";
        }
        return "Plug";
    }

    private void setStatus(String message) {
        if (statusLabel != null) {
            statusLabel.setText(message);
        }
    }

    private void showError(String message) {
        setStatus("Error: " + message);
        JOptionPane.showMessageDialog(this, message, "SmartHome", JOptionPane.ERROR_MESSAGE);
    }

    private void installRenderers() {
        DefaultListCellRenderer roomRenderer = new DefaultListCellRenderer() {
            @Override
            public Component getListCellRendererComponent(JList<?> list, Object value, int index,
                                                          boolean selected, boolean focused) {
                super.getListCellRendererComponent(list, value, index, selected, focused);
                if (value instanceof Room) {
                    setText(((Room) value).getRoom_name());
                }
                return this;
            }
        };
        roomCombo.setRenderer(roomRenderer);
        createDeviceRoomCombo.setRenderer(roomRenderer);
        permissionRoomCombo.setRenderer(roomRenderer);

        DefaultListCellRenderer userRenderer = new DefaultListCellRenderer() {
            @Override
            public Component getListCellRendererComponent(JList<?> list, Object value, int index,
                                                          boolean selected, boolean focused) {
                super.getListCellRendererComponent(list, value, index, selected, focused);
                if (value instanceof User) {
                    User user = (User) value;
                    setText(user.getUser_name() + " (" + roleOf(user) + ")");
                }
                return this;
            }
        };
        memberCombo.setRenderer(userRenderer);
        guestCombo.setRenderer(userRenderer);
        activeUserCombo.setRenderer(userRenderer);

        DefaultListCellRenderer deviceRenderer = new DefaultListCellRenderer() {
            @Override
            public Component getListCellRendererComponent(JList<?> list, Object value, int index,
                                                          boolean selected, boolean focused) {
                super.getListCellRendererComponent(list, value, index, selected, focused);
                if (value instanceof SmartDevice) {
                    setText(((SmartDevice) value).getName());
                }
                return this;
            }
        };
        permissionDeviceCombo.setRenderer(deviceRenderer);
        alertSourceCombo.setRenderer(deviceRenderer);
        scheduleDeviceCombo.setRenderer(deviceRenderer);
        ruleSensorCombo.setRenderer(deviceRenderer);
        ruleLightCombo.setRenderer(deviceRenderer);

        groupCombo.setRenderer(new DefaultListCellRenderer() {
            @Override
            public Component getListCellRendererComponent(JList<?> list, Object value, int index,
                                                          boolean selected, boolean focused) {
                super.getListCellRendererComponent(list, value, index, selected, focused);
                if (value instanceof DeviceGroup) {
                    setText(((DeviceGroup) value).getName());
                }
                return this;
            }
        });

        sceneCombo.setRenderer(new DefaultListCellRenderer() {
            @Override
            public Component getListCellRendererComponent(JList<?> list, Object value, int index,
                                                          boolean selected, boolean focused) {
                super.getListCellRendererComponent(list, value, index, selected, focused);
                if (value instanceof Scene) {
                    setText(((Scene) value).getName());
                }
                return this;
            }
        });
    }

    private JButton navButton(String text, String cardName) {
        JButton button = smallButton(text, NAVY, CARD);
        button.setHorizontalAlignment(JButton.LEFT);
        button.setBorder(BorderFactory.createEmptyBorder(9, 12, 9, 12));
        button.addActionListener(event -> {
            cards.show(contentPanel, cardName);
            for (JButton nav : navButtons.values()) {
                nav.setBackground(NAVY);
            }
            button.setBackground(ACCENT);
        });
        if (navButtons.isEmpty()) {
            button.setBackground(ACCENT);
        }
        navButtons.put(cardName, button);
        return button;
    }

    private JButton primary(String text) {
        return smallButton(text, ACCENT, CARD);
    }

    private JButton successButton(String text) {
        return smallButton(text, SUCCESS, CARD);
    }

    private JButton secondary(String text) {
        return smallButton(text, new Color(232, 236, 243), TEXT);
    }

    private JButton smallButton(String text, Color background, Color foreground) {
        JButton button = new JButton(text);
        button.setFont(FONT_BOLD);
        button.setBackground(background);
        button.setForeground(foreground);
        button.setFocusPainted(false);
        button.setBorderPainted(false);
        button.setOpaque(true);
        button.setMargin(new Insets(7, 12, 7, 12));
        button.setCursor(java.awt.Cursor.getPredefinedCursor(java.awt.Cursor.HAND_CURSOR));
        return button;
    }

    private JLabel sectionLabel(String text) {
        JLabel label = new JLabel(text);
        label.setFont(FONT_BOLD);
        label.setForeground(TEXT);
        label.setAlignmentX(LEFT_ALIGNMENT);
        return label;
    }

    private JLabel mutedLabel(String text) {
        JLabel label = new JLabel(text);
        label.setFont(FONT);
        label.setForeground(MUTED);
        label.setAlignmentX(LEFT_ALIGNMENT);
        return label;
    }

    private JPanel metricCard(String title, JLabel value) {
        value.setFont(METRIC_FONT);
        value.setForeground(ACCENT_DARK);
        JPanel card = whitePanel(new BorderLayout(4, 4));
        JLabel caption = mutedLabel(title);
        card.add(caption, BorderLayout.NORTH);
        card.add(value, BorderLayout.CENTER);
        return card;
    }

    private JPanel whitePanel(LayoutManager layout) {
        JPanel panel = new JPanel(layout);
        panel.setBackground(CARD);
        panel.setBorder(cardBorder());
        return panel;
    }

    private javax.swing.border.Border cardBorder() {
        return BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(BORDER),
                BorderFactory.createEmptyBorder(2, 2, 2, 2));
    }

    private JPanel fieldBox(String label, JComboBox<?> combo) {
        JPanel panel = new JPanel(new BorderLayout(4, 4));
        panel.setOpaque(false);
        panel.add(mutedLabel(label), BorderLayout.NORTH);
        panel.add(combo, BorderLayout.CENTER);
        return panel;
    }

    private JPanel labeledField(String label, JComponent field) {
        JPanel panel = new JPanel(new BorderLayout(4, 4));
        panel.setOpaque(false);
        panel.add(mutedLabel(label), BorderLayout.NORTH);
        panel.add(field, BorderLayout.CENTER);
        return panel;
    }

    private JPanel buttonRow(Component... components) {
        JPanel row = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 4));
        row.setOpaque(false);
        row.setAlignmentX(LEFT_ALIGNMENT);
        for (Component component : components) {
            row.add(component);
        }
        return row;
    }

    private void addLeft(JPanel panel, Component component) {
        if (component instanceof JComponent) {
            ((JComponent) component).setAlignmentX(LEFT_ALIGNMENT);
        }
        panel.add(component);
    }

    private JScrollPane tableScroll(JTable table) {
        JScrollPane pane = new JScrollPane(table);
        pane.setBorder(cardBorder());
        return pane;
    }

    private static DefaultTableModel tableModel(String... columns) {
        return new DefaultTableModel(columns, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
    }

    private static void styleTable(JTable table) {
        table.setFont(FONT);
        table.setRowHeight(28);
        table.setSelectionBackground(new Color(219, 233, 255));
        table.setSelectionForeground(TEXT);
        table.setGridColor(BORDER);
        table.setAutoResizeMode(JTable.AUTO_RESIZE_ALL_COLUMNS);
        table.getTableHeader().setFont(FONT_BOLD);
        table.getTableHeader().setBackground(new Color(238, 242, 248));
        table.getTableHeader().setForeground(TEXT);
    }

    @SuppressWarnings("unchecked")
    private static <T> void fillCombo(JComboBox<T> combo, List<T> items) {
        T selected = (T) combo.getSelectedItem();
        DefaultComboBoxModel<T> model = new DefaultComboBoxModel<>();
        for (T item : items) {
            model.addElement(item);
        }
        combo.setModel(model);
        if (selected != null && items.contains(selected)) {
            combo.setSelectedItem(selected);
        }
    }
}