package dao;

import database.ConnectDB;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

public class KiemKeTonKhoDAO {

    public static final class KetQuaDieuChinh {
        public final String maSP;
        public final int soLuongTruoc;
        public final int soLuongThucTe;
        public final int chenhLech;

        public KetQuaDieuChinh(String maSP, int soLuongTruoc, int soLuongThucTe) {
            this.maSP = maSP;
            this.soLuongTruoc = soLuongTruoc;
            this.soLuongThucTe = soLuongThucTe;
            this.chenhLech = soLuongThucTe - soLuongTruoc;
        }
    }

    /** Cập nhật tồn theo số đếm thực tế trong một transaction. */
    public KetQuaDieuChinh dieuChinh(String maSP, int soLuongThucTe) throws SQLException {
        if (maSP == null || maSP.trim().isEmpty())
            throw new IllegalArgumentException("Chưa chọn sản phẩm.");
        if (soLuongThucTe < 0)
            throw new IllegalArgumentException("Số lượng thực tế không được âm.");

        String maSPSach = maSP.trim();
        try (Connection con = ConnectDB.getConnection()) {
            con.setAutoCommit(false);
            try {
                int soLuongTruoc;
                String sqlDoc = "SELECT soLuongTon FROM dbo.SanPham WITH (UPDLOCK, HOLDLOCK) "
                        + "WHERE maSP = ? AND trangThai <> N'Đã xóa'";
                try (PreparedStatement ps = con.prepareStatement(sqlDoc)) {
                    ps.setString(1, maSPSach);
                    try (ResultSet rs = ps.executeQuery()) {
                        if (!rs.next())
                            throw new SQLException("Sản phẩm không tồn tại hoặc đã bị xóa: " + maSPSach);
                        soLuongTruoc = rs.getInt("soLuongTon");
                    }
                }

                String sqlCapNhat = "UPDATE dbo.SanPham SET soLuongTon = ? "
                        + "WHERE maSP = ? AND trangThai <> N'Đã xóa'";
                try (PreparedStatement ps = con.prepareStatement(sqlCapNhat)) {
                    ps.setInt(1, soLuongThucTe);
                    ps.setString(2, maSPSach);
                    if (ps.executeUpdate() != 1)
                        throw new SQLException("Không cập nhật được số lượng tồn của sản phẩm " + maSPSach + ".");
                }

                con.commit();
                return new KetQuaDieuChinh(maSPSach, soLuongTruoc, soLuongThucTe);
            } catch (SQLException | RuntimeException ex) {
                con.rollback();
                throw ex;
            }
        }
    }

}
