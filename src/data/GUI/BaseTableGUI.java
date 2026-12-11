package data.GUI;

import data.quanlynhanghi_khachsan;
import java.awt.*;
import java.sql.*;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;
import javax.swing.*;
import javax.swing.border.*;
import javax.swing.event.*;
import javax.swing.table.*;

public abstract class BaseTableGUI extends JPanel {

    // ─── Theme colors ─────────────────────────────────────────────────────────
    protected static final Color GLASS_BORDER = new Color(255, 255, 255, 70);
    protected static final Color TEXT_PRIMARY  = Color.WHITE;
    protected static final Color TEXT_MUTED    = new Color(200, 225, 255, 180);
    protected static final Color ACCENT_SOFT   = new Color(220, 235, 255);
    protected static final Color SUCCESS       = new Color(80,  220, 160);
    protected static final Color DANGER        = new Color(255, 100, 110);
    protected static final Color INFO          = new Color(90,  185, 255);
    protected static final Color ROW_EVEN      = new Color(245, 249, 255);
    protected static final Color ROW_ODD       = new Color(232, 242, 255);

    // ─── Context ──────────────────────────────────────────────────────────────
    protected final QuanLyContext ctx;

    // ─── Table components ─────────────────────────────────────────────────────
    protected DefaultTableModel model;
    protected JTable table;
    protected TableRowSorter<DefaultTableModel> sorter;
    protected JTextField searchField;

    // ─── Detail form ──────────────────────────────────────────────────────────
    protected JPanel detailFormPanel;
    protected JPanel detailFormWrapper;
    protected JButton detailBtnAddNew;
    protected JButton detailBtnUpdate;
    protected JButton detailBtnDelete;
    protected JButton detailBtnClear;
    protected final Map<String, JComponent> detailFields = new LinkedHashMap<>();
    protected String editingPrimaryKeyValue = null;

    // ════════════════════════════════════════════════════════════════════════════
    // ABSTRACT – subclass BẮT BUỘC override
    // ════════════════════════════════════════════════════════════════════════════
    /** Key logic dùng trong phân quyền – VD: "NhanVien" */
    protected abstract String getTableKey();

    /** Tên bảng trong SQL Server – VD: "NhanVien" */
    protected abstract String getSqlTableName();

    /** Tên cột khóa chính – VD: "MaNhanVien" */
    protected abstract String getPrimaryKeyColumn();

    /**
     * Danh sách các cột muốn ẩn khỏi bảng VÀ form nhập liệu.
     * Subclass override để thêm cột cần ẩn, không phân biệt hoa/thường.
     * VD: return new HashSet<>(java.util.Arrays.asList("TenKhachHang"));
     */
    protected Set<String> getHiddenColumns() {
        return new HashSet<>();
    }

    // ════════════════════════════════════════════════════════════════════════════
    // CONSTRUCTOR
    // ════════════════════════════════════════════════════════════════════════════
    public BaseTableGUI(QuanLyContext ctx) {
        this.ctx = ctx;
        setOpaque(false);
        setLayout(new BorderLayout());
        buildLayout();
        reload();
    }

    // ════════════════════════════════════════════════════════════════════════════
    // BUILD LAYOUT
    // ════════════════════════════════════════════════════════════════════════════
    private void buildLayout() {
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
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };
        table  = new JTable(model);
        sorter = new TableRowSorter<>(model);
        table.setRowSorter(sorter);
        styleTable();

        table.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) fillDetailFormFromSelectedRow();
        });

        JScrollPane scroll = new JScrollPane(table);
        scroll.setBorder(BorderFactory.createLineBorder(new Color(200, 215, 240), 1));
        scroll.setBackground(Color.WHITE);
        scroll.getViewport().setBackground(Color.WHITE);
        scroll.getVerticalScrollBar().setUI(new DarkScrollBarUI());
        scroll.getHorizontalScrollBar().setUI(new DarkScrollBarUI());
        content.add(scroll, BorderLayout.CENTER);

        section.add(content, BorderLayout.CENTER);
        add(section, BorderLayout.CENTER);
    }

    // ════════════════════════════════════════════════════════════════════════════
    // DETAIL FORM SECTION
    // ════════════════════════════════════════════════════════════════════════════
    private JPanel createDetailFormSection() {
        JPanel wrapper = new JPanel(new BorderLayout());
        wrapper.setOpaque(false);
        wrapper.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createMatteBorder(1, 0, 0, 0, new Color(255, 255, 255, 45)),
            new EmptyBorder(10, 4, 6, 4)
        ));
        wrapper.setMinimumSize(new Dimension(0, 80));
        detailFormWrapper = wrapper;

        JLabel title = new JLabel("Thông Tin Chi Tiết");
        title.setFont(new Font("Serif", Font.BOLD, 15));
        title.setForeground(TEXT_PRIMARY);
        title.setBorder(new EmptyBorder(0, 4, 8, 4));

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
    // DETAIL ACTION BAR
    // ════════════════════════════════════════════════════════════════════════════
    private JPanel createDetailActionBar() {
        JPanel wrapper = new JPanel(new BorderLayout(0, 6));
        wrapper.setOpaque(false);

        JPanel topButtonRow = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 6));
        topButtonRow.setOpaque(false);

        detailBtnAddNew = createActionButton("＋  Thêm Mới", SUCCESS);
        detailBtnUpdate = createActionButton("✓  Cập Nhật",  INFO);
        detailBtnDelete = createActionButton("✕  Xóa",       DANGER);
        detailBtnClear  = createActionButton("□  Làm Trống", ACCENT_SOFT);

        detailBtnAddNew.addActionListener(e -> insert());
        detailBtnUpdate.addActionListener(e -> update());
        detailBtnDelete.addActionListener(e -> delete());
        detailBtnClear.addActionListener(e  -> clearDetailForm());

        topButtonRow.add(detailBtnAddNew);
        topButtonRow.add(detailBtnUpdate);
        topButtonRow.add(detailBtnDelete);
        topButtonRow.add(detailBtnClear);

        // ── Search row ────────────────────────────────────────────────────────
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
        btnRefresh.addActionListener(e -> {
            reload();
            ctx.setStatus("Đã làm mới dữ liệu.");
        });

        searchRow.add(searchLbl);
        searchRow.add(searchField);
        searchRow.add(btnRefresh);

        wrapper.add(topButtonRow, BorderLayout.NORTH);
        wrapper.add(searchRow,   BorderLayout.SOUTH);
        return wrapper;
    }

    // ════════════════════════════════════════════════════════════════════════════
    // RELOAD – subclass có thể override (VD: PhieuThueGUI)
    // ════════════════════════════════════════════════════════════════════════════
    public void reload() {
        syncDetailButtons();
        if (sorter != null) sorter.setRowFilter(null);
        if (searchField != null) searchField.setText("");
        reloadSqlTable();
        buildDetailFormForCurrentTable();
        editingPrimaryKeyValue = null;
    }

    protected void reloadSqlTable() {
        String tableName = getSqlTableName();
        String pk        = getPrimaryKeyColumn();
        if (tableName == null || pk == null) return;

        model.setRowCount(0);
        model.setColumnCount(0);
        String sql = "SELECT * FROM dbo." + q(tableName) + " ORDER BY " + q(pk);

        try (Connection con = quanlynhanghi_khachsan.getConnection();
             PreparedStatement ps = con.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            ResultSetMetaData md = rs.getMetaData();
            int colCount = md.getColumnCount();
            for (int i = 1; i <= colCount; i++) model.addColumn(md.getColumnName(i));

            while (rs.next()) {
                Object[] row = new Object[colCount];
                for (int i = 1; i <= colCount; i++) row[i - 1] = rs.getObject(i);
                model.addRow(row);
            }
        } catch (Exception e) {
            CustomDialog.showError(ctx.getFrame(),
                "Không tải được bảng " + tableName + ":\n" + e.getMessage());
        }

        // Ẩn các cột được chỉ định bởi getHiddenColumns()
        Set<String> hidden = getHiddenColumns();
        if (!hidden.isEmpty() && table != null) {
            for (String colName : hidden) {
                int colIdx = model.findColumn(colName);
                if (colIdx >= 0) {
                    javax.swing.table.TableColumn tc = table.getColumnModel().getColumn(colIdx);
                    tc.setMinWidth(0);
                    tc.setMaxWidth(0);
                    tc.setPreferredWidth(0);
                    tc.setWidth(0);
                    tc.setResizable(false);
                }
            }
        }
    }

    // ════════════════════════════════════════════════════════════════════════════
    // BUILD DETAIL FORM
    // ════════════════════════════════════════════════════════════════════════════
    protected void buildDetailFormForCurrentTable() {
        if (detailFormPanel == null || model == null) return;

        detailFields.clear();
        detailFormPanel.removeAll();

        if (model.getColumnCount() == 0) {
            JLabel empty = new JLabel("Chọn một mục ở menu bên trái để xem thông tin chi tiết.");
            empty.setForeground(Color.WHITE);
            empty.setFont(new Font("SansSerif", Font.ITALIC, 13));
            detailFormPanel.add(empty);
            detailFormPanel.revalidate();
            detailFormPanel.repaint();
            return;
        }

        GridBagConstraints g = new GridBagConstraints();
        g.insets  = new Insets(4, 6, 4, 6);
        g.fill    = GridBagConstraints.HORIZONTAL;
        g.weightx = 1;

        int columnCount = model.getColumnCount();
        Set<String> hidden = getHiddenColumns();
        int visibleIndex = 0;

        for (int i = 0; i < columnCount; i++) {
            String columnName = model.getColumnName(i);

            if (!hidden.isEmpty()) {
                boolean shouldHide = false;
                for (String h : hidden) {
                    if (h.equalsIgnoreCase(columnName)) { shouldHide = true; break; }
                }
                if (shouldHide) continue;
            }

            JLabel lbl = new JLabel(getVietnameseColumnLabel(columnName) + ":");
            lbl.setForeground(Color.WHITE);
            lbl.setFont(new Font("SansSerif", Font.BOLD, 12));

            JComponent field = createDetailInput(columnName);
            detailFields.put(columnName, field);

            int row   = visibleIndex / 3;
            int group = visibleIndex % 3;
            visibleIndex++;

            g.gridx  = group * 2;
            g.gridy  = row;
            g.weightx = 0;
            detailFormPanel.add(lbl, g);

            g.gridx  = group * 2 + 1;
            g.gridy  = row;
            g.weightx = 1;
            detailFormPanel.add(field, g);
        }

        detailFormPanel.revalidate();
        detailFormPanel.repaint();

        // Auto-fill PK for KhachHang, NhanVien, HangHoa, NhaCungCap on initial load
        String tableName = getSqlTableName();
        String pk = getPrimaryKeyColumn();
        if ("KhachHang".equals(tableName) && pk != null) {
            JComponent comp = detailFields.get(pk);
            if (comp instanceof JTextField) {
                ((JTextField) comp).setText(data.KhachHang.taoMaKhachMoi());
            }
        } else if ("NhanVien".equals(tableName) && pk != null) {
            JComponent comp = detailFields.get(pk);
            if (comp instanceof JTextField) {
                ((JTextField) comp).setText(data.NhanVien.taoMaNhanVienMoi());
            }
        } else if ("HangHoa".equals(tableName) && pk != null) {
            JComponent comp = detailFields.get(pk);
            if (comp instanceof JTextField) {
                ((JTextField) comp).setText(data.HangHoa.taoMaHangHoaMoi());
            }
        } else if ("NhaCungCap".equals(tableName) && pk != null) {
            JComponent comp = detailFields.get(pk);
            if (comp instanceof JTextField) {
                ((JTextField) comp).setText(data.NhaCungCap.taoMaNccMoi());
            }
        }

        if (detailFormWrapper != null && visibleIndex > 0) {
            final int COLS_PER_ROW = 3;
            final int ROW_HEIGHT   = 36;
            final int TITLE_H      = 32;
            final int PADDING      = 20;
            int numRows = (int) Math.ceil((double) visibleIndex / COLS_PER_ROW);
            int needed  = TITLE_H + numRows * ROW_HEIGHT + PADDING;
            int clamped = Math.max(100, Math.min(needed, 320));
            detailFormWrapper.setPreferredSize(new Dimension(0, clamped));
            detailFormWrapper.revalidate();
        }
    }

    // ════════════════════════════════════════════════════════════════════════════
    // FILL / CLEAR DETAIL FORM
    // ════════════════════════════════════════════════════════════════════════════
    protected void fillDetailFormFromSelectedRow() {
        if (table == null || model == null || detailFields == null) return;
        int viewRow = table.getSelectedRow();
        if (viewRow < 0) return;
        int modelRow = table.convertRowIndexToModel(viewRow);

        String pk      = getEffectivePrimaryKeyColumn();
        int    pkIndex = model.findColumn(pk);
        if (pkIndex >= 0) {
            Object pkValue = model.getValueAt(modelRow, pkIndex);
            editingPrimaryKeyValue = pkValue == null ? null : String.valueOf(pkValue).trim();
        } else {
            editingPrimaryKeyValue = null;
        }

        for (int i = 0; i < model.getColumnCount(); i++) {
            String     columnName = model.getColumnName(i);
            Object     value      = model.getValueAt(modelRow, i);
            String     text       = value == null ? "" : String.valueOf(value);
            JComponent comp       = detailFields.get(columnName);

            if (comp instanceof JTextField) {
                JTextField txt = (JTextField) comp;
                txt.setText(text);
                // Khi chọn dòng trong bảng TaiKhoan: khóa trường username
                if ("TaiKhoan".equals(getTableKey())
                        && columnName.equalsIgnoreCase(getEffectivePrimaryKeyColumn())) {
                    txt.setEditable(false);
                }
            } else if (comp instanceof JPasswordField) {
                ((JPasswordField) comp).setText(text);
            } else if (comp instanceof JComboBox) {
                setComboSelectedValue((JComboBox<?>) comp, text);
            }
        }
    }

    protected void clearDetailForm() {
        editingPrimaryKeyValue = null;
        for (Map.Entry<String, JComponent> entry : detailFields.entrySet()) {
            String     columnName = entry.getKey();
            JComponent comp       = entry.getValue();
            if (comp instanceof JTextField) {
                JTextField txt = (JTextField) comp;
                txt.setText("");
                // Bảng có PK người nhập: cho phép nhập lại
                if (allowEditPK() && columnName.equalsIgnoreCase(getEffectivePrimaryKeyColumn())) {
                    txt.setEditable(true);
                }
            } else if (comp instanceof JPasswordField) {
                ((JPasswordField) comp).setText("");
            } else if (comp instanceof JComboBox) {
                JComboBox<?> combo = (JComboBox<?>) comp;
                if (combo.getItemCount() > 0) combo.setSelectedIndex(0);
            }
        }

        // Auto-fill PK for KhachHang, NhanVien, HangHoa, NhaCungCap when form is cleared
        String tableName = getSqlTableName();
        String pk = getPrimaryKeyColumn();
        if ("KhachHang".equals(tableName) && pk != null) {
            JComponent comp = detailFields.get(pk);
            if (comp instanceof JTextField) {
                ((JTextField) comp).setText(data.KhachHang.taoMaKhachMoi());
            }
        } else if ("NhanVien".equals(tableName) && pk != null) {
            JComponent comp = detailFields.get(pk);
            if (comp instanceof JTextField) {
                ((JTextField) comp).setText(data.NhanVien.taoMaNhanVienMoi());
            }
        } else if ("HangHoa".equals(tableName) && pk != null) {
            JComponent comp = detailFields.get(pk);
            if (comp instanceof JTextField) {
                ((JTextField) comp).setText(data.HangHoa.taoMaHangHoaMoi());
            }
        } else if ("NhaCungCap".equals(tableName) && pk != null) {
            JComponent comp = detailFields.get(pk);
            if (comp instanceof JTextField) {
                ((JTextField) comp).setText(data.NhaCungCap.taoMaNccMoi());
            }
        }

        if (table != null) table.clearSelection();
        ctx.setStatus("Đã làm trống form nhập liệu.");
    }

    // ════════════════════════════════════════════════════════════════════════════
    // CRUD – subclass có thể override
    // ════════════════════════════════════════════════════════════════════════════
    protected void insert() {
        if (!canModify()) return;

        String tableName = getSqlTableName();
        String pk        = getPrimaryKeyColumn();
        if (tableName == null || pk == null) {
            CustomDialog.showInfo(ctx.getFrame(), "Vui lòng chọn một bảng trước khi thêm mới!",
                "Thông Báo");
            return;
        }

        // Auto-generate PK for KhachHang, NhanVien, HangHoa, NhaCungCap if empty/null before inserting
        if ("KhachHang".equals(tableName) && pk != null) {
            JComponent comp = detailFields.get(pk);
            if (comp instanceof JTextField) {
                JTextField txt = (JTextField) comp;
                if (txt.getText().trim().isEmpty()) {
                    txt.setText(data.KhachHang.taoMaKhachMoi());
                }
            }
        } else if ("NhanVien".equals(tableName) && pk != null) {
            JComponent comp = detailFields.get(pk);
            if (comp instanceof JTextField) {
                JTextField txt = (JTextField) comp;
                if (txt.getText().trim().isEmpty()) {
                    txt.setText(data.NhanVien.taoMaNhanVienMoi());
                }
            }
        } else if ("HangHoa".equals(tableName) && pk != null) {
            JComponent comp = detailFields.get(pk);
            if (comp instanceof JTextField) {
                JTextField txt = (JTextField) comp;
                if (txt.getText().trim().isEmpty()) {
                    txt.setText(data.HangHoa.taoMaHangHoaMoi());
                }
            }
        } else if ("NhaCungCap".equals(tableName) && pk != null) {
            JComponent comp = detailFields.get(pk);
            if (comp instanceof JTextField) {
                JTextField txt = (JTextField) comp;
                if (txt.getText().trim().isEmpty()) {
                    txt.setText(data.NhaCungCap.taoMaNccMoi());
                }
            }
        }

        java.util.List<String> cols = new java.util.ArrayList<>();
        java.util.List<Object> vals = new java.util.ArrayList<>();

        for (int i = 0; i < model.getColumnCount(); i++) {
            String     col  = model.getColumnName(i);
            JComponent comp = detailFields.get(col);
            if (comp == null) continue;
            Object value = getDetailValue(comp);
            if (col.equalsIgnoreCase(pk) && value == null) continue;
            cols.add(col);
            vals.add(value);
        }

        // If table is KhachHang, dynamically add TenKhachHang (which is hidden) to columns & values
        if ("KhachHang".equals(tableName)) {
            boolean hasTenKH = false;
            for (String col : cols) {
                if (col.equalsIgnoreCase("TenKhachHang")) {
                    hasTenKH = true;
                    break;
                }
            }
            if (!hasTenKH) {
                String hoTenVal = "";
                for (int j = 0; j < cols.size(); j++) {
                    if (cols.get(j).equalsIgnoreCase("HoTen")) {
                        Object obj = vals.get(j);
                        hoTenVal = obj == null ? "" : String.valueOf(obj);
                        break;
                    }
                }
                cols.add("TenKhachHang");
                vals.add(generateTenKhachHang(hoTenVal));
            }
        }

        if (cols.isEmpty()) {
            CustomDialog.showInfo(ctx.getFrame(), "Không có dữ liệu để thêm!",
                "Thông Báo");
            return;
        }

        StringBuilder sql = new StringBuilder();
        sql.append("INSERT INTO dbo.").append(q(tableName)).append(" (");
        for (int i = 0; i < cols.size(); i++) {
            if (i > 0) sql.append(", ");
            sql.append(q(cols.get(i)));
        }
        sql.append(") VALUES (");
        for (int i = 0; i < cols.size(); i++) {
            if (i > 0) sql.append(", ");
            sql.append("?");
        }
        sql.append(")");

        try (Connection con = quanlynhanghi_khachsan.getConnection();
             PreparedStatement ps = con.prepareStatement(sql.toString())) {
            for (int i = 0; i < vals.size(); i++) ps.setObject(i + 1, vals.get(i));
            ps.executeUpdate();
            CustomDialog.showSuccess(ctx.getFrame(), "Thêm mới dữ liệu thành công!");
            reload();
            ctx.setStatus("Đã thêm mới vào bảng " + tableName + ".");
        } catch (Exception e) {
            CustomDialog.showError(ctx.getFrame(),
                "Lỗi thêm mới dữ liệu:\n" + e.getMessage());
        }
    }

    protected void update() {
        if (!canModify()) return;

        String tableName = getSqlTableName();
        String pk        = getEffectivePrimaryKeyColumn();
        if (tableName == null || pk == null) {
            CustomDialog.showError(ctx.getFrame(), "Không xác định được bảng hoặc khóa chính!");
            return;
        }

        Object pkValueFromForm = getDetailValueByColumn(pk);
        if (pkValueFromForm != null && !String.valueOf(pkValueFromForm).trim().isEmpty()) {
            editingPrimaryKeyValue = String.valueOf(pkValueFromForm).trim();
        }
        if (editingPrimaryKeyValue == null || editingPrimaryKeyValue.trim().isEmpty()) {
            loadPrimaryKeyFromSelectedRow();
        }
        if (editingPrimaryKeyValue == null || editingPrimaryKeyValue.trim().isEmpty()) {
            CustomDialog.showInfo(ctx.getFrame(),
                "Chưa xác định được khóa chính để cập nhật.\n"
                + "Hãy bấm chọn một dòng trong bảng, sau đó sửa thông tin trên form.",
                "Thông Báo");
            return;
        }

        java.util.List<String> cols = new java.util.ArrayList<>();
        java.util.List<Object> vals = new java.util.ArrayList<>();
        for (int i = 0; i < model.getColumnCount(); i++) {
            String col = model.getColumnName(i);
            if (col.equalsIgnoreCase(pk)) continue;
            JComponent comp = detailFields.get(col);
            if (comp == null) continue;
            cols.add(col);
            vals.add(getDetailValue(comp));
        }

        if (cols.isEmpty()) {
            CustomDialog.showInfo(ctx.getFrame(), "Không có dữ liệu để cập nhật!",
                "Thông Báo");
            return;
        }

        StringBuilder sql = new StringBuilder();
        sql.append("UPDATE dbo.").append(q(tableName)).append(" SET ");
        for (int i = 0; i < cols.size(); i++) {
            if (i > 0) sql.append(", ");
            sql.append(q(cols.get(i))).append("=?");
        }
        sql.append(" WHERE ").append(q(pk)).append("=?");

        try (Connection con = quanlynhanghi_khachsan.getConnection();
             PreparedStatement ps = con.prepareStatement(sql.toString())) {
            int index = 1;
            for (Object v : vals) ps.setObject(index++, v);
            ps.setObject(index, editingPrimaryKeyValue);
            int rows = ps.executeUpdate();
            if (rows > 0) {
                CustomDialog.showSuccess(ctx.getFrame(), "Cập nhật dữ liệu thành công!");
                reload();
                ctx.setStatus("Đã cập nhật dữ liệu trong SQL.");
            } else {
                CustomDialog.showInfo(ctx.getFrame(),
                    "Không có dòng nào được cập nhật.\nKhóa chính: " + editingPrimaryKeyValue,
                    "Không cập nhật được");
            }
        } catch (Exception e) {
            CustomDialog.showError(ctx.getFrame(),
                "Lỗi cập nhật dữ liệu:\n" + e.getMessage());
        }
    }

    protected void delete() {
        if (!canModify()) return;

        String tableName = getSqlTableName();
        String pk        = getPrimaryKeyColumn();

        if (tableName == null || pk == null || editingPrimaryKeyValue == null) {
            CustomDialog.showInfo(ctx.getFrame(),
                "Vui lòng chọn một dòng trong bảng trước khi xóa!",
                "Thông Báo");
            return;
        }

        boolean confirm = CustomDialog.showConfirm(ctx.getFrame(),
            "Bạn có chắc chắn muốn xóa bản ghi đang chọn?",
            "Xác Nhận Xóa");
        if (!confirm) return;

        String sql = "DELETE FROM dbo." + q(tableName) + " WHERE " + q(pk) + "=?";
        try (Connection con = quanlynhanghi_khachsan.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setObject(1, editingPrimaryKeyValue);
            ps.executeUpdate();
            CustomDialog.showSuccess(ctx.getFrame(), "Xóa dữ liệu thành công!");
            reload();
            ctx.setStatus("Đã xóa bản ghi khỏi bảng " + tableName + ".");
        } catch (Exception e) {
            CustomDialog.showError(ctx.getFrame(),
                "Lỗi xóa dữ liệu:\n" + e.getMessage());
        }
    }

    // ════════════════════════════════════════════════════════════════════════════
    // BUTTON SYNC
    // ════════════════════════════════════════════════════════════════════════════
    protected void syncDetailButtons() {
        if (detailBtnAddNew == null) return;
        boolean canModify = ctx.canModifyTable(getTableKey());
        String tip = canModify ? null : "Quyền " + ctx.getRoleDisplayName() + " chỉ được xem mục này";

        detailBtnAddNew.setVisible(canModify);   detailBtnAddNew.setEnabled(canModify);
        detailBtnUpdate.setVisible(canModify);   detailBtnUpdate.setEnabled(canModify);
        detailBtnDelete.setVisible(canModify);   detailBtnDelete.setEnabled(canModify);
        detailBtnClear.setVisible(canModify);    detailBtnClear.setEnabled(canModify);

        if (!canModify) {
            detailBtnAddNew.setToolTipText(tip);
            detailBtnUpdate.setToolTipText(tip);
            detailBtnDelete.setToolTipText(tip);
            detailBtnClear.setToolTipText(tip);
        }
    }

    // ════════════════════════════════════════════════════════════════════════════
    // DETAIL INPUT – subclass có thể override để tùy chỉnh input field
    // ════════════════════════════════════════════════════════════════════════════
    protected JComponent createDetailInput(String columnName) {
        String lower = columnName.toLowerCase();

        // Combo cho vai trò
        if (lower.contains("vaitro") || lower.contains("role")) {
            JComboBox<String> combo = new JComboBox<>(
                new String[]{"ADMIN", "QUAN_LY", "LE_TAN", "NHANVIEN", "STAFF"});
            styleDetailCombo(combo);
            return combo;
        }

        // Combo cho trạng thái / tình trạng / phương thức thanh toán
        if (lower.contains("trangthai") || lower.contains("tinhtrang")
                || lower.contains("trangthaithanhtoan") || lower.contains("phuongthucthanhtoan")) {
            String[] options = getStatusOptions(lower);
            JComboBox<String> combo = new JComboBox<>(options);
            styleDetailCombo(combo);
            return combo;
        }

        // TextField mặc định
        JTextField txt = new JTextField();
        boolean isPrimaryKeyField = columnName.equalsIgnoreCase(getEffectivePrimaryKeyColumn());
        txt.setEditable(!isPrimaryKeyField || allowEditPK());
        txt.setFont(new Font("SansSerif", Font.PLAIN, 12));
        txt.setForeground(new Color(30, 50, 80));
        txt.setBackground(Color.WHITE);
        txt.setDisabledTextColor(new Color(30, 50, 80));
        txt.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(new Color(210, 225, 245), 1, true),
            new EmptyBorder(5, 8, 5, 8)
        ));
        return txt;
    }

    /** Trả về danh sách option cho combo trạng thái theo bảng */
    protected String[] getStatusOptions(String columnLower) {
        return new String[]{"Hoạt động", "Khóa"};
    }

    /** Subclass override nếu PK có thể được người dùng nhập (VD: TaiKhoan, Phong) */
    protected boolean allowEditPK() { return false; }

    protected void styleDetailCombo(JComboBox<String> combo) {
        combo.setFont(new Font("SansSerif", Font.PLAIN, 12));
        combo.setForeground(new Color(30, 50, 80));
        combo.setBackground(Color.WHITE);
        combo.setBorder(BorderFactory.createLineBorder(new Color(210, 225, 245), 1, true));
    }

    // ════════════════════════════════════════════════════════════════════════════
    // HELPERS
    // ════════════════════════════════════════════════════════════════════════════
    protected boolean canModify() {
        if (!ctx.canModifyTable(getTableKey())) {
            CustomDialog.showInfo(ctx.getFrame(),
                "Quyền " + ctx.getRoleDisplayName() + " không được phép thao tác mục này!",
                "Không Đủ Quyền");
            return false;
        }
        return true;
    }

    protected String getEffectivePrimaryKeyColumn() {
        String pk = getPrimaryKeyColumn();
        if (model != null && pk != null && model.findColumn(pk) >= 0) return pk;
        if (model != null && model.getColumnCount() > 0) return model.getColumnName(0);
        return pk;
    }

    protected boolean loadPrimaryKeyFromSelectedRow() {
        if (table == null || model == null) return false;
        int viewRow = table.getSelectedRow();
        if (viewRow < 0) return false;
        int modelRow = table.convertRowIndexToModel(viewRow);
        String pk      = getPrimaryKeyColumn();
        int    pkIndex = model.findColumn(pk);
        if (pkIndex < 0 && model.getColumnCount() > 0) pkIndex = 0;
        if (pkIndex < 0) return false;
        Object pkValue = model.getValueAt(modelRow, pkIndex);
        editingPrimaryKeyValue = pkValue == null ? null : String.valueOf(pkValue).trim();
        return editingPrimaryKeyValue != null && !editingPrimaryKeyValue.isEmpty();
    }

    protected Object getDetailValue(JComponent comp) {
        if (comp instanceof JPasswordField) {
            String text = new String(((JPasswordField) comp).getPassword()).trim();
            return text.isEmpty() ? null : text;
        }
        if (comp instanceof JTextField) {
            String text = ((JTextField) comp).getText().trim();
            return text.isEmpty() ? null : text;
        }
        if (comp instanceof JComboBox) {
            Object selected = ((JComboBox<?>) comp).getSelectedItem();
            if (selected == null) return null;
            String text = selected.toString().trim();
            return text.isEmpty() ? null : text;
        }
        return null;
    }

    protected Object getDetailValueByColumn(String columnName) {
        JComponent comp = detailFields.get(columnName);
        if (comp == null) return null;
        return getDetailValue(comp);
    }

    protected String getColumnNameByDetailComponent(JComponent target) {
        for (Map.Entry<String, JComponent> entry : detailFields.entrySet()) {
            if (entry.getValue() == target) return entry.getKey();
        }
        return null;
    }

    protected void setComboSelectedValue(JComboBox<?> combo, String value) {
        if (value == null) value = "";
        ComboBoxModel<?> m = combo.getModel();
        for (int i = 0; i < m.getSize(); i++) {
            Object item = m.getElementAt(i);
            if (item != null && item.toString().equalsIgnoreCase(value.trim())) {
                combo.setSelectedIndex(i);
                return;
            }
        }
        @SuppressWarnings("unchecked")
        JComboBox<String> c = (JComboBox<String>) combo;
        c.addItem(value);
        c.setSelectedItem(value);
    }

    protected String q(String name) {
        return "[" + name.replace("]", "]]") + "]";
    }

    protected String asText(Object value) {
        return value == null ? "" : String.valueOf(value).trim();
    }

    // ════════════════════════════════════════════════════════════════════════════
    // NHÃN TIẾNG VIỆT CHO TÊN CỘT
    // ════════════════════════════════════════════════════════════════════════════
    protected String getVietnameseColumnLabel(String columnName) {
        if (columnName == null) return "";
        String key   = columnName.trim();
        String lower = key.toLowerCase();
        switch (lower) {
            // ── Phòng ────────────────────────────────────────────────────────
            case "maphong":           return "Mã Phòng";
            case "tenphong":          return "Tên Phòng";
            case "loaiphong":         return "Loại Phòng";
            case "giaphong":          return "Giá Phòng";
            case "tinhtrang":         return "Tình Trạng";
            case "mota":              return "Mô Tả";
            case "tang":              return "Tầng";
            case "songuoitoida":      return "Số Người Tối Đa";
            case "dientichphong":     return "Diện Tích Phòng";
            case "huong":             return "Hướng";
            case "view":              return "View";
            case "anhphong":          return "Ảnh Phòng";
            // ── Khách Hàng ───────────────────────────────────────────────────
            case "makhachhang":       return "Mã Khách Hàng";
            case "tenkhachhang":      return "Tên Khách Hàng";
            case "hoten":             return "Họ Tên";
            case "ngaysinh":          return "Ngày Sinh";
            case "gioitinh":          return "Giới Tính";
            case "socmnd":            return "Số CMND/CCCD";
            case "cccd":              return "CCCD";
            case "cancuoccongdan":    return "Căn Cước Công Dân";
            case "socccd":            return "Số CCCD";
            case "sodienthoai":       return "Số Điện Thoại";
            case "diachi":            return "Địa Chỉ";
            case "email":             return "Email";
            case "quoctich":          return "Quốc Tịch";
            case "loaikhachhang":     return "Loại Khách Hàng";
            // ── Nhân Viên ────────────────────────────────────────────────────
            case "manhanvien":        return "Mã Nhân Viên";
            case "chucvu":            return "Chức Vụ";
            case "luong":             return "Lương";
            case "calam":             return "Ca Làm";
            case "ngayvaolamviec":    return "Ngày Vào Làm Việc";
            case "phongban":          return "Phòng Ban";
            // ── Nhà Cung Cấp ─────────────────────────────────────────────────
            case "manhacungcap":      return "Mã Nhà Cung Cấp";
            case "tenncc":            return "Tên Nhà Cung Cấp";
            case "tencongty":         return "Tên Công Ty";
            case "tennhacungcap":     return "Tên Nhà Cung Cấp";
            case "dienthoai":         return "Điện Thoại";
            case "fax":               return "Fax";
            // ── Hàng Hóa ─────────────────────────────────────────────────────
            case "mahanghoa":         return "Mã Hàng Hóa";
            case "tenhanghoa":        return "Tên Hàng Hóa";
            case "soluong":           return "Số Lượng";
            case "ngaynhaphang":      return "Ngày Nhập Hàng";
            case "hansudung":         return "Hạn Sử Dụng";
            case "dongianhap":        return "Đơn Giá Nhập";
            case "dongiaban":         return "Đơn Giá Bán";
            case "donvitinh":         return "Đơn Vị Tính";
            case "loaihanghoa":       return "Loại Hàng Hóa";
            case "xuatxu":            return "Xuất Xứ";
            // ── Phiếu Thuê ───────────────────────────────────────────────────
            case "maphieuthue":       return "Mã Phiếu Thuê";
            case "ngaynhanphong":     return "Ngày Nhận Phòng";
            case "ngaytradukien":     return "Ngày Trả Dự Kiến";
            case "ngaytrathucte":     return "Ngày Trả Thực Tế";
            case "songuoi":           return "Số Người";
            case "sophong":           return "Số Phòng";
            case "tiencoc":           return "Tiền Cọc";
            case "trangthai":         return "Trạng Thái";
            case "ghichu":            return "Ghi Chú";
            // ── Hóa Đơn ─────────────────────────────────────────────────────
            case "mahoadon":              return "Mã Hóa Đơn";
            case "ngaytraphong":          return "Ngày Trả Phòng";
            case "ngaylap":               return "Ngày Lập";
            case "tienphong":             return "Tiền Phòng";
            case "tiendichvu":            return "Tiền Dịch Vụ";
            case "tienhanghoa":           return "Tiền Hàng Hóa";
            case "phuthu":                return "Phụ Thu";
            case "giamgia":               return "Giảm Giá";
            case "tongtien":              return "Tổng Tiền";
            case "trangthaithanhtoan":    return "Trạng Thái Thanh Toán";
            case "phuongthucthanhtoan":   return "Phương Thức Thanh Toán";
            case "ngaythanhtoan":         return "Ngày Thanh Toán";
            case "nhanvienthanhtoan":     return "Nhân Viên Thanh Toán";
            // ── Tài Khoản ────────────────────────────────────────────────────
            case "username":          return "Tên Đăng Nhập";
            case "tendangnhap":       return "Tên Đăng Nhập";
            case "password":          return "Mật Khẩu";
            case "matkhau":           return "Mật Khẩu";
            case "role":              return "Vai Trò";
            case "vaitro":            return "Vai Trò";
            case "trangthai_tk":      return "Trạng Thái";
            // ── Chung ────────────────────────────────────────────────────────
            case "ngaytao":           return "Ngày Tạo";
            case "ngaycapnhat":       return "Ngày Cập Nhật";
            case "nguoitao":          return "Người Tạo";
            case "nguoicapnhat":      return "Người Cập Nhật";
        }
        return key;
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
    // BUTTON / TEXTFIELD FACTORY
    // ════════════════════════════════════════════════════════════════════════════
    protected JButton createActionButton(String text, Color accentColor) {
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

    protected void styleTextField(JTextField field) {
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

    private String generateTenKhachHang(String hoTen) {
        if (hoTen == null || hoTen.trim().isEmpty()) {
            String pkVal = "";
            String pkCol = getPrimaryKeyColumn();
            JComponent comp = detailFields.get(pkCol);
            if (comp instanceof JTextField) {
                pkVal = ((JTextField) comp).getText().trim().toLowerCase();
            }
            if (pkVal.isEmpty()) pkVal = "khachhang";
            return pkVal;
        }

        String clean = hoTen.trim().replaceAll("\\s+", " ");
        String[] parts = clean.split(" ");
        if (parts.length == 0) return "khachhang";

        String p1, p2;
        if (parts.length >= 2) {
            p1 = parts[parts.length - 2];
            p2 = parts[parts.length - 1];
        } else {
            p1 = parts[0];
            p2 = "";
        }

        String u1 = removeAccents(p1);
        String u2 = removeAccents(p2);
        
        if (u2.isEmpty()) return u1;
        return u1 + "." + u2;
    }

    private String removeAccents(String src) {
        if (src == null) return "";
        String nfdNormalizedString = java.text.Normalizer.normalize(src, java.text.Normalizer.Form.NFD);
        java.util.regex.Pattern pattern = java.util.regex.Pattern.compile("\\p{InCombiningDiacriticalMarks}+");
        String out = pattern.matcher(nfdNormalizedString).replaceAll("");
        out = out.replace("Đ", "D").replace("đ", "d");
        return out.toLowerCase();
    }
}
