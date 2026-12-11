package org.example;

import javax.swing.*;
import javax.swing.table.*;
import java.awt.*;
import java.sql.*;
import java.util.*;
import java.util.regex.Pattern;

public class Main {
    static final Color LEAF = new Color(0x1f5a2e), LEAF2 = new Color(0x2f7d3f), LIME = new Color(0x8cc63f),
            PAPER = new Color(0xf2f6ea), RED = new Color(0xc62f2f), BLUE = new Color(0x1d6fd1), PURPLE = new Color(0x6a3fb5);

    static final String[] WATER = {"Low (কম)", "Medium (মাঝারি)", "High (বেশি)"};
    static JFrame frame;
    static final CardLayout cards = new CardLayout();
    static final JPanel root = new JPanel(cards);
    static String userName, role, loginName;
    static String FAMILY = "SansSerif";
    static JPanel homePanel;

    public static void main(String[] args) {
        try { DB.init(); }
        catch (Exception e) {
            JOptionPane.showMessageDialog(null, "Could not connect to the database. Please make sure MySQL is running.\n" + e.getMessage());
            return;
        }
        setupFont();
        SwingUtilities.invokeLater(Main::build);
    }

    // Fix Bengali text showing as boxes (□): pick a font that supports Bengali
    static void setupFont() {
        Set<String> have = new HashSet<>(Arrays.asList(GraphicsEnvironment.getLocalGraphicsEnvironment().getAvailableFontFamilyNames()));
        for (String f : new String[]{"Nirmala UI", "Vrinda", "Shonar Bangla", "Noto Sans Bengali", "Kalpurush"})
            if (have.contains(f)) { FAMILY = f; break; }
        for (Object k : Collections.list(UIManager.getDefaults().keys())) {
            if (UIManager.get(k) instanceof javax.swing.plaf.FontUIResource fr)
                UIManager.put(k, new javax.swing.plaf.FontUIResource(FAMILY, fr.getStyle(), fr.getSize()));
        }
    }

    static void build() {
        frame = new JFrame("AgroMate");
        frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        frame.setSize(1200, 660);
        frame.setLocationRelativeTo(null);
        root.add(startPanel(), "start");                 // first page: Admin / User
        root.add(loginPanel("admin"), "adminlogin");     // Admin click -> Admin Login
        root.add(loginPanel("user"), "userlogin");       // User click  -> Login + Register
        root.add(registerPanel(), "reg");
        frame.setContentPane(root);
        frame.setVisible(true);
    }

    // ---------- helpers ----------
    static JButton btn(String t, Color c) {
        JButton b = new JButton(t);
        b.setBackground(c); b.setForeground(Color.WHITE); b.setFocusPainted(false);
        b.setFont(b.getFont().deriveFont(Font.BOLD, 14f));
        b.setBorder(BorderFactory.createEmptyBorder(9, 18, 9, 18));
        b.setOpaque(true); b.setBorderPainted(false);
        return b;
    }
    static JPanel header(String title, JComponent... right) {
        JPanel h = new JPanel(new BorderLayout()); h.setBackground(LEAF);
        h.setBorder(BorderFactory.createEmptyBorder(14, 20, 14, 20));
        JLabel l = new JLabel(title); l.setForeground(Color.WHITE); l.setFont(new Font(FAMILY, Font.BOLD, 24));
        h.add(l, BorderLayout.WEST);
        JPanel r = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0)); r.setOpaque(false);
        for (JComponent c : right) r.add(c);
        h.add(r, BorderLayout.EAST);
        return h;
    }
    static void msg(String m) { JOptionPane.showMessageDialog(frame, m, "AgroMate", JOptionPane.INFORMATION_MESSAGE); }
    static JPanel formCard(JComponent... rows) {
        JPanel p = new JPanel(); p.setLayout(new BoxLayout(p, BoxLayout.Y_AXIS)); p.setBackground(Color.WHITE);
        p.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(new Color(0xd9e3cf)),
                BorderFactory.createEmptyBorder(24, 28, 24, 28)));
        for (JComponent c : rows) { c.setAlignmentX(0); p.add(c); p.add(Box.createVerticalStrut(8)); }
        return p;
    }
    static JPanel center(JComponent c) {
        JPanel p = new JPanel(new GridBagLayout()); p.setBackground(PAPER); p.add(c); return p;
    }

    // ---------- Start page: Admin / User ----------
    // yellow / sun style button (light yellow -> amber gradient, dark brown text)
    static JButton sunButton(String text) {
        JButton b = new JButton(text) {
            @Override protected void paintComponent(Graphics g0) {
                Graphics2D g = (Graphics2D) g0.create();
                Color top = getModel().isRollover() ? new Color(0xfffbe3) : new Color(0xfff6bf);
                g.setPaint(new GradientPaint(0, 0, top, 0, getHeight(), new Color(0xffe27a)));
                g.fillRect(0, 0, getWidth(), getHeight());
                g.dispose();
                super.paintComponent(g0);
            }
        };
        b.setContentAreaFilled(false); b.setOpaque(false); b.setBorderPainted(false); b.setFocusPainted(false);
        b.setForeground(new Color(0x4a2f00));
        b.setFont(b.getFont().deriveFont(Font.BOLD, 14f));
        b.setBorder(BorderFactory.createEmptyBorder(9, 18, 9, 18));
        return b;
    }

    static JPanel startPanel() {
        JPanel p = new JPanel(new BorderLayout());
        p.add(header("Agro Project  —  Smart Agriculture, Better Tomorrow"), BorderLayout.NORTH);
        JButton a = btn("Admin", LEAF2), u = sunButton("User");
        for (JButton b : new JButton[]{a, u}) { b.setFont(b.getFont().deriveFont(Font.BOLD, 20f)); b.setPreferredSize(new Dimension(320, 70)); b.setMaximumSize(new Dimension(320, 70)); }
        a.addActionListener(e -> cards.show(root, "adminlogin"));
        u.addActionListener(e -> cards.show(root, "userlogin"));
        JLabel q = new JLabel("Who are you?"); q.setFont(q.getFont().deriveFont(Font.BOLD, 18f));
        // background: farmer + agro expert merged picture (src/main/resources/images/bg_start.jpg)
        java.awt.image.BufferedImage pic = null;
        try (java.io.InputStream in = Main.class.getResourceAsStream("/images/bg_start.jpg")) {
            if (in != null) pic = javax.imageio.ImageIO.read(in);
            else {   // backup: read straight from the project folder
                java.io.File f = new java.io.File("src/main/resources/images/bg_start.jpg");
                if (f.exists()) pic = javax.imageio.ImageIO.read(f);
            }
        } catch (Exception ignored) { }
        if (pic == null) System.out.println("bg_start.jpg not found: put it in src/main/resources/images/");
        final java.awt.image.BufferedImage bgPic = pic;
        JPanel bg = new JPanel(new GridBagLayout()) {
            @Override protected void paintComponent(Graphics g0) {
                Graphics2D g = (Graphics2D) g0.create();
                int w = getWidth(), h = getHeight();
                if (bgPic == null) { g.setColor(PAPER); g.fillRect(0, 0, w, h); }
                else {
                    double sc = Math.max((double) w / bgPic.getWidth(), (double) h / bgPic.getHeight());
                    int sw = (int) Math.ceil(bgPic.getWidth() * sc), sh = (int) Math.ceil(bgPic.getHeight() * sc);
                    g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
                    g.drawImage(bgPic, (w - sw) / 2, (h - sh) / 2, sw, sh, null);
                }
                g.dispose();
            }
        };
        bg.add(formCard(q, a, u));
        p.add(bg, BorderLayout.CENTER);
        return p;
    }

    // ---------- Login (role: "admin" / "user") ----------
    static JPanel loginPanel(String r) {
        boolean admin = r.equals("admin");
        JPanel p = new JPanel(new BorderLayout());
        p.add(header(admin ? "Admin Login" : "User Login"), BorderLayout.NORTH);
        JTextField u = new JTextField(20); JPasswordField pw = new JPasswordField(20);
        JButton go = btn("Login", admin ? LEAF2 : BLUE), back = btn("Back", PURPLE);
        JPanel btns = new JPanel(new GridLayout(1, 2, 10, 0)); btns.setOpaque(false); btns.add(go); btns.add(back);
        go.addActionListener(e -> login(u, pw, r));
        pw.addActionListener(e -> login(u, pw, r));
        back.addActionListener(e -> { u.setText(""); pw.setText(""); cards.show(root, "start"); });
        if (admin) {
            p.add(center(formCard(new JLabel("Username"), u, new JLabel("Password"), pw, btns)));
        } else {
            JButton reg = new JButton("New user? Register here");
            reg.setBorderPainted(false); reg.setContentAreaFilled(false); reg.setForeground(LEAF2);
            reg.addActionListener(e -> cards.show(root, "reg"));
            p.add(center(formCard(new JLabel("Username"), u, new JLabel("Password"), pw, btns, reg)));
        }
        return p;
    }

    static void login(JTextField u, JPasswordField pw, String want) {
        String user = u.getText().trim(), pass = new String(pw.getPassword());
        if (user.isEmpty() || pass.isEmpty()) { msg("Please enter username and password"); return; }
        try (Connection c = DB.get();
             PreparedStatement ps = c.prepareStatement("SELECT full_name, role, password_hash FROM login_user WHERE username=?")) {
            ps.setString(1, user);
            ResultSet r = ps.executeQuery();
            if (!r.next() || !r.getString(3).equals(DB.hash(pass))) { msg("Incorrect username or password"); return; }
            if (!r.getString(2).equals(want)) {
                msg(want.equals("admin") ? "This is a user account. Please use User Login." : "This is an admin account. Please use Admin Login.");
                return;
            }
            userName = r.getString(1); role = want; loginName = user; boolean admin = want.equals("admin");
            pw.setText(""); u.setText("");
            if (homePanel != null) root.remove(homePanel);
            homePanel = admin ? homePanel() : new UserApp();
            root.add(homePanel, "home");
            cards.show(root, "home");
        } catch (SQLException e) { msg("Error: " + e.getMessage()); }
    }

    // ---------- Register ----------
    static JPanel registerPanel() {
        JPanel p = new JPanel(new BorderLayout());
        p.add(header("Create account"), BorderLayout.NORTH);
        JTextField n = new JTextField(20), u = new JTextField(20); JPasswordField pw = new JPasswordField(20);
        JButton ok = btn("Register", LEAF2), back = btn("Back", PURPLE);
        JPanel btns = new JPanel(new GridLayout(1, 2, 10, 0)); btns.setOpaque(false); btns.add(ok); btns.add(back);
        back.addActionListener(e -> cards.show(root, "userlogin"));
        ok.addActionListener(e -> {
            String name = n.getText().trim(), user = u.getText().trim(), pass = new String(pw.getPassword());
            if (name.isEmpty()) { msg("Please enter your name"); return; }
            if (!Pattern.matches("[A-Za-z0-9_]{3,30}", user)) { msg("Username must be 3-30 characters: letters, numbers or _"); return; }
            if (pass.length() < 6) { msg("Password must be at least 6 characters"); return; }
            try (Connection c = DB.get();
                 PreparedStatement ps = c.prepareStatement("INSERT INTO login_user (username, full_name, password_hash, role) VALUES (?,?,?, 'user')")) {
                ps.setString(1, user); ps.setString(2, name); ps.setString(3, DB.hash(pass));
                ps.executeUpdate();
                msg("Registration successful. Please log in.");
                n.setText(""); u.setText(""); pw.setText("");
                cards.show(root, "userlogin");
            } catch (SQLIntegrityConstraintViolationException x) { msg("This username already exists");
            } catch (SQLException x) { msg("Error: " + x.getMessage()); }
        });
        p.add(center(formCard(new JLabel("Full name"), n, new JLabel("Username"), u, new JLabel("Password (min 6)"), pw, btns)));
        return p;
    }

    // ---------- Home (admin / user) ----------
    static JPanel homePanel() {
        boolean admin = role.equals("admin");
        JPanel p = new JPanel(new BorderLayout());
        JButton out = btn("Logout", LEAF2); out.setBackground(LIME); out.setForeground(LEAF);
        out.addActionListener(e -> cards.show(root, "start"));
        p.add(header("Welcome, " + userName + (admin ? " (Admin)" : ""), out), BorderLayout.NORTH);

        CardLayout cl = new CardLayout(); JPanel content = new JPanel(cl);
        JPanel blank = new JPanel(new GridBagLayout()); blank.setBackground(PAPER);
        JLabel hint = new JLabel("Select an option from the left menu"); hint.setForeground(new Color(0x5d6e5f));
        blank.add(hint); content.add(blank, "blank");   // shown first: blank page

        Map<String, Refreshable> panels = new LinkedHashMap<>();
        panels.put("crops", new CropPanel(admin));
        panels.put("experts", new EditPanel("agro_helpline", "helpline_id",
                new String[]{"doctor_name", "area_name", "specialization", "phone", "office_address"},
                new String[]{"Doctor / Officer", "Area", "Specialization", "Phone", "Office address"}, false, admin));
        if (admin) panels.put("users", new EditPanel("login_user", "user_id",
                new String[]{"username", "full_name", "role"}, new String[]{"Username", "Name", "Role"}, true, true));
        panels.forEach((k, v) -> content.add((Component) v, k));

        JPanel menu = new JPanel(new GridLayout(0, 1, 0, 8)); menu.setBackground(PAPER);
        menu.setBorder(BorderFactory.createEmptyBorder(14, 14, 14, 14));
        String[][] items = admin
                ? new String[][]{{"All Crop Details", "crops"}, {"Agro Expert Information", "experts"}, {"View Users", "users"}}
                : new String[][]{{"All Crop Details", "crops"}, {"Agro Expert Information", "experts"}};
        for (String[] it : items) {
            JButton b = btn(it[0], LEAF2);
            b.addActionListener(e -> { panels.get(it[1]).refresh(); cl.show(content, it[1]); });
            menu.add(b);
        }
        JPanel west = new JPanel(new BorderLayout()); west.setBackground(PAPER); west.add(menu, BorderLayout.NORTH);
        west.setPreferredSize(new Dimension(230, 0));
        p.add(west, BorderLayout.WEST); p.add(content, BorderLayout.CENTER);
        return p;
    }

    interface Refreshable { void refresh(); }

    static void fillModel(DefaultTableModel m, String sql) {
        try (Connection c = DB.get(); Statement s = c.createStatement(); ResultSet r = s.executeQuery(sql)) {
            ResultSetMetaData md = r.getMetaData(); int n = md.getColumnCount();
            m.setRowCount(0);
            if (m.getColumnCount() == 0) for (int i = 1; i <= n; i++) m.addColumn(md.getColumnLabel(i));
            while (r.next()) { Object[] row = new Object[n]; for (int i = 0; i < n; i++) row[i] = r.getObject(i + 1); m.addRow(row); }
        } catch (SQLException e) { msg("Error: " + e.getMessage()); }
    }
    static JTable table(DefaultTableModel m) {
        JTable t = new JTable(m); t.setRowHeight(28); t.setAutoCreateRowSorter(true);
        t.setFillsViewportHeight(true); t.setSelectionBackground(LIME);
        t.getTableHeader().setBackground(LEAF); t.getTableHeader().setForeground(Color.WHITE);
        t.getTableHeader().setFont(t.getFont().deriveFont(Font.BOLD));
        return t;
    }
    static DefaultTableModel readOnlyModel() {
        return new DefaultTableModel() { public boolean isCellEditable(int r, int c) { return false; } };
    }

    // generic table + Update button (admin only): used for Agro Experts and Users
    static class EditPanel extends JPanel implements Refreshable {
        final DefaultTableModel m = readOnlyModel(); final JTable t = table(m);
        final String sql, tbl, key; final String[] cols, labels; final boolean users;

        EditPanel(String tbl, String key, String[] cols, String[] labels, boolean users, boolean canEdit) {
            super(new BorderLayout());
            this.tbl = tbl; this.key = key; this.cols = cols; this.labels = labels; this.users = users;
            sql = "SELECT " + key + ", " + String.join(", ", cols) + " FROM " + tbl + " ORDER BY " + key;
            add(new JScrollPane(t), BorderLayout.CENTER);
            refresh();
            t.getColumnModel().getColumn(0).setHeaderValue("ID");
            for (int i = 0; i < labels.length; i++) t.getColumnModel().getColumn(i + 1).setHeaderValue(labels[i]);
            t.getColumnModel().getColumn(0).setMaxWidth(70);
            if (canEdit) {
                JButton up = btn("Update", BLUE);
                JPanel bot = new JPanel(new FlowLayout(FlowLayout.CENTER, 12, 8)); bot.setBackground(PAPER);
                if (!users) {   // admin cannot add users here; the other table gets an Add Officer button
                    JButton addBtn = btn("Add Officer", LEAF2);
                    addBtn.addActionListener(e -> addNew());
                    bot.add(addBtn);
                }
                bot.add(up); add(bot, BorderLayout.SOUTH);
                up.addActionListener(e -> edit());
            }
        }
        public void refresh() { fillModel(m, sql); }

        // add a new officer / doctor (all fields required)
        void addNew() {
            JDialog d = new JDialog(frame, "Add Officer", true);
            JPanel g = new JPanel(new GridLayout(0, 2, 10, 8)); g.setBorder(BorderFactory.createEmptyBorder(16, 16, 8, 16));
            JTextField[] f = new JTextField[cols.length];
            for (int i = 0; i < cols.length; i++) { f[i] = new JTextField(28); g.add(new JLabel(labels[i])); g.add(f[i]); }
            JButton save = btn("Add", LEAF2), cancel = btn("Cancel", PURPLE);
            JPanel bot = new JPanel(); bot.add(save); bot.add(cancel);
            cancel.addActionListener(e -> d.dispose());
            save.addActionListener(e -> {
                for (int i = 0; i < cols.length; i++)
                    if (f[i].getText().trim().isEmpty()) { msg(labels[i] + " cannot be empty"); return; }
                try (Connection c = DB.get()) {
                    int id = CropPanel.nextId(c, tbl, key);
                    StringBuilder names = new StringBuilder(), marks = new StringBuilder("?");
                    for (String col : cols) { names.append(", ").append(col); marks.append(",?"); }
                    try (PreparedStatement ps = c.prepareStatement("INSERT INTO " + tbl + " (" + key + names + ") VALUES (" + marks + ")")) {
                        ps.setInt(1, id);
                        for (int i = 0; i < cols.length; i++) ps.setString(i + 2, f[i].getText().trim());
                        ps.executeUpdate();
                    }
                    d.dispose(); refresh(); msg("New officer added (ID " + id + ")");
                } catch (SQLException x) { msg("Could not add: " + x.getMessage()); }
            });
            d.add(g, BorderLayout.CENTER); d.add(bot, BorderLayout.SOUTH);
            d.pack(); d.setLocationRelativeTo(frame); d.setVisible(true);
        }

        void edit() {
            int vr = t.getSelectedRow();
            if (vr < 0) { msg("Please select a row in the table first"); return; }
            int row = t.convertRowIndexToModel(vr);
            Object id = m.getValueAt(row, 0);
            JDialog d = new JDialog(frame, "Update", true);
            JPanel g = new JPanel(new GridLayout(0, 2, 10, 8)); g.setBorder(BorderFactory.createEmptyBorder(16, 16, 8, 16));
            JComponent[] f = new JComponent[cols.length];
            for (int i = 0; i < cols.length; i++) {
                Object v = m.getValueAt(row, i + 1);
                if (cols[i].equals("role")) { JComboBox<String> c = new JComboBox<>(new String[]{"user", "admin"}); c.setSelectedItem(v); f[i] = c; }
                else f[i] = new JTextField(String.valueOf(v), 24);
                g.add(new JLabel(labels[i])); g.add(f[i]);
            }
            JPasswordField pw = new JPasswordField(24);
            if (users) { g.add(new JLabel("New password (leave blank to keep current)")); g.add(pw); }
            JButton save = btn("Save changes", BLUE), cancel = btn("Cancel", PURPLE);
            JPanel bot = new JPanel(); bot.add(save); bot.add(cancel);
            cancel.addActionListener(e -> d.dispose());
            save.addActionListener(e -> {
                String[] val = new String[cols.length];
                for (int i = 0; i < cols.length; i++) {
                    val[i] = f[i] instanceof JComboBox<?> c ? String.valueOf(c.getSelectedItem()) : ((JTextField) f[i]).getText().trim();
                    if (val[i].isEmpty()) { msg(labels[i] + " cannot be empty"); return; }
                }
                String newPass = new String(pw.getPassword());
                if (users) {
                    if (!Pattern.matches("[A-Za-z0-9_]{3,30}", val[0])) { msg("Username must be 3-30 characters: letters, numbers or _"); return; }
                    if (!newPass.isEmpty() && newPass.length() < 6) { msg("Password must be at least 6 characters"); return; }
                    if (String.valueOf(m.getValueAt(row, 1)).equals(loginName) && !val[2].equals("admin")) { msg("You cannot change your own admin role"); return; }
                }
                StringBuilder set = new StringBuilder();
                for (String c : cols) set.append(set.length() > 0 ? ", " : "").append(c).append("=?");
                if (!newPass.isEmpty()) set.append(", password_hash=?");
                try (Connection c = DB.get(); PreparedStatement ps = c.prepareStatement("UPDATE " + tbl + " SET " + set + " WHERE " + key + "=?")) {
                    int n = 1;
                    for (String v : val) ps.setString(n++, v);
                    if (!newPass.isEmpty()) ps.setString(n++, DB.hash(newPass));
                    ps.setObject(n, id);
                    ps.executeUpdate();
                    d.dispose(); refresh();
                } catch (SQLIntegrityConstraintViolationException x) { msg("This username already exists");
                } catch (SQLException x) { msg("Could not update: " + x.getMessage()); }
            });
            d.add(g, BorderLayout.CENTER); d.add(bot, BorderLayout.SOUTH);
            d.pack(); d.setLocationRelativeTo(frame); d.setVisible(true);
        }
    }

    // ---------- Crops (admin: update/delete) ----------
    static class CropPanel extends JPanel implements Refreshable {
        final DefaultTableModel m = readOnlyModel(); final JTable t = table(m);
        static final String SQL = "SELECT p.plan_id, p.crop_id, c.crop_name, c.description, s.season_name AS season, p.soil_type, " +
                "p.water_requirement, p.crop_duration_days AS days, p.disease_name, p.medicine_name, p.seed_cost, p.fertilizer_cost, " +
                "p.water_cost, p.manpower_cost, p.medicine_cost, p.expected_selling_price AS selling_price " +
                "FROM crop_season_plan p JOIN crop c ON c.crop_id=p.crop_id JOIN season s ON s.season_id=p.season_id ORDER BY p.plan_id";

        CropPanel(boolean admin) {
            super(new BorderLayout());
            JTextField search = new JTextField(22);
            JPanel top = new JPanel(new FlowLayout(FlowLayout.LEFT)); top.setBackground(PAPER);
            top.add(new JLabel("Search:")); top.add(search);
            add(top, BorderLayout.NORTH);
            add(new JScrollPane(t), BorderLayout.CENTER);
            refresh();
            t.removeColumn(t.getColumn("crop_id")); t.removeColumn(t.getColumn("description"));
            TableRowSorter<DefaultTableModel> sorter = new TableRowSorter<>(m);
            t.setRowSorter(sorter);
            search.getDocument().addDocumentListener(new javax.swing.event.DocumentListener() {
                void f() { sorter.setRowFilter(RowFilter.regexFilter("(?i)" + Pattern.quote(search.getText()))); }
                public void insertUpdate(javax.swing.event.DocumentEvent e) { f(); }
                public void removeUpdate(javax.swing.event.DocumentEvent e) { f(); }
                public void changedUpdate(javax.swing.event.DocumentEvent e) { f(); }
            });
            if (admin) {
                JButton addBtn = btn("Add Crop", LEAF2), up = btn("Update", BLUE), del = btn("Delete", RED);
                JPanel bot = new JPanel(new FlowLayout(FlowLayout.CENTER, 12, 8)); bot.setBackground(PAPER);
                bot.add(addBtn); bot.add(up); bot.add(del); add(bot, BorderLayout.SOUTH);
                addBtn.addActionListener(e -> addDialog());
                up.addActionListener(e -> { int r = sel(); if (r >= 0) editDialog(r); });
                del.addActionListener(e -> { int r = sel(); if (r >= 0) delete(r); });
            }
        }
        public void refresh() { fillModel(m, SQL); }
        int sel() {
            int r = t.getSelectedRow();
            if (r < 0) { msg("Please select a row in the table first"); return -1; }
            return t.convertRowIndexToModel(r);
        }
        Object val(int row, String col) { return m.getValueAt(row, m.findColumn(col)); }

        void delete(int row) {
            int planId = ((Number) val(row, "plan_id")).intValue();
            if (JOptionPane.showConfirmDialog(frame, "\"" + val(row, "crop_name") + " — " + val(row, "season") +
                    "\" — delete this record? This cannot be undone.", "Delete", JOptionPane.YES_NO_OPTION) != JOptionPane.YES_OPTION) return;
            try (Connection c = DB.get()) {
                c.setAutoCommit(false);
                try (PreparedStatement a = c.prepareStatement("DELETE FROM farmer_crop_view WHERE plan_id=?");
                     PreparedStatement b = c.prepareStatement("DELETE FROM crop_season_plan WHERE plan_id=?")) {
                    a.setInt(1, planId); a.executeUpdate();
                    b.setInt(1, planId); b.executeUpdate();
                    c.commit();
                } catch (SQLException x) { c.rollback(); throw x; }
                refresh();
            } catch (SQLException e) { msg("Could not delete: " + e.getMessage()); }
        }

        static int nextId(Connection c, String table, String col) throws SQLException {
            try (Statement st = c.createStatement(); ResultSet r = st.executeQuery("SELECT COALESCE(MAX(" + col + "),0)+1 FROM " + table)) {
                r.next(); return r.getInt(1);
            }
        }

        // add a new crop (or a new season plan for an existing crop)
        void addDialog() {
            java.util.List<Map<String, Object>> seasons = UserApp.query("SELECT season_id, season_name FROM season ORDER BY season_id");
            java.util.List<Map<String, Object>> officers = UserApp.query("SELECT officer_id, officer_name FROM agriculture_office ORDER BY officer_id");
            JDialog d = new JDialog(frame, "Add Crop", true);
            JPanel g = new JPanel(new GridLayout(0, 2, 10, 8)); g.setBorder(BorderFactory.createEmptyBorder(16, 16, 8, 16));
            JTextField name = new JTextField(26), desc = new JTextField(26), soil = new JTextField(26), days = new JTextField(26),
                    disease = new JTextField(26), medicine = new JTextField(26);
            String[] ml = {"Seed cost", "Fertilizer cost", "Water cost", "Manpower cost", "Medicine cost", "Expected selling price"};
            JTextField[] money = new JTextField[ml.length];
            JComboBox<String> season = new JComboBox<>(), water = new JComboBox<>(WATER), officer = new JComboBox<>();
            water.setSelectedItem("Medium (মাঝারি)");
            for (Map<String, Object> s : seasons) season.addItem(UserApp.str(s.get("season_name")));
            officer.addItem("(No officer)");
            for (Map<String, Object> o : officers) officer.addItem(UserApp.str(o.get("officer_name")));
            g.add(new JLabel("Crop name")); g.add(name);
            g.add(new JLabel("Description / Storage")); g.add(desc);
            g.add(new JLabel("Season")); g.add(season);
            g.add(new JLabel("Soil type")); g.add(soil);
            g.add(new JLabel("Water requirement")); g.add(water);
            g.add(new JLabel("Crop duration (days)")); g.add(days);
            g.add(new JLabel("Disease")); g.add(disease);
            g.add(new JLabel("Medicine")); g.add(medicine);
            for (int i = 0; i < ml.length; i++) { money[i] = new JTextField("0", 26); g.add(new JLabel(ml[i])); g.add(money[i]); }
            g.add(new JLabel("Agro officer")); g.add(officer);
            JButton save = btn("Add Crop", LEAF2), cancel = btn("Cancel", PURPLE);
            JPanel bot = new JPanel(); bot.add(save); bot.add(cancel);
            cancel.addActionListener(e -> d.dispose());
            save.addActionListener(e -> {
                String nm = name.getText().trim();
                if (nm.isEmpty() || soil.getText().trim().isEmpty()) { msg("Please enter crop name and soil type"); return; }
                if (seasons.isEmpty()) { msg("Season table is empty"); return; }
                int dur; double[] cost = new double[ml.length];
                try {
                    dur = Integer.parseInt(days.getText().trim()); if (dur <= 0) throw new NumberFormatException();
                    for (int i = 0; i < cost.length; i++) { cost[i] = Double.parseDouble(money[i].getText().trim()); if (cost[i] < 0) throw new NumberFormatException(); }
                } catch (NumberFormatException x) { msg("Enter positive numbers only in the duration and cost fields"); return; }
                int seasonId = ((Number) seasons.get(season.getSelectedIndex()).get("season_id")).intValue();
                Object officerId = officer.getSelectedIndex() > 0 ? officers.get(officer.getSelectedIndex() - 1).get("officer_id") : null;
                try (Connection c = DB.get()) {
                    c.setAutoCommit(false);
                    try {
                        int cropId = 0;
                        try (PreparedStatement q = c.prepareStatement("SELECT crop_id FROM crop WHERE LOWER(crop_name)=LOWER(?)")) {
                            q.setString(1, nm); ResultSet r = q.executeQuery(); if (r.next()) cropId = r.getInt(1);
                        }
                        if (cropId == 0) {      // new crop
                            if (desc.getText().trim().isEmpty()) { msg("Please enter the description / storage for the new crop"); return; }
                            cropId = nextId(c, "crop", "crop_id");
                            try (PreparedStatement a = c.prepareStatement("INSERT INTO crop (crop_id, crop_name, description) VALUES (?,?,?)")) {
                                a.setInt(1, cropId); a.setString(2, nm); a.setString(3, desc.getText().trim()); a.executeUpdate();
                            }
                        } else {                // existing crop, new season
                            try (PreparedStatement q = c.prepareStatement("SELECT 1 FROM crop_season_plan WHERE crop_id=? AND season_id=?")) {
                                q.setInt(1, cropId); q.setInt(2, seasonId);
                                if (q.executeQuery().next()) { msg("This crop already exists for this season. Use Update instead."); return; }
                            }
                        }
                        int planId = nextId(c, "crop_season_plan", "plan_id");
                        try (PreparedStatement b = c.prepareStatement("INSERT INTO crop_season_plan (plan_id, crop_id, season_id, officer_id, soil_type, " +
                                "water_requirement, crop_duration_days, disease_name, medicine_name, seed_cost, fertilizer_cost, water_cost, manpower_cost, " +
                                "medicine_cost, expected_selling_price) VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?,?,?)")) {
                            b.setInt(1, planId); b.setInt(2, cropId); b.setInt(3, seasonId);
                            if (officerId == null) b.setNull(4, Types.INTEGER); else b.setObject(4, officerId);
                            b.setString(5, soil.getText().trim()); b.setString(6, (String) water.getSelectedItem()); b.setInt(7, dur);
                            b.setString(8, disease.getText().trim()); b.setString(9, medicine.getText().trim());
                            for (int i = 0; i < cost.length; i++) b.setDouble(10 + i, cost[i]);
                            b.executeUpdate();
                        }
                        c.commit();
                        d.dispose(); refresh();
                        msg("Crop added (Crop ID " + cropId + ", Plan ID " + planId + ")");
                    } catch (SQLException x) { c.rollback(); throw x; }
                } catch (SQLException x) { msg("Could not add: " + x.getMessage()); }
            });
            d.add(new JScrollPane(g), BorderLayout.CENTER); d.add(bot, BorderLayout.SOUTH);
            d.pack(); d.setLocationRelativeTo(frame); d.setVisible(true);
        }

        void editDialog(int row) {
            String[] keys = {"crop_name", "description", "soil_type", "days", "disease_name", "medicine_name",
                    "seed_cost", "fertilizer_cost", "water_cost", "manpower_cost", "medicine_cost", "selling_price"};
            String[] labels = {"Crop name", "Description", "Soil type", "Duration (days)", "Disease", "Medicine",
                    "Seed cost", "Fertilizer cost", "Water cost", "Manpower cost", "Medicine cost", "Expected selling price"};
            JDialog d = new JDialog(frame, "Update Crop Details", true);
            JPanel g = new JPanel(new GridLayout(0, 2, 10, 8)); g.setBorder(BorderFactory.createEmptyBorder(16, 16, 8, 16));
            JTextField[] f = new JTextField[keys.length];
            JComboBox<String> water = new JComboBox<>(WATER);
            String curWater = String.valueOf(val(row, "water_requirement"));
            if (((DefaultComboBoxModel<String>) water.getModel()).getIndexOf(curWater) < 0) water.addItem(curWater);
            water.setSelectedItem(curWater);
            for (int i = 0; i < keys.length; i++) {
                f[i] = new JTextField(String.valueOf(val(row, keys[i])), 22);
                g.add(new JLabel(labels[i])); g.add(f[i]);
                if (i == 2) { g.add(new JLabel("Water requirement")); g.add(water); }
            }
            JButton save = btn("Save changes", BLUE), cancel = btn("Cancel", PURPLE);
            JPanel bot = new JPanel(); bot.add(save); bot.add(cancel);
            cancel.addActionListener(e -> d.dispose());
            save.addActionListener(e -> {
                try (Connection c = DB.get()) {
                    c.setAutoCommit(false);
                    try (PreparedStatement a = c.prepareStatement("UPDATE crop SET crop_name=?, description=? WHERE crop_id=?");
                         PreparedStatement b = c.prepareStatement("UPDATE crop_season_plan SET soil_type=?, water_requirement=?, crop_duration_days=?, " +
                                 "disease_name=?, medicine_name=?, seed_cost=?, fertilizer_cost=?, water_cost=?, manpower_cost=?, medicine_cost=?, " +
                                 "expected_selling_price=? WHERE plan_id=?")) {
                        a.setString(1, f[0].getText().trim()); a.setString(2, f[1].getText().trim());
                        a.setInt(3, ((Number) val(row, "crop_id")).intValue()); a.executeUpdate();
                        b.setString(1, f[2].getText().trim()); b.setString(2, (String) water.getSelectedItem());
                        b.setInt(3, Integer.parseInt(f[3].getText().trim()));
                        b.setString(4, f[4].getText().trim()); b.setString(5, f[5].getText().trim());
                        for (int i = 6; i <= 11; i++) b.setDouble(i, Double.parseDouble(f[i].getText().trim()));
                        b.setInt(12, ((Number) val(row, "plan_id")).intValue()); b.executeUpdate();
                        c.commit();
                    } catch (SQLException x) { c.rollback(); throw x; }
                    d.dispose(); refresh();
                } catch (NumberFormatException x) { msg("Enter numbers only in the duration and cost fields");
                } catch (SQLException x) { msg("Could not update: " + x.getMessage()); }
            });
            d.add(g, BorderLayout.CENTER); d.add(bot, BorderLayout.SOUTH);
            d.pack(); d.setLocationRelativeTo(frame); d.setVisible(true);
        }
    }
}