package Default;

import javax.swing.*;
import javax.swing.border.*;
import java.awt.*;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Map;

/**
 * ReportDetailFrame — redesigned.
 * Unallocated money now appears under the SAVINGS section.
 * Clean card-based read-only layout.
 * Added non-resizable window + 50/30/20 bar chart.
 */
public class ReportDetailFrame extends JFrame {

    // ── Palette ───────────────────────────────────────────────────────────────
    private static final Color C_BG       = new Color(0xF5F5F7);
    private static final Color C_CARD     = Color.WHITE;
    private static final Color C_RED      = new Color(0xCC0000);
    private static final Color C_RED_DARK = new Color(0x8B0000);
    private static final Color C_RED_LITE = new Color(0xFFF0F0);
    private static final Color C_GREEN    = new Color(0x1B5E20);
    private static final Color C_ORANGE   = new Color(0xE65100);
    private static final Color C_TEXT     = new Color(0x1C1C1E);
    private static final Color C_SUB      = new Color(0x6E6E73);
    private static final Color C_LINE     = new Color(0xE5E5EA);

    private final int                 userId;
    private final LocalDate           reportDate;
    private final boolean             hasReport;
    private final boolean             canCreate;
    private final Map<String, Object> existingData;

    // ── Fields ────────────────────────────────────────────────────────────────
    private JTextField txtAllowance, txtEssential, txtFood, txtTransportation,
                       txtHealthcare, txtCravings, txtPersonalCare, txtShopping,
                       txtEmergency, txtGoals, txtDebtPaydown, txtOthers, txtUnallocated;

    private JLabel lblStatus;
    private JButton btnCreate;

    // ── Constructor ───────────────────────────────────────────────────────────
    public ReportDetailFrame(int userId, LocalDate reportDate, boolean hasReport,
                             boolean canCreate, Map<String, Object> existingData) {
        this.userId      = userId;
        this.reportDate  = reportDate;
        this.hasReport   = hasReport;
        this.canCreate   = canCreate;
        this.existingData = existingData;
        buildUI();
        loadData();
        configureButtons();
    }

    // =========================================================================
    //  BUILD
    // =========================================================================
    private void buildUI() {
        String dateStr = reportDate.format(DateTimeFormatter.ofPattern("MMMM dd, yyyy"));
        setTitle("Report Details — " + dateStr);
        setSize(580, 800);                     // slightly taller for chart
        setMinimumSize(new Dimension(520, 720));
        setResizable(false);                   // <-- make non-resizable
        setLocationRelativeTo(null);
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        getContentPane().setBackground(C_BG);
        setLayout(new BorderLayout());

        add(buildHeader(dateStr), BorderLayout.NORTH);

        // Body in scroll pane
        JPanel body = new JPanel();
        body.setLayout(new BoxLayout(body, BoxLayout.Y_AXIS));
        body.setBackground(C_BG);
        body.setBorder(new EmptyBorder(12, 16, 16, 16));

        // ── Allowance card ─────────────────────────────────────────────────
        txtAllowance = roField();
        body.add(allowanceCard());
        body.add(vgap(10));

        // ── 50/30/20 Chart card ───────────────────────────────────────────
        body.add(buildRuleChartCard());
        body.add(vgap(10));

        // ── Needs card ─────────────────────────────────────────────────────
        body.add(sectionCard("NEEDS", C_RED, new String[][]{
            {"Essential / Necessities", "essential"},
            {"Food & Drinks",           "food"},
            {"Transportation",          "transportation"},
            {"Healthcare",              "healthcare"}
        }));
        body.add(vgap(10));

        // ── Wants card ─────────────────────────────────────────────────────
        body.add(sectionCard("WANTS", C_ORANGE, new String[][]{
            {"Cravings / Treats", "cravings"},
            {"Personal Care",     "personal_care"},
            {"Shopping",          "shopping"}
        }));
        body.add(vgap(10));

        // ── Savings card — includes Unallocated Money ──────────────────────
        body.add(sectionCard("SAVINGS", C_GREEN, new String[][]{
            {"Emergency Fund",      "emergency"},
            {"Goals",               "goals"},
            {"Debt Paydown",        "debt_paydown"},
            {"Unallocated Money",   "unallocated_money"}
        }));
        body.add(vgap(10));

        // ── Others card ────────────────────────────────────────────────────
        body.add(sectionCard("OTHERS", C_SUB, new String[][]{
            {"Others", "others"}
        }));

        JScrollPane scroll = new JScrollPane(body);
        scroll.setBorder(null);
        scroll.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        scroll.getVerticalScrollBar().setUnitIncrement(14);
        scroll.setBackground(C_BG);
        scroll.getViewport().setBackground(C_BG);
        add(scroll, BorderLayout.CENTER);

        add(buildFooter(), BorderLayout.SOUTH);
    }

    // ── 50/30/20 Chart Card ─────────────────────────────────────────────────
    private JPanel buildRuleChartCard() {
        JPanel card = new JPanel(new BorderLayout(0, 6));
        card.setBackground(C_CARD);
        card.setBorder(new CompoundBorder(
            new LineBorder(C_LINE, 1, true),
            new EmptyBorder(12, 16, 12, 16)
        ));
        card.setAlignmentX(LEFT_ALIGNMENT);

        JLabel title = new JLabel("50 / 30 / 20  Rule");
        title.setFont(new Font("Trebuchet MS", Font.BOLD, 13));
        title.setForeground(C_RED);
        card.add(title, BorderLayout.NORTH);

        // Chart panel (custom painting)
        JPanel chartPanel = new JPanel() {
            @Override
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                Graphics2D g2 = (Graphics2D) g;
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

                // Get actual percentages (if allowance >0)
                double allowance = parse(txtAllowance);
                double needs     = parse(txtEssential) + parse(txtFood) + parse(txtTransportation) + parse(txtHealthcare);
                double wants     = parse(txtCravings) + parse(txtPersonalCare) + parse(txtShopping);
                double savings   = parse(txtEmergency) + parse(txtGoals) + parse(txtDebtPaydown) + parse(txtUnallocated);
                double others    = parse(txtOthers);
                double totalExp  = needs + wants + savings + others;

                double needsPct = 0, wantsPct = 0, savingsPct = 0;
                if (allowance > 0) {
                    needsPct   = (needs / allowance) * 100;
                    wantsPct   = (wants / allowance) * 100;
                    savingsPct = (savings / allowance) * 100;
                } else if (totalExp > 0) {
                    // fallback based on expenses
                    double sum = needs + wants + savings;
                    if (sum > 0) {
                        needsPct   = (needs / sum) * 100;
                        wantsPct   = (wants / sum) * 100;
                        savingsPct = (savings / sum) * 100;
                    }
                }

                int w = getWidth() - 40;
                int h = getHeight() - 30;
                int x0 = 20, y0 = 15;
                int barHeight = 20;
                int spacing = 10;

                // Draw bars for Needs, Wants, Savings
                drawBar(g2, x0, y0, w, barHeight, "Needs", needsPct, 50, C_RED);
                drawBar(g2, x0, y0 + barHeight + spacing, w, barHeight, "Wants", wantsPct, 30, C_ORANGE);
                drawBar(g2, x0, y0 + 2*(barHeight + spacing), w, barHeight, "Savings", savingsPct, 20, C_GREEN);
            }

            private void drawBar(Graphics2D g2, int x, int y, int totalWidth, int barH, String label, double actual, int target, Color color) {
                // label
                g2.setFont(new Font("Trebuchet MS", Font.PLAIN, 10));
                g2.setColor(C_SUB);
                g2.drawString(label, x, y - 2);

                // background bar (light grey)
                g2.setColor(new Color(0xE0E0E0));
                g2.fillRoundRect(x, y, totalWidth, barH, barH, barH);

                // actual bar (colour)
                int actualW = (int) (totalWidth * Math.min(actual, 100) / 100.0);
                g2.setColor(color);
                g2.fillRoundRect(x, y, actualW, barH, barH, barH);

                // target marker (vertical line)
                int targetX = x + (int) (totalWidth * target / 100.0);
                g2.setColor(Color.BLACK);
                g2.setStroke(new BasicStroke(1.5f));
                g2.drawLine(targetX, y - 2, targetX, y + barH + 2);
                g2.setStroke(new BasicStroke(1f));

                // percentage text
                g2.setFont(new Font("Trebuchet MS", Font.BOLD, 10));
                g2.setColor(Color.BLACK);
                String text = String.format("%.1f%%", actual);
                int textW = g2.getFontMetrics().stringWidth(text);
                g2.drawString(text, x + totalWidth - textW - 4, y + barH - 4);

                // target label
                g2.setFont(new Font("Trebuchet MS", Font.PLAIN, 9));
                g2.setColor(C_SUB);
                String targetText = "target " + target + "%";
                g2.drawString(targetText, targetX + 2, y - 2);
            }

            @Override
            public Dimension getPreferredSize() {
                return new Dimension(100, 110);
            }
        };
        chartPanel.setBackground(C_CARD);
        chartPanel.setOpaque(true);
        chartPanel.setBorder(BorderFactory.createEmptyBorder(4, 0, 4, 0));
        card.add(chartPanel, BorderLayout.CENTER);

        return card;
    }

    // ── Header ────────────────────────────────────────────────────────────────
    private JPanel buildHeader(String dateStr) {
        JPanel p = new JPanel(new BorderLayout()) {
            @Override protected void paintComponent(Graphics g) {
                g.setColor(C_RED);
                g.fillRect(0, 0, getWidth(), getHeight());
            }
        };
        p.setOpaque(false);
        p.setBorder(new EmptyBorder(16, 20, 16, 20));

        JLabel title = new JLabel("REPORT DETAILS");
        title.setFont(new Font("Trebuchet MS", Font.BOLD, 20));
        title.setForeground(Color.WHITE);

        JLabel date = new JLabel(dateStr);
        date.setFont(new Font("Trebuchet MS", Font.PLAIN, 12));
        date.setForeground(new Color(255, 190, 190));

        JPanel left = new JPanel(new GridLayout(2, 1, 0, 2));
        left.setOpaque(false);
        left.add(title); left.add(date);

        lblStatus = new JLabel("  —  ");
        lblStatus.setFont(new Font("Trebuchet MS", Font.BOLD, 11));
        lblStatus.setOpaque(true);
        lblStatus.setBackground(new Color(0x5A5A5A));
        lblStatus.setForeground(Color.WHITE);
        lblStatus.setBorder(new EmptyBorder(5, 12, 5, 12));

        p.add(left,      BorderLayout.WEST);
        p.add(lblStatus, BorderLayout.EAST);
        return p;
    }

    // ── Allowance highlight card ──────────────────────────────────────────────
    private JPanel allowanceCard() {
        JPanel p = new JPanel(new BorderLayout(12, 0));
        p.setBackground(C_RED_LITE);
        p.setBorder(new CompoundBorder(
            new LineBorder(C_RED, 1, true),
            new EmptyBorder(12, 14, 12, 14)
        ));
        p.setAlignmentX(LEFT_ALIGNMENT);
        p.setMaximumSize(new Dimension(Integer.MAX_VALUE, 60));

        JPanel lhs = new JPanel(new GridLayout(2, 1, 0, 2));
        lhs.setOpaque(false);
        JLabel lbl = new JLabel("Allowance / Income");
        lbl.setFont(new Font("Trebuchet MS", Font.BOLD, 13));
        lbl.setForeground(C_RED_DARK);
        JLabel sub = new JLabel("Base for this daily report");
        sub.setFont(new Font("Trebuchet MS", Font.ITALIC, 10));
        sub.setForeground(C_RED);
        lhs.add(lbl); lhs.add(sub);

        p.add(lhs,         BorderLayout.WEST);
        p.add(txtAllowance, BorderLayout.EAST);
        return p;
    }

    // ── Section card builder ──────────────────────────────────────────────────
    private JPanel sectionCard(String title, Color color, String[][] rows) {
        JPanel card = new JPanel();
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
        card.setBackground(C_CARD);
        card.setAlignmentX(LEFT_ALIGNMENT);
        card.setBorder(new CompoundBorder(
            new LineBorder(C_LINE, 1, true),
            new EmptyBorder(0, 0, 4, 0)
        ));

        // Colour-coded header strip
        JPanel strip = new JPanel(new FlowLayout(FlowLayout.LEFT, 14, 7));
        strip.setBackground(color);
        strip.setAlignmentX(LEFT_ALIGNMENT);
        strip.setMaximumSize(new Dimension(Integer.MAX_VALUE, 32));

        // Coloured dot
        JPanel dot = new JPanel() {
            @Override protected void paintComponent(Graphics g) {
                ((Graphics2D)g).setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g.setColor(new Color(255,255,255,160));
                g.fillOval(0, 1, 9, 9);
            }
        };
        dot.setOpaque(false);
        dot.setPreferredSize(new Dimension(9, 11));

        JLabel titleLbl = new JLabel(title);
        titleLbl.setFont(new Font("Trebuchet MS", Font.BOLD, 11));
        titleLbl.setForeground(Color.WHITE);

        strip.add(dot);
        strip.add(titleLbl);
        card.add(strip);

        for (String[] row : rows) {
            card.add(detailRow(row[0], getRef(row[1])));
        }
        return card;
    }

    // ── Detail row ────────────────────────────────────────────────────────────
    private JPanel detailRow(String label, JTextField field) {
        JPanel row = new JPanel(new BorderLayout(12, 0));
        row.setBackground(C_CARD);
        row.setAlignmentX(LEFT_ALIGNMENT);
        row.setMaximumSize(new Dimension(Integer.MAX_VALUE, 42));
        row.setBorder(new EmptyBorder(8, 14, 8, 14));

        JLabel lbl = new JLabel(label);
        lbl.setFont(new Font("Trebuchet MS", Font.PLAIN, 13));
        lbl.setForeground(C_TEXT);

        row.add(lbl,   BorderLayout.WEST);
        row.add(field, BorderLayout.EAST);

        JPanel wrap = new JPanel(new BorderLayout());
        wrap.setBackground(C_CARD);
        wrap.setAlignmentX(LEFT_ALIGNMENT);
        wrap.add(row, BorderLayout.CENTER);

        JSeparator sep = new JSeparator();
        sep.setForeground(C_LINE);
        wrap.add(sep, BorderLayout.SOUTH);
        return wrap;
    }

    // ── Footer ────────────────────────────────────────────────────────────────
    private JPanel buildFooter() {
        JPanel p = new JPanel(new FlowLayout(FlowLayout.RIGHT, 12, 10));
        p.setBackground(C_CARD);
        p.setBorder(new MatteBorder(1, 0, 0, 0, C_LINE));

        JButton close = btn("Close", false);
        btnCreate     = btn("Create Report", true);

        close.addActionListener(e -> dispose());
        btnCreate.addActionListener(e -> createReport());

        p.add(close);
        p.add(btnCreate);
        return p;
    }

    // =========================================================================
    //  DATA
    // =========================================================================
    private void loadData() {
        if (hasReport && existingData != null) {
            set(txtAllowance,  "allowance");
            set(txtEssential,  "essential");
            set(txtFood,       "food");
            set(txtTransportation, "transportation");
            set(txtHealthcare, "healthcare");
            set(txtCravings,   "cravings");
            set(txtPersonalCare, "personal_care");
            set(txtShopping,   "shopping");
            set(txtEmergency,  "emergency");
            set(txtGoals,      "goals");
            set(txtDebtPaydown,"debt_paydown");
            set(txtOthers,     "others");
            set(txtUnallocated,"unallocated_money");

            lblStatus.setText("  ✓ SUBMITTED  ");
            lblStatus.setBackground(new Color(0x1B5E20));
            lblStatus.setForeground(Color.WHITE);
        } else {
            String zero = "₱ 0.00";
            for (JTextField f : new JTextField[]{
                txtAllowance, txtEssential, txtFood, txtTransportation, txtHealthcare,
                txtCravings, txtPersonalCare, txtShopping, txtEmergency, txtGoals,
                txtDebtPaydown, txtOthers, txtUnallocated
            }) { if (f != null) f.setText(zero); }

            if (canCreate) {
                lblStatus.setText("  NO REPORT  ");
                lblStatus.setBackground(C_ORANGE);
            } else {
                lblStatus.setText("  EXPIRED  ");
                lblStatus.setBackground(new Color(0x757575));
            }
            lblStatus.setForeground(Color.WHITE);
        }
        // Refresh chart after loading data
        repaintChart();
    }

    private void set(JTextField f, String key) {
        if (f == null || existingData == null) return;
        Object v = existingData.get(key);
        double d = (v instanceof Number) ? ((Number)v).doubleValue() : 0.0;
        f.setText(String.format("₱ %,.2f", d));
    }

    private void configureButtons() {
        btnCreate.setEnabled(!hasReport && canCreate);
        if (hasReport)        btnCreate.setText("Already Submitted");
        else if (!canCreate)  btnCreate.setText("Window Expired");
        else                  btnCreate.setText("Create Report");
    }

    private void createReport() {
        if (!canCreate) {
            JOptionPane.showMessageDialog(this,
                "Cannot create a report — the 7-day window has passed.",
                "Window Expired", JOptionPane.WARNING_MESSAGE);
            return;
        }
        CreateReportFrame cf = new CreateReportFrame(userId, reportDate);
        cf.setVisible(true);
        dispose();
    }

    // ── Helper to trigger chart repaint ─────────────────────────────────────
    private void repaintChart() {
        Component[] comps = getContentPane().getComponents();
        for (Component c : comps) {
            if (c instanceof JScrollPane) {
                JScrollPane sp = (JScrollPane) c;
                JViewport vp = sp.getViewport();
                if (vp.getView() instanceof JPanel) {
                    JPanel body = (JPanel) vp.getView();
                    for (Component child : body.getComponents()) {
                        if (child instanceof JPanel && ((JPanel)child).getBorder() instanceof CompoundBorder) {
                            // crude: the chart card has a compound border and contains a JPanel (the chart)
                            for (Component grand : ((JPanel)child).getComponents()) {
                                if (grand instanceof JPanel && ((JPanel)grand).getComponentCount() == 0) {
                                    grand.repaint();
                                }
                            }
                        }
                    }
                }
            }
        }
        // simpler: just repaint the whole window
        this.repaint();
    }

    // =========================================================================
    //  HELPERS
    // =========================================================================
    private JTextField roField() {
        JTextField f = new JTextField(12);
        f.setEditable(false);
        f.setFont(new Font("Trebuchet MS", Font.PLAIN, 13));
        f.setForeground(C_TEXT);
        f.setBackground(C_CARD);
        f.setBorder(new CompoundBorder(
            new LineBorder(C_LINE, 1),
            new EmptyBorder(4, 8, 4, 8)
        ));
        f.setHorizontalAlignment(JTextField.RIGHT);
        return f;
    }

    /** Lazily initialise and return a read-only field for the given key. */
    private JTextField getRef(String key) {
        switch (key) {
            case "essential":        if (txtEssential     == null) txtEssential     = roField(); return txtEssential;
            case "food":             if (txtFood          == null) txtFood          = roField(); return txtFood;
            case "transportation":   if (txtTransportation== null) txtTransportation= roField(); return txtTransportation;
            case "healthcare":       if (txtHealthcare    == null) txtHealthcare    = roField(); return txtHealthcare;
            case "cravings":         if (txtCravings      == null) txtCravings      = roField(); return txtCravings;
            case "personal_care":    if (txtPersonalCare  == null) txtPersonalCare  = roField(); return txtPersonalCare;
            case "shopping":         if (txtShopping      == null) txtShopping      = roField(); return txtShopping;
            case "emergency":        if (txtEmergency     == null) txtEmergency     = roField(); return txtEmergency;
            case "goals":            if (txtGoals         == null) txtGoals         = roField(); return txtGoals;
            case "debt_paydown":     if (txtDebtPaydown   == null) txtDebtPaydown   = roField(); return txtDebtPaydown;
            case "others":           if (txtOthers        == null) txtOthers        = roField(); return txtOthers;
            case "unallocated_money":if (txtUnallocated   == null) txtUnallocated   = roField(); return txtUnallocated;
            default: return roField();
        }
    }

    private double parse(JTextField f) {
        if (f == null) return 0;
        try {
            String s = f.getText().replace("₱", "").replace(",", "").trim();
            return Double.parseDouble(s);
        } catch (NumberFormatException e) { return 0; }
    }

    private Component vgap(int h) { return Box.createRigidArea(new Dimension(0, h)); }

    private JButton btn(String text, boolean primary) {
        JButton b = new JButton(text) {
            @Override protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                if (primary) g2.setColor(isEnabled() ? C_RED : new Color(0xCCAAAA));
                else         g2.setColor(C_CARD);
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), 6, 6);
                g2.dispose();
                super.paintComponent(g);
            }
        };
        b.setFont(new Font("Trebuchet MS", Font.BOLD, 12));
        b.setForeground(primary ? Color.WHITE : C_RED);
        b.setOpaque(false);
        b.setContentAreaFilled(false);
        b.setBorder(new CompoundBorder(
            new LineBorder(primary ? C_RED : C_LINE, 1),
            new EmptyBorder(7, 20, 7, 20)
        ));
        b.setFocusPainted(false);
        b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        return b;
    }
}