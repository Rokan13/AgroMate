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

    static JFrame frame;
    static final CardLayout cards = new CardLayout();
    static final JPanel root = new JPanel(cards);
    static String userName, role, loginName;
    static String FAMILY = "SansSerif";
    static JPanel homePanel;

    public static void main(String[] args) {
        try { DB.init(); }
        catch (Exception e) {
            JOptionPane.showMessageDialog(null, "Database connect hoy nai. MySQL start ache kina dekhun.\n" + e.getMessage());
            return;
        }
        setupFont();
        SwingUtilities.invokeLater(Main::build);
    }

    // Bangla text-er box (□) problem fix: Bangla support kora font select kore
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
        root.add(loginPanel(), "login");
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

    // ---------- Login ----------
    static JPanel loginPanel() {
        JPanel p = new JPanel(new BorderLayout());
        p.add(header("Agro Project  —  Smart Agriculture, Better Tomorrow"), BorderLayout.NORTH);
        JTextField u = new JTextField(20); JPasswordField pw = new JPasswordField(20);
        JButton a = btn("Admin Login", LEAF2), us = btn("User Login", BLUE);
        JButton reg = new JButton("Notun user? Register korun");
        reg.setBorderPainted(false); reg.setContentAreaFilled(false); reg.setForeground(LEAF2);
        JPanel btns = new JPanel(new GridLayout(1, 2, 10, 0)); btns.setOpaque(false); btns.add(a); btns.add(us);
        a.addActionListener(e -> login(u, pw, "admin"));
        us.addActionListener(e -> login(u, pw, "user"));
        reg.addActionListener(e -> cards.show(root, "reg"));
        pw.addActionListener(e -> login(u, pw, "user"));
        p.add(center(formCard(new JLabel("Username"), u, new JLabel("Password"), pw, btns, reg)));
        return p;
    }

    static void login(JTextField u, JPasswordField pw, String want) {
        String user = u.getText().trim(), pass = new String(pw.getPassword());
        if (user.isEmpty() || pass.isEmpty()) { msg("Username ar password din"); return; }
        try (Connection c = DB.get();
             PreparedStatement ps = c.prepareStatement("SELECT full_name, role, password_hash FROM login_user WHERE username=?")) {
            ps.setString(1, user);
            ResultSet r = ps.executeQuery();
            if (!r.next() || !r.getString(3).equals(DB.hash(pass))) { msg("Username ba password vul"); return; }
            if (!r.getString(2).equals(want)) {
                msg(want.equals("admin") ? "Eta user account. User Login use korun." : "Eta admin account. Admin Login use korun.");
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
        p.add(header("Notun account"), BorderLayout.NORTH);
        JTextField n = new JTextField(20), u = new JTextField(20); JPasswordField pw = new JPasswordField(20);
        JButton ok = btn("Register", LEAF2), back = btn("Back", PURPLE);
        JPanel btns = new JPanel(new GridLayout(1, 2, 10, 0)); btns.setOpaque(false); btns.add(ok); btns.add(back);
        back.addActionListener(e -> cards.show(root, "login"));
        ok.addActionListener(e -> {
            String name = n.getText().trim(), user = u.getText().trim(), pass = new String(pw.getPassword());
            if (name.isEmpty()) { msg("Nam din"); return; }
            if (!Pattern.matches("[A-Za-z0-9_]{3,30}", user)) { msg("Username 3-30 ta letter/number/_ hobe"); return; }
            if (pass.length() < 6) { msg("Password minimum 6 character"); return; }
            try (Connection c = DB.get();
                 PreparedStatement ps = c.prepareStatement("INSERT INTO login_user (username, full_name, password_hash, role) VALUES (?,?,?, 'user')")) {
                ps.setString(1, user); ps.setString(2, name); ps.setString(3, DB.hash(pass));
                ps.executeUpdate();
                msg("Register hoye gese. Ekhon login korun.");
                n.setText(""); u.setText(""); pw.setText("");
                cards.show(root, "login");
            } catch (SQLIntegrityConstraintViolationException x) { msg("Ei username already ache");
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
        out.addActionListener(e -> cards.show(root, "login"));
        p.add(header("Welcome, " + userName + (admin ? " (Admin)" : ""), out), BorderLayout.NORTH);

        CardLayout cl = new CardLayout(); JPanel content = new JPanel(cl);
        JPanel blank = new JPanel(new GridBagLayout()); blank.setBackground(PAPER);
        JLabel hint = new JLabel("Bam dik theke ekta option select korun"); hint.setForeground(new Color(0x5d6e5f));
        blank.add(hint); content.add(blank, "blank");   // prothome kichu dekhabe na

        Map<String, Refreshable> panels = new LinkedHashMap<>();
        panels.put("crops", new CropPanel(admin));
        panels.put("experts", new EditPanel("agriculture_office", "officer_id",
                new String[]{"officer_name", "office_name", "phone"}, new String[]{"Name", "Office", "Phone"}, false, admin));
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

    // generic table + (admin hole) Update button: Agro Expert ar Users-er jonno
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
                bot.add(up); add(bot, BorderLayout.SOUTH);
                up.addActionListener(e -> edit());
            }
        }
        public void refresh() { fillModel(m, sql); }

        void edit() {
            int vr = t.getSelectedRow();
            if (vr < 0) { msg("Age table theke ekta row select korun"); return; }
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
            if (users) { g.add(new JLabel("New password (khali = change hobe na)")); g.add(pw); }
            JButton save = btn("Save changes", BLUE), cancel = btn("Cancel", PURPLE);
            JPanel bot = new JPanel(); bot.add(save); bot.add(cancel);
            cancel.addActionListener(e -> d.dispose());
            save.addActionListener(e -> {
                String[] val = new String[cols.length];
                for (int i = 0; i < cols.length; i++) {
                    val[i] = f[i] instanceof JComboBox<?> c ? String.valueOf(c.getSelectedItem()) : ((JTextField) f[i]).getText().trim();
                    if (val[i].isEmpty()) { msg(labels[i] + " khali rakha jabe na"); return; }
                }
                String newPass = new String(pw.getPassword());
                if (users) {
                    if (!Pattern.matches("[A-Za-z0-9_]{3,30}", val[0])) { msg("Username 3-30 ta letter/number/_ hobe"); return; }
                    if (!newPass.isEmpty() && newPass.length() < 6) { msg("Password minimum 6 character"); return; }
                    if (String.valueOf(m.getValueAt(row, 1)).equals(loginName) && !val[2].equals("admin")) { msg("Nijer admin role change kora jabe na"); return; }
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
                } catch (SQLIntegrityConstraintViolationException x) { msg("Ei username already ache");
                } catch (SQLException x) { msg("Update hoy nai: " + x.getMessage()); }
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
                JButton up = btn("Update", BLUE), del = btn("Delete", RED);
                JPanel bot = new JPanel(new FlowLayout(FlowLayout.CENTER, 12, 8)); bot.setBackground(PAPER);
                bot.add(up); bot.add(del); add(bot, BorderLayout.SOUTH);
                up.addActionListener(e -> { int r = sel(); if (r >= 0) editDialog(r); });
                del.addActionListener(e -> { int r = sel(); if (r >= 0) delete(r); });
            }
        }
        public void refresh() { fillModel(m, SQL); }
        int sel() {
            int r = t.getSelectedRow();
            if (r < 0) { msg("Age table theke ekta row select korun"); return -1; }
            return t.convertRowIndexToModel(r);
        }
        Object val(int row, String col) { return m.getValueAt(row, m.findColumn(col)); }

        void delete(int row) {
            int planId = ((Number) val(row, "plan_id")).intValue();
            if (JOptionPane.showConfirmDialog(frame, "\"" + val(row, "crop_name") + " — " + val(row, "season") +
                    "\" record delete korben? Eta undo kora jabe na.", "Delete", JOptionPane.YES_NO_OPTION) != JOptionPane.YES_OPTION) return;
            try (Connection c = DB.get()) {
                c.setAutoCommit(false);
                try (PreparedStatement a = c.prepareStatement("DELETE FROM farmer_crop_view WHERE plan_id=?");
                     PreparedStatement b = c.prepareStatement("DELETE FROM crop_season_plan WHERE plan_id=?")) {
                    a.setInt(1, planId); a.executeUpdate();
                    b.setInt(1, planId); b.executeUpdate();
                    c.commit();
                } catch (SQLException x) { c.rollback(); throw x; }
                refresh();
            } catch (SQLException e) { msg("Delete hoy nai: " + e.getMessage()); }
        }

        void editDialog(int row) {
            String[] keys = {"crop_name", "description", "soil_type", "days", "disease_name", "medicine_name",
                    "seed_cost", "fertilizer_cost", "water_cost", "manpower_cost", "medicine_cost", "selling_price"};
            String[] labels = {"Crop name", "Description", "Soil type", "Duration (din)", "Disease", "Medicine",
                    "Seed cost", "Fertilizer cost", "Water cost", "Manpower cost", "Medicine cost", "Expected selling price"};
            JDialog d = new JDialog(frame, "Update Crop Details", true);
            JPanel g = new JPanel(new GridLayout(0, 2, 10, 8)); g.setBorder(BorderFactory.createEmptyBorder(16, 16, 8, 16));
            JTextField[] f = new JTextField[keys.length];
            JComboBox<String> water = new JComboBox<>(new String[]{"Low", "Medium", "High"});
            water.setSelectedItem(String.valueOf(val(row, "water_requirement")));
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
                } catch (NumberFormatException x) { msg("Duration ar cost field-e shudhu number din");
                } catch (SQLException x) { msg("Update hoy nai: " + x.getMessage()); }
            });
            d.add(g, BorderLayout.CENTER); d.add(bot, BorderLayout.SOUTH);
            d.pack(); d.setLocationRelativeTo(frame); d.setVisible(true);
        }
    }
}