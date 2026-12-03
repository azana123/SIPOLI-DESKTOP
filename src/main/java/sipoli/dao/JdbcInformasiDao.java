package sipoli.dao;

import sipoli.model.InformasiRiwayat;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/** Informasi massal: satu baris inbox per penerima aktif. */
public class JdbcInformasiDao extends BaseJdbcDao<InformasiRiwayat> implements InformasiDao {
    private static final Set<String> TARGET = Set.of("semua", "mahasiswa", "dosen", "staf");

    @Override
    public int kirim(Connection c, String judul, String pesan, String target) throws SQLException {
        if (!TARGET.contains(target)) {
            throw new SQLException("Target penerima tidak valid.", "22023");
        }

        String sql = "semua".equals(target)
                ? "SELECT id FROM users WHERE role = 'pasien' AND is_active = TRUE"
                : """
                  SELECT u.id FROM users u
                    JOIN pasien p ON p.user_id = u.id
                   WHERE u.role = 'pasien' AND u.is_active = TRUE
                     AND p.status_civitas = ?
                  """;

        List<Long> penerima = new ArrayList<>();
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            if (!"semua".equals(target)) {
                ps.setString(1, target);
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    penerima.add(rs.getLong("id"));
                }
            }
        }
        if (penerima.isEmpty()) {
            throw new SQLException(
                    "Belum ada akun pasien aktif pada kategori penerima yang dipilih.", "P0001");
        }

        try (PreparedStatement ps = c.prepareStatement("""
                INSERT INTO inbox (user_id, tipe, judul, pesan, ref_tipe, ref_id)
                VALUES (?, 'info', ?, ?, 'informasi', NULL)
                """)) {
            for (Long userId : penerima) {
                ps.setLong(1, userId);
                ps.setString(2, judul);
                ps.setString(3, pesan);
                ps.addBatch();
            }
            ps.executeBatch();
        }
        return penerima.size();
    }

    @Override
    public List<InformasiRiwayat> riwayat(Connection c) throws SQLException {
        return queryList(c, """
                SELECT i.judul, i.pesan, i.created_at, COUNT(i.id) AS jumlah_penerima
                  FROM inbox i
                 WHERE i.ref_tipe = 'informasi'
                 GROUP BY i.judul, i.pesan, i.created_at
                 ORDER BY i.created_at DESC
                 LIMIT 10
                """, rs -> new InformasiRiwayat(
                rs.getString("judul"),
                rs.getString("pesan"),
                instant(rs, "created_at"),
                rs.getLong("jumlah_penerima")));
    }
}
