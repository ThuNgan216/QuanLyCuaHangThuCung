package gui.dialogs;

import dao.KiemKeTonKhoDAO;
import dao.SanPhamDAO;
import entity.SanPham;
import java.awt.BorderLayout;
import java.awt.Dialog;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.Window;
import java.util.List;
import java.util.concurrent.ExecutionException;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JSpinner;
import javax.swing.SpinnerNumberModel;
import javax.swing.SwingConstants;
import javax.swing.SwingWorker;
import service.KiemKeTonKhoService;
import utils.PetPlusTheme;

public class dlgDieuChinhTonKho extends JDialog {
    private static final class SanPhamItem {
        final SanPham sanPham;

        SanPhamItem(SanPham sanPham) {
            this.sanPham = sanPham;
        }

        @Override
        public String toString() {
            return sanPham.getMaSP() + " - " + sanPham.getTenSP();
        }
    }

    private final JComboBox<SanPhamItem> cboSanPham = new JComboBox<>();
    private final JLabel lblTonHeThong = new JLabel("Đang tải sản phẩm...");
    private final JLabel lblChenhLech = new JLabel("—", SwingConstants.CENTER);
    private final JSpinner spnSoLuongThucTe = new JSpinner(new SpinnerNumberModel(0, 0, Integer.MAX_VALUE, 1));
    private final JButton btnLuu = new JButton("Lưu điều chỉnh");
    private final JButton btnHuy = new JButton("Hủy");
    private final KiemKeTonKhoService service = new KiemKeTonKhoService();
    private final Runnable onSaved;
    private boolean dangLuu;

    public dlgDieuChinhTonKho(Window owner, Runnable onSaved) {
        super(owner, "Kiểm kê / Điều chỉnh tồn kho", Dialog.ModalityType.APPLICATION_MODAL);
        this.onSaved = onSaved;
        khoiTaoGiaoDien();
        taiSanPham();
    }

    private void khoiTaoGiaoDien() {
        setLayout(new BorderLayout(12, 12));
        JPanel form = new JPanel(new GridBagLayout());
        form.setBorder(BorderFactory.createEmptyBorder(16, 18, 8, 18));
        GridBagConstraints gc = new GridBagConstraints();
        gc.insets = new Insets(7, 5, 7, 5);
        gc.fill = GridBagConstraints.HORIZONTAL;
        gc.weightx = 1;

        cboSanPham.setPreferredSize(new Dimension(320, 30));
        themDong(form, gc, 0, "Sản phẩm:", cboSanPham);
        lblTonHeThong.setBorder(BorderFactory.createEmptyBorder(0, 5, 0, 0));
        themDong(form, gc, 1, "Tồn trong hệ thống:", lblTonHeThong);
        spnSoLuongThucTe.setPreferredSize(new Dimension(120, 30));
        themDong(form, gc, 2, "Số lượng đếm thực tế:", spnSoLuongThucTe);
        lblChenhLech.setBorder(BorderFactory.createEmptyBorder(0, 5, 0, 0));
        themDong(form, gc, 3, "Chênh lệch (thực tế - hệ thống):", lblChenhLech);
        add(form, BorderLayout.CENTER);

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 10));
        btnLuu.setEnabled(false);
        buttons.add(btnHuy);
        buttons.add(btnLuu);
        add(buttons, BorderLayout.SOUTH);

        cboSanPham.addActionListener(e -> capNhatSoLuongVaChenhLech());
        spnSoLuongThucTe.addChangeListener(e -> capNhatChenhLech());
        btnHuy.addActionListener(e -> dispose());
        btnLuu.addActionListener(e -> luuDieuChinh());

        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        setMinimumSize(new Dimension(540, 350));
        pack();
        setLocationRelativeTo(getOwner());
        PetPlusTheme.apply(getContentPane());
    }

    private void themDong(JPanel panel, GridBagConstraints gc, int row, String ten, java.awt.Component field) {
        gc.gridy = row;
        gc.gridx = 0;
        gc.weightx = 0;
        panel.add(new JLabel(ten), gc);
        gc.gridx = 1;
        gc.weightx = 1;
        panel.add(field, gc);
    }

    private void taiSanPham() {
        new SwingWorker<List<SanPham>, Void>() {
            @Override
            protected List<SanPham> doInBackground() throws Exception {
                return new SanPhamDAO().layDanhSachSanPham();
            }

            @Override
            protected void done() {
                try {
                    List<SanPham> ds = get();
                    cboSanPham.removeAllItems();
                    for (SanPham sp : ds)
                        cboSanPham.addItem(new SanPhamItem(sp));
                    if (ds.isEmpty()) {
                        lblTonHeThong.setText("Chưa có sản phẩm.");
                        return;
                    }
                    capNhatSoLuongVaChenhLech();
                    btnLuu.setEnabled(true);
                } catch (Exception ex) {
                    lblTonHeThong.setText("Không tải được sản phẩm.");
                    hienLoi("Không tải được danh sách sản phẩm: " + nguyenNhan(ex).getMessage());
                }
            }
        }.execute();
    }

    private void capNhatSoLuongVaChenhLech() {
        SanPhamItem item = (SanPhamItem) cboSanPham.getSelectedItem();
        if (item == null) {
            lblTonHeThong.setText("—");
            lblChenhLech.setText("—");
            return;
        }
        lblTonHeThong.setText(String.valueOf(item.sanPham.getSoLuongTon()));
        spnSoLuongThucTe.setValue(item.sanPham.getSoLuongTon());
        capNhatChenhLech();
    }

    private void capNhatChenhLech() {
        SanPhamItem item = (SanPhamItem) cboSanPham.getSelectedItem();
        if (item == null)
            return;
        int chenhLech = ((Number) spnSoLuongThucTe.getValue()).intValue()
                - item.sanPham.getSoLuongTon();
        lblChenhLech.setText(String.format("%+d", chenhLech));
    }

    private void luuDieuChinh() {
        SanPhamItem item = (SanPhamItem) cboSanPham.getSelectedItem();
        if (item == null) {
            hienLoi("Hãy chọn sản phẩm cần kiểm kê.");
            return;
        }

        int soLuongThucTe = ((Number) spnSoLuongThucTe.getValue()).intValue();
        int soLuongHienThi = item.sanPham.getSoLuongTon();
        int chenhLech = soLuongThucTe - soLuongHienThi;
        int luaChon = JOptionPane.showConfirmDialog(this,
                "Xác nhận tồn thực tế " + soLuongThucTe + " cho " + item.sanPham.getTenSP()
                        + "?\nChênh lệch theo màn hình: " + String.format("%+d", chenhLech)
                        + ".",
                "Xác nhận kiểm kê", JOptionPane.YES_NO_OPTION, JOptionPane.QUESTION_MESSAGE);
        if (luaChon != JOptionPane.YES_OPTION)
            return;

        dangLuu = true;
        btnLuu.setEnabled(false);
        btnHuy.setEnabled(false);
        lblTonHeThong.setText("Đang lưu...");
        final String maSP = item.sanPham.getMaSP();
        new SwingWorker<KiemKeTonKhoDAO.KetQuaDieuChinh, Void>() {
            @Override
            protected KiemKeTonKhoDAO.KetQuaDieuChinh doInBackground() throws Exception {
                return service.dieuChinh(maSP, soLuongThucTe);
            }

            @Override
            protected void done() {
                dangLuu = false;
                try {
                    KiemKeTonKhoDAO.KetQuaDieuChinh ketQua = get();
                    if (onSaved != null)
                        onSaved.run();
                    JOptionPane.showMessageDialog(dlgDieuChinhTonKho.this,
                            "Đã cập nhật tồn kho.\nTồn trước: " + ketQua.soLuongTruoc
                                    + " | Tồn thực tế: " + ketQua.soLuongThucTe
                                    + " | Chênh lệch: " + String.format("%+d", ketQua.chenhLech),
                            "Kiểm kê thành công", JOptionPane.INFORMATION_MESSAGE);
                    dispose();
                } catch (Exception ex) {
                    btnLuu.setEnabled(true);
                    btnHuy.setEnabled(true);
                    capNhatSoLuongVaChenhLech();
                    hienLoi("Không thể lưu điều chỉnh: " + nguyenNhan(ex).getMessage());
                }
            }
        }.execute();
    }

    private Throwable nguyenNhan(Throwable ex) {
        Throwable loi = ex;
        while ((loi instanceof ExecutionException || loi.getCause() != null) && loi.getCause() != null)
            loi = loi.getCause();
        return loi;
    }

    private void hienLoi(String noiDung) {
        JOptionPane.showMessageDialog(this, noiDung, "Kiểm kê tồn kho", JOptionPane.ERROR_MESSAGE);
    }

    @Override
    public void dispose() {
        if (!dangLuu)
            super.dispose();
    }
}
