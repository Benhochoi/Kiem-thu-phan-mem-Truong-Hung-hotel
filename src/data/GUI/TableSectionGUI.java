package data.GUI;

import java.awt.*;
import java.util.Map;
import java.util.regex.Pattern;
import javax.swing.*;
import javax.swing.border.*;
import javax.swing.event.*;
import javax.swing.table.*;

/**
 * TableSectionGUI – xây dựng toàn bộ khu vực bảng dữ liệu trong QuanLyGUI.
 * Bao gồm: panel chứa bảng, form chi tiết, thanh nút action và ô tìm kiếm.
 *
 * Sau khi gọi build(), dùng các getter để lấy reference component
 * và gán lại vào QuanLyGUI (model, table, sorter, searchField, detailBtn*, ...).
 *
 * Callbacks (Runnable) từ QuanLyGUI được truyền vào constructor để giữ
 * nghiệp vụ (CRUD SQL) hoàn toàn trong QuanLyGUI.
 */
public class TableSectionGUI {

    // ─── Theme colors ────────────────────────────────────────────────────────────
    private static final Color GLASS_BORDER = new Color(255, 255, 255, 70);
    private static final Color TEXT_PRIMARY  = Color.WHITE;
    private static final Color ACCENT_SOFT   = new Color(220, 235, 255);
    private static final Color SUCCESS       = new Color(80,  220, 160);
    private static final Color DANGER        = new Color(255, 100, 110);
    private static final Color INFO          = new Color(90,  185, 255);
    private static final Color ROW_EVEN      = new Color(245, 249, 255);
    private static final Color ROW_ODD       = new Color(232, 242, 255);

    // ─── Context + callbacks từ QuanLyGUI ────────────────────────────────────────
    private final QuanLyContext ctx;
    private final Runnable onInsert;   // detailBtnAddNew
    private final Runnable onUpdate;   // detailBtnUpdate
    private final Runnable onDelete;   // detailBtnDelete / hủy phiếu
    private final Runnable onClear;    // detailBtnClear
    private final Runnable onRefresh;  // nút làm mới trong search row

    // ─── Components được expose qua getter ───────────────────────────────────────
    private DefaultTableModel model;
    private JTable table;
    private TableRowSorter<DefaultTableModel> sorter;
    private JTextField searchField;
    private JPanel detailFormPanel;
    private JPanel detailFormWrapper;
    private JButton detailBtnAddNew;
    private JButton detailBtnUpdate;
    private JButton detailBtnDelete;
    private JButton detailBtnClear;

    // ─── Constructor ─────────────────────────────────────────────────────────────
    public TableSectionGUI(
            QuanLyContext ctx,
            Runnable onInsert,
            Runnable onUpdate,
            Runnable onDelete,
            Runnable onClear,
            Runnable onRefresh) {
        this.ctx       = ctx;
        this.onInsert  = onInsert;
        this.onUpdate  = onUpdate;
        this.onDelete  = onDelete;
        this.onClear   = onClear;
        this.onRefresh = onRefresh;
    }

    // ─── Xây dựng và trả về JPanel hoàn chỉnh ───────────────────────────────────
    public JPanel build() {
        return createTableSection();
    }

    // ─── Getters cho QuanLyGUI ───────────────────────────────────────────────────
    public DefaultTableModel getModel()               { return model; }
    public JTable getTable()                          { return table; }
    public TableRowSorter<DefaultTableModel> getSorter() { return sorter; }
    public JTextField getSearchField()                { return searchField; }
    public JPanel getDetailFormPanel()                { return detailFormPanel; }
    public JPanel getDetailFormWrapper()              { return detailFormWrapper; }
    public JButton getDetailBtnAddNew()               { return detailBtnAddNew; }
    public JButton getDetailBtnUpdate()               { return detailBtnUpdate; }
    public JButton getDetailBtnDelete()               { return detailBtnDelete; }
    public JButton getDetailBtnClear()                { return detailBtnClear; }

    // ════════════════════════════════════════════════════════════════════════════
    // TABLE SECTION
    // ════════════════════════════════════════════════════════════════════════════
    private JPanel createTableSection() {
        JPanel section = new JPanel(new BorderLayout()) {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(new Color(255, 255, 255, 28));
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), 12, 12);
                g2.setColor(GLASS_BORDER);
                g2.setStroke(new BasicStroke(1f));
                g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 12, 12);
                g2.dispose();
            }
        };
        section.setOpaque(false);

        // ── Title bar ─────────────────────────────────────────────────────────
        JPanel titleBar = new JPanel(new BorderLayout());
        titleBar.setOpaque(false);
        titleBar.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createMatteBorder(0, 0, 1, 0, new Color(255, 255, 255, 45)),
            new EmptyBorder(10, 16, 10, 16)
        ));
        JPanel titleLeft = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        titleLeft.setOpaque(false);
        JLabel titleIcon = new JLabel("⊟");
        titleIcon.setFont(new Font("SansSerif", Font.PLAIN, 14));
        titleIcon.setForeground(ACCENT_SOFT);
        JLabel titleLabel = new JLabel("Danh Sách Dữ Liệu");
        titleLabel.setFont(new Font("Serif", Font.BOLD, 14));
        titleLabel.setForeground(TEXT_PRIMARY);
        titleLeft.add(titleIcon);
        titleLeft.add(titleLabel);
        titleBar.add(titleLeft, BorderLayout.WEST);
        section.add(titleBar, BorderLayout.NORTH);

        // ── Content ───────────────────────────────────────────────────────────
        JPanel content = new JPanel(new BorderLayout(0, 0));
        content.setOpaque(false);
        content.setBorder(new EmptyBorder(12, 12, 12, 12));

        JPanel detailTop = new JPanel(new BorderLayout());
        detailTop.setOpaque(false);
        detailTop.add(createDetailFormSection(), BorderLayout.CENTER);
        detailTop.add(createDetailActionBar(),   BorderLayout.SOUTH);
        content.add(detailTop, BorderLayout.NORTH);

        // ── Table ─────────────────────────────────────────────────────────────
        model = new DefaultTableModel() {
            @Override
            public boolean isCellEditable(int r, int c) { return false; }
        };
        table  = new JTable(model);
        sorter = new TableRowSorter<>(model);
        table.setRowSorter(sorter);
        styleTable();

        JScrollPane scroll = new JScrollPane(table);
        scroll.setBorder(BorderFactory.createLineBorder(new Color(200, 215, 240), 1));
        scroll.setBackground(Color.WHITE);
        scroll.getViewport().setBackground(Color.WHITE);
        scroll.getVerticalScrollBar().setUI(new DarkScrollBarUI());
        scroll.getHorizontalScrollBar().setUI(new DarkScrollBarUI());
        content.add(scroll, BorderLayout.CENTER);

        section.add(content, BorderLayout.CENTER);
        return section;
    }

    // ════════════════════════════════════════════════════════════════════════════
    // DETAIL FORM SECTION (chứa các field nhập liệu – nội dung do QuanLyGUI điền)
    // ════════════════════════════════════════════════════════════════════════════
    private JPanel createDetailFormSection() {
        JPanel wrapper = new JPanel(new BorderLayout());
        wrapper.setOpaque(false);
        wrapper.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createMatteBorder(1, 0, 0, 0, new Color(255, 255, 255, 45)),
            new EmptyBorder(10, 4, 6, 4)
        ));
        wrapper.setMinimumSize(new Dimension(0, 80));
        // Lưu reference để QuanLyGUI resize động
        detailFormWrapper = wrapper;

        JLabel title = new JLabel("Thông Tin Chi Tiết");
        title.setFont(new Font("Serif", Font.BOLD, 15));
        title.setForeground(TEXT_PRIMARY);
        title.setBorder(new EmptyBorder(0, 4, 8, 4));

        // Panel nội dung form – QuanLyGUI sẽ add component vào đây
        detailFormPanel = new JPanel(new GridBagLayout());
        detailFormPanel.setOpaque(false);

        JScrollPane scroll = new JScrollPane(detailFormPanel);
        scroll.setBorder(null);
        scroll.setOpaque(false);
        scroll.getViewport().setOpaque(false);
        scroll.getVerticalScrollBar().setUI(new DarkScrollBarUI());
        scroll.getHorizontalScrollBar().setUI(new DarkScrollBarUI());

        wrapper.add(title,  BorderLayout.NORTH);
        wrapper.add(scroll, BorderLayout.CENTER);
        return wrapper;
    }

    // ════════════════════════════════════════════════════════════════════════════
    // DETAIL ACTION BAR (nút Thêm/Cập Nhật/Xóa/Làm Trống + thanh tìm kiếm)
    // ════════════════════════════════════════════════════════════════════════════
    private JPanel createDetailActionBar() {
        JPanel wrapper = new JPanel(new BorderLayout(0, 6));
        wrapper.setOpaque(false);

        // ── Hàng nút chức năng ────────────────────────────────────────────────
        JPanel topButtonRow = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 6));
        topButtonRow.setOpaque(false);

        detailBtnAddNew = createActionButton("＋  Thêm Mới", SUCCESS);
        detailBtnUpdate = createActionButton("✓  Cập Nhật",  INFO);
        detailBtnDelete = createActionButton("✕  Xóa",       DANGER);
        detailBtnClear  = createActionButton("□  Làm Trống", ACCENT_SOFT);

        // Gắn callbacks từ QuanLyGUI – giữ nghiệp vụ ở QuanLyGUI
        detailBtnAddNew.addActionListener(e -> onInsert.run());
        detailBtnUpdate.addActionListener(e -> onUpdate.run());
        detailBtnDelete.addActionListener(e -> onDelete.run());
        detailBtnClear.addActionListener(e  -> onClear.run());

        topButtonRow.add(detailBtnAddNew);
        topButtonRow.add(detailBtnUpdate);
        topButtonRow.add(detailBtnDelete);
        topButtonRow.add(detailBtnClear);

        // ── Hàng tìm kiếm ────────────────────────────────────────────────────
        JPanel searchRow = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 4));
        searchRow.setOpaque(false);

        JLabel searchLbl = new JLabel("Tìm kiếm:");
        searchLbl.setForeground(Color.WHITE);
        searchLbl.setFont(new Font("SansSerif", Font.BOLD, 12));

        searchField = new JTextField(24);
        searchField.setDoubleBuffered(true);
        styleTextField(searchField);
        searchField.getDocument().addDocumentListener(new DocumentListener() {
            private void search() {
                if (sorter == null) return;
                String text = searchField.getText().trim();
                sorter.setRowFilter(text.isEmpty()
                    ? null
                    : RowFilter.regexFilter("(?i)" + Pattern.quote(text)));
            }
            @Override public void insertUpdate(DocumentEvent e)  { search(); }
            @Override public void removeUpdate(DocumentEvent e)  { search(); }
            @Override public void changedUpdate(DocumentEvent e) { search(); }
        });

        JButton btnRefresh = createActionButton("↻  Làm Mới", INFO);
        btnRefresh.addActionListener(e -> onRefresh.run());

        searchRow.add(searchLbl);
        searchRow.add(searchField);
        searchRow.add(btnRefresh);

        wrapper.add(topButtonRow, BorderLayout.NORTH);
        wrapper.add(searchRow,   BorderLayout.SOUTH);
        return wrapper;
    }

    // ════════════════════════════════════════════════════════════════════════════
    // TABLE STYLE
    // ════════════════════════════════════════════════════════════════════════════
    private void styleTable() {
        table.setBackground(Color.WHITE);
        table.setForeground(new Color(30, 50, 80));
        table.setFont(new Font("SansSerif", Font.PLAIN, 13));
        table.setRowHeight(36);
        table.setShowGrid(false);
        table.setIntercellSpacing(new Dimension(0, 0));
        table.setSelectionBackground(new Color(60, 140, 240, 50));
        table.setSelectionForeground(new Color(10, 50, 120));
        table.setFillsViewportHeight(true);
        table.setOpaque(true);

        JTableHeader header = table.getTableHeader();
        header.setBackground(new Color(40, 80, 160));
        header.setForeground(Color.WHITE);
        header.setFont(new Font("SansSerif", Font.BOLD, 12));
        header.setBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, new Color(60, 100, 200)));
        header.setReorderingAllowed(false);
        header.setPreferredSize(new Dimension(0, 36));

        table.setDefaultRenderer(Object.class, new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable t, Object value,
                    boolean isSelected, boolean hasFocus, int row, int col) {
                super.getTableCellRendererComponent(t, value, isSelected, hasFocus, row, col);
                if (isSelected) {
                    setBackground(new Color(60, 140, 240, 50));
                    setForeground(new Color(10, 60, 140));
                } else {
                    setBackground(row % 2 == 0 ? ROW_EVEN : ROW_ODD);
                    setForeground(new Color(30, 50, 80));
                }
                setBorder(new EmptyBorder(0, 14, 0, 14));
                return this;
            }
        });
    }

    // ════════════════════════════════════════════════════════════════════════════
    // HELPERS
    // ════════════════════════════════════════════════════════════════════════════
    private JButton createActionButton(String text, Color accentColor) {
        JButton btn = new JButton(text) {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                Color bg = getModel().isRollover()
                    ? new Color(accentColor.getRed(), accentColor.getGreen(), accentColor.getBlue(), 50)
                    : new Color(255, 255, 255, 22);
                g2.setColor(bg);
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), 8, 8);
                g2.setColor(getModel().isRollover()
                    ? new Color(accentColor.getRed(), accentColor.getGreen(), accentColor.getBlue(), 140)
                    : new Color(255, 255, 255, 60));
                g2.setStroke(new BasicStroke(1f));
                g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 8, 8);
                g2.dispose();
                super.paintComponent(g);
            }
        };
        btn.setFont(new Font("SansSerif", Font.PLAIN, 12));
        btn.setForeground(Color.WHITE);
        btn.setContentAreaFilled(false);
        btn.setBorderPainted(false);
        btn.setFocusPainted(false);
        btn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        btn.setBorder(new EmptyBorder(5, 14, 5, 14));
        return btn;
    }

    private void styleTextField(JTextField field) {
        field.setOpaque(true);
        field.setBackground(Color.WHITE);
        field.setForeground(new Color(30, 50, 80));
        field.setCaretColor(new Color(30, 50, 80));
        field.setDisabledTextColor(new Color(30, 50, 80));
        field.setFont(new Font("SansSerif", Font.PLAIN, 12));
        field.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(Color.WHITE, 1, true),
            new EmptyBorder(4, 10, 4, 10)
        ));
    }
}
