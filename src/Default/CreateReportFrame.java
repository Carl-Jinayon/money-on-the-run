package Default;

import javax.swing.*;
import javax.swing.border.*;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import java.awt.*;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.Map;
import user_defined_classes.ReportHistoryManager;

/**
 * CreateReportFrame — redesigned with a full-vertical single-column layout.
 * No horizontal split pane; the live summary sits at the top as a sticky
 * dashboard card, and the category form flows below it inside a scroll pane.
 * Removing horizontal scroll entirely.
 */
public class CreateReportFrame extends JFrame {

    // ── Palette ───────────────────────────────────────────────────────────────
    private static final Color C_BG        = new Color(0xF5F5F7);
    private static final Color C_CARD      = Color.WHITE;
    private static final Color C_RED       = new Color(0xCC0000);
    private static final Color C_RED_DARK  = new Color(0x8B0000);
    private static final Color C_RED_LIGHT = new Color(0xFFF0F0);
    private static final Color C_ORANGE    = new Color(0xE65100);
    private static final Color C_GREEN     = new Color(0x1B5E20);
    private static final Color C_YELLOW    = new Color(0xF57F17);
    private static final Color C_TEXT      = new Color(0x1C1C1E);
    private static final Color C_SUB      = new Color(0x6E6E73);
    private static final Color C_LINE     = new Color(0xE5E5EA);
    private static final Color C_SEL_BG   = new Color(0xFFE8E8);

    private final int       userId;
    private final LocalDate reportDate;

    // ── Input fields ──────────────────────────────────────────────────────────
    private JTextField txtAllowance;
    private JTextField txtEssential, txtFood, txtTransportation, txtHealthcare;
    private JTextField txtCravings, txtPersonalCare, txtShopping;
    private JTextField txtEmergency, txtGoals, txtDebtPaydown, txtOthers;

    // ── Summary widgets ───────────────────────────────────────────────────────
    private JLabel lblAllowanceAmt, lblExpensesAmt, lblSavingsAmt,
                   lblCashAmt, lblRemainingAmt, lblStatus;
    private JProgressBar barNeeds, barWants, barSavings;
    private JLabel lblNeedsPct, lblWantsPct, lblSavingsPct;

    // ── Constructor ───────────────────────────────────────────────────────────
    public CreateReportFrame(int userId, LocalDate reportDate) {
        this.userId     = userId;
        this.reportDate = reportDate;
        buildUI();
        recalculate();
    }

    // =========================================================================
    //  UI CONSTRUCTION
    // =========================================================================
    private void buildUI() {
        String dateStr = reportDate.format(DateTimeFormatter.ofPattern("MMMM dd, yyyy"));
        setTitle("Daily Report — " + dateStr);
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        setSize(640, 800);
        setMinimumSize(new Dimension(580, 680));
        setResizable(true);
        setLocationRelativeTo(null);
        getContentPane().setBackground(C_BG);
        setLayout(new BorderLayout(0, 0));

        // ── Top header bar ────────────────────────────────────────────────────
        add(buildHeader(dateStr), BorderLayout.NORTH);

        // ── Central: summary card + form in one scroll pane ───────────────────
        JPanel body = new JPanel();
        body.setLayout(new BoxLayout(body, BoxLayout.Y_AXIS));
        body.setBackground(C_BG);
        body.setBorder(new EmptyBorder(12, 16, 12, 16));

        body.add(buildSummaryCard());
        body.add(vgap(10));
        body.add(buildRule50_30_20());
        body.add(vgap(10));
        body.add(buildFormCard());

        JScrollPane scroll = new JScrollPane(body);
        scroll.setBorder(null);
        scroll.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        scroll.getVerticalScrollBar().setUnitIncrement(16);
        scroll.setBackground(C_BG);
        scroll.getViewport().setBackground(C_BG);
        add(scroll, BorderLayout.CENTER);

        // ── Footer ────────────────────────────────────────────────────────────
        add(buildFooter(), BorderLayout.SOUTH);
    }

    // ── Header ────────────────────────────────────────────────────────────────
    private JPanel buildHeader(String dateStr) {
        JPanel p = new JPanel(new BorderLayout()) {
            @Override protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g;
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(C_RED);
                g2.fillRect(0, 0, getWidth(), getHeight());
            }
        };
        p.setOpaque(false);
        p.setBorder(new EmptyBorder(16, 20, 16, 20));

        JLabel title = new JLabel("DAILY REPORT");
        title.setFont(new Font("Trebuchet MS", Font.BOLD, 20));
        title.setForeground(Color.WHITE);

        JLabel date = new JLabel(dateStr);
        date.setFont(new Font("Trebuchet MS", Font.PLAIN, 12));
        date.setForeground(new Color(255, 190, 190));

        JPanel left = new JPanel(new GridLayout(2, 1, 0, 2));
        left.setOpaque(false);
        left.add(title);
        left.add(date);

        lblStatus = new JLabel("  ENTER ALLOWANCE  ");
        lblStatus.setFont(new Font("Trebuchet MS", Font.BOLD, 11));
        lblStatus.setOpaque(true);
        lblStatus.setBackground(new Color(0x5A5A5A));
        lblStatus.setForeground(Color.WHITE);
        lblStatus.setBorder(new EmptyBorder(5, 12, 5, 12));

        p.add(left,      BorderLayout.WEST);
        p.add(lblStatus, BorderLayout.EAST);
        return p;
    }

    // ── Summary Card ─────────────────────────────────────────────────────────
    private JPanel buildSummaryCard() {
        JPanel card = card();
        card.setLayout(new GridLayout(1, 4, 12, 0));
        card.setBorder(new CompoundBorder(
            new LineBorder(C_LINE, 1, true),
            new EmptyBorder(14, 16, 14, 16)
        ));

        lblAllowanceAmt = metricLabel("PHP 0.00", C_RED);
        lblExpensesAmt  = metricLabel("PHP 0.00", C_ORANGE);
        lblSavingsAmt   = metricLabel("PHP 0.00", C_GREEN);
        lblCashAmt      = metricLabel("PHP 0.00", C_TEXT);

        card.add(metricBlock("Allowance",  lblAllowanceAmt));
        card.add(metricBlock("Expenses",   lblExpensesAmt));
        card.add(metricBlock("Savings",    lblSavingsAmt));
        card.add(metricBlock("Cash",       lblCashAmt));
        return card;
    }

    private JPanel metricBlock(String label, JLabel valueLabel) {
        JPanel p = new JPanel(new GridLayout(2, 1, 0, 3));
        p.setOpaque(false);
        JLabel lbl = new JLabel(label);
        lbl.setFont(new Font("Trebuchet MS", Font.PLAIN, 10));
        lbl.setForeground(C_SUB);
        p.add(lbl);
        p.add(valueLabel);
        return p;
    }

    private JLabel metricLabel(String text, Color color) {
        JLabel l = new JLabel(text);
        l.setFont(new Font("Trebuchet MS", Font.BOLD, 14));
        l.setForeground(color);
        return l;
    }

    // ── 50/30/20 Rule Card ───────────────────────────────────────────────────
    private JPanel buildRule50_30_20() {
        JPanel card = card();
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
        card.setBorder(new CompoundBorder(
            new LineBorder(C_LINE, 1, true),
            new EmptyBorder(12, 16, 12, 16)
        ));

        JLabel heading = new JLabel("50 / 30 / 20  Rule");
        heading.setFont(new Font("Trebuchet MS", Font.BOLD, 13));
        heading.setForeground(C_RED);
        heading.setAlignmentX(LEFT_ALIGNMENT);
        card.add(heading);
        card.add(vgap(10));

        lblNeedsPct   = ruleLabel("—");
        lblWantsPct   = ruleLabel("—");
        lblSavingsPct = ruleLabel("—");

        barNeeds   = ruleBar(C_RED);
        barWants   = ruleBar(C_ORANGE);
        barSavings = ruleBar(C_GREEN);

        card.add(ruleRow("Needs",   "50% target", lblNeedsPct,   barNeeds));
        card.add(vgap(8));
        card.add(ruleRow("Wants",   "30% target", lblWantsPct,   barWants));
        card.add(vgap(8));
        card.add(ruleRow("Savings", "20% target", lblSavingsPct, barSavings));
        return card;
    }

    private JPanel ruleRow(String name, String hint, JLabel pct, JProgressBar bar) {
        JPanel p = new JPanel(new BorderLayout(8, 2));
        p.setOpaque(false);
        p.setAlignmentX(LEFT_ALIGNMENT);
        p.setMaximumSize(new Dimension(Integer.MAX_VALUE, 36));

        JLabel nameLbl = new JLabel(name + "  ·  " + hint);
        nameLbl.setFont(new Font("Trebuchet MS", Font.PLAIN, 11));
        nameLbl.setForeground(C_SUB);

        JPanel top = new JPanel(new BorderLayout());
        top.setOpaque(false);
        top.add(nameLbl, BorderLayout.WEST);
        top.add(pct,     BorderLayout.EAST);

        p.add(top, BorderLayout.NORTH);
        p.add(bar, BorderLayout.CENTER);
        return p;
    }

    private JLabel ruleLabel(String t) {
        JLabel l = new JLabel(t);
        l.setFont(new Font("Trebuchet MS", Font.BOLD, 11));
        l.setForeground(C_SUB);
        return l;
    }

    private JProgressBar ruleBar(Color color) {
        JProgressBar b = new JProgressBar(0, 100) {
            @Override protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(new Color(color.getRed(), color.getGreen(), color.getBlue(), 40));
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), getHeight(), getHeight());
                int fw = (int)(getWidth() * getValue() / 100.0);
                if (fw > 0) {
                    g2.setColor(color);
                    g2.fillRoundRect(0, 0, fw, getHeight(), getHeight(), getHeight());
                }
                g2.dispose();
            }
        };
        b.setOpaque(false);
        b.setBorderPainted(false);
        b.setPreferredSize(new Dimension(0, 8));
        b.setMaximumSize(new Dimension(Integer.MAX_VALUE, 8));
        b.setValue(0);
        return b;
    }

    // ── Form Card ─────────────────────────────────────────────────────────────
    private JPanel buildFormCard() {
        txtAllowance = field();

        JPanel card = card();
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
        card.setBorder(new CompoundBorder(
            new LineBorder(C_LINE, 1, true),
            new EmptyBorder(14, 16, 14, 16)
        ));

        // Allowance row (highlighted)
        card.add(allowanceRow());
        card.add(vgap(16));
        card.add(divider());
        card.add(vgap(12));

        // NEEDS
        card.add(sectionHeader("NEEDS", "Target 50%", C_RED));
        card.add(vgap(6));
        card.add(fieldRow("Essential / Necessities", "essential"));
        card.add(fieldRow("Food & Drinks",            "food"));
        card.add(fieldRow("Transportation",            "transportation"));
        card.add(fieldRow("Healthcare",                "healthcare"));
        card.add(vgap(12));
        card.add(divider());
        card.add(vgap(12));

        // WANTS
        card.add(sectionHeader("WANTS", "Target 30%", C_ORANGE));
        card.add(vgap(6));
        card.add(fieldRow("Cravings / Treats", "cravings"));
        card.add(fieldRow("Personal Care",     "personal_care"));
        card.add(fieldRow("Shopping",          "shopping"));
        card.add(vgap(12));
        card.add(divider());
        card.add(vgap(12));

        // SAVINGS
        card.add(sectionHeader("SAVINGS", "Target 20% · capped to remaining balance", C_GREEN));
        card.add(vgap(6));
        card.add(fieldRow("Emergency Fund", "emergency"));
        card.add(fieldRow("Goals",          "goals"));
        card.add(fieldRow("Debt Paydown",   "debt_paydown"));
        card.add(vgap(12));
        card.add(divider());
        card.add(vgap(12));

        // OTHERS
        card.add(sectionHeader("OTHERS", "Miscellaneous", C_SUB));
        card.add(vgap(6));
        card.add(fieldRow("Others", "others"));
        card.add(vgap(8));

        JLabel note = new JLabel("<html><i>Unallocated money is automatically counted in your total savings.</i></html>");
        note.setFont(new Font("Trebuchet MS", Font.ITALIC, 10));
        note.setForeground(C_SUB);
        note.setAlignmentX(LEFT_ALIGNMENT);
        card.add(note);

        return card;
    }

    // ── Allowance highlighted row ─────────────────────────────────────────────
    private JPanel allowanceRow() {
        JPanel p = new JPanel(new BorderLayout(12, 0));
        p.setBackground(C_RED_LIGHT);
        p.setBorder(new CompoundBorder(
            new LineBorder(C_RED, 1, true),
            new EmptyBorder(10, 14, 10, 14)
        ));
        p.setAlignmentX(LEFT_ALIGNMENT);
        p.setMaximumSize(new Dimension(Integer.MAX_VALUE, 60));

        JPanel left = new JPanel(new GridLayout(2, 1, 0, 2));
        left.setOpaque(false);
        JLabel lbl = new JLabel("Allowance / Income  *");
        lbl.setFont(new Font("Trebuchet MS", Font.BOLD, 13));
        lbl.setForeground(C_RED_DARK);
        JLabel sub = new JLabel("Required — anchors your entire report");
        sub.setFont(new Font("Trebuchet MS", Font.ITALIC, 10));
        sub.setForeground(C_RED);
        left.add(lbl); left.add(sub);

        p.add(left,        BorderLayout.WEST);
        p.add(txtAllowance, BorderLayout.EAST);
        return p;
    }

    // ── Section header ────────────────────────────────────────────────────────
    private JPanel sectionHeader(String title, String hint, Color color) {
        JPanel p = new JPanel(new BorderLayout(8, 0));
        p.setOpaque(false);
        p.setAlignmentX(LEFT_ALIGNMENT);
        p.setMaximumSize(new Dimension(Integer.MAX_VALUE, 20));

        JLabel t = new JLabel(title);
        t.setFont(new Font("Trebuchet MS", Font.BOLD, 12));
        t.setForeground(color);

        JPanel dot = new JPanel() {
            @Override protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D)g;
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(color);
                g2.fillOval(0, (getHeight()-8)/2, 8, 8);
            }
        };
        dot.setOpaque(false);
        dot.setPreferredSize(new Dimension(12, 16));

        JLabel h = new JLabel(hint);
        h.setFont(new Font("Trebuchet MS", Font.PLAIN, 10));
        h.setForeground(C_SUB);

        JPanel left = new JPanel(new FlowLayout(FlowLayout.LEFT, 4, 0));
        left.setOpaque(false);
        left.add(dot); left.add(t);

        p.add(left, BorderLayout.WEST);
        p.add(h,    BorderLayout.EAST);
        return p;
    }

    // ── Field row ─────────────────────────────────────────────────────────────
    private JPanel fieldRow(String label, String key) {
        JTextField f = field();
        assignRef(key, f);

        JLabel err = new JLabel();
        err.setFont(new Font("Trebuchet MS", Font.BOLD, 11));
        err.setForeground(new Color(0xE53935));
        err.setPreferredSize(new Dimension(14, 16));

        f.getDocument().addDocumentListener(new DocumentListener() {
            public void insertUpdate(DocumentEvent e)  { liveValidate(f, err); }
            public void removeUpdate(DocumentEvent e)  { liveValidate(f, err); }
            public void changedUpdate(DocumentEvent e) { liveValidate(f, err); }
        });

        JPanel lhs = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        lhs.setOpaque(false);
        JLabel lbl = new JLabel(label);
        lbl.setFont(new Font("Trebuchet MS", Font.PLAIN, 13));
        lbl.setForeground(C_TEXT);
        lhs.add(lbl);

        JPanel rhs = new JPanel(new FlowLayout(FlowLayout.RIGHT, 4, 0));
        rhs.setOpaque(false);
        rhs.add(err);
        rhs.add(f);

        JPanel row = new JPanel(new BorderLayout());
        row.setOpaque(false);
        row.setAlignmentX(LEFT_ALIGNMENT);
        row.setMaximumSize(new Dimension(Integer.MAX_VALUE, 38));
        row.setBorder(new EmptyBorder(3, 0, 3, 0));
        row.add(lhs, BorderLayout.WEST);
        row.add(rhs, BorderLayout.EAST);

        JPanel wrap = new JPanel(new BorderLayout());
        wrap.setOpaque(false);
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

        JButton cancel = btn("Cancel", false);
        JButton save   = btn("Save Report", true);

        cancel.addActionListener(e -> dispose());
        save.addActionListener(e -> saveReport());

        p.add(cancel);
        p.add(save);
        return p;
    }

    // =========================================================================
    //  RECALCULATION
    // =========================================================================
    private void recalculate() {
        double allowance = parse(txtAllowance);
        double needs     = parse(txtEssential) + parse(txtFood)
                         + parse(txtTransportation) + parse(txtHealthcare);
        double wants     = parse(txtCravings) + parse(txtPersonalCare) + parse(txtShopping);
        double others    = parse(txtOthers);
        double expenses  = needs + wants + others;
        double remaining = allowance - expenses;
        double savings   = parse(txtEmergency) + parse(txtGoals) + parse(txtDebtPaydown);
        double deficit   = Math.max(0, -remaining);
        double effSav    = Math.max(0, savings - deficit);
        double cash      = Math.max(0, remaining) - effSav;

        // Summary metric labels
        lblAllowanceAmt.setText(fmt(allowance));
        lblExpensesAmt.setText(fmt(expenses));
        lblSavingsAmt.setText(fmt(effSav));
        lblCashAmt.setText(fmt(cash));
        lblCashAmt.setForeground(cash < 0 ? new Color(0xE53935) : C_GREEN);

        // Remaining badge
        if (allowance <= 0) {
            setBadge("ENTER ALLOWANCE", new Color(0x5A5A5A));
        } else if (remaining < 0) {
            setBadge("⚠  OVER BUDGET", new Color(0xE53935));
        } else if (expenses / allowance >= 0.9) {
            setBadge("⚡  TIGHT", C_YELLOW);
        } else if (expenses / allowance >= 0.5) {
            setBadge("✓  ON TRACK", new Color(0x1565C0));
        } else {
            setBadge("✓  UNDER BUDGET", C_GREEN);
        }

        // 50/30/20 bars
        if (allowance > 0) {
            double np = needs / allowance * 100;
            double wp = wants / allowance * 100;
            double sp = effSav / allowance * 100;
            updateBar(barNeeds,   lblNeedsPct,   np, 50, false);
            updateBar(barWants,   lblWantsPct,   wp, 30, false);
            updateBar(barSavings, lblSavingsPct, sp, 20, true);
        } else {
            barNeeds.setValue(0);   lblNeedsPct.setText("—");   lblNeedsPct.setForeground(C_SUB);
            barWants.setValue(0);   lblWantsPct.setText("—");   lblWantsPct.setForeground(C_SUB);
            barSavings.setValue(0); lblSavingsPct.setText("—"); lblSavingsPct.setForeground(C_SUB);
        }
    }

    private void updateBar(JProgressBar bar, JLabel lbl, double actual, int ideal, boolean isSavings) {
        bar.setValue((int) Math.min(actual, 100));
        lbl.setText(String.format("%.0f%%", actual));
        boolean ok   = isSavings ? actual >= ideal : actual <= ideal;
        boolean warn = isSavings ? (actual >= ideal * 0.5 && actual < ideal)
                                 : (actual > ideal && actual <= ideal * 1.15);
        lbl.setForeground(ok ? C_GREEN : warn ? C_YELLOW : new Color(0xE53935));
    }

    private void setBadge(String text, Color bg) {
        lblStatus.setText("  " + text + "  ");
        lblStatus.setBackground(bg);
    }

    // =========================================================================
    //  SAVE
    // =========================================================================
    private void saveReport() {
        double allowance = parse(txtAllowance);
        if (allowance <= 0) {
            JOptionPane.showMessageDialog(this,
                "Allowance is required and must be greater than ₱0.00.",
                "Allowance Required", JOptionPane.WARNING_MESSAGE);
            txtAllowance.requestFocusInWindow();
            return;
        }
        for (JTextField f : allFields()) {
            if (f != null && !isValid(f.getText().trim())) {
                JOptionPane.showMessageDialog(this,
                    "Please correct all highlighted fields before saving.",
                    "Validation Error", JOptionPane.ERROR_MESSAGE);
                return;
            }
        }

        double needs    = parse(txtEssential) + parse(txtFood) + parse(txtTransportation) + parse(txtHealthcare);
        double wants    = parse(txtCravings) + parse(txtPersonalCare) + parse(txtShopping);
        double others   = parse(txtOthers);
        double expenses = needs + wants + others;
        double remaining = allowance - expenses;
        double savEntered = parse(txtEmergency) + parse(txtGoals) + parse(txtDebtPaydown);

        if (remaining < 0) {
            double deficit  = Math.abs(remaining);
            double effSav   = Math.max(0, savEntered - deficit);
            int ch = JOptionPane.showConfirmDialog(this,
                String.format("⚠ Over budget by ₱%.2f.\n\nExpenses: ₱%.2f  Allowance: ₱%.2f\n" +
                    "Savings entered: ₱%.2f → Effective: ₱%.2f\n\nSave anyway?",
                    deficit, expenses, allowance, savEntered, effSav),
                "Over Budget", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
            if (ch != JOptionPane.YES_OPTION) return;
        }

        if (remaining >= 0 && savEntered > remaining) {
            int ch = JOptionPane.showConfirmDialog(this,
                String.format("Savings (₱%.2f) exceed remaining balance (₱%.2f).\nContinue?",
                    savEntered, remaining),
                "Savings Exceed Balance", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
            if (ch != JOptionPane.YES_OPTION) return;
        }

        try {
            Map<String, Double> data = new HashMap<>();
            data.put("allowance",      parse(txtAllowance));
            data.put("essential",      parse(txtEssential));
            data.put("food",           parse(txtFood));
            data.put("transportation", parse(txtTransportation));
            data.put("healthcare",     parse(txtHealthcare));
            data.put("cravings",       parse(txtCravings));
            data.put("personal_care",  parse(txtPersonalCare));
            data.put("shopping",       parse(txtShopping));
            data.put("emergency",      parse(txtEmergency));
            data.put("goals",          parse(txtGoals));
            data.put("debt_paydown",   parse(txtDebtPaydown));
            data.put("others",         parse(txtOthers));

            boolean ok = ReportHistoryManager.insertReportForDate(userId, reportDate, data);
            if (ok) {
                dispose();
                JOptionPane.showMessageDialog(null, "Report saved successfully!",
                    "Success", JOptionPane.INFORMATION_MESSAGE);
            } else {
                JOptionPane.showMessageDialog(this,
                    "Failed to save — the date may be outside the 7-day window\nor a report already exists.",
                    "Save Failed", JOptionPane.ERROR_MESSAGE);
            }
        } catch (Exception ex) {
            ex.printStackTrace();
            JOptionPane.showMessageDialog(this, "Error: " + ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    // =========================================================================
    //  HELPERS
    // =========================================================================
    private void liveValidate(JTextField f, JLabel err) {
        boolean ok = isValid(f.getText().trim());
        f.setBorder(new CompoundBorder(
            new LineBorder(ok ? C_LINE : new Color(0xE53935), 1),
            new EmptyBorder(4, 8, 4, 8)
        ));
        err.setText(ok ? "" : "!");
        recalculate();
    }

    private boolean isValid(String s) {
        if (s == null || s.isEmpty()) return false;
        try { return Double.parseDouble(s) >= 0; } catch (NumberFormatException e) { return false; }
    }

    private double parse(JTextField f) {
        if (f == null) return 0;
        try { double v = Double.parseDouble(f.getText().trim()); return Math.max(0, v); }
        catch (NumberFormatException e) { return 0; }
    }

    private String fmt(double v) { return String.format("PHP %, .2f", v); }  // or "PHP %.2f"

    private JTextField field() {
        JTextField f = new JTextField("0", 10);
        f.setFont(new Font("Trebuchet MS", Font.PLAIN, 13));
        f.setForeground(C_TEXT);
        f.setBackground(Color.WHITE);
        f.setBorder(new CompoundBorder(
            new LineBorder(C_LINE, 1),
            new EmptyBorder(4, 8, 4, 8)
        ));
        f.setHorizontalAlignment(JTextField.RIGHT);
        f.addFocusListener(new java.awt.event.FocusAdapter() {
            @Override public void focusGained(java.awt.event.FocusEvent e) {
                SwingUtilities.invokeLater(f::selectAll);
            }
        });
        f.getDocument().addDocumentListener(new DocumentListener() {
            public void insertUpdate(DocumentEvent e)  { recalculate(); }
            public void removeUpdate(DocumentEvent e)  { recalculate(); }
            public void changedUpdate(DocumentEvent e) { recalculate(); }
        });
        return f;
    }

    private void assignRef(String key, JTextField f) {
        switch (key) {
            case "essential":      txtEssential      = f; break;
            case "food":           txtFood           = f; break;
            case "transportation": txtTransportation = f; break;
            case "healthcare":     txtHealthcare     = f; break;
            case "cravings":       txtCravings       = f; break;
            case "personal_care":  txtPersonalCare   = f; break;
            case "shopping":       txtShopping       = f; break;
            case "emergency":      txtEmergency      = f; break;
            case "goals":          txtGoals          = f; break;
            case "debt_paydown":   txtDebtPaydown    = f; break;
            case "others":         txtOthers         = f; break;
        }
    }

    private JTextField[] allFields() {
        return new JTextField[]{ txtAllowance, txtEssential, txtFood, txtTransportation,
            txtHealthcare, txtCravings, txtPersonalCare, txtShopping,
            txtEmergency, txtGoals, txtDebtPaydown, txtOthers };
    }

    // ── UI primitives ─────────────────────────────────────────────────────────
    private JPanel card() {
        JPanel p = new JPanel();
        p.setBackground(C_CARD);
        p.setAlignmentX(LEFT_ALIGNMENT);
        p.setMaximumSize(new Dimension(Integer.MAX_VALUE, Integer.MAX_VALUE));
        return p;
    }

    private Component divider() {
        JSeparator s = new JSeparator();
        s.setForeground(C_LINE);
        s.setAlignmentX(LEFT_ALIGNMENT);
        return s;
    }

    private Component vgap(int h) { return Box.createRigidArea(new Dimension(0, h)); }

    private JButton btn(String text, boolean primary) {
        JButton b = new JButton(text) {
            @Override protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(primary ? (isEnabled() ? C_RED : new Color(0xCCAAAA)) : Color.WHITE);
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
            new EmptyBorder(8, 22, 8, 22)
        ));
        b.setFocusPainted(false);
        b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        return b;
    }
}