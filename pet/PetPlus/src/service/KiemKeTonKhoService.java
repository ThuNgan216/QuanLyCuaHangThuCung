package service;

import dao.KiemKeTonKhoDAO;
import java.sql.SQLException;
import utils.Auth;

public class KiemKeTonKhoService {
    private final KiemKeTonKhoDAO dao = new KiemKeTonKhoDAO();

    public KiemKeTonKhoDAO.KetQuaDieuChinh dieuChinh(String maSP, int soLuongThucTe) throws SQLException {
        kiemTraQuyen();
        return dao.dieuChinh(maSP, soLuongThucTe);
    }

    private void kiemTraQuyen() {
        if (!Auth.hasFullAccess())
            throw new SecurityException("Chức năng điều chỉnh tồn kho chỉ dành cho quản lý.");
    }
}
