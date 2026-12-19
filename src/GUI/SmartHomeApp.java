package GUI;

import Alert_Management.AlertSeverity;
import Automation_Management.AutomationRule;
import Automation_Management.Command;
import Automation_Management.Scene;
import Automation_Management.Schedule;
import Automation_Management.SetLightBrightnessCommand;
import Automation_Management.SetThermostatTargetCommand;
import Automation_Management.TurnDeviceOffCommand;
import Automation_Management.TurnDeviceOnCommand;
import Devices_Management.ControlResult;
import Devices_Management.DeviceFactory;
import Devices_Management.DeviceGroup;
import Devices_Management.Dimmable;
import Devices_Management.SensorDevice;
import Devices_Management.SmartDevice;
import Devices_Management.TemperatureControllable;
import Devices_Management.ThermostatDevice;
import Devices_Management.Vendor;
import Energy_Management.AwayPolicy;
import Energy_Management.ComfortPolicy;
import Energy_Management.EcoPolicy;
import Energy_Management.EnergyPolicy;
import Energy_Management.EnergyReport;
import Household_Services.HouseholdDirectory;
import User_Household.Floor;
import User_Household.House;
import User_Household.Room;
import User_Household.User;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.DefaultListCellRenderer;
import javax.swing.DefaultListModel;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JScrollPane;
import javax.swing.JSlider;
import javax.swing.JSpinner;
import javax.swing.JTabbedPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.SpinnerNumberModel;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import javax.swing.UIManager;
import javax.swing.WindowConstants;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.JTableHeader;
import java.awt.BasicStroke;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.awt.Insets;
import java.awt.RenderingHints;
import java.awt.event.ActionListener;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.RoundRectangle2D;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Function;

/**
 * Modern light-mode Swing dashboard for Smart Home.
 * Every control delegates through the House facade; zero external JAR
 * dependencies. Starts at a login / registration screen backed by the User
 * class.
 */
public class SmartHomeApp extends JFrame {
    // Light mode palette
    static final Color BG_APP = new Color(0xF1, 0xF5, 0xF9); // slate-100
    static final Color BG_CARD = Color.WHITE;
    static final Color BG_SUBTLE = new Color(0xF8, 0xFA, 0xFC); // slate-50
    static final Color BORDER = new Color(0xE2, 0xE8, 0xF0); // slate-200
    static final Color BORDER_STRONG = new Color(0xCB, 0xD5, 0xE1); // slate-300
    static final Color TEXT_PRIMARY = new Color(0x0F, 0x17, 0x2A); // slate-900
    static final Color TEXT_SECONDARY = new Color(0x47, 0x55, 0x69);// slate-600
    static final Color TEXT_MUTED = new Color(0x64, 0x74, 0x8B); // slate-500

    static final Color ACCENT = new Color(0x02, 0x84, 0xC7); // sky-600
    static final Color ACCENT_HOVER = new Color(0x03, 0x69, 0xA1); // sky-700
    static final Color ACCENT_SOFT = new Color(0xE0, 0xF2, 0xFE); // sky-100

    static final Color SUCCESS = new Color(0x05, 0x96, 0x69); // emerald-600
    static final Color SUCCESS_BG = new Color(0xEC, 0xFD, 0xF5); // emerald-50
    static final Color WARNING = new Color(0xD9, 0x77, 0x06); // amber-600
    static final Color WARNING_BG = new Color(0xFF, 0xFB, 0xEB); // amber-50
    static final Color DANGER = new Color(0xDC, 0x26, 0x26); // red-600
    static final Color DANGER_BG = new Color(0xFE, 0xF2, 0xF2); // red-50

    static final Font FONT_TITLE = new Font("Segoe UI", Font.BOLD, 20);
    static final Font FONT_H2 = new Font("Segoe UI", Font.BOLD, 14);
    static final Font FONT_BODY = new Font("Segoe UI", Font.PLAIN, 13);
    static final Font FONT_BODY_BOLD = new Font("Segoe UI", Font.BOLD, 13);
    static final Font FONT_SMALL = new Font("Segoe UI", Font.PLAIN, 11);
    static final Font FONT_SMALL_BOLD = new Font("Segoe UI", Font.BOLD, 11);
    static final Font FONT_KPI = new Font("Segoe UI", Font.BOLD, 24);

    private final Context ctx;
    private final AccountStore store;
    private final ArrayList<Refreshable> panels = new ArrayList<>();
    private final ArrayList<NavButton> navButtons = new ArrayList<>();
    private final CardLayout contentLayout = new CardLayout();
    private final JPanel contentArea = new JPanel(contentLayout);
    private final JLabel pageTitle = new JLabel("Overview");
    private final JLabel addressLabel = new JLabel();
    private final JLabel powerPill = new JLabel();
    private final JLabel userLabel = new JLabel();
    private final BadgeLabel roleBadge = new BadgeLabel("Owner", ACCENT, ACCENT_SOFT);
    private final JComboBox<String> houseCombo;
    private boolean refreshing;
    private final JPanel toastBar = new JPanel(new BorderLayout(8, 0));
    private final JLabel toastLabel = new JLabel("Ready");
    private String currentPage = "Overview";

    public static void main(String[] args) {
        try {
            UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
        } catch (Exception ignored) {
            // Fall back cleanly if system L&F is unavailable.
        }
        SwingUtilities.invokeLater(() -> {
            DemoData.Result demo = DemoData.build();
            AccountStore store = new AccountStore();
            store.seed(demo);
            showLogin(store, demo);
        });
    }

    static void showLogin(AccountStore store, DemoData.Result demo) {
        new LoginFrame(store, demo).setVisible(true);
    }

    public SmartHomeApp(DemoData.Result demo, User user, AccountStore store) {
        super("Smart Home — Automation & Energy Dashboard");
        this.store = store;
        ctx = new Context(demo, this::refreshAll, this::showToast);
        ctx.store = store;
        ctx.signIn(user);
        houseCombo = idCombo(id -> houseName(ctx, id));
        houseCombo.addActionListener(e -> {
            if (refreshing) {
                return;
            }
            String id = selected(houseCombo);
            House target = ctx.findHome(id);
            if (target != null && !target.equals(ctx.house)) {
                ctx.switchHouse(target);
                refreshAll();
                showToast("Switched to " + target.getAddress() + ".", ToastType.INFO);
            }
        });

        setDefaultCloseOperation(WindowConstants.EXIT_ON_CLOSE);
        getContentPane().setBackground(BG_APP);
        setLayout(new BorderLayout());

        contentArea.setBackground(BG_APP);
        add(buildSidebar(), BorderLayout.WEST);

        JPanel right = new JPanel(new BorderLayout());
        right.setBackground(BG_APP);
        right.add(buildHeader(), BorderLayout.NORTH);
        right.add(contentArea, BorderLayout.CENTER);
        right.add(buildToastBar(), BorderLayout.SOUTH);
        add(right, BorderLayout.CENTER);

        registerPage("Overview", new OverviewPanel(ctx));
        registerPage("Devices", new DevicePanel(ctx));
        registerPage("Automation", new AutomationPanel(ctx));
        registerPage("Scenes", new ScenePanel(ctx));
        registerPage("Alerts", new AlertPanel(ctx));
        registerPage("Energy", new EnergyPanel(ctx));
        registerPage("Household", new HouseholdPanel(ctx));
        registerPage("Groups", new GroupsPanel(ctx));

        setMinimumSize(new Dimension(1120, 720));
        setSize(1220, 780);
        setLocationRelativeTo(null);
        switchPage("Overview");
        refreshAll();
    }

    private JPanel buildSidebar() {
        JPanel sidebar = new JPanel(new BorderLayout());
        sidebar.setBackground(BG_CARD);
        sidebar.setPreferredSize(new Dimension(212, 0));
        sidebar.setBorder(BorderFactory.createMatteBorder(0, 0, 0, 1, BORDER));

        // Brand mark
        JPanel brand = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 16));
        brand.setOpaque(false);
        brand.setBorder(new EmptyBorder(4, 8, 8, 8));
        JComponent logo = new JComponent() {
            @Override
            public Dimension getPreferredSize() {
                return new Dimension(34, 34);
            }

            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(ACCENT);
                g2.fill(new RoundRectangle2D.Double(0, 0, 34, 34, 10, 10));
                g2.setColor(Color.WHITE);
                g2.setStroke(new BasicStroke(2.2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                g2.drawLine(9, 17, 17, 10);
                g2.drawLine(17, 10, 25, 17);
                g2.drawLine(12, 16, 12, 24);
                g2.drawLine(22, 16, 22, 24);
                g2.drawLine(12, 24, 22, 24);
                g2.dispose();
            }
        };
        JPanel brandText = new JPanel();
        brandText.setOpaque(false);
        brandText.setLayout(new BoxLayout(brandText, BoxLayout.Y_AXIS));
        JLabel title = new JLabel("Smart Home");
        title.setFont(new Font("Segoe UI", Font.BOLD, 16));
        title.setForeground(TEXT_PRIMARY);
        JLabel sub = new JLabel("Control & Energy");
        sub.setFont(FONT_SMALL);
        sub.setForeground(TEXT_MUTED);
        brandText.add(title);
        brandText.add(sub);
        brand.add(logo);
        brand.add(brandText);

        JPanel houseBox = new JPanel(new BorderLayout(0, 4));
        houseBox.setOpaque(false);
        houseBox.setBorder(new EmptyBorder(0, 14, 10, 14));
        JLabel houseLbl = new JLabel("ACTIVE HOUSE");
        houseLbl.setFont(FONT_SMALL_BOLD);
        houseLbl.setForeground(TEXT_MUTED);
        houseCombo.setPreferredSize(new Dimension(0, 30));
        houseBox.add(houseLbl, BorderLayout.NORTH);
        houseBox.add(houseCombo, BorderLayout.CENTER);
        JPanel sidebarTop = new JPanel(new BorderLayout());
        sidebarTop.setOpaque(false);
        sidebarTop.add(brand, BorderLayout.NORTH);
        sidebarTop.add(houseBox, BorderLayout.SOUTH);
        sidebar.add(sidebarTop, BorderLayout.NORTH);

        // Nav list
        JPanel nav = new JPanel();
        nav.setOpaque(false);
        nav.setLayout(new BoxLayout(nav, BoxLayout.Y_AXIS));
        nav.setBorder(new EmptyBorder(6, 10, 10, 10));
        String[] pages = { "Overview", "Devices", "Automation", "Scenes", "Alerts", "Energy", "Household", "Groups" };
        for (String page : pages) {
            NavButton btn = new NavButton(page, e -> switchPage(page));
            navButtons.add(btn);
            nav.add(btn);
            nav.add(Box.createVerticalStrut(4));
        }
        sidebar.add(nav, BorderLayout.CENTER);

        // Bottom reset button
        JPanel bottom = new JPanel(new BorderLayout());
        bottom.setOpaque(false);
        bottom.setBorder(new EmptyBorder(10, 14, 14, 14));
        JButton resetBtn = styledButton("Reset demo data", ButtonStyle.SECONDARY, e -> {
            ctx.reset(DemoData.build());
            store.seed(ctx.demo);
            refreshAll();
            showToast("Demo reset. Signed in as " + ctx.activeUser.getUser_name() + ".", ToastType.INFO);
        });
        resetBtn.setPreferredSize(new Dimension(0, 34));
        bottom.add(resetBtn, BorderLayout.CENTER);
        sidebar.add(bottom, BorderLayout.SOUTH);
        return sidebar;
    }

    private JPanel buildHeader() {
        JPanel header = new JPanel(new BorderLayout(12, 0));
        header.setBackground(BG_CARD);
        header.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, BORDER),
                new EmptyBorder(12, 22, 12, 22)));

        JPanel left = new JPanel();
        left.setOpaque(false);
        left.setLayout(new BoxLayout(left, BoxLayout.Y_AXIS));
        pageTitle.setFont(FONT_TITLE);
        pageTitle.setForeground(TEXT_PRIMARY);
        addressLabel.setFont(FONT_SMALL);
        addressLabel.setForeground(TEXT_MUTED);
        left.add(pageTitle);
        left.add(addressLabel);
        header.add(left, BorderLayout.WEST);

        JPanel right = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 2));
        right.setOpaque(false);
        powerPill.setFont(FONT_SMALL_BOLD);
        powerPill.setForeground(ACCENT);
        powerPill.setOpaque(true);
        powerPill.setBackground(ACCENT_SOFT);
        powerPill.setBorder(new EmptyBorder(5, 10, 5, 10));

        userLabel.setFont(FONT_BODY_BOLD);
        userLabel.setForeground(TEXT_PRIMARY);

        JButton signOutBtn = styledButton("Sign out", ButtonStyle.SECONDARY, e -> {
            dispose();
            showLogin(store, ctx.demo);
        });

        right.add(powerPill);
        right.add(Box.createHorizontalStrut(6));
        right.add(userLabel);
        right.add(roleBadge);
        right.add(signOutBtn);
        header.add(right, BorderLayout.EAST);
        return header;
    }

    private JPanel buildToastBar() {
        toastBar.setBackground(BG_CARD);
        toastBar.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(1, 0, 0, 0, BORDER),
                new EmptyBorder(7, 22, 7, 22)));
        toastLabel.setFont(FONT_SMALL_BOLD);
        toastLabel.setForeground(TEXT_SECONDARY);
        toastBar.add(toastLabel, BorderLayout.WEST);
        return toastBar;
    }

    private void showToast(String message, ToastType type) {
        toastLabel.setText(message);
        switch (type) {
            case SUCCESS:
                toastBar.setBackground(SUCCESS_BG);
                toastLabel.setForeground(SUCCESS);
                break;
            case WARNING:
                toastBar.setBackground(WARNING_BG);
                toastLabel.setForeground(WARNING);
                break;
            case ERROR:
                toastBar.setBackground(DANGER_BG);
                toastLabel.setForeground(DANGER);
                break;
            default:
                toastBar.setBackground(BG_CARD);
                toastLabel.setForeground(TEXT_SECONDARY);
                break;
        }
    }

    private void registerPage(String name, JPanel panel) {
        panels.add((Refreshable) panel);
        contentArea.add(panel, name);
    }

    private void switchPage(String name) {
        currentPage = name;
        pageTitle.setText(name);
        contentLayout.show(contentArea, name);
        for (NavButton btn : navButtons) {
            btn.setActive(btn.pageName.equals(name));
        }
        refreshAll();
    }

    private void refreshAll() {
        refreshing = true;
        try {
            fillIds(houseCombo, houseIds(ctx));
            houseCombo.setSelectedItem(ctx.house.getHouseId());
        } finally {
            refreshing = false;
        }
        userLabel.setText(ctx.activeUser.getUser_name());
        HouseholdDirectory.Role role = ctx.house.getRole(ctx.userId());
        String roleText = role == null ? "None" : role.name();
        if (role == HouseholdDirectory.Role.Owner) {
            roleBadge.update(roleText, ACCENT, ACCENT_SOFT);
        } else if (role == HouseholdDirectory.Role.Member) {
            roleBadge.update(roleText, SUCCESS, SUCCESS_BG);
        } else {
            roleBadge.update(roleText, WARNING, WARNING_BG);
        }
        addressLabel.setText(ctx.house.getAddress() + "  •  " + ctx.house.getAllDevices().size() + " devices");
        powerPill.setText(String.format("%.1f W live", ctx.house.getPowerWatts()));
        for (Refreshable panel : panels) {
            panel.refresh();
        }
        pageTitle.setText(currentPage);
    }

    // -------------------------------------------------------------------------
    // Shared Context & Interfaces
    // -------------------------------------------------------------------------
    private interface Refreshable {
        void refresh();
    }

    enum ToastType {
        INFO, SUCCESS, WARNING, ERROR
    }

    enum ButtonStyle {
        PRIMARY, SECONDARY, SUCCESS, DANGER
    }

    @FunctionalInterface
    interface ToastSink {
        void show(String message, ToastType type);
    }

    /**
     * Mutable data shared by the panels; reset replaces the whole demo in place.
     */
    static final class Context {
        DemoData.Result demo;
        House house;
        User activeUser;
        AccountStore store;
        final DefaultListModel<AlertEntry> alertLog = new DefaultListModel<>();
        final Runnable onRefresh;
        final ToastSink onToast;

        Context(DemoData.Result demo, Runnable onRefresh, ToastSink onToast) {
            this.onRefresh = onRefresh;
            this.onToast = onToast;
            reset(demo);
        }

        void reset(DemoData.Result result) {
            demo = result;
            house = result.getHouse();
            house.observeSensor(result.getSensor());
            activeUser = result.getOwner();
            alertLog.clear();
            alertLog.addElement(new AlertEntry(AlertSeverity.INFO,
                    "[INFO] Demo household loaded: " + house.getAddress()));
        }

        /**
         * Attach a logged-in user: open the first house they own or belong to, else
         * create one.
         */
        void signIn(User user) {
            activeUser = user;
            List<House> mine = homes();
            House home;
            if (!mine.isEmpty()) {
                home = mine.get(0);
            } else {
                home = user.createHome(user.getUser_name() + "'s Home");
                Floor ground = new Floor(0);
                ground.addRoom(new Room("Living Room"));
                home.addFloor(ground);
            }
            house = home;
        }

        /** Houses the active user owns OR is a member/guest of, sorted by address. */
        List<House> homes() {
            Map<String, House> found = new LinkedHashMap<>();
            for (House h : activeUser.getHomes()) {
                found.put(h.getHouseId(), h);
            }
            if (store != null) {
                for (House h : store.allHouses()) {
                    if (h.getRole(activeUser.getUser_id()) != null) {
                        found.put(h.getHouseId(), h);
                    }
                }
            }
            List<House> list = new ArrayList<>(found.values());
            list.sort(Comparator.comparing(House::getAddress, String.CASE_INSENSITIVE_ORDER));
            return list;
        }

        House findHome(String id) {
            if (id == null) {
                return null;
            }
            for (House h : homes()) {
                if (id.equals(h.getHouseId())) {
                    return h;
                }
            }
            return null;
        }

        void switchHouse(House target) {
            if (target == null) {
                return;
            }
            house = target;
            if (house.getRole(activeUser.getUser_id()) == null) {
                activeUser = house.getOwner();
            }
        }

        String userId() {
            return activeUser.getUser_id();
        }

        void refreshAll() {
            onRefresh.run();
        }

        void toast(String msg, ToastType type) {
            onToast.show(msg, type);
        }
    }

    static final class AlertEntry {
        final AlertSeverity severity;
        final String text;

        AlertEntry(AlertSeverity severity, String text) {
            this.severity = severity;
            this.text = text;
        }
    }

    // -------------------------------------------------------------------------
    // LOGIN / REGISTRATION
    // -------------------------------------------------------------------------
    /**
     * In-memory account directory keyed by normalised email. Uses
     * User.checkPassword.
     */
    static final class AccountStore {
        private final Map<String, User> byEmail = new HashMap<>();

        private static String key(String email) {
            return email == null ? "" : email.trim().toLowerCase(Locale.ROOT);
        }

        private House demoHouse;

        void seed(DemoData.Result demo) {
            demoHouse = demo.getHouse();
            Collection<User> users = demoHouse.getMembers();
            for (User u : users) {
                byEmail.put(key(u.getEmail()), u);
            }
        }

        User findByEmail(String email) {
            return byEmail.get(key(email));
        }

        /** Make a user (e.g. one added as a house member) able to sign in. */
        void add(User user) {
            byEmail.putIfAbsent(key(user.getEmail()), user);
        }

        /**
         * Every known house: the demo house plus every house owned by a known account.
         */
        Collection<House> allHouses() {
            Map<String, House> all = new LinkedHashMap<>();
            if (demoHouse != null) {
                all.put(demoHouse.getHouseId(), demoHouse);
            }
            for (User u : byEmail.values()) {
                for (House h : u.getHomes()) {
                    all.put(h.getHouseId(), h);
                }
            }
            return all.values();
        }

        User authenticate(String email, String password) {
            User u = byEmail.get(key(email));
            if (u == null || password == null || password.isEmpty()) {
                return null;
            }
            return u.checkPassword(password) ? u : null;
        }

        User register(String name, String email, String password) {
            String k = key(email);
            if (name == null || name.trim().isEmpty()) {
                throw new IllegalArgumentException("Name is required.");
            }
            if (!k.matches("[^@\\s]+@[^@\\s]+\\.[^@\\s]+")) {
                throw new IllegalArgumentException("Enter a valid email address.");
            }
            if (password == null || password.length() < 6) {
                throw new IllegalArgumentException("Password must be at least 6 characters.");
            }
            if (byEmail.containsKey(k)) {
                throw new IllegalArgumentException("An account with this email already exists.");
            }
            User user = new User(name.trim(), email.trim(), password);
            byEmail.put(k, user);
            return user;
        }
    }

    private static class LoginFrame extends JFrame {
        private final AccountStore store;
        private final DemoData.Result demo;
        private final CardLayout cards = new CardLayout();
        private final JPanel cardHost = new JPanel(cards);

        private final JTextField loginEmail = textField(20);
        private final JPasswordField loginPassword = new JPasswordField(20);
        private final JLabel loginError = errorLabel();
        private JButton signInBtn;

        private final JTextField regName = textField(20);
        private final JTextField regEmail = textField(20);
        private final JPasswordField regPassword = new JPasswordField(20);
        private final JPasswordField regConfirm = new JPasswordField(20);
        private final JLabel regError = errorLabel();
        private JButton createBtn;

        LoginFrame(AccountStore store, DemoData.Result demo) {
            super("Smart Home — Sign in");
            this.store = store;
            this.demo = demo;
            setDefaultCloseOperation(WindowConstants.EXIT_ON_CLOSE);
            setLayout(new BorderLayout());
            getContentPane().setBackground(BG_APP);

            add(buildBrandPanel(), BorderLayout.WEST);

            cardHost.setOpaque(false);
            cardHost.add(buildSignIn(), "signin");
            cardHost.add(buildRegister(), "register");
            JPanel right = new JPanel(new GridBagLayout());
            right.setBackground(BG_APP);
            right.add(cardHost);
            add(right, BorderLayout.CENTER);

            setSize(880, 560);
            setMinimumSize(new Dimension(760, 520));
            setLocationRelativeTo(null);
            showCard("signin");
        }

        private static JLabel errorLabel() {
            JLabel l = new JLabel(" ");
            l.setFont(FONT_SMALL_BOLD);
            l.setForeground(DANGER);
            return l;
        }

        private void showCard(String name) {
            loginError.setText(" ");
            regError.setText(" ");
            cards.show(cardHost, name);
            getRootPane().setDefaultButton("signin".equals(name) ? signInBtn : createBtn);
        }

        private JPanel buildBrandPanel() {
            JPanel p = new JPanel();
            p.setBackground(ACCENT);
            p.setPreferredSize(new Dimension(320, 0));
            p.setLayout(new BoxLayout(p, BoxLayout.Y_AXIS));
            p.setBorder(new EmptyBorder(0, 32, 0, 32));
            p.add(Box.createVerticalGlue());
            JLabel t = new JLabel("Smart Home");
            t.setFont(new Font("Segoe UI", Font.BOLD, 30));
            t.setForeground(Color.WHITE);
            JLabel s = new JLabel("<html>Automation, scenes and energy<br>control for every room.</html>");
            s.setFont(FONT_BODY);
            s.setForeground(ACCENT_SOFT);
            p.add(t);
            p.add(Box.createVerticalStrut(8));
            p.add(s);
            p.add(Box.createVerticalGlue());
            return p;
        }

        private JPanel buildSignIn() {
            RoundedPanel c = card("Welcome back");
            c.setPreferredSize(new Dimension(400, 360));
            JPanel form = formPanel();
            addFormRow(form, 0, "Email:", loginEmail);
            addFormRow(form, 1, "Password:", loginPassword);
            addFormRow(form, 2, "", loginError);
            signInBtn = styledButton("Sign in", ButtonStyle.PRIMARY, e -> doLogin());
            signInBtn.setPreferredSize(new Dimension(0, 36));
            addFormRow(form, 3, "", signInBtn);
            addFormRow(form, 4, "", row(new JLabel("No account?"),
                    styledButton("Create one", ButtonStyle.SECONDARY, e -> showCard("register"))));
            JButton demoBtn = styledButton("Continue as demo owner", ButtonStyle.SECONDARY,
                    e -> open(demo.getOwner()));
            addFormRow(form, 5, "", demoBtn);
            c.add(form, BorderLayout.CENTER);
            return c;
        }

        private JPanel buildRegister() {
            RoundedPanel c = card("Create your account");
            c.setPreferredSize(new Dimension(400, 420));
            JPanel form = formPanel();
            addFormRow(form, 0, "Name:", regName);
            addFormRow(form, 1, "Email:", regEmail);
            addFormRow(form, 2, "Password:", regPassword);
            addFormRow(form, 3, "Confirm:", regConfirm);
            addFormRow(form, 4, "", regError);
            createBtn = styledButton("Create account", ButtonStyle.PRIMARY, e -> doRegister());
            createBtn.setPreferredSize(new Dimension(0, 36));
            addFormRow(form, 5, "", createBtn);
            addFormRow(form, 6, "", row(new JLabel("Already registered?"),
                    styledButton("Sign in", ButtonStyle.SECONDARY, e -> showCard("signin"))));
            c.add(form, BorderLayout.CENTER);
            return c;
        }

        private void doLogin() {
            User user = store.authenticate(loginEmail.getText(), new String(loginPassword.getPassword()));
            if (user == null) {
                loginError.setText("Invalid email or password.");
                loginPassword.setText("");
                return;
            }
            open(user);
        }

        private void doRegister() {
            try {
                String pw = new String(regPassword.getPassword());
                if (!pw.equals(new String(regConfirm.getPassword()))) {
                    throw new IllegalArgumentException("Passwords do not match.");
                }
                open(store.register(regName.getText(), regEmail.getText(), pw));
            } catch (IllegalArgumentException ex) {
                regError.setText(ex.getMessage());
            }
        }

        private void open(User user) {
            dispose();
            SmartHomeApp app = new SmartHomeApp(demo, user, store);
            app.setVisible(true);
            app.showToast("Welcome, " + user.getUser_name() + ".", ToastType.SUCCESS);
        }
    }

    // -------------------------------------------------------------------------
    // 1. OVERVIEW PANEL
    // -------------------------------------------------------------------------
    private static class OverviewPanel extends JPanel implements Refreshable {
        private final Context c;
        private final JLabel kpiPower = kpiValue("0.0 W");
        private final JLabel kpiDevicesOn = kpiValue("0 / 0");
        private final JLabel kpiAlerts = kpiValue("0");
        private final JLabel kpiPolicy = kpiValue("Comfort");
        private final JComboBox<String> roomCombo;
        private final JComboBox<String> groupCombo;
        private final JComboBox<String> sceneCombo;
        private final JPanel roomsGrid = new JPanel();

        OverviewPanel(Context context) {
            c = context;
            roomCombo = idCombo(id -> roomName(c, id));
            groupCombo = idCombo(id -> groupName(c, id));
            sceneCombo = idCombo(id -> sceneName(c, id));

            setLayout(new BorderLayout(0, 14));
            setBackground(BG_APP);
            setBorder(new EmptyBorder(18, 22, 18, 22));

            // KPI row
            JPanel kpiRow = new JPanel(new GridLayout(1, 4, 12, 0));
            kpiRow.setOpaque(false);
            kpiRow.add(kpiCard("Live Power Usage", kpiPower, ACCENT));
            kpiRow.add(kpiCard("Devices Active", kpiDevicesOn, SUCCESS));
            kpiRow.add(kpiCard("Faults / Offline", kpiAlerts, DANGER));
            kpiRow.add(kpiCard("Active Policy", kpiPolicy, new Color(0x7C, 0x3A, 0xED)));

            // Quick Actions Card
            RoundedPanel actionsCard = card("Quick Controls");
            JPanel actionRows = new JPanel(new GridLayout(1, 3, 12, 0));
            actionRows.setOpaque(false);

            actionRows.add(quickControlBox("Room", roomCombo,
                    styledButton("ON", ButtonStyle.SUCCESS, e -> controlRoom(true)),
                    styledButton("OFF", ButtonStyle.SECONDARY, e -> controlRoom(false))));
            actionRows.add(quickControlBox("Nested Group", groupCombo,
                    styledButton("ON", ButtonStyle.SUCCESS, e -> controlGroup(true)),
                    styledButton("OFF", ButtonStyle.SECONDARY, e -> controlGroup(false))));
            actionRows.add(quickControlBox("Scene", sceneCombo,
                    styledButton("Apply Scene", ButtonStyle.PRIMARY, e -> applyScene())));
            actionsCard.add(actionRows, BorderLayout.CENTER);

            JPanel top = new JPanel(new BorderLayout(0, 12));
            top.setOpaque(false);
            top.add(kpiRow, BorderLayout.NORTH);
            top.add(actionsCard, BorderLayout.CENTER);
            add(top, BorderLayout.NORTH);

            // Rooms & Devices Visual Grid
            RoundedPanel roomsCard = card("Rooms & Live Device Status");
            roomsGrid.setOpaque(false);
            roomsGrid.setLayout(new GridLayout(0, 2, 12, 12));
            JScrollPane scroll = cleanScroll(roomsGrid);
            roomsCard.add(scroll, BorderLayout.CENTER);
            add(roomsCard, BorderLayout.CENTER);
        }

        private void controlRoom(boolean on) {
            String roomId = selected(roomCombo);
            ControlResult res = c.house.controlRoom(c.userId(), roomId, on);
            if (!res.isOk()) {
                c.toast("Access denied for room \"" + roomName(c, roomId) + "\".", ToastType.ERROR);
            } else if (!res.getFailedDeviceIds().isEmpty()) {
                c.toast("Room updated with " + res.getFailedDeviceIds().size() + " offline/faulted device(s).",
                        ToastType.WARNING);
            } else {
                c.toast("Room \"" + roomName(c, roomId) + "\" turned " + (on ? "ON." : "OFF."), ToastType.SUCCESS);
            }
            c.refreshAll();
        }

        private void controlGroup(boolean on) {
            String groupId = selected(groupCombo);
            ControlResult res = c.house.controlGroup(c.userId(), groupId, on);
            if (!res.isOk()) {
                c.toast("Access denied for group \"" + groupName(c, groupId) + "\" (atomic check).", ToastType.ERROR);
            } else if (!res.getFailedDeviceIds().isEmpty()) {
                c.toast("Group updated with " + res.getFailedDeviceIds().size() + " failed device(s).",
                        ToastType.WARNING);
            } else {
                c.toast("Group \"" + groupName(c, groupId) + "\" turned " + (on ? "ON." : "OFF."), ToastType.SUCCESS);
            }
            c.refreshAll();
        }

        private void applyScene() {
            if (!c.house.household().canManageState(c.userId())) {
                c.toast("Guests cannot apply scenes.", ToastType.ERROR);
                return;
            }
            String sceneId = selected(sceneCombo);
            try {
                boolean ok = c.house.applyScene(sceneId);
                c.toast(ok ? "Scene \"" + sceneName(c, sceneId) + "\" applied." : "Scene not found.",
                        ok ? ToastType.SUCCESS : ToastType.WARNING);
            } catch (RuntimeException ex) {
                c.toast("Scene failed: " + ex.getMessage(), ToastType.ERROR);
            }
            c.refreshAll();
        }

        @Override
        public void refresh() {
            fillIds(roomCombo, roomIds(c));
            fillIds(groupCombo, groupIds(c));
            fillIds(sceneCombo, sceneIds(c));

            List<SmartDevice> all = c.house.getAllDevices();
            int onCount = 0;
            int issueCount = 0;
            for (SmartDevice d : all) {
                if (d.isStatus()) {
                    onCount++;
                }
                if (!d.isOnline() || d.isHasFault()) {
                    issueCount++;
                }
            }
            kpiPower.setText(String.format("%.1f W", c.house.getPowerWatts()));
            kpiDevicesOn.setText(onCount + " / " + all.size());
            kpiAlerts.setText(String.valueOf(issueCount));
            kpiPolicy.setText(c.house.energy().getActivePolicy().getName());

            // Rebuild visual room cards
            roomsGrid.removeAll();
            for (Floor floor : c.house.getFloors()) {
                for (Room room : floor.getRooms()) {
                    roomsGrid.add(buildRoomCard(floor, room));
                }
            }
            roomsGrid.revalidate();
            roomsGrid.repaint();
        }

        private JPanel buildRoomCard(Floor floor, Room room) {
            RoundedPanel rc = new RoundedPanel(BG_SUBTLE, BORDER, 10);
            rc.setLayout(new BorderLayout(0, 8));
            rc.setBorder(new EmptyBorder(12, 14, 12, 14));

            JPanel hdr = new JPanel(new BorderLayout());
            hdr.setOpaque(false);
            JLabel name = new JLabel(room.getRoom_name());
            name.setFont(FONT_H2);
            name.setForeground(TEXT_PRIMARY);
            JLabel meta = new JLabel("Floor " + floor.getFloor_order() + "  •  "
                    + String.format("%.1f W", room.getPowerWatts()));
            meta.setFont(FONT_SMALL_BOLD);
            meta.setForeground(TEXT_MUTED);
            hdr.add(name, BorderLayout.WEST);
            hdr.add(meta, BorderLayout.EAST);
            rc.add(hdr, BorderLayout.NORTH);

            JPanel list = new JPanel();
            list.setOpaque(false);
            list.setLayout(new BoxLayout(list, BoxLayout.Y_AXIS));
            if (room.getDevices().isEmpty()) {
                JLabel empty = new JLabel("No devices registered in this room.");
                empty.setFont(FONT_SMALL);
                empty.setForeground(TEXT_MUTED);
                list.add(empty);
            } else {
                for (SmartDevice d : room.getDevices()) {
                    JPanel item = new JPanel(new BorderLayout(8, 0));
                    item.setOpaque(false);
                    item.setBorder(new EmptyBorder(4, 0, 4, 0));

                    JLabel dn = new JLabel(d.getName());
                    dn.setFont(FONT_BODY_BOLD);
                    dn.setForeground(TEXT_PRIMARY);

                    JLabel sub = new JLabel(
                            reading(d) + "  •  " + String.format("%.1f W", d.getCurrentPowerUsageWatts()));
                    sub.setFont(FONT_SMALL);
                    sub.setForeground(TEXT_MUTED);

                    JPanel left = new JPanel();
                    left.setOpaque(false);
                    left.setLayout(new BoxLayout(left, BoxLayout.Y_AXIS));
                    left.add(dn);
                    left.add(sub);

                    JPanel badges = new JPanel(new FlowLayout(FlowLayout.RIGHT, 4, 2));
                    badges.setOpaque(false);
                    if (d.isHasFault()) {
                        badges.add(new BadgeLabel("FAULT", DANGER, DANGER_BG));
                    } else if (!d.isOnline()) {
                        badges.add(new BadgeLabel("OFFLINE", WARNING, WARNING_BG));
                    }
                    badges.add(d.isStatus()
                            ? new BadgeLabel("ON", SUCCESS, SUCCESS_BG)
                            : new BadgeLabel("OFF", TEXT_SECONDARY, BORDER));

                    item.add(left, BorderLayout.CENTER);
                    item.add(badges, BorderLayout.EAST);
                    list.add(item);
                }
            }
            rc.add(list, BorderLayout.CENTER);
            return rc;
        }

        private JPanel quickControlBox(String title, JComboBox<String> combo, JButton... btns) {
            JPanel box = new JPanel(new BorderLayout(0, 6));
            box.setOpaque(false);
            JLabel lbl = new JLabel(title);
            lbl.setFont(FONT_SMALL_BOLD);
            lbl.setForeground(TEXT_SECONDARY);
            box.add(lbl, BorderLayout.NORTH);
            JPanel controls = new JPanel(new FlowLayout(FlowLayout.LEFT, 5, 0));
            controls.setOpaque(false);
            combo.setPreferredSize(new Dimension(130, 30));
            controls.add(combo);
            for (JButton b : btns) {
                controls.add(b);
            }
            box.add(controls, BorderLayout.CENTER);
            return box;
        }
    }

    // -------------------------------------------------------------------------
    // 2. DEVICES PANEL
    // -------------------------------------------------------------------------
    private static class DevicePanel extends JPanel implements Refreshable {
        private final Context c;
        private final DefaultTableModel model = tableModel("Device", "Type", "Room", "State",
                "Online", "Fault", "Reading / Target", "Watts");
        private final JTable table;
        private final JComboBox<String> deviceCombo;
        private final JComboBox<String> roomCombo;
        private final JComboBox<String> typeCombo = new JComboBox<>(
                new String[] { "LIGHT", "THERMOSTAT", "PLUG", "SENSOR" });
        private final JComboBox<Vendor> vendorCombo = new JComboBox<>(Vendor.values());
        private final JTextField nameField = textField(11);
        private final JTextField powerField = textField("10", 5);
        private final JSlider brightness = new JSlider(0, 100, 80);
        private final JLabel brightnessVal = new JLabel("80%");
        private final JSpinner target = new JSpinner(new SpinnerNumberModel(24.0, 5.0, 35.0, 0.5));

        DevicePanel(Context context) {
            c = context;
            deviceCombo = idCombo(id -> deviceName(c, id));
            roomCombo = idCombo(id -> roomName(c, id));
            brightness.setOpaque(false);
            brightness.addChangeListener(e -> brightnessVal.setText(brightness.getValue() + "%"));
            brightnessVal.setFont(FONT_SMALL_BOLD);
            brightnessVal.setForeground(ACCENT);

            setLayout(new BorderLayout(0, 14));
            setBackground(BG_APP);
            setBorder(new EmptyBorder(18, 22, 18, 22));

            // Device Table Card
            RoundedPanel tableCard = card("Connected Devices");
            table = styledTable(model);
            table.getColumnModel().getColumn(3).setCellRenderer(statusCellRenderer());
            table.getColumnModel().getColumn(4).setCellRenderer(yesNoRenderer(true));
            table.getColumnModel().getColumn(5).setCellRenderer(yesNoRenderer(false));
            table.getSelectionModel().addListSelectionListener(e -> {
                if (!e.getValueIsAdjusting()) {
                    int row = table.getSelectedRow();
                    List<SmartDevice> all = c.house.getAllDevices();
                    if (row >= 0 && row < all.size()) {
                        deviceCombo.setSelectedItem(all.get(row).getId());
                    }
                }
            });
            tableCard.add(cleanScroll(table), BorderLayout.CENTER);
            add(tableCard, BorderLayout.CENTER);

            // Bottom Controls Grid
            JPanel bottom = new JPanel(new GridLayout(1, 2, 14, 0));
            bottom.setOpaque(false);

            RoundedPanel controlCard = card("Control Selected Device");
            JPanel cForm = formPanel();
            addFormRow(cForm, 0, "Device:", row(deviceCombo,
                    styledButton("ON", ButtonStyle.SUCCESS, e -> toggleDevice(true)),
                    styledButton("OFF", ButtonStyle.SECONDARY, e -> toggleDevice(false))));
            addFormRow(cForm, 1, "Brightness:", row(brightness, brightnessVal,
                    styledButton("Apply", ButtonStyle.PRIMARY, e -> applyBrightness())));
            addFormRow(cForm, 2, "Target A°C:", row(target,
                    styledButton("Apply", ButtonStyle.PRIMARY, e -> applyTarget())));
            addFormRow(cForm, 3, "Health:", row(
                    styledButton("Report Fault", ButtonStyle.DANGER, e -> setFault(true)),
                    styledButton("Clear Fault", ButtonStyle.SECONDARY, e -> setFault(false)),
                    styledButton("Offline", ButtonStyle.SECONDARY, e -> setOnline(false)),
                    styledButton("Online", ButtonStyle.SUCCESS, e -> setOnline(true))));
            controlCard.add(cForm, BorderLayout.CENTER);

            RoundedPanel regCard = card("Register New Device (Factory Method)");
            JPanel rForm = formPanel();
            addFormRow(rForm, 0, "Type / Vendor:", row(typeCombo, vendorCombo));
            addFormRow(rForm, 1, "Name / Watts:", row(nameField, new JLabel("W:"), powerField));
            addFormRow(rForm, 2, "Room:", row(roomCombo,
                    styledButton("Create Device", ButtonStyle.PRIMARY, e -> register())));
            regCard.add(rForm, BorderLayout.CENTER);

            bottom.add(controlCard);
            bottom.add(regCard);
            add(bottom, BorderLayout.SOUTH);
        }

        private void toggleDevice(boolean on) {
            String id = selected(deviceCombo);
            ControlResult res = c.house.controlDevice(c.userId(), roomOf(c, id), id, on);
            c.toast(res.isOk()
                    ? deviceName(c, id) + " turned " + (on ? "ON." : "OFF.")
                    : "Cannot turn " + (on ? "ON " : "OFF ") + deviceName(c, id) + " (denied, offline, or fault).",
                    res.isOk() ? ToastType.SUCCESS : ToastType.ERROR);
            c.refreshAll();
        }

        private void applyBrightness() {
            String id = selected(deviceCombo);
            ControlResult res = c.house.setBrightness(c.userId(), id, brightness.getValue());
            c.toast(res.isOk()
                    ? "Set " + deviceName(c, id) + " brightness to " + brightness.getValue() + "%."
                    : "Brightness denied (select a dimmable light with permission).",
                    res.isOk() ? ToastType.SUCCESS : ToastType.ERROR);
            c.refreshAll();
        }

        private void applyTarget() {
            String id = selected(deviceCombo);
            double val = (Double) target.getValue();
            ControlResult res = c.house.setTarget(c.userId(), id, val);
            c.toast(res.isOk()
                    ? "Set " + deviceName(c, id) + " target to " + val + "A°C."
                    : "Target temperature denied (select a thermostat with permission).",
                    res.isOk() ? ToastType.SUCCESS : ToastType.ERROR);
            c.refreshAll();
        }

        private void setFault(boolean fault) {
            String id = selected(deviceCombo);
            boolean ok = c.house.setDeviceFault(c.userId(), id, fault);
            c.toast(ok ? (fault ? "Fault reported on " : "Fault cleared on ") + deviceName(c, id) + "."
                    : "Permission denied to modify device fault state.",
                    ok ? ToastType.WARNING : ToastType.ERROR);
            c.refreshAll();
        }

        private void setOnline(boolean online) {
            String id = selected(deviceCombo);
            boolean ok = c.house.setDeviceOnline(c.userId(), id, online);
            c.toast(ok ? deviceName(c, id) + (online ? " is now ONLINE." : " is now OFFLINE.")
                    : "Permission denied to modify connection state.",
                    ok ? ToastType.INFO : ToastType.ERROR);
            c.refreshAll();
        }

        private void register() {
            try {
                double watts = Double.parseDouble(powerField.getText().trim());
                SmartDevice device = new DeviceFactory().create((String) typeCombo.getSelectedItem(),
                        (Vendor) vendorCombo.getSelectedItem(), nameField.getText().trim(), watts);
                boolean ok = c.house.registerDevice(c.userId(), selected(roomCombo), device);
                c.toast(ok ? "Registered " + device.getName() + "." : "Registration denied (Guest cannot add devices).",
                        ok ? ToastType.SUCCESS : ToastType.ERROR);
                if (ok) {
                    if (device instanceof SensorDevice) {
                        c.house.observeSensor((SensorDevice) device);
                    }
                    nameField.setText("");
                }
            } catch (RuntimeException ex) {
                c.toast("Registration error: " + ex.getMessage(), ToastType.ERROR);
            }
            c.refreshAll();
        }

        @Override
        public void refresh() {
            model.setRowCount(0);
            for (SmartDevice d : c.house.getAllDevices()) {
                model.addRow(new Object[] { d.getName(), d.getClass().getSimpleName(),
                        roomName(c, c.house.findRoomIdForDevice(d.getId())),
                        d.isStatus() ? "ON" : "OFF",
                        d.isOnline() ? "ONLINE" : "OFFLINE",
                        d.isHasFault() ? "FAULT" : "OK",
                        reading(d),
                        String.format("%.1f W", d.getCurrentPowerUsageWatts()) });
            }
            fillIds(deviceCombo, deviceIds(c));
            fillIds(roomCombo, roomIds(c));
        }
    }

    // -------------------------------------------------------------------------
    // 3. AUTOMATION PANEL
    // -------------------------------------------------------------------------
    private static class AutomationPanel extends JPanel implements Refreshable {
        private final Context c;
        private final DefaultTableModel rulesModel = tableModel("Rule Name", "Condition / Trigger", "Action", "Status");
        private final JTable ruleTable;
        private final JTextField ruleName = textField(12);
        private final JComboBox<String> sensorCombo;
        private final JComboBox<String> lightCombo;
        private final JComboBox<AutomationRule.Operator> operator = new JComboBox<>(AutomationRule.Operator.values());
        private final JSpinner threshold = new JSpinner(new SpinnerNumberModel(0.5, 0.0, 100.0, 0.1));
        private final JTextField timeField = textField("07:30", 5);
        private final JComboBox<String> scheduleDeviceCombo;
        private final JComboBox<String> scheduleAction = new JComboBox<>(new String[] { "ON", "OFF" });
        private final JSlider readingSlider = new JSlider(0, 100, 50);
        private final JLabel readingVal = new JLabel("50");
        private final DefaultListModel<String> historyModel = new DefaultListModel<>();

        private final JTextField simTimeField = textField("07:30", 5);

        AutomationPanel(Context context) {
            c = context;
            sensorCombo = idCombo(id -> deviceName(c, id));
            lightCombo = idCombo(id -> deviceName(c, id));
            scheduleDeviceCombo = idCombo(id -> deviceName(c, id));
            readingSlider.setOpaque(false);
            readingSlider.addChangeListener(e -> readingVal.setText(String.valueOf(readingSlider.getValue())));
            readingVal.setFont(FONT_SMALL_BOLD);
            readingVal.setForeground(ACCENT);

            setLayout(new BorderLayout(0, 14));
            setBackground(BG_APP);
            setBorder(new EmptyBorder(18, 22, 18, 22));

            // Top: Rules table + enable/disable toolbar
            RoundedPanel rulesCard = card("Automation Rules");
            ruleTable = styledTable(rulesModel);
            ruleTable.getColumnModel().getColumn(3).setCellRenderer(enabledRenderer());
            JPanel ruleActions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 0));
            ruleActions.setOpaque(false);
            ruleActions.add(styledButton("Enable Selected", ButtonStyle.SUCCESS, e -> setRuleEnabled(true)));
            ruleActions.add(styledButton("Disable Selected", ButtonStyle.SECONDARY, e -> setRuleEnabled(false)));
            rulesCard.add(ruleActions, BorderLayout.SOUTH);
            rulesCard.add(cleanScroll(ruleTable), BorderLayout.CENTER);
            rulesCard.setPreferredSize(new Dimension(0, 200));
            add(rulesCard, BorderLayout.NORTH);

            // Middle: Add rules + Simulate automation triggers
            JPanel mid = new JPanel(new GridLayout(1, 2, 14, 0));
            mid.setOpaque(false);

            RoundedPanel createCard = card("Create Rule (Observer + Command)");
            JPanel cForm = formPanel();

            addFormRow(cForm, 0, "Rule Name:", ruleName);
            addFormRow(cForm, 1, "When sensor:", row(sensorCombo, operator, threshold));
            addFormRow(cForm, 2, "Then light:", row(lightCombo,
                    styledButton("Add Event", ButtonStyle.PRIMARY, e -> addEventRule())));
            addFormRow(cForm, 3, "Schedule:", row(timeField, scheduleDeviceCombo, scheduleAction));
            addFormRow(cForm, 4, "", row(
                    styledButton("Add Schedule", ButtonStyle.PRIMARY, e -> addScheduleRule())));
            createCard.add(cForm, BorderLayout.CENTER);

            RoundedPanel triggerCard = card("Test Automation Triggers");
            JPanel tForm = formPanel();

            addFormRow(tForm, 0, "Sensor Reading:", row(readingSlider, readingVal));
            addFormRow(tForm, 1, "", styledButton("Publish Reading", ButtonStyle.PRIMARY, e -> publish()));
            addFormRow(tForm, 2, "Simulate Clock:", row(simTimeField,
                    styledButton("Test Time", ButtonStyle.PRIMARY, e -> testScheduleTime()),
                    styledButton("Now", ButtonStyle.SECONDARY, e -> {
                        c.house.checkSchedule(LocalTime.now());
                        c.toast("Checked schedules for " + String.format("%02d:%02d",
                                LocalTime.now().getHour(), LocalTime.now().getMinute()) + ".", ToastType.INFO);
                        c.refreshAll();
                    })));
            triggerCard.add(tForm, BorderLayout.CENTER);

            mid.add(createCard);
            mid.add(triggerCard);
            add(mid, BorderLayout.CENTER);

            // Bottom: Execution History
            RoundedPanel histCard = card("Execution History");
            JList<String> histList = new JList<>(historyModel);
            histList.setFont(FONT_BODY);
            histList.setForeground(TEXT_PRIMARY);
            histList.setBackground(BG_CARD);
            histList.setBorder(new EmptyBorder(4, 8, 4, 8));
            histCard.add(cleanScroll(histList), BorderLayout.CENTER);
            histCard.setPreferredSize(new Dimension(0, 140));
            add(histCard, BorderLayout.SOUTH);
        }

        private void setRuleEnabled(boolean enabled) {
            int row = ruleTable.getSelectedRow();
            List<AutomationRule> rules = c.house.getRules();
            if (row < 0 || row >= rules.size()) {
                c.toast("Select a rule row first.", ToastType.WARNING);
                return;
            }
            AutomationRule rule = rules.get(row);
            if (enabled) {
                rule.enable();
            } else {
                rule.disable();
            }
            c.toast((enabled ? "Enabled " : "Disabled ") + "rule \"" + rule.getName() + "\".", ToastType.SUCCESS);
            c.refreshAll();
        }

        private void addEventRule() {
            try {
                String name = ruleName.getText().trim();
                if (name.isEmpty()) {
                    name = "Event rule";
                }
                String sensorId = selected(sensorCombo);
                String lightId = selected(lightCombo);
                if (sensorId == null || lightId == null) {
                    throw new IllegalArgumentException("Select a sensor and a light device");
                }
                // Event rule: when sensor reading matches threshold, brighten the selected
                // light.
                Command action = new TurnDeviceOnCommand(c.house, c.userId(), c.house.findRoomIdForDevice(lightId),
                        lightId);
                AutomationRule rule = AutomationRule.forEvent(name,
                        (AutomationRule.Operator) operator.getSelectedItem(),
                        ((Number) threshold.getValue()).doubleValue(), action);
                c.house.addRule(rule);
                ruleName.setText("");
                c.toast("Added event rule \"" + rule.getName() + "\".", ToastType.SUCCESS);
            } catch (RuntimeException ex) {
                c.toast("Rule error: " + ex.getMessage(), ToastType.ERROR);
            }
            c.refreshAll();
        }

        private void addScheduleRule() {
            try {
                String name = ruleName.getText().trim();
                if (name.isEmpty()) {
                    name = "Schedule rule";
                }
                String deviceId = selected(scheduleDeviceCombo);
                if (deviceId == null) {
                    throw new IllegalArgumentException("Select a device");
                }
                String roomId = c.house.findRoomIdForDevice(deviceId);
                if (roomId == null) {
                    throw new IllegalArgumentException("Selected device is not in a room");
                }
                String[] parts = timeField.getText().trim().split(":");
                if (parts.length != 2) {
                    throw new IllegalArgumentException("Use HH:MM format");
                }
                Schedule schedule = new Schedule(Integer.parseInt(parts[0].trim()), Integer.parseInt(parts[1].trim()));
                boolean turnOn = "ON".equals(scheduleAction.getSelectedItem());
                Command action = turnOn
                        ? new TurnDeviceOnCommand(c.house, c.userId(), roomId, deviceId)
                        : new TurnDeviceOffCommand(c.house, c.userId(), roomId, deviceId);
                AutomationRule rule = AutomationRule.forSchedule(name, schedule, action);
                c.house.addRule(rule);
                ruleName.setText("");
                c.toast("Added schedule rule \"" + rule.getName() + "\" (" + schedule.getDescription() + ").",
                        ToastType.SUCCESS);
            } catch (RuntimeException ex) {
                c.toast("Schedule rule error: " + ex.getMessage(), ToastType.ERROR);
            }
            c.refreshAll();
        }

        private void testScheduleTime() {
            try {
                String[] parts = simTimeField.getText().trim().split(":");
                if (parts.length != 2) {
                    throw new IllegalArgumentException("Use HH:MM format");
                }
                LocalTime time = LocalTime.of(Integer.parseInt(parts[0].trim()), Integer.parseInt(parts[1].trim()));
                c.house.checkSchedule(time);
                c.toast("Checked schedules for simulated clock time "
                        + String.format("%02d:%02d", time.getHour(), time.getMinute()) + ".", ToastType.INFO);
            } catch (RuntimeException ex) {
                c.toast("Clock check error: " + ex.getMessage(), ToastType.ERROR);
            }
            c.refreshAll();
        }

        private void publish() {
            try {
                SensorDevice sensor = (SensorDevice) c.house.findDeviceById(selected(sensorCombo));
                if (sensor != null) {
                    c.house.publishReading(sensor, readingSlider.getValue());
                    c.toast("Published reading " + readingSlider.getValue() + " to " + sensor.getName() + ".",
                            ToastType.SUCCESS);
                }
            } catch (RuntimeException ex) {
                c.toast("Trigger failed: " + ex.getMessage(), ToastType.ERROR);
            }
            c.refreshAll();
        }

        @Override
        public void refresh() {
            rulesModel.setRowCount(0);
            for (AutomationRule rule : c.house.getRules()) {
                rulesModel.addRow(new Object[] { rule.getName(), rule.describeCondition(),
                        rule.getActionDescription(), rule.isEnabled() ? "ENABLED" : "DISABLED" });
            }
            fillIds(sensorCombo, sensorIds(c));
            fillIds(lightCombo, lightIds(c));
            fillIds(scheduleDeviceCombo, deviceIds(c));
            historyModel.clear();
            List<String> lines = c.house.getAutomationHistory();
            if (lines.isEmpty()) {
                historyModel.addElement("No automation events recorded yet.");
            } else {
                for (int i = lines.size() - 1; i >= 0; i--) {
                    historyModel.addElement(lines.get(i));
                }
            }
        }
    }

    // -------------------------------------------------------------------------
    // 3b. GROUPS PANEL
    // -------------------------------------------------------------------------
    private static class GroupsPanel extends JPanel implements Refreshable {
        private final Context c;
        private final DefaultTableModel groupsModel = tableModel("Group", "Devices", "Rooms represented");
        private final JTable groupsTable;
        private final JTextField groupNameField = textField(16);
        private final DefaultListModel<String> devicesModel = new DefaultListModel<>();
        private final JList<String> devicesList = new JList<>(devicesModel);
        private List<DeviceGroup> shownGroups = new ArrayList<>();
        private boolean loading;

        GroupsPanel(Context context) {
            c = context;
            setLayout(new BorderLayout(0, 14));
            setBackground(BG_APP);
            setBorder(new EmptyBorder(18, 22, 18, 22));

            RoundedPanel groupsCard = card("Device Groups");
            groupsTable = styledTable(groupsModel);
            groupsTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
            groupsTable.getSelectionModel().addListSelectionListener(e -> {
                if (!e.getValueIsAdjusting() && !loading) {
                    showSelectedGroupMembers();
                }
            });
            groupsCard.add(cleanScroll(groupsTable), BorderLayout.CENTER);
            groupsCard.setPreferredSize(new Dimension(0, 230));
            add(groupsCard, BorderLayout.NORTH);

            JPanel lower = new JPanel(new GridLayout(1, 2, 14, 0));
            lower.setOpaque(false);

            RoundedPanel createCard = card("Create a Group");
            JPanel createForm = formPanel();
            addFormRow(createForm, 0, "Group name:", groupNameField);
            addFormRow(createForm, 1, "", styledButton(
                    "Create Group", ButtonStyle.PRIMARY, e -> createGroup()));
            JLabel createHint = new JLabel(
                    "<html>Groups can contain devices from different rooms.<br>"
                            + "Create the group here, then add devices in the panel beside it.</html>");
            createHint.setFont(FONT_SMALL);
            createHint.setForeground(TEXT_MUTED);
            addFormRow(createForm, 2, "", createHint);
            createCard.add(createForm, BorderLayout.CENTER);

            RoundedPanel membersCard = card("Manage Group Devices");
            devicesList.setFont(FONT_BODY);
            devicesList.setForeground(TEXT_PRIMARY);
            devicesList.setBackground(BG_CARD);
            devicesList.setSelectionMode(ListSelectionModel.MULTIPLE_INTERVAL_SELECTION);
            devicesList.setCellRenderer((list, value, index, selected, focus) -> {
                String roomId = c.house.findRoomIdForDevice(value);
                DeviceGroup selectedGroup = selectedGroup();
                boolean isMember = selectedGroup != null
                        && selectedGroup.getAllDevicesFlattened().stream()
                                .anyMatch(device -> device.getId().equals(value));
                String label = (isMember ? "[IN GROUP]  " : "")
                        + deviceName(c, value) + "  —  " + roomName(c, roomId);
                JLabel item = new JLabel(label);
                item.setOpaque(true);
                item.setFont(FONT_BODY);
                item.setBorder(new EmptyBorder(5, 8, 5, 8));
                item.setBackground(selected ? ACCENT_SOFT : BG_CARD);
                item.setForeground(selected ? ACCENT_HOVER : TEXT_PRIMARY);
                return item;
            });
            membersCard.add(cleanScroll(devicesList), BorderLayout.CENTER);

            JPanel memberActions = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 2));
            memberActions.setOpaque(false);
            memberActions.add(styledButton("Add Selected", ButtonStyle.PRIMARY, e -> changeMembers(true)));
            memberActions.add(styledButton("Remove Selected", ButtonStyle.SECONDARY, e -> changeMembers(false)));
            membersCard.add(memberActions, BorderLayout.SOUTH);

            lower.add(createCard);
            lower.add(membersCard);
            add(lower, BorderLayout.CENTER);
        }

        private void createGroup() {
            try {
                String name = groupNameField.getText().trim();
                if (name.isEmpty()) {
                    throw new IllegalArgumentException("Group name is required.");
                }
                DeviceGroup group = new DeviceGroup(name);
                if (!c.house.addGroup(group)) {
                    throw new IllegalArgumentException("The group could not be registered.");
                }
                groupNameField.setText("");
                c.toast("Created group \"" + name + "\". Select it and add devices.", ToastType.SUCCESS);
            } catch (RuntimeException ex) {
                c.toast("Create group error: " + ex.getMessage(), ToastType.ERROR);
            }
            c.refreshAll();
        }

        private DeviceGroup selectedGroup() {
            int row = groupsTable.getSelectedRow();
            return row >= 0 && row < shownGroups.size() ? shownGroups.get(row) : null;
        }

        private void showSelectedGroupMembers() {
            // Keep the full-house device list visible so devices from any room
            // can be added to the selected group.
            devicesList.clearSelection();
            devicesList.repaint();
        }

        private void changeMembers(boolean add) {
            DeviceGroup group = selectedGroup();
            if (group == null) {
                c.toast("Select a group first.", ToastType.WARNING);
                return;
            }
            List<String> selectedIds = devicesList.getSelectedValuesList();
            if (selectedIds.isEmpty()) {
                c.toast("Select one or more devices.", ToastType.WARNING);
                return;
            }

            int changed = 0;
            for (String id : selectedIds) {
                SmartDevice device = c.house.findDeviceById(id);
                if (device == null) {
                    continue;
                }
                boolean ok = add ? group.add(device) : group.remove(device);
                if (ok) {
                    changed++;
                }
            }
            c.toast((add ? "Added " : "Removed ") + changed + " device(s) "
                    + (add ? "to " : "from ") + group.getName() + ".", ToastType.SUCCESS);
            c.refreshAll();
        }

        @Override
        public void refresh() {
            String previouslySelectedId = selectedGroup() == null ? null : selectedGroup().getId();
            loading = true;
            try {
                groupsModel.setRowCount(0);
                shownGroups = new ArrayList<>(c.house.getGroups());
                for (DeviceGroup group : shownGroups) {
                    List<SmartDevice> members = group.getAllDevicesFlattened();
                    List<String> roomNames = new ArrayList<>();
                    for (SmartDevice device : members) {
                        String room = roomName(c, c.house.findRoomIdForDevice(device.getId()));
                        if (!roomNames.contains(room)) {
                            roomNames.add(room);
                        }
                    }
                    groupsModel.addRow(new Object[] {
                            group.getName(),
                            members.size(),
                            roomNames.isEmpty() ? "—" : String.join(", ", roomNames)
                    });
                }
                devicesModel.clear();
                for (SmartDevice device : c.house.getAllDevices()) {
                    devicesModel.addElement(device.getId());
                }
                if (previouslySelectedId != null) {
                    for (int i = 0; i < shownGroups.size(); i++) {
                        if (previouslySelectedId.equals(shownGroups.get(i).getId())) {
                            groupsTable.setRowSelectionInterval(i, i);
                            break;
                        }
                    }
                }
                showSelectedGroupMembers();
            } finally {
                loading = false;
            }
        }
    }

    // -------------------------------------------------------------------------
    // 3c. SCENES PANEL
    // -------------------------------------------------------------------------
    private static class ScenePanel extends JPanel implements Refreshable {
        private final Context c;
        private final DefaultTableModel scenesModel = tableModel("Scene", "Commands");
        private final JTable sceneTable;
        private final DefaultListModel<String> previewModel = new DefaultListModel<>();
        private final JLabel previewTitle = new JLabel("Select a scene to see its commands");

        private final JTextField sceneNameField = textField(14);
        private final JComboBox<String> deviceCombo;
        private final JComboBox<String> actionCombo = new JComboBox<>(new String[] {
                "Turn ON", "Turn OFF", "Set brightness (%)", "Set target (\u00B0C)" });
        private final JSpinner valueSpinner = new JSpinner(new SpinnerNumberModel(100, 0, 100, 5));
        private final DefaultListModel<String> stagedModel = new DefaultListModel<>();
        private final List<Command> stagedCommands = new ArrayList<>();
        private final JList<String> stagedList = new JList<>(stagedModel);
        private final JLabel stagedLabel = new JLabel("0 staged");

        private List<Scene> shown = new ArrayList<>();
        private String selectedSceneId;
        private House stagedFor;
        private boolean loading;

        ScenePanel(Context context) {
            c = context;
            deviceCombo = idCombo(id -> deviceName(c, id));
            valueSpinner.setPreferredSize(new Dimension(70, 28));
            stagedLabel.setFont(FONT_SMALL_BOLD);
            stagedLabel.setForeground(TEXT_MUTED);

            setLayout(new BorderLayout(0, 14));
            setBackground(BG_APP);
            setBorder(new EmptyBorder(18, 22, 18, 22));

            // Saved scenes (left) + command preview (right)
            RoundedPanel listCard = card("Saved Scenes");
            sceneTable = styledTable(scenesModel);
            sceneTable.getSelectionModel().addListSelectionListener(e -> {
                if (e.getValueIsAdjusting() || loading) {
                    return;
                }
                int row = sceneTable.getSelectedRow();
                selectedSceneId = row >= 0 && row < shown.size() ? shown.get(row).getId() : null;
                refreshPreview();
            });
            JPanel listActions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 0));
            listActions.setOpaque(false);
            listActions.add(styledButton("Apply Selected", ButtonStyle.SUCCESS, e -> applySelected()));
            listActions.add(styledButton("Delete Selected", ButtonStyle.DANGER, e -> deleteSelected()));
            listCard.add(cleanScroll(sceneTable), BorderLayout.CENTER);
            listCard.add(listActions, BorderLayout.SOUTH);

            RoundedPanel previewCard = card("Scene Commands");
            previewTitle.setFont(FONT_SMALL_BOLD);
            previewTitle.setForeground(TEXT_MUTED);
            JList<String> previewList = new JList<>(previewModel);
            previewList.setFont(FONT_BODY);
            previewList.setForeground(TEXT_PRIMARY);
            previewList.setBorder(new EmptyBorder(4, 8, 4, 8));
            JPanel previewBody = new JPanel(new BorderLayout(0, 6));
            previewBody.setOpaque(false);
            previewBody.add(previewTitle, BorderLayout.NORTH);
            previewBody.add(cleanScroll(previewList), BorderLayout.CENTER);
            previewCard.add(previewBody, BorderLayout.CENTER);

            JPanel top = new JPanel(new GridLayout(1, 2, 14, 0));
            top.setOpaque(false);
            top.add(listCard);
            top.add(previewCard);
            add(top, BorderLayout.CENTER);

            // Scene builder (bottom)
            RoundedPanel builder = card("Build a New Scene (Command Pattern)");
            JPanel form = formPanel();
            addFormRow(form, 0, "Scene name:", sceneNameField);
            addFormRow(form, 1, "Device:", deviceCombo);
            addFormRow(form, 2, "Action:", row(actionCombo, valueSpinner));
            addFormRow(form, 3, "", row(
                    styledButton("Add Command", ButtonStyle.SECONDARY, e -> addCommand()),
                    styledButton("Save Scene", ButtonStyle.SUCCESS, e -> saveScene()),
                    stagedLabel));
            JPanel formWrap = new JPanel(new BorderLayout());
            formWrap.setOpaque(false);
            formWrap.add(form, BorderLayout.NORTH);

            stagedList.setFont(FONT_BODY);
            stagedList.setBorder(new EmptyBorder(4, 8, 4, 8));
            JLabel stagedTitle = new JLabel("Staged commands (run in this order)");
            stagedTitle.setFont(FONT_SMALL_BOLD);
            stagedTitle.setForeground(TEXT_SECONDARY);
            JPanel stagedBox = new JPanel(new BorderLayout(0, 6));
            stagedBox.setOpaque(false);
            stagedBox.add(stagedTitle, BorderLayout.NORTH);
            stagedBox.add(cleanScroll(stagedList), BorderLayout.CENTER);
            stagedBox.add(row(
                    styledButton("Remove Selected", ButtonStyle.SECONDARY, e -> removeStaged()),
                    styledButton("Clear", ButtonStyle.SECONDARY, e -> {
                        stagedCommands.clear();
                        syncStaged();
                    })), BorderLayout.SOUTH);

            JPanel body = new JPanel(new GridLayout(1, 2, 14, 0));
            body.setOpaque(false);
            body.add(formWrap);
            body.add(stagedBox);
            builder.add(body, BorderLayout.CENTER);
            builder.setPreferredSize(new Dimension(0, 235));
            add(builder, BorderLayout.SOUTH);

            actionCombo.addActionListener(e -> onActionChanged());
            onActionChanged();
        }

        private void onActionChanged() {
            String action = (String) actionCombo.getSelectedItem();
            if (action != null && action.startsWith("Set brightness")) {
                valueSpinner.setModel(new SpinnerNumberModel(100, 0, 100, 5));
                valueSpinner.setEnabled(true);
            } else if (action != null && action.startsWith("Set target")) {
                valueSpinner.setModel(new SpinnerNumberModel(22.0, 5.0, 35.0, 0.5));
                valueSpinner.setEnabled(true);
            } else {
                valueSpinner.setEnabled(false);
            }
        }

        private boolean requireManage() {
            if (c.house.household().canManageState(c.userId())) {
                return true;
            }
            c.toast("Guests cannot create, apply or delete scenes.", ToastType.ERROR);
            return false;
        }

        private Scene selectedScene() {
            return c.house.findSceneById(selectedSceneId);
        }

        private void addCommand() {
            if (!requireManage()) {
                return;
            }
            try {
                String deviceId = selected(deviceCombo);
                SmartDevice device = c.house.findDeviceById(deviceId);
                if (device == null) {
                    throw new IllegalArgumentException("Select a device");
                }
                String roomId = c.house.findRoomIdForDevice(deviceId);
                String action = (String) actionCombo.getSelectedItem();
                Command cmd;
                if ("Turn ON".equals(action) || "Turn OFF".equals(action)) {
                    if (roomId == null) {
                        throw new IllegalArgumentException("Selected device is not in a room");
                    }
                    if ("Turn ON".equals(action)) {
                        cmd = new TurnDeviceOnCommand(c.house, c.userId(), roomId, deviceId);
                    } else {
                        cmd = new TurnDeviceOffCommand(c.house, c.userId(), roomId, deviceId);
                    }
                } else if (action != null && action.startsWith("Set brightness")) {
                    if (!(device instanceof Dimmable)) {
                        throw new IllegalArgumentException(device.getName() + " is not dimmable");
                    }
                    cmd = new SetLightBrightnessCommand(c.house, c.userId(), deviceId,
                            ((Number) valueSpinner.getValue()).intValue());
                } else {
                    if (!(device instanceof TemperatureControllable)) {
                        throw new IllegalArgumentException(device.getName() + " has no target temperature");
                    }
                    cmd = new SetThermostatTargetCommand(c.house, c.userId(), deviceId,
                            ((Number) valueSpinner.getValue()).doubleValue());
                }
                stagedCommands.add(cmd);
                syncStaged();
                c.toast("Staged: " + cmd.getDescription(), ToastType.INFO);
            } catch (RuntimeException ex) {
                c.toast("Command error: " + ex.getMessage(), ToastType.ERROR);
            }
        }

        private void removeStaged() {
            int idx = stagedList.getSelectedIndex();
            if (idx < 0 || idx >= stagedCommands.size()) {
                c.toast("Select a staged command first.", ToastType.WARNING);
                return;
            }
            stagedCommands.remove(idx);
            syncStaged();
        }

        private void syncStaged() {
            stagedModel.clear();
            for (int i = 0; i < stagedCommands.size(); i++) {
                stagedModel.addElement((i + 1) + ". " + stagedCommands.get(i).getDescription());
            }
            stagedLabel.setText(stagedCommands.size() + " staged");
        }

        private void saveScene() {
            if (!requireManage()) {
                return;
            }
            try {
                String name = sceneNameField.getText().trim();
                if (name.isEmpty()) {
                    throw new IllegalArgumentException("Scene name is required");
                }
                if (stagedCommands.isEmpty()) {
                    throw new IllegalArgumentException("Add at least one command first");
                }
                for (Scene existing : c.house.getScenes()) {
                    if (existing.getName().equalsIgnoreCase(name)) {
                        throw new IllegalArgumentException("A scene named \"" + name + "\" already exists");
                    }
                }
                Scene scene = new Scene(name);
                for (Command cmd : stagedCommands) {
                    scene.addCommand(cmd);
                }
                if (!c.house.addScene(scene)) {
                    throw new IllegalStateException("Scene could not be saved");
                }
                selectedSceneId = scene.getId();
                stagedCommands.clear();
                syncStaged();
                sceneNameField.setText("");
                c.toast("Created scene \"" + name + "\" with " + scene.getCommandCount() + " commands.",
                        ToastType.SUCCESS);
            } catch (RuntimeException ex) {
                c.toast("Save scene error: " + ex.getMessage(), ToastType.ERROR);
            }
            c.refreshAll();
        }

        private void applySelected() {
            Scene scene = selectedScene();
            if (scene == null) {
                c.toast("Select a scene first.", ToastType.WARNING);
                return;
            }
            if (!requireManage()) {
                return;
            }
            try {
                boolean ok = c.house.applyScene(scene.getId());
                c.toast(ok ? "Scene \"" + scene.getName() + "\" applied." : "Scene not found.",
                        ok ? ToastType.SUCCESS : ToastType.WARNING);
            } catch (RuntimeException ex) {
                c.toast("Scene failed: " + ex.getMessage(), ToastType.ERROR);
            }
            c.refreshAll();
        }

        private void deleteSelected() {
            Scene scene = selectedScene();
            if (scene == null) {
                c.toast("Select a scene first.", ToastType.WARNING);
                return;
            }
            if (!requireManage()) {
                return;
            }
            if (c.house.removeScene(scene.getId())) {
                selectedSceneId = null;
                c.toast("Deleted scene \"" + scene.getName() + "\".", ToastType.SUCCESS);
            } else {
                c.toast("Scene could not be deleted.", ToastType.ERROR);
            }
            c.refreshAll();
        }

        private void refreshPreview() {
            previewModel.clear();
            Scene scene = selectedScene();
            if (scene == null) {
                previewTitle.setText("Select a scene to see its commands");
                return;
            }
            previewTitle.setText(scene.getName() + " \u2014 " + scene.getCommandCount() + " command(s), run in order");
            int i = 1;
            for (Command cmd : scene.getCommands()) {
                previewModel.addElement((i++) + ". " + cmd.getDescription());
            }
        }

        @Override
        public void refresh() {
            if (stagedFor != c.house) {
                // Staged commands are bound to one house; drop them when the house changes.
                stagedCommands.clear();
                syncStaged();
                stagedFor = c.house;
                selectedSceneId = null;
            }
            fillIds(deviceCombo, deviceIds(c));

            loading = true;
            try {
                scenesModel.setRowCount(0);
                shown = new ArrayList<>(c.house.getScenes());
                shown.sort(Comparator.comparing(Scene::getName, String.CASE_INSENSITIVE_ORDER));
                int selectedRow = -1;
                for (int i = 0; i < shown.size(); i++) {
                    Scene s = shown.get(i);
                    scenesModel.addRow(new Object[] { s.getName(), s.getCommandCount() });
                    if (s.getId().equals(selectedSceneId)) {
                        selectedRow = i;
                    }
                }
                if (selectedRow >= 0) {
                    sceneTable.setRowSelectionInterval(selectedRow, selectedRow);
                } else {
                    selectedSceneId = null;
                }
            } finally {
                loading = false;
            }
            refreshPreview();
        }
    }

    // -------------------------------------------------------------------------
    // 4. ALERTS PANEL
    // -------------------------------------------------------------------------
    private static class AlertPanel extends JPanel implements Refreshable {
        private final Context c;
        private final JComboBox<AlertSeverity> severity = new JComboBox<>(AlertSeverity.values());
        private final JTextField message = textField(28);
        private final JList<AlertEntry> alertList;

        AlertPanel(Context context) {
            c = context;
            setLayout(new BorderLayout(0, 14));
            setBackground(BG_APP);
            setBorder(new EmptyBorder(18, 22, 18, 22));

            RoundedPanel raiseCard = card("Raise Alert (Chain of Responsibility: INFO → WARNING → CRITICAL)");
            raiseCard.add(row("Severity:", severity, "Message:", message,
                    styledButton("Raise Alert", ButtonStyle.PRIMARY, e -> raise()),
                    styledButton("Clear Log", ButtonStyle.SECONDARY, e -> {
                        c.alertLog.clear();
                        c.toast("Alert log cleared.", ToastType.INFO);
                    })), BorderLayout.CENTER);
            add(raiseCard, BorderLayout.NORTH);

            RoundedPanel logCard = card("Routed Alert Feed");
            alertList = new JList<>(c.alertLog);
            alertList.setBackground(BG_APP);
            alertList.setCellRenderer((list, entry, index, isSelected, hasFocus) -> {
                Color accent = entry.severity == AlertSeverity.CRITICAL ? DANGER
                        : entry.severity == AlertSeverity.WARNING ? WARNING : ACCENT;
                Color bg = entry.severity == AlertSeverity.CRITICAL ? DANGER_BG
                        : entry.severity == AlertSeverity.WARNING ? WARNING_BG : ACCENT_SOFT;
                JPanel p = new JPanel(new BorderLayout(10, 0));
                p.setBackground(BG_CARD);
                p.setBorder(BorderFactory.createCompoundBorder(
                        new EmptyBorder(4, 2, 4, 2),
                        BorderFactory.createCompoundBorder(
                                BorderFactory.createMatteBorder(1, 4, 1, 1, accent),
                                new EmptyBorder(10, 12, 10, 12))));
                BadgeLabel badge = new BadgeLabel(entry.severity.name(), accent, bg);
                JLabel msg = new JLabel(entry.text);
                msg.setFont(FONT_BODY);
                msg.setForeground(TEXT_PRIMARY);
                p.add(badge, BorderLayout.WEST);
                p.add(msg, BorderLayout.CENTER);
                return p;
            });
            logCard.add(cleanScroll(alertList), BorderLayout.CENTER);
            add(logCard, BorderLayout.CENTER);
        }

        private void raise() {
            AlertSeverity sev = (AlertSeverity) severity.getSelectedItem();
            String text = message.getText().trim();
            if (text.isEmpty()) {
                c.toast("Enter an alert message first.", ToastType.WARNING);
                return;
            }
            String routed = c.house.raiseAlert(sev, text);
            c.alertLog.add(0, new AlertEntry(sev, routed.isEmpty() ? "Unhandled alert" : routed));
            message.setText("");
            c.toast("Routed " + sev + " alert.", sev == AlertSeverity.CRITICAL ? ToastType.ERROR
                    : sev == AlertSeverity.WARNING ? ToastType.WARNING : ToastType.INFO);
        }

        @Override
        public void refresh() {
            alertList.repaint();
        }
    }

    // -------------------------------------------------------------------------
    // 5. ENERGY PANEL (with Java2D Bar Chart)
    // -------------------------------------------------------------------------
    private static class EnergyPanel extends JPanel implements Refreshable {
        private final Context c;
        private final DefaultTableModel model = tableModel("Policy", "Total kWh",
                "Baseline kWh", "Saved kWh", "Saved %");
        private final JComboBox<EnergyPolicy> policies = new JComboBox<>(new EnergyPolicy[] {
                new ComfortPolicy(), new EcoPolicy(), new AwayPolicy() });
        private final BadgeLabel activeBadge = new BadgeLabel("Comfort", ACCENT, ACCENT_SOFT);
        private final EnergyBarChart chart = new EnergyBarChart();

        EnergyPanel(Context context) {
            c = context;
            policies.setRenderer(new DefaultListCellRenderer() {
                @Override
                public Component getListCellRendererComponent(JList<?> list, Object value, int index,
                        boolean isSelected, boolean hasFocus) {
                    super.getListCellRendererComponent(list, value, index, isSelected, hasFocus);
                    if (value instanceof EnergyPolicy) {
                        setText(((EnergyPolicy) value).getName());
                    }
                    return this;
                }
            });

            setLayout(new BorderLayout(0, 14));
            setBackground(BG_APP);
            setBorder(new EmptyBorder(18, 22, 18, 22));

            RoundedPanel topCard = card("Energy Strategy Controls");
            JPanel controls = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 2));
            controls.setOpaque(false);
            JLabel activeLbl = new JLabel("Active policy:");
            activeLbl.setFont(FONT_SMALL_BOLD);
            activeLbl.setForeground(TEXT_SECONDARY);
            controls.add(activeLbl);
            controls.add(activeBadge);
            controls.add(Box.createHorizontalStrut(12));
            controls.add(new JLabel("Select:"));
            controls.add(policies);
            controls.add(styledButton("Apply Policy", ButtonStyle.PRIMARY, e -> {
                EnergyPolicy policy = (EnergyPolicy) policies.getSelectedItem();
                if (policy != null) {
                    c.house.applyEnergyPolicy(policy);
                    c.toast("Applied " + policy.getName() + " energy policy.", ToastType.SUCCESS);
                    c.refreshAll();
                }
            }));
            controls.add(styledButton("Compare 24h (Read-Only)", ButtonStyle.SUCCESS, e -> {
                c.house.compareEnergyPolicies(Arrays.asList(
                        new ComfortPolicy(), new EcoPolicy(), new AwayPolicy()), 24.0);
                c.toast("Generated 24-hour read-only energy comparison.", ToastType.INFO);
                c.refreshAll();
            }));
            topCard.add(controls, BorderLayout.CENTER);
            add(topCard, BorderLayout.NORTH);

            JPanel center = new JPanel(new GridLayout(1, 2, 14, 0));
            center.setOpaque(false);

            RoundedPanel chartCard = card("Daily Consumption Comparison (kWh)");
            chartCard.add(chart, BorderLayout.CENTER);

            RoundedPanel tableCard = card("Savings Report vs. Comfort Baseline");
            tableCard.add(cleanScroll(styledTable(model)), BorderLayout.CENTER);

            center.add(chartCard);
            center.add(tableCard);
            add(center, BorderLayout.CENTER);
        }

        @Override
        public void refresh() {
            String activeName = c.house.energy().getActivePolicy().getName();
            Color col = "Eco".equals(activeName) ? SUCCESS : "Away".equals(activeName) ? WARNING : ACCENT;
            Color bg = "Eco".equals(activeName) ? SUCCESS_BG : "Away".equals(activeName) ? WARNING_BG : ACCENT_SOFT;
            activeBadge.update(activeName, col, bg);

            model.setRowCount(0);
            List<EnergyReport> list = c.house.getEnergyReports();
            for (EnergyReport r : list) {
                model.addRow(new Object[] { r.getPolicyName(),
                        String.format("%.4f", r.getTotalKwh()),
                        String.format("%.4f", r.getBaselineKwh()),
                        String.format("%.4f", r.getSavingsKwh()),
                        String.format("%.1f%%", r.getSavingsPercent()) });
            }
            chart.setReports(list);
        }
    }

    /** Custom Java2D bar chart for EnergyPolicy daily comparisons. */
    private static class EnergyBarChart extends JComponent {
        private List<EnergyReport> reports = new ArrayList<>();

        EnergyBarChart() {
            setPreferredSize(new Dimension(400, 280));
        }

        void setReports(List<EnergyReport> reports) {
            this.reports = reports == null ? new ArrayList<>() : new ArrayList<>(reports);
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

            int w = getWidth();
            int h = getHeight();
            g2.setColor(BG_CARD);
            g2.fillRect(0, 0, w, h);

            if (reports.isEmpty()) {
                g2.setColor(TEXT_MUTED);
                g2.setFont(FONT_BODY);
                String msg = "Click \"Compare 24h\" to render chart";
                FontMetrics fm = g2.getFontMetrics();
                g2.drawString(msg, (w - fm.stringWidth(msg)) / 2, h / 2);
                g2.dispose();
                return;
            }

            int left = 52;
            int right = 24;
            int top = 36;
            int bottom = 52;
            int plotW = Math.max(40, w - left - right);
            int plotH = Math.max(40, h - top - bottom);

            double maxVal = 0.001;
            for (EnergyReport r : reports) {
                maxVal = Math.max(maxVal, Math.max(r.getTotalKwh(), r.getBaselineKwh()));
            }
            maxVal *= 1.15;

            // Grid lines & Y axis
            g2.setFont(FONT_SMALL);
            for (int i = 0; i <= 4; i++) {
                int y = top + (int) (plotH * (1.0 - i / 4.0));
                g2.setColor(BORDER);
                g2.drawLine(left, y, left + plotW, y);
                g2.setColor(TEXT_MUTED);
                String tick = String.format("%.2f", maxVal * i / 4.0);
                g2.drawString(tick, left - g2.getFontMetrics().stringWidth(tick) - 6, y + 4);
            }

            // Bars
            int n = reports.size();
            int slotW = plotW / n;
            int barW = Math.min(72, (int) (slotW * 0.56));
            Color[] colors = { ACCENT, SUCCESS, WARNING };

            for (int i = 0; i < n; i++) {
                EnergyReport r = reports.get(i);
                int cx = left + slotW * i + slotW / 2;
                int bh = (int) Math.max(4, (r.getTotalKwh() / maxVal) * plotH);
                int bx = cx - barW / 2;
                int by = top + plotH - bh;

                Color col = "Comfort".equals(r.getPolicyName()) ? colors[0]
                        : "Eco".equals(r.getPolicyName()) ? colors[1] : colors[2];
                g2.setColor(col);
                g2.fill(new RoundRectangle2D.Double(bx, by, barW, bh, 8, 8));

                // Value label above bar
                g2.setFont(FONT_SMALL_BOLD);
                g2.setColor(TEXT_PRIMARY);
                String valTxt = String.format("%.3f kWh", r.getTotalKwh());
                FontMetrics fm = g2.getFontMetrics();
                g2.drawString(valTxt, cx - fm.stringWidth(valTxt) / 2, by - 6);

                // Policy label + savings %
                g2.setFont(FONT_BODY_BOLD);
                String name = r.getPolicyName();
                g2.drawString(name, cx - g2.getFontMetrics().stringWidth(name) / 2, top + plotH + 18);

                g2.setFont(FONT_SMALL);
                g2.setColor(r.getSavingsPercent() > 0 ? SUCCESS : TEXT_MUTED);
                String save = r.getSavingsPercent() > 0
                        ? String.format("Save %.1f%%", r.getSavingsPercent())
                        : "Baseline";
                g2.drawString(save, cx - g2.getFontMetrics().stringWidth(save) / 2, top + plotH + 34);
            }
            g2.dispose();
        }
    }

    // -------------------------------------------------------------------------
    // 6. HOUSEHOLD PANEL
    // -------------------------------------------------------------------------
    private static class HouseholdPanel extends JPanel implements Refreshable {
        private final Context c;

        // Members & access
        private final DefaultTableModel model = tableModel("Name", "Email", "Role");
        private final JTextField name = textField(12);
        private final JTextField email = textField(15);
        private final JPasswordField password = new JPasswordField(10);
        private final JComboBox<HouseholdDirectory.Role> newRole = new JComboBox<>(
                new HouseholdDirectory.Role[] { HouseholdDirectory.Role.Member, HouseholdDirectory.Role.Guest });
        private final JComboBox<HouseholdDirectory.Role> changeRoleBox = new JComboBox<>(
                new HouseholdDirectory.Role[] { HouseholdDirectory.Role.Member, HouseholdDirectory.Role.Guest });
        private final JComboBox<String> memberCombo;
        private final JComboBox<String> guestCombo;
        private final JComboBox<String> roomCombo;
        private final JComboBox<String> deviceCombo;

        // Houses & structure
        private final DefaultTableModel housesModel = tableModel("Address", "Your Role", "Floors",
                "Rooms", "Devices", "Members", "Status");
        private final JTable housesTable;
        private final JTextField addressField = textField(18);
        private final JComboBox<String> floorCombo;
        private final JTextField roomNameField = textField(9);
        private List<House> shownHomes = new ArrayList<>();

        HouseholdPanel(Context context) {
            c = context;
            memberCombo = idCombo(id -> userName(c, id));
            guestCombo = idCombo(id -> userName(c, id));
            roomCombo = idCombo(id -> roomName(c, id));
            deviceCombo = idCombo(id -> deviceName(c, id));
            floorCombo = idCombo(id -> floorName(c, id));
            floorCombo.setPreferredSize(new Dimension(90, 30));
            password.setFont(FONT_BODY);
            housesTable = styledTable(housesModel);

            setLayout(new BorderLayout());
            setBackground(BG_APP);
            setBorder(new EmptyBorder(18, 22, 18, 22));

            JTabbedPane tabs = new JTabbedPane();
            tabs.setFont(FONT_BODY_BOLD);
            tabs.addTab("Members & Access", buildMembersTab());
            tabs.addTab("Houses & Structure", buildHousesTab());
            add(tabs, BorderLayout.CENTER);
        }

        private JPanel newTab() {
            JPanel tab = new JPanel(new BorderLayout(0, 14));
            tab.setBackground(BG_APP);
            tab.setBorder(new EmptyBorder(12, 0, 0, 0));
            return tab;
        }

        private JPanel buildMembersTab() {
            JPanel tab = newTab();

            RoundedPanel membersCard = card("Household Members");
            JTable table = styledTable(model);
            table.getColumnModel().getColumn(2).setCellRenderer(roleRenderer());
            membersCard.add(cleanScroll(table), BorderLayout.CENTER);
            tab.add(membersCard, BorderLayout.CENTER);

            JPanel bottom = new JPanel(new GridLayout(1, 2, 14, 0));
            bottom.setOpaque(false);

            RoundedPanel addCard = card("Add Member / Change Role");
            JPanel aForm = formPanel();
            addFormRow(aForm, 0, "Name / Email:", row(name, email));
            addFormRow(aForm, 1, "Pass / Role:", row(password, newRole,
                    styledButton("Add Member", ButtonStyle.PRIMARY, e -> addMember())));
            addFormRow(aForm, 2, "Change Role:", row(memberCombo, changeRoleBox,
                    styledButton("Update Role", ButtonStyle.SECONDARY, e -> changeRole())));
            addCard.add(aForm, BorderLayout.CENTER);

            RoundedPanel grantCard = card("Guest Access Grants (UUID Scoped)");
            JPanel gForm = formPanel();
            addFormRow(gForm, 0, "Guest:", guestCombo);
            addFormRow(gForm, 1, "Room:", row(roomCombo,
                    styledButton("Grant", ButtonStyle.SUCCESS, e -> grantRoom(true)),
                    styledButton("Revoke", ButtonStyle.DANGER, e -> grantRoom(false))));
            addFormRow(gForm, 2, "Device:", row(deviceCombo,
                    styledButton("Grant", ButtonStyle.SUCCESS, e -> grantDevice(true)),
                    styledButton("Revoke", ButtonStyle.DANGER, e -> grantDevice(false))));
            grantCard.add(gForm, BorderLayout.CENTER);

            bottom.add(addCard);
            bottom.add(grantCard);
            tab.add(bottom, BorderLayout.SOUTH);
            return tab;
        }

        private JPanel buildHousesTab() {
            JPanel tab = newTab();

            RoundedPanel listCard = card("My Houses");
            housesTable.getColumnModel().getColumn(1).setCellRenderer(roleRenderer());
            JPanel listActions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 0));
            listActions.setOpaque(false);
            listActions.add(styledButton("Open Selected House", ButtonStyle.PRIMARY, e -> openSelectedHouse()));
            listCard.add(cleanScroll(housesTable), BorderLayout.CENTER);
            listCard.add(listActions, BorderLayout.SOUTH);
            tab.add(listCard, BorderLayout.CENTER);

            JPanel bottom = new JPanel(new GridLayout(1, 2, 14, 0));
            bottom.setOpaque(false);

            RoundedPanel addHouseCard = card("Add House");
            JPanel hForm = formPanel();
            addFormRow(hForm, 0, "Address:", addressField);
            addFormRow(hForm, 1, "", row(styledButton("Create House", ButtonStyle.PRIMARY, e -> createHouse())));
            JLabel hint = new JLabel("You become the Owner. Starts with Floor 0 and a Living Room.");
            hint.setFont(FONT_SMALL);
            hint.setForeground(TEXT_MUTED);
            addHouseCard.add(hForm, BorderLayout.CENTER);
            addHouseCard.add(hint, BorderLayout.SOUTH);

            RoundedPanel structCard = card("Floors & Rooms (active house)");
            JPanel sForm = formPanel();
            addFormRow(sForm, 0, "New floor:", row(styledButton("Add Floor", ButtonStyle.PRIMARY, e -> addFloor())));
            addFormRow(sForm, 1, "New room:", row(floorCombo, roomNameField,
                    styledButton("Add Room", ButtonStyle.PRIMARY, e -> addRoom())));
            structCard.add(sForm, BorderLayout.CENTER);

            bottom.add(addHouseCard);
            bottom.add(structCard);
            tab.add(bottom, BorderLayout.SOUTH);
            return tab;
        }

        // ---- houses ----
        private void openSelectedHouse() {
            int row = housesTable.getSelectedRow();
            if (row < 0 || row >= shownHomes.size()) {
                c.toast("Select a house row first.", ToastType.WARNING);
                return;
            }
            House target = shownHomes.get(row);
            c.switchHouse(target);
            c.toast("Switched to " + target.getAddress() + ".", ToastType.INFO);
            c.refreshAll();
        }

        private void createHouse() {
            try {
                String address = addressField.getText().trim();
                if (address.isEmpty()) {
                    throw new IllegalArgumentException("Address is required");
                }
                for (House existing : c.homes()) {
                    if (existing.getAddress().equalsIgnoreCase(address)) {
                        throw new IllegalArgumentException("You already have a house at this address");
                    }
                }
                House home = c.activeUser.createHome(address);
                Floor ground = new Floor(0);
                ground.addRoom(new Room("Living Room"));
                home.addFloor(ground);
                addressField.setText("");
                c.switchHouse(home);
                c.toast("Created house \"" + address + "\" and switched to it.", ToastType.SUCCESS);
            } catch (RuntimeException ex) {
                c.toast("Add house error: " + ex.getMessage(), ToastType.ERROR);
            }
            c.refreshAll();
        }

        private void addFloor() {
            int next = 0;
            for (Floor f : c.house.getFloors()) {
                next = Math.max(next, f.getFloor_order() + 1);
            }
            boolean ok = c.house.addFloor(c.userId(), new Floor(next));
            c.toast(ok ? "Added Floor " + next + "." : "Add floor denied (Guests cannot change the structure).",
                    ok ? ToastType.SUCCESS : ToastType.ERROR);
            c.refreshAll();
        }

        private void addRoom() {
            try {
                String floorId = selected(floorCombo);
                if (floorId == null) {
                    throw new IllegalArgumentException("Add a floor first");
                }
                Room room = new Room(roomNameField.getText().trim());
                boolean ok = c.house.addRoom(c.userId(), floorId, room);
                c.toast(ok ? "Added room \"" + room.getRoom_name() + "\" to " + floorName(c, floorId) + "."
                        : "Add room denied (Guests cannot change the structure).",
                        ok ? ToastType.SUCCESS : ToastType.ERROR);
                if (ok) {
                    roomNameField.setText("");
                }
            } catch (RuntimeException ex) {
                c.toast("Add room error: " + ex.getMessage(), ToastType.ERROR);
            }
            c.refreshAll();
        }

        // ---- members ----
        private void addMember() {
            try {
                // Reuse an existing account for this email so the same person
                // sees the house when they sign in; otherwise create a new one.
                User existing = c.store == null ? null : c.store.findByEmail(email.getText());
                User user = existing != null ? existing
                        : new User(name.getText().trim(), email.getText().trim(),
                                new String(password.getPassword()));
                boolean ok = c.house.addMember(user, (HouseholdDirectory.Role) newRole.getSelectedItem());
                if (ok) {
                    if (c.store != null) {
                        c.store.add(user);
                    }
                    name.setText("");
                    email.setText("");
                    password.setText("");
                    c.toast("Added member \"" + user.getUser_name() + "\".", ToastType.SUCCESS);
                } else {
                    c.toast("Member could not be added (duplicate or invalid role).", ToastType.WARNING);
                }
            } catch (RuntimeException ex) {
                c.toast("Add member error: " + ex.getMessage(), ToastType.ERROR);
            }
            c.refreshAll();
        }

        private void changeRole() {
            String targetId = selected(memberCombo);
            HouseholdDirectory.Role role = (HouseholdDirectory.Role) changeRoleBox.getSelectedItem();
            boolean ok = c.house.changeRole(c.userId(), targetId, role);
            c.toast(ok ? "Updated " + userName(c, targetId) + " to " + role + "."
                    : "Role change denied (only Owner can change non-Owner roles).",
                    ok ? ToastType.SUCCESS : ToastType.ERROR);
            c.refreshAll();
        }

        private void grantRoom(boolean grant) {
            User guest = c.house.findMemberById(selected(guestCombo));
            boolean ok = guest != null && (grant ? c.house.grantGuestRoom(guest, selected(roomCombo))
                    : c.house.revokeGuestRoom(guest, selected(roomCombo)));
            c.toast(ok ? (grant ? "Granted room \"" : "Revoked room \"") + roomName(c, selected(roomCombo))
                    + "\" for " + guest.getUser_name() + "."
                    : "Grant update denied (select a Guest user).",
                    ok ? ToastType.SUCCESS : ToastType.ERROR);
            c.refreshAll();
        }

        private void grantDevice(boolean grant) {
            User guest = c.house.findMemberById(selected(guestCombo));
            boolean ok = guest != null && (grant ? c.house.grantGuestDevice(guest, selected(deviceCombo))
                    : c.house.revokeGuestDevice(guest, selected(deviceCombo)));
            c.toast(ok ? (grant ? "Granted device \"" : "Revoked device \"") + deviceName(c, selected(deviceCombo))
                    + "\" for " + guest.getUser_name() + "."
                    : "Grant update denied (select a Guest user).",
                    ok ? ToastType.SUCCESS : ToastType.ERROR);
            c.refreshAll();
        }

        @Override
        public void refresh() {
            model.setRowCount(0);
            for (User user : c.house.getMembers()) {
                model.addRow(new Object[] { user.getUser_name(), user.getEmail(),
                        c.house.getRole(user.getUser_id()) });
            }
            List<String> allIds = memberIds(c);
            fillIds(memberCombo, allIds);
            fillIds(guestCombo, allIds);
            fillIds(roomCombo, roomIds(c));
            fillIds(deviceCombo, deviceIds(c));

            housesModel.setRowCount(0);
            shownHomes = c.homes();
            for (House h : shownHomes) {
                int rooms = 0;
                for (Floor f : h.getFloors()) {
                    rooms += f.getRooms().size();
                }
                HouseholdDirectory.Role role = h.getRole(c.userId());
                housesModel.addRow(new Object[] { h.getAddress(), role == null ? "-" : role.name(),
                        h.getFloors().size(), rooms, h.getAllDevices().size(), h.getMembers().size(),
                        h.equals(c.house) ? "ACTIVE" : "" });
            }
            fillIds(floorCombo, floorIds(c));
        }
    }

    // -------------------------------------------------------------------------
    // Custom Light-Mode Swing Components
    // -------------------------------------------------------------------------
    private static class RoundedPanel extends JPanel {
        private final Color fill;
        private final Color stroke;
        private final int radius;

        RoundedPanel(Color fill, Color stroke, int radius) {
            this.fill = fill;
            this.stroke = stroke;
            this.radius = radius;
            setOpaque(false);
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(fill);
            g2.fill(new RoundRectangle2D.Double(0, 0, getWidth() - 1, getHeight() - 1, radius, radius));
            g2.setColor(stroke);
            g2.draw(new RoundRectangle2D.Double(0, 0, getWidth() - 1, getHeight() - 1, radius, radius));
            g2.dispose();
            super.paintComponent(g);
        }
    }

    private static class BadgeLabel extends JLabel {
        private Color fg;
        private Color bg;

        BadgeLabel(String text, Color fg, Color bg) {
            super(text, SwingConstants.CENTER);
            this.fg = fg;
            this.bg = bg;
            setFont(FONT_SMALL_BOLD);
            setOpaque(false);
            setBorder(new EmptyBorder(3, 9, 3, 9));
        }

        void update(String text, Color fg, Color bg) {
            setText(text);
            this.fg = fg;
            this.bg = bg;
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(bg);
            g2.fill(new RoundRectangle2D.Double(0, 0, getWidth(), getHeight(), 12, 12));
            g2.dispose();
            setForeground(fg);
            super.paintComponent(g);
        }
    }

    private static class NavButton extends JButton {
        final String pageName;
        private boolean active;
        private boolean hover;

        NavButton(String name, ActionListener listener) {
            super(name);
            this.pageName = name;
            addActionListener(listener);
            setHorizontalAlignment(SwingConstants.LEFT);
            setFont(FONT_BODY_BOLD);
            setFocusPainted(false);
            setBorderPainted(false);
            setContentAreaFilled(false);
            setOpaque(false);
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            setBorder(new EmptyBorder(10, 40, 10, 14));
            setMaximumSize(new Dimension(Integer.MAX_VALUE, 40));
            setPreferredSize(new Dimension(190, 40));
            addMouseListener(new MouseAdapter() {
                @Override
                public void mouseEntered(MouseEvent e) {
                    hover = true;
                    repaint();
                }

                @Override
                public void mouseExited(MouseEvent e) {
                    hover = false;
                    repaint();
                }
            });
        }

        void setActive(boolean active) {
            this.active = active;
            setForeground(active ? ACCENT : TEXT_SECONDARY);
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            if (active) {
                g2.setColor(ACCENT_SOFT);
                g2.fill(new RoundRectangle2D.Double(0, 0, getWidth(), getHeight(), 8, 8));
                g2.setColor(ACCENT);
                g2.fill(new RoundRectangle2D.Double(0, 8, 4, getHeight() - 16, 4, 4));
            } else if (hover) {
                g2.setColor(BG_APP);
                g2.fill(new RoundRectangle2D.Double(0, 0, getWidth(), getHeight(), 8, 8));
            }
            // Minimal custom vector icon
            g2.setColor(active ? ACCENT : TEXT_MUTED);
            g2.setStroke(new BasicStroke(1.8f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            int ix = 16;
            int iy = getHeight() / 2;
            switch (pageName) {
                case "Overview":
                    g2.drawRect(ix, iy - 6, 5, 5);
                    g2.drawRect(ix + 7, iy - 6, 5, 5);
                    g2.drawRect(ix, iy + 1, 5, 5);
                    g2.drawRect(ix + 7, iy + 1, 5, 5);
                    break;
                case "Devices":
                    g2.drawOval(ix + 1, iy - 6, 10, 10);
                    g2.drawLine(ix + 4, iy + 6, ix + 8, iy + 6);
                    break;
                case "Automation":
                    g2.drawLine(ix + 7, iy - 7, ix + 2, iy + 1);
                    g2.drawLine(ix + 2, iy + 1, ix + 6, iy + 1);
                    g2.drawLine(ix + 6, iy + 1, ix + 5, iy + 7);
                    g2.drawLine(ix + 5, iy + 7, ix + 11, iy - 1);
                    g2.drawLine(ix + 11, iy - 1, ix + 7, iy - 1);
                    break;
                case "Scenes":
                    g2.drawLine(ix + 2, iy - 6, ix + 2, iy + 6);
                    g2.drawLine(ix + 2, iy - 6, ix + 11, iy);
                    g2.drawLine(ix + 2, iy + 6, ix + 11, iy);
                    break;
                case "Alerts":
                    g2.drawLine(ix + 6, iy - 6, ix + 1, iy + 5);
                    g2.drawLine(ix + 6, iy - 6, ix + 11, iy + 5);
                    g2.drawLine(ix + 1, iy + 5, ix + 11, iy + 5);
                    g2.drawLine(ix + 6, iy - 2, ix + 6, iy + 2);
                    break;
                case "Energy":
                    g2.drawLine(ix + 2, iy + 5, ix + 2, iy + 1);
                    g2.drawLine(ix + 6, iy + 5, ix + 6, iy - 3);
                    g2.drawLine(ix + 10, iy + 5, ix + 10, iy - 6);
                    break;
                default:
                    g2.drawOval(ix + 3, iy - 6, 6, 6);
                    g2.drawArc(ix, iy + 1, 12, 8, 0, 180);
                    break;
            }
            g2.dispose();
            super.paintComponent(g);
        }
    }

    // -------------------------------------------------------------------------
    // UI Factory Helpers
    // -------------------------------------------------------------------------
    private static RoundedPanel card(String title) {
        RoundedPanel card = new RoundedPanel(BG_CARD, BORDER, 12);
        card.setLayout(new BorderLayout(0, 10));
        card.setBorder(new EmptyBorder(14, 16, 14, 16));
        if (title != null && !title.isEmpty()) {
            JLabel lbl = new JLabel(title);
            lbl.setFont(FONT_H2);
            lbl.setForeground(TEXT_PRIMARY);
            card.add(lbl, BorderLayout.NORTH);
        }
        return card;
    }

    private static JPanel kpiCard(String label, JLabel value, Color accent) {
        RoundedPanel card = new RoundedPanel(BG_CARD, BORDER, 12);
        card.setLayout(new BorderLayout(0, 4));
        card.setBorder(BorderFactory.createCompoundBorder(
                new EmptyBorder(0, 0, 0, 0),
                BorderFactory.createCompoundBorder(
                        BorderFactory.createMatteBorder(3, 0, 0, 0, accent),
                        new EmptyBorder(12, 16, 12, 16))));
        JLabel lbl = new JLabel(label.toUpperCase());
        lbl.setFont(FONT_SMALL_BOLD);
        lbl.setForeground(TEXT_MUTED);
        card.add(lbl, BorderLayout.NORTH);
        card.add(value, BorderLayout.CENTER);
        return card;
    }

    private static JLabel kpiValue(String text) {
        JLabel lbl = new JLabel(text);
        lbl.setFont(FONT_KPI);
        lbl.setForeground(TEXT_PRIMARY);
        return lbl;
    }

    private static JButton styledButton(String text, ButtonStyle style, ActionListener listener) {
        Color bg;
        Color fg;
        Color hover;
        Color border;
        switch (style) {
            case PRIMARY:
                bg = ACCENT;
                fg = Color.WHITE;
                hover = ACCENT_HOVER;
                border = ACCENT;
                break;
            case SUCCESS:
                bg = SUCCESS;
                fg = Color.WHITE;
                hover = new Color(0x04, 0x78, 0x57);
                border = SUCCESS;
                break;
            case DANGER:
                bg = DANGER;
                fg = Color.WHITE;
                hover = new Color(0xB9, 0x1C, 0x1C);
                border = DANGER;
                break;
            default:
                bg = Color.WHITE;
                fg = TEXT_PRIMARY;
                hover = BG_APP;
                border = BORDER_STRONG;
                break;
        }
        JButton btn = new JButton(text) {
            boolean hovered;
            {
                addMouseListener(new MouseAdapter() {
                    @Override
                    public void mouseEntered(MouseEvent e) {
                        hovered = true;
                        repaint();
                    }

                    @Override
                    public void mouseExited(MouseEvent e) {
                        hovered = false;
                        repaint();
                    }
                });
            }

            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(hovered ? hover : bg);
                g2.fill(new RoundRectangle2D.Double(0, 0, getWidth() - 1, getHeight() - 1, 7, 7));
                g2.setColor(border);
                g2.draw(new RoundRectangle2D.Double(0, 0, getWidth() - 1, getHeight() - 1, 7, 7));
                g2.dispose();
                super.paintComponent(g);
            }
        };
        btn.setFont(FONT_SMALL_BOLD);
        btn.setForeground(fg);
        btn.setFocusPainted(false);
        btn.setBorderPainted(false);
        btn.setContentAreaFilled(false);
        btn.setOpaque(false);
        btn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        btn.setBorder(new EmptyBorder(6, 12, 6, 12));
        btn.addActionListener(listener);
        return btn;
    }

    private static JTable styledTable(DefaultTableModel model) {
        JTable table = new JTable(model);
        table.setRowHeight(32);
        table.setFont(FONT_BODY);
        table.setForeground(TEXT_PRIMARY);
        table.setGridColor(BORDER);
        table.setShowVerticalLines(false);
        table.setSelectionBackground(ACCENT_SOFT);
        table.setSelectionForeground(TEXT_PRIMARY);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.setFillsViewportHeight(true);

        JTableHeader hdr = table.getTableHeader();
        hdr.setFont(FONT_SMALL_BOLD);
        hdr.setForeground(TEXT_SECONDARY);
        hdr.setBackground(BG_SUBTLE);
        hdr.setBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, BORDER_STRONG));
        hdr.setPreferredSize(new Dimension(0, 32));

        table.setDefaultRenderer(Object.class, new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable t, Object v, boolean sel, boolean foc, int r, int c) {
                super.getTableCellRendererComponent(t, v, sel, foc, r, c);
                setBorder(new EmptyBorder(0, 8, 0, 8));
                if (!sel) {
                    setBackground(r % 2 == 0 ? Color.WHITE : BG_SUBTLE);
                    setForeground(TEXT_PRIMARY);
                }
                return this;
            }
        });
        return table;
    }

    private static DefaultTableCellRenderer pillRenderer(Function<Object, Color[]> styleFn) {
        return new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable t, Object v, boolean sel, boolean foc, int r, int c) {
                JPanel cell = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 5));
                cell.setBackground(sel ? ACCENT_SOFT : (r % 2 == 0 ? Color.WHITE : BG_SUBTLE));
                Color[] colors = styleFn.apply(v);
                cell.add(new BadgeLabel(v == null ? "" : v.toString(), colors[0], colors[1]));
                return cell;
            }
        };
    }

    private static DefaultTableCellRenderer statusCellRenderer() {
        return pillRenderer(v -> "ON".equals(String.valueOf(v))
                ? new Color[] { SUCCESS, SUCCESS_BG }
                : new Color[] { TEXT_SECONDARY, BORDER });
    }

    private static DefaultTableCellRenderer yesNoRenderer(boolean goodWhenOnline) {
        return pillRenderer(v -> {
            String s = String.valueOf(v);
            boolean good = goodWhenOnline ? "ONLINE".equals(s) : "OK".equals(s);
            return good ? new Color[] { SUCCESS, SUCCESS_BG } : new Color[] { DANGER, DANGER_BG };
        });
    }

    private static DefaultTableCellRenderer enabledRenderer() {
        return pillRenderer(v -> "ENABLED".equals(String.valueOf(v))
                ? new Color[] { SUCCESS, SUCCESS_BG }
                : new Color[] { TEXT_SECONDARY, BORDER });
    }

    private static DefaultTableCellRenderer roleRenderer() {
        return pillRenderer(v -> {
            String s = String.valueOf(v);
            if ("Owner".equals(s)) {
                return new Color[] { ACCENT, ACCENT_SOFT };
            }
            if ("Member".equals(s)) {
                return new Color[] { SUCCESS, SUCCESS_BG };
            }
            return new Color[] { WARNING, WARNING_BG };
        });
    }

    private static JScrollPane cleanScroll(Component view) {
        JScrollPane sp = new JScrollPane(view);
        sp.setBorder(BorderFactory.createLineBorder(BORDER, 1));
        sp.getViewport().setBackground(BG_CARD);
        return sp;
    }

    private static JPanel formPanel() {
        JPanel p = new JPanel(new GridBagLayout());
        p.setOpaque(false);
        return p;
    }

    private static void addFormRow(JPanel form, int rowIdx, String label, Component comp) {
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.gridy = rowIdx;
        gbc.insets = new Insets(4, 2, 4, 6);
        gbc.anchor = GridBagConstraints.WEST;

        gbc.gridx = 0;
        gbc.weightx = 0;
        gbc.fill = GridBagConstraints.NONE;
        JLabel lbl = new JLabel(label);
        lbl.setFont(FONT_SMALL_BOLD);
        lbl.setForeground(TEXT_SECONDARY);
        form.add(lbl, gbc);

        gbc.gridx = 1;
        gbc.weightx = 1;
        gbc.fill = GridBagConstraints.HORIZONTAL;
        form.add(comp, gbc);
    }

    private static JTextField textField(int cols) {
        JTextField f = new JTextField(cols);
        f.setFont(FONT_BODY);
        return f;
    }

    private static JTextField textField(String text, int cols) {
        JTextField f = new JTextField(text, cols);
        f.setFont(FONT_BODY);
        return f;
    }

    private static JPanel row(Object... parts) {
        JPanel panel = new JPanel(new FlowLayout(FlowLayout.LEFT, 5, 0));
        panel.setOpaque(false);
        for (Object part : parts) {
            if (part instanceof String) {
                JLabel l = new JLabel((String) part);
                l.setFont(FONT_SMALL_BOLD);
                l.setForeground(TEXT_SECONDARY);
                panel.add(l);
            } else {
                panel.add((Component) part);
            }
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
        combo.setFont(FONT_BODY);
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

    // -------------------------------------------------------------------------
    // Domain Lookup Helpers
    // -------------------------------------------------------------------------
    private static String selected(JComboBox<String> combo) {
        return (String) combo.getSelectedItem();
    }

    private static String reading(SmartDevice device) {
        if (device instanceof ThermostatDevice) {
            ThermostatDevice thermostat = (ThermostatDevice) device;
            return "Target " + thermostat.getTargetTemperature()
                    + "A°C / Current " + thermostat.getCurrentTemperature() + "A°C";
        }
        if (device instanceof SensorDevice) {
            SensorDevice sensor = (SensorDevice) device;
            Double val = sensor.getCurrentReading();
            return val == null ? "N/A (" + sensor.getUnit() + ")" : val + " " + sensor.getUnit();
        }
        if (device instanceof Dimmable) {
            return ((Dimmable) device).getBrightness() + "% brightness";
        }
        return "—";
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

    private static String houseName(Context c, String id) {
        House h = c.findHome(id);
        return h == null ? id : h.getAddress();
    }

    private static List<String> houseIds(Context c) {
        ArrayList<String> ids = new ArrayList<>();
        for (House h : c.homes()) {
            ids.add(h.getHouseId());
        }
        return ids;
    }

    private static String floorName(Context c, String id) {
        for (Floor f : c.house.getFloors()) {
            if (f.getFloor_id().equals(id)) {
                return "Floor " + f.getFloor_order();
            }
        }
        return id;
    }

    private static List<String> floorIds(Context c) {
        ArrayList<String> ids = new ArrayList<>();
        for (Floor f : c.house.getFloors()) {
            ids.add(f.getFloor_id());
        }
        return ids;
    }

    private static List<String> memberIds(Context c) {
        ArrayList<String> ids = new ArrayList<>();
        for (User user : c.house.getMembers()) {
            ids.add(user.getUser_id());
        }
        return ids;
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
}