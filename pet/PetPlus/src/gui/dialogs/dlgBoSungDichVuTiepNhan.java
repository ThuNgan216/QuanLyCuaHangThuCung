package gui.dialogs;

import entity.DichVu;
import entity.PhieuTiepNhanThuCung;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Dialog;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.awt.Window;
import java.text.NumberFormat;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.concurrent.ExecutionException;
import javax.swing.BorderFactory;
import javax.swing.DefaultListCellRenderer;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.SwingConstants;
import javax.swing.SwingWorker;
import javax.swing.table.DefaultTableModel;
import service.TiepNhanThuCungService;
import utils.PetPlusTheme;

/** Bổ sung dịch vụ cho hóa đơn tiếp nhận chưa thanh toán. */
public class dlgBoSungDichVuTiepNhan extends JDialog {
    private static final NumberFormat TIEN = NumberFormat.getNumberInstance(new Locale("vi", "VN"));

    private static final class DuLieu {
        List<DichVu> daCo;
        List<DichVu> danhMuc;
    }

    private final PhieuTiepNhanThuCung phieu;
    private final Runnable onSaved;
    private final TiepNhanThuCungService service = new TiepNhanThuCungService();
    private final DefaultTableModel model = new DefaultTableModel(
            new Object[] { "Nguồn", "Dịch vụ", "Đơn giá", "Mã dịch vụ" }, 0) {
        @Override
        public boolean isCellEditable(int row, int column) {
            return false;
        }
    };
    private final JTable table = new JTable(model);
    private final JComboBox<DichVu> cboDichVu = new JComboBox<>();
    private final JLabel lblTrangThai = new JLabel("Đang tải dịch vụ…");
    private final JLabel lblTongPhi = new JLabel("Phí dự kiến: —", SwingConstants.RIGHT);
    private final JButton btnThem = new JButton("+ Thêm dịch vụ");
    private final JButton btnXoa = new JButton("Xóa dịch vụ bổ sung");
    private final JButton btnLuu = new JButton("Cập nhật phiếu");
    private final JButton btnDong = new JButton("Đóng");
    private final List<DichVu> dichVuHienTai = new ArrayList<>();
    private final List<DichVu> danhMucDichVu = new ArrayList<>();
    private final List<DichVu> dichVuBoSung = new ArrayList<>();
    private final Set<String> tenDichVuDangDung = new HashSet<>();
    private final java.math.BigDecimal phiHienTai;
    private boolean dangLuu;

    public dlgBoSungDichVuTiepNhan(Window owner, PhieuTiepNhanThuCung phieu, Runnable onSaved) {
        super(owner, "Bổ sung dịch vụ cho phiếu " + phieu.getMaTiepNhan(), Dialog.ModalityType.APPLICATION_MODAL);
        this.phieu = phieu;
        this.onSaved = onSaved;
        this.phiHienTai = phieu.getPhiDuKien() == null ? java.math.BigDecimal.ZERO : phieu.getPhiDuKien();
        khoiTaoGiaoDien();
        taiDuLieu();
    }

    private void khoiTaoGiaoDien() {
        setLayout(new BorderLayout(10, 10));
        JPanel content = new JPanel(new BorderLayout(8, 8));
        content.setBorder(BorderFactory.createEmptyBorder(14, 16, 8, 16));

        JPanel thongTin = new JPanel(new GridLayout(0, 1, 2, 2));
        thongTin.add(new JLabel("Phiếu: " + phieu.getMaTiepNhan()
                + "    |    Thú cưng: " + giaTri(phieu.getTenThuCung())));
        thongTin.add(new JLabel("Trạng thái: " + giaTri(phieu.getTrangThai())
                + "    |    Khách hàng: " + giaTri(phieu.getTenKH())));

        JPanel danhMuc = new JPanel(new BorderLayout(8, 0));
        cboDichVu.setRenderer(new DefaultListCellRenderer() {
            @Override
            public Component getListCellRendererComponent(javax.swing.JList<?> list, Object value, int index,
                    boolean selected, boolean focus) {
                super.getListCellRendererComponent(list, value, index, selected, focus);
                if (value instanceof DichVu) {
                    DichVu dv = (DichVu) value;
                    setText(dv.getTenDichVu() + " — " + dinhDangTien(dv.getDonGia()));
                }
                return this;
            }
        });
        danhMuc.add(cboDichVu, BorderLayout.CENTER);
        danhMuc.add(btnThem, BorderLayout.EAST);
        JPanel header = new JPanel(new BorderLayout(0, 8));
        header.add(thongTin, BorderLayout.NORTH);
        header.add(danhMuc, BorderLayout.SOUTH);
        content.add(header, BorderLayout.NORTH);

        table.setRowHeight(27);
        table.setAutoCreateRowSorter(true);
        table.setSelectionMode(javax.swing.ListSelectionModel.SINGLE_SELECTION);
        table.getColumnModel().getColumn(0).setPreferredWidth(80);
        table.getColumnModel().getColumn(1).setPreferredWidth(280);
        table.getColumnModel().getColumn(2).setPreferredWidth(110);
        table.getColumnModel().getColumn(3).setPreferredWidth(145);
        content.add(new JScrollPane(table), BorderLayout.CENTER);

        JPanel bottom = new JPanel(new BorderLayout(8, 8));
        JPanel info = new JPanel(new BorderLayout());
        info.add(lblTrangThai, BorderLayout.WEST);
        lblTongPhi.setFont(lblTongPhi.getFont().deriveFont(java.awt.Font.BOLD));
        info.add(lblTongPhi, BorderLayout.EAST);
        bottom.add(info, BorderLayout.NORTH);
        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        buttons.add(btnXoa);
        buttons.add(btnDong);
        buttons.add(btnLuu);
        bottom.add(buttons, BorderLayout.SOUTH);
        content.add(bottom, BorderLayout.SOUTH);
        add(content, BorderLayout.CENTER);

        btnThem.addActionListener(e -> themDichVu());
        btnXoa.addActionListener(e -> xoaDichVuBoSung());
        btnLuu.addActionListener(e -> luu());
        btnDong.addActionListener(e -> dispose());
        btnThem.setEnabled(false);
        btnXoa.setEnabled(false);
        btnLuu.setEnabled(false);

        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        setMinimumSize(new Dimension(760, 480));
        setSize(850, 540);
        setLocationRelativeTo(getOwner());
        PetPlusTheme.apply(getContentPane());
    }

    private void taiDuLieu() {
        new SwingWorker<DuLieu, Void>() {
            @Override
            protected DuLieu doInBackground() {
                DuLieu duLieu = new DuLieu();
                duLieu.daCo = service.layDichVuCuaPhieu(phieu.getMaTiepNhan());
                duLieu.danhMuc = service.layDichVuMauBoSung();
                return duLieu;
            }

            @Override
            protected void done() {
                try {
                    DuLieu duLieu = get();
                    dichVuHienTai.clear();
                    dichVuHienTai.addAll(duLieu.daCo);
                    danhMucDichVu.clear();
                    danhMucDichVu.addAll(duLieu.danhMuc);
                    model.setRowCount(0);
                    tenDichVuDangDung.clear();
                    for (DichVu dv : dichVuHienTai) {
                        tenDichVuDangDung.add(chuanHoaTen(dv.getTenDichVu()));
                        themDong("Đã có", dv);
                    }
                    capNhatDanhMucKhongTrung();
                    capNhatTongPhi();
                    boolean coDichVu = cboDichVu.getItemCount() > 0;
                    btnThem.setEnabled(coDichVu);
                    lblTrangThai.setText(coDichVu ? "Chọn dịch vụ cần thêm." : "Không có dịch vụ mới để thêm.");
                    lblTrangThai.setToolTipText("Nếu thu ngân đã nạp phiếu, cần chọn lại phiếu để lấy dịch vụ mới.");
                } catch (Exception ex) {
                    lblTrangThai.setText("Không tải được dịch vụ.");
                    hienLoi("Không thể tải thông tin dịch vụ: " + nguyenNhan(ex).getMessage());
                }
            }
        }.execute();
    }

    private void themDichVu() {
        DichVu dv = (DichVu) cboDichVu.getSelectedItem();
        if (dv == null) {
            hienLoi("Chọn dịch vụ cần bổ sung.");
            return;
        }
        String ten = chuanHoaTen(dv.getTenDichVu());
        if (!tenDichVuDangDung.add(ten)) {
            hienLoi("Dịch vụ này đã có trên phiếu.");
            return;
        }
        dichVuBoSung.add(dv);
        themDong("Bổ sung", dv);
        capNhatDanhMucKhongTrung();
        capNhatTongPhi();
        btnXoa.setEnabled(true);
        btnLuu.setEnabled(true);
    }

    private void xoaDichVuBoSung() {
        int row = table.getSelectedRow();
        if (row < 0) {
            hienLoi("Chọn một dịch vụ bổ sung trong bảng để xóa.");
            return;
        }
        int modelRow = table.convertRowIndexToModel(row);
        if (!"Bổ sung".equals(model.getValueAt(modelRow, 0))) {
            hienLoi("Chỉ xóa được dịch vụ vừa chọn bổ sung; dịch vụ đã tiếp nhận được giữ nguyên.");
            return;
        }
        String ma = String.valueOf(model.getValueAt(modelRow, 3));
        DichVu removed = null;
        for (DichVu dv : dichVuBoSung) {
            if (ma.equals(dv.getMaDichVu())) {
                removed = dv;
                break;
            }
        }
        if (removed != null) {
            dichVuBoSung.remove(removed);
            tenDichVuDangDung.remove(chuanHoaTen(removed.getTenDichVu()));
            model.removeRow(modelRow);
            capNhatDanhMucKhongTrung();
            capNhatTongPhi();
        }
        btnXoa.setEnabled(!dichVuBoSung.isEmpty());
        btnLuu.setEnabled(!dichVuBoSung.isEmpty());
    }

    private void capNhatDanhMucKhongTrung() {
        DichVu daChon = (DichVu) cboDichVu.getSelectedItem();
        String maDaChon = daChon == null ? null : daChon.getMaDichVu();
        cboDichVu.removeAllItems();
        for (DichVu dv : danhMucDichVu) {
            if (!tenDichVuDangDung.contains(chuanHoaTen(dv.getTenDichVu())))
                cboDichVu.addItem(dv);
        }
        if (maDaChon != null) {
            for (int i = 0; i < cboDichVu.getItemCount(); i++) {
                if (maDaChon.equals(cboDichVu.getItemAt(i).getMaDichVu())) {
                    cboDichVu.setSelectedIndex(i);
                    break;
                }
            }
        }
    }

    private void themDong(String nguon, DichVu dv) {
        model.addRow(new Object[] { nguon, dv.getTenDichVu(), dinhDangTien(dv.getDonGia()), dv.getMaDichVu() });
    }

    private void capNhatTongPhi() {
        java.math.BigDecimal tongMoi = phiHienTai;
        for (DichVu dv : dichVuBoSung) {
            if (dv.getDonGia() != null) tongMoi = tongMoi.add(dv.getDonGia());
        }
        lblTongPhi.setText("Phí dự kiến: " + dinhDangTien(phiHienTai)
                + (dichVuBoSung.isEmpty() ? "" : "  →  " + dinhDangTien(tongMoi)));
    }

    private void luu() {
        if (dichVuBoSung.isEmpty()) {
            hienLoi("Hãy thêm ít nhất một dịch vụ trước khi cập nhật.");
            return;
        }
        List<String> maDichVu = new ArrayList<>();
        java.math.BigDecimal tongMoi = phiHienTai;
        for (DichVu dv : dichVuBoSung) {
            maDichVu.add(dv.getMaDichVu());
            tongMoi = tongMoi.add(dv.getDonGia());
        }
        int luaChon = JOptionPane.showConfirmDialog(this,
                "Bổ sung " + dichVuBoSung.size() + " dịch vụ vào phiếu " + phieu.getMaTiepNhan()
                        + "?\nPhí dự kiến: " + dinhDangTien(phiHienTai) + " → " + dinhDangTien(tongMoi)
                        + ".\nNếu thu ngân đã nạp phiếu, cần chọn lại phiếu để lấy thay đổi.",
                "Xác nhận bổ sung dịch vụ", JOptionPane.YES_NO_OPTION, JOptionPane.QUESTION_MESSAGE);
        if (luaChon != JOptionPane.YES_OPTION)
            return;

        dangLuu = true;
        btnLuu.setEnabled(false);
        btnDong.setEnabled(false);
        btnThem.setEnabled(false);
        btnXoa.setEnabled(false);
        lblTrangThai.setText("Đang cập nhật phiếu...");
        new SwingWorker<Void, Void>() {
            @Override
            protected Void doInBackground() {
                service.boSungDichVu(phieu.getMaTiepNhan(), maDichVu);
                return null;
            }

            @Override
            protected void done() {
                dangLuu = false;
                try {
                    get();
                    if (onSaved != null) onSaved.run();
                    boolean moLaiPhucVu = "Chờ thanh toán".equals(phieu.getTrangThai())
                            || "Chờ khách đón".equals(phieu.getTrangThai());
                    String huongDan = moLaiPhucVu
                            ? " Phiếu đã chuyển về Đang phục vụ. Làm xong, nhân viên chuyển lại Chờ thanh toán; "
                                    + "thu ngân dừng hóa đơn/QR cũ rồi chọn lại phiếu. Nếu khách đã chuyển tiền, "
                                    + "đối soát khoản đó trước khi thu lại."
                            : " Nếu thu ngân đang mở hóa đơn, hãy nạp lại phiếu trước khi thu tiền.";
                    JOptionPane.showMessageDialog(dlgBoSungDichVuTiepNhan.this,
                            "Đã cập nhật dịch vụ và phí dự kiến cho phiếu " + phieu.getMaTiepNhan()
                                    + "." + huongDan,
                            "Cập nhật thành công", JOptionPane.INFORMATION_MESSAGE);
                    dispose();
                } catch (Exception ex) {
                    btnDong.setEnabled(true);
                    btnThem.setEnabled(cboDichVu.getItemCount() > 0);
                    btnXoa.setEnabled(!dichVuBoSung.isEmpty());
                    btnLuu.setEnabled(!dichVuBoSung.isEmpty());
                    hienLoi("Không thể cập nhật dịch vụ: " + nguyenNhan(ex).getMessage());
                }
            }
        }.execute();
    }

    private String chuanHoaTen(String ten) {
        return ten == null ? "" : ten.trim().replaceAll("\\s+", " ").toLowerCase(Locale.ROOT);
    }

    private String dinhDangTien(java.math.BigDecimal tien) {
        return TIEN.format(tien == null ? java.math.BigDecimal.ZERO : tien) + " đ";
    }

    private String giaTri(String giaTri) {
        return giaTri == null || giaTri.trim().isEmpty() ? "—" : giaTri;
    }

    private Throwable nguyenNhan(Throwable ex) {
        Throwable loi = ex;
        while ((loi instanceof ExecutionException || loi.getCause() != null) && loi.getCause() != null)
            loi = loi.getCause();
        return loi;
    }

    private void hienLoi(String noiDung) {
        JOptionPane.showMessageDialog(this, noiDung, "Bổ sung dịch vụ", JOptionPane.WARNING_MESSAGE);
    }

    @Override
    public void dispose() {
        if (!dangLuu) super.dispose();
    }
}
