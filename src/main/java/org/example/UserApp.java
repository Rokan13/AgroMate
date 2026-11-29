package org.example;

import javax.swing.*;
import javax.swing.border.TitledBorder;
import javax.swing.table.*;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.nio.charset.StandardCharsets;
import java.sql.*;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.ArrayList;
import java.util.Map;
import java.util.Set;

/** All farmer (user) pages: Home -> Crops / Agro Helpline. Every page has a Back button. */
public class UserApp extends JPanel {
    final CardLayout cl = new CardLayout();
    final JPanel body = new JPanel(cl);
    final Deque<String> history = new ArrayDeque<>();
    final Map<String, Component> pages = new HashMap<>();
    String current; int seq = 0;

    UserApp() {
        super(new BorderLayout());
        JButton out = Main.btn("Logout", Main.LIME); out.setForeground(Main.LEAF);
        out.addActionListener(e -> Main.cards.show(Main.root, "start"));
        add(Main.header("Welcome, " + Main.userName, out), BorderLayout.NORTH);
        add(body, BorderLayout.CENTER);
        open(home());
    }

    // ---------- navigation ----------
    void open(JPanel page) {
        String name = "p" + (seq++);
        body.add(page, name); pages.put(name, page);
        if (current != null) history.push(current);
        current = name; cl.show(body, name);
    }
    void back() {
        if (history.isEmpty()) return;
        String old = current; current = history.pop();
        cl.show(body, current); body.remove(pages.remove(old));
    }
    JPanel page(String title, JComponent center, JComponent... extra) {
        JPanel p = new JPanel(new BorderLayout()); p.setBackground(Main.PAPER);
        JLabel l = new JLabel(title); l.setFont(l.getFont().deriveFont(Font.BOLD, 20f)); l.setForeground(Main.LEAF);
        l.setBorder(BorderFactory.createEmptyBorder(14, 20, 8, 20));
        p.add(l, BorderLayout.NORTH); p.add(center, BorderLayout.CENTER);
        JPanel bot = new JPanel(new FlowLayout(FlowLayout.CENTER, 12, 10)); bot.setBackground(Main.PAPER);
        JButton b = Main.btn("Back", Main.PURPLE); b.addActionListener(e -> back());
        bot.add(b); for (JComponent c : extra) bot.add(c);
        p.add(bot, BorderLayout.SOUTH);
        return p;
    }
    JButton big(String text, Runnable r) {
        JButton b = Main.btn(text, Main.LEAF2);
        b.setFont(b.getFont().deriveFont(Font.BOLD, 20f)); b.setPreferredSize(new Dimension(340, 72));
        b.addActionListener(e -> r.run());
        return b;
    }
    JPanel centered(int cols, JComponent... items) {
        JPanel g = new JPanel(new GridLayout(0, cols, 16, 16)); g.setOpaque(false);
        for (JComponent c : items) g.add(c);
        JPanel p = new JPanel(new GridBagLayout()); p.setBackground(Main.PAPER); p.add(g);
        return p;
    }

    // ---------- db helpers ----------
    static List<Map<String, Object>> query(String sql, Object... args) {
        List<Map<String, Object>> out = new ArrayList<>();
        try (Connection c = DB.get(); PreparedStatement ps = c.prepareStatement(sql)) {
            for (int i = 0; i < args.length; i++) ps.setObject(i + 1, args[i]);
            ResultSet r = ps.executeQuery(); ResultSetMetaData md = r.getMetaData();
            while (r.next()) {
                Map<String, Object> m = new LinkedHashMap<>();
                for (int i = 1; i <= md.getColumnCount(); i++) m.put(md.getColumnLabel(i), r.getObject(i));
                out.add(m);
            }
        } catch (SQLException e) { Main.msg("Error: " + e.getMessage()); }
        return out;
    }
    static String str(Object o) {
        if (o == null) return "-";
        return o instanceof byte[] b ? new String(b, StandardCharsets.UTF_8) : String.valueOf(o);
    }
    static double num(Object o) { return o == null ? 0 : ((Number) o).doubleValue(); }
    static String money(double v) { return String.format("৳ %,.2f", v); }

    // ---------- pages ----------
    JPanel home() {
        JPanel p = centered(1, big("Crops", () -> open(cropsMenu())), big("Agro Helpline", () -> open(helpline())));
        return p;
    }

    static final String LIST_SQL =
            "SELECT p.crop_id, p.season_id, c.crop_name, s.season_name " +
                    "FROM crop_season_plan p JOIN crop c ON c.crop_id=p.crop_id JOIN season s ON s.season_id=p.season_id ";

    JPanel cropsMenu() {
        return page("Crops", centered(1,
                big("Seasonal Crops", () -> open(seasonPicker())),
                big("Multi-Seasonal Crops", () -> open(cropList("Multi-Seasonal Crops", true,
                        LIST_SQL + "WHERE p.crop_id IN (SELECT crop_id FROM crop_season_plan GROUP BY crop_id HAVING COUNT(DISTINCT season_id)>1) " +
                                "ORDER BY p.crop_id, p.season_id"))),
                big("Agro Helpline", () -> open(helpline()))));
    }

    // selecting a season shows ALL crops of that season: season-only crops first, then crops that also grow in other seasons
    JPanel seasonPicker() {
        List<JComponent> bs = new ArrayList<>();
        for (Map<String, Object> s : query("SELECT season_id, season_name FROM season ORDER BY season_id")) {
            int id = ((Number) s.get("season_id")).intValue(); String name = str(s.get("season_name"));
            JButton b = big(name, () -> open(seasonCropList(name + " — Crops", id)));
            b.setPreferredSize(new Dimension(300, 64));
            bs.add(b);
        }
        return page("ঋতু নির্বাচন করুন", centered(2, bs.toArray(new JComponent[0])));
    }

    // season-wise crop list, split into two groups:
    //   1) season-only crops    (the crop is planned in this season only)
    //   2) other-season crops   (the crop is planned in more than one season)
    JPanel seasonCropList(String title, int seasonId) {
        List<Map<String, Object>> rows = query(
                "SELECT p.crop_id, p.season_id, c.crop_name, k.cnt " +
                        "FROM crop_season_plan p JOIN crop c ON c.crop_id=p.crop_id " +
                        "JOIN (SELECT crop_id, COUNT(DISTINCT season_id) AS cnt FROM crop_season_plan GROUP BY crop_id) k ON k.crop_id=p.crop_id " +
                        "WHERE p.season_id=? ORDER BY p.crop_id", seasonId);
        List<Map<String, Object>> only = new ArrayList<>(), multi = new ArrayList<>();
        for (Map<String, Object> r : rows) (num(r.get("cnt")) > 1 ? multi : only).add(r);

        DefaultTableModel m = Main.readOnlyModel();
        m.setColumnIdentifiers(new String[]{"crop_id", "season_id", "ফসল  (ক্লিক করুন)"});
        Set<Integer> heads = new HashSet<>();
        if (!only.isEmpty()) {
            heads.add(m.getRowCount());
            m.addRow(new Object[]{null, null, "শুধু এই ঋতুর ফসল  (" + only.size() + " টি)"});
            for (Map<String, Object> r : only) m.addRow(new Object[]{r.get("crop_id"), r.get("season_id"), str(r.get("crop_name"))});
        }
        if (!multi.isEmpty()) {
            heads.add(m.getRowCount());
            m.addRow(new Object[]{null, null, "অন্য ঋতুতেও হয়  (" + multi.size() + " টি)"});
            for (Map<String, Object> r : multi) m.addRow(new Object[]{r.get("crop_id"), r.get("season_id"), str(r.get("crop_name"))});
        }

        JTable t = Main.table(m);
        t.setRowSorter(null);   // sorting off: otherwise the group header rows would get shuffled
        t.removeColumn(t.getColumn("crop_id")); t.removeColumn(t.getColumn("season_id"));
        t.setRowHeight(38);
        t.setDefaultRenderer(Object.class, new DefaultTableCellRenderer() {
            public Component getTableCellRendererComponent(JTable tb, Object v, boolean s, boolean f, int r, int c) {
                Component x = super.getTableCellRendererComponent(tb, v, heads.contains(r) ? false : s, f, r, c);
                boolean h = heads.contains(r);
                x.setFont(x.getFont().deriveFont(h ? Font.BOLD : Font.PLAIN));
                if (h) { x.setBackground(new Color(0xe3f0d2)); x.setForeground(Main.LEAF); }
                else if (!s) { x.setBackground(Color.WHITE); x.setForeground(Color.BLACK); }
                return x;
            }
        });
        t.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        t.addMouseListener(new MouseAdapter() {
            public void mouseClicked(MouseEvent e) {
                int r = t.rowAtPoint(e.getPoint());
                if (r < 0 || heads.contains(r)) return;   // clicking a group header row does nothing
                open(detail(((Number) m.getValueAt(r, 0)).intValue(), ((Number) m.getValueAt(r, 1)).intValue(),
                        String.valueOf(m.getValueAt(r, 2))));
            }
        });
        return page(title + "  (" + rows.size() + " টি)", new JScrollPane(t));
    }

    // crop list: shows crop names only. Clicking a crop opens its detail page (soil, water, disease, medicine, costs...)
    JPanel cropList(String title, boolean tagSeason, String sql, Object... args) {
        List<Map<String, Object>> rows = query(sql, args);
        DefaultTableModel m = Main.readOnlyModel();
        m.setColumnIdentifiers(new String[]{"crop_id", "season_id", "ফসল  (ক্লিক করুন)"});
        for (Map<String, Object> r : rows)
            m.addRow(new Object[]{r.get("crop_id"), r.get("season_id"),
                    str(r.get("crop_name")) + (tagSeason ? "  [" + str(r.get("season_name")) + "]" : "")});
        JTable t = Main.table(m);
        t.removeColumn(t.getColumn("crop_id")); t.removeColumn(t.getColumn("season_id"));
        t.setRowHeight(38);
        t.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        t.addMouseListener(new MouseAdapter() {
            public void mouseClicked(MouseEvent e) {
                int r = t.rowAtPoint(e.getPoint());
                if (r < 0) return;
                int mr = t.convertRowIndexToModel(r);
                String name = String.valueOf(m.getValueAt(mr, 2)).replaceAll("\\s+\\[.*\\]$", "");
                open(detail(((Number) m.getValueAt(mr, 0)).intValue(), ((Number) m.getValueAt(mr, 1)).intValue(), name));
            }
        });
        return page(title + "  (" + rows.size() + " টি)", new JScrollPane(t));
    }

    void row(DefaultTableModel m, String a, String b) { m.addRow(new Object[]{a, b}); }
    void head(DefaultTableModel m, Set<Integer> bold, String a) { row(m, a, ""); bold.add(m.getRowCount() - 1); }

    // all crop info line by line + cost / profit calculators
    JPanel detail(int cropId, int seasonId, String cropName) {
        List<Map<String, Object>> plans = query(
                "SELECT c.crop_name, c.description, s.season_name, p.soil_type, p.water_requirement, p.crop_duration_days, " +
                        "p.disease_name, p.medicine_name, p.seed_cost, p.fertilizer_cost, p.water_cost, p.manpower_cost, p.medicine_cost, " +
                        "p.expected_selling_price, o.officer_name, o.office_name, o.phone " +
                        "FROM crop_season_plan p JOIN crop c ON c.crop_id=p.crop_id JOIN season s ON s.season_id=p.season_id " +
                        "LEFT JOIN agriculture_office o ON o.officer_id=p.officer_id " +
                        "WHERE p.crop_id=? AND (?=0 OR p.season_id=?) ORDER BY p.season_id", cropId, seasonId, seasonId);
        if (plans.isEmpty()) return page(cropName, new JLabel("এই ফসলের কোনো তথ্য নেই", SwingConstants.CENTER));

        JComboBox<String> season = new JComboBox<>();
        for (Map<String, Object> p : plans) season.addItem(str(p.get("season_name")));
        JTextField land = new JTextField("1", 6);
        JButton costBtn = Main.btn("খরচ হিসাব করুন", Main.LEAF2), profitBtn = Main.btn("লাভ হিসাব করুন", Main.BLUE);
        DefaultTableModel m = Main.readOnlyModel(); m.setColumnIdentifiers(new String[]{"তথ্য", "মান"});
        JTable t = Main.table(m); t.setRowSorter(null); t.setRowHeight(30);
        Set<Integer> bold = new HashSet<>();
        t.setDefaultRenderer(Object.class, new DefaultTableCellRenderer() {
            public Component getTableCellRendererComponent(JTable tb, Object v, boolean s, boolean f, int r, int c) {
                Component x = super.getTableCellRendererComponent(tb, v, s, f, r, c);
                x.setFont(x.getFont().deriveFont(bold.contains(r) ? Font.BOLD : Font.PLAIN));
                if (!s) x.setBackground(bold.contains(r) ? new Color(0xe3f0d2) : Color.WHITE);
                return x;
            }
        });
        t.getColumnModel().getColumn(0).setPreferredWidth(260); t.getColumnModel().getColumn(1).setPreferredWidth(640);
        JTextArea result = new JTextArea(7, 40); result.setEditable(false); result.setBackground(new Color(0xfbfdf6));
        result.setBorder(BorderFactory.createEmptyBorder(8, 12, 8, 12));
        result.setFont(result.getFont().deriveFont(Font.BOLD, 14f));

        java.util.function.Supplier<Map<String, Object>> cur = () -> plans.get(Math.max(0, season.getSelectedIndex()));
        java.util.function.Supplier<Double> qty = () -> {
            try { double k = Double.parseDouble(land.getText().trim()); if (k <= 0) throw new NumberFormatException(); return k; }
            catch (NumberFormatException x) { Main.msg("জমির পরিমাণ হিসেবে ধনাত্মক সংখ্যা দিন (যেমন 1, 2.5)"); land.setText("1"); return 1.0; }
        };
        java.util.function.Function<Double, String> unit = k -> (k == Math.floor(k) ? String.valueOf(k.longValue()) : String.valueOf(k)) + " ইউনিট";

        Runnable fill = () -> {
            m.setRowCount(0); bold.clear(); result.setText("");
            Map<String, Object> p = cur.get();
            row(m, "ফসলের নাম", str(p.get("crop_name")));
            row(m, "বিবরণ / সংরক্ষণ", str(p.get("description")));
            row(m, "ঋতু", str(p.get("season_name")));
            row(m, "মাটির ধরন", str(p.get("soil_type")));
            row(m, "পানির চাহিদা", str(p.get("water_requirement")));
            row(m, "ফসলের সময়কাল", (long) num(p.get("crop_duration_days")) + " দিন");
            row(m, "রোগ", str(p.get("disease_name")));
            row(m, "ঔষধ", str(p.get("medicine_name")));
            row(m, "বীজের খরচ (১ ইউনিট)", money(num(p.get("seed_cost"))));
            row(m, "সারের খরচ (১ ইউনিট)", money(num(p.get("fertilizer_cost"))));
            row(m, "সেচের খরচ (১ ইউনিট)", money(num(p.get("water_cost"))));
            row(m, "শ্রমিক খরচ (১ ইউনিট)", money(num(p.get("manpower_cost"))));
            row(m, "ঔষধের খরচ (১ ইউনিট)", money(num(p.get("medicine_cost"))));
            row(m, "প্রত্যাশিত বিক্রয়মূল্য (১ ইউনিট)", money(num(p.get("expected_selling_price"))));
        };

        // function 1: cost calculation
        Runnable calcCost = () -> {
            Map<String, Object> p = cur.get(); double k = qty.get();
            double seed = num(p.get("seed_cost")) * k, fert = num(p.get("fertilizer_cost")) * k, water = num(p.get("water_cost")) * k,
                    man = num(p.get("manpower_cost")) * k, med = num(p.get("medicine_cost")) * k;
            result.setText("খরচের হিসাব — " + str(p.get("crop_name")) + ", " + str(p.get("season_name")) + ", " + unit.apply(k) +
                    "\nবীজ : " + money(seed) + "\nসার : " + money(fert) + "\nসেচ : " + money(water) +
                    "\nশ্রমিক : " + money(man) + "\nঔষধ : " + money(med) +
                    "\nমোট খরচ : " + money(seed + fert + water + man + med));
        };
        // function 2: profit calculation
        Runnable calcProfit = () -> {
            Map<String, Object> p = cur.get(); double k = qty.get();
            double cost = (num(p.get("seed_cost")) + num(p.get("fertilizer_cost")) + num(p.get("water_cost")) +
                    num(p.get("manpower_cost")) + num(p.get("medicine_cost"))) * k;
            double rev = num(p.get("expected_selling_price")) * k, profit = rev - cost, days = num(p.get("crop_duration_days"));
            result.setText("লাভের হিসাব — " + str(p.get("crop_name")) + ", " + str(p.get("season_name")) + ", " + unit.apply(k) +
                    "\nপ্রত্যাশিত বিক্রয়মূল্য : " + money(rev) + "\nমোট খরচ : " + money(cost) +
                    "\n" + (profit >= 0 ? "লাভ" : "ক্ষতি") + " : " + money(profit) +
                    "\nলাভের হার (ROI) : " + (cost > 0 ? String.format("%.1f %%", profit / cost * 100) : "-") +
                    "\nপ্রতিদিনের লাভ : " + (days > 0 ? money(profit / days) : "-"));
        };
        season.addActionListener(e -> fill.run());
        costBtn.addActionListener(e -> calcCost.run()); profitBtn.addActionListener(e -> calcProfit.run());
        fill.run();

        JPanel top = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 6)); top.setBackground(Main.PAPER);
        top.add(new JLabel("ঋতু:")); top.add(season);
        top.add(new JLabel("   জমির পরিমাণ (ইউনিট):")); top.add(land); top.add(costBtn); top.add(profitBtn);
        JPanel center = new JPanel(new BorderLayout());
        center.add(top, BorderLayout.NORTH); center.add(new JScrollPane(t), BorderLayout.CENTER);
        center.add(new JScrollPane(result), BorderLayout.SOUTH);
        return page(cropName, center);
    }

    // reads the agro_helpline table: all doctor info, filtered by area
    JPanel helpline() {
        JComboBox<String> area = new JComboBox<>(); area.addItem("সব এলাকা");
        for (Map<String, Object> o : query("SELECT DISTINCT area_name FROM agro_helpline ORDER BY area_name")) area.addItem(str(o.get("area_name")));
        JPanel list = new JPanel(); list.setLayout(new BoxLayout(list, BoxLayout.Y_AXIS)); list.setBackground(Main.PAPER);
        JPanel holder = new JPanel(new BorderLayout()); holder.setBackground(Main.PAPER); holder.add(list, BorderLayout.NORTH);
        Runnable load = () -> {
            list.removeAll();
            int idx = area.getSelectedIndex();
            String sql = "SELECT doctor_name, area_name, specialization, phone, office_address FROM agro_helpline" +
                    (idx > 0 ? " WHERE area_name=?" : "") + " ORDER BY helpline_id";
            List<Map<String, Object>> rows = idx > 0 ? query(sql, area.getSelectedItem()) : query(sql);
            for (Map<String, Object> r : rows) {
                JTextArea ta = new JTextArea("এলাকা : " + str(r.get("area_name")) +
                        "\nবিশেষত্ব : " + str(r.get("specialization")) +
                        "\nফোন (হেল্পলাইন) : " + str(r.get("phone")) +
                        "\nঅফিসের ঠিকানা : " + str(r.get("office_address")));
                ta.setEditable(false); ta.setLineWrap(true); ta.setWrapStyleWord(true); ta.setBackground(Color.WHITE);
                ta.setBorder(BorderFactory.createEmptyBorder(6, 10, 8, 10));
                JPanel card = new JPanel(new BorderLayout()); card.add(ta);
                card.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createEmptyBorder(6, 14, 6, 14),
                        BorderFactory.createTitledBorder(BorderFactory.createLineBorder(Main.LEAF2), "ডাক্তার: " + str(r.get("doctor_name")),
                                TitledBorder.LEFT, TitledBorder.TOP, null, Main.LEAF)));
                card.setBackground(Color.WHITE);
                list.add(card);
            }
            if (rows.isEmpty()) list.add(new JLabel("  এই এলাকায় কোনো ডাক্তার পাওয়া যায়নি"));
            list.revalidate(); list.repaint();
        };
        area.addActionListener(e -> load.run());
        load.run();
        JPanel top = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 6)); top.setBackground(Main.PAPER);
        top.add(new JLabel("এলাকা নির্বাচন করুন:")); top.add(area);
        JPanel center = new JPanel(new BorderLayout()); center.add(top, BorderLayout.NORTH); center.add(new JScrollPane(holder), BorderLayout.CENTER);
        return page("কৃষি হেল্পলাইন — এলাকাভিত্তিক ডাক্তার", center);
    }
}