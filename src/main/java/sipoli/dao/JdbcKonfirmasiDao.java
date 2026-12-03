package sipoli.dao;

import sipoli.model.KonfirmasiView;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;

/** Daftar dan respons konfirmasi; aturan status tetap di fn_konfirmasi_reservasi(). */
public class JdbcKonfirmasiDao extends BaseJdbcDao<KonfirmasiView> implements KonfirmasiDao {

    @Override
    public List<KonfirmasiView> daftar(Connection c) throws SQLException {
        return queryList(c, """
                SELECT r.id AS reservasi_id, r.no_reservasi, r.status,
                       p.nama AS nama_pasien, p.nim_nip, p.no_hp,
                       j.tanggal, j.jam_mulai, j.jam_selesai,
                       d.nama AS nama_dokter, r.konfirmasi_diminta_at, r.dikonfirmasi_at
                  FROM reservasi r
                  JOIN pasien p ON p.id = r.pasien_id
                  JOIN jadwal j ON j.id = r.jadwal_id
                  JOIN poli po ON po.id = j.poli_id
                  LEFT JOIN dokter d ON d.id = j.dokter_id
                 WHERE j.tanggal = fn_today() AND po.nama ILIKE '%konseling%'
                   AND r.status <> 'dibatalkan'
                 ORDER BY j.jam_mulai, r.created_at
                """, rs -> new KonfirmasiView(
                rs.getLong("reservasi_id"),
                rs.getString("no_reservasi"),
                rs.getString("status"),
                rs.getString("nama_pasien"),
                str(rs, "nim_nip"),
                str(rs, "no_hp"),
                localDate(rs, "tanggal"),
                localTime(rs, "jam_mulai"),
                localTime(rs, "jam_selesai"),
                str(rs, "nama_dokter"),
                instant(rs, "konfirmasi_diminta_at"),
                instant(rs, "dikonfirmasi_at")));
    }

    @Override
    public String catatRespons(Connection c, long reservasiId, boolean hadir, String catatan)
            throws SQLException {
        String hasil;
        try (PreparedStatement ps = c.prepareStatement(
                "SELECT fn_konfirmasi_reservasi(?, ?)")) {
            ps.setLong(1, reservasiId);
            ps.setBoolean(2, hadir);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    throw new SQLException("Respons konfirmasi gagal dicatat.", "P0001");
                }
                hasil = String.valueOf(rs.getString(1));
            }
        }

        // fn_konfirmasi_reservasi tidak membatalkan yang belum pernah reschedule.
        // Admin mencatat "tidak bisa hadir" -> membatalkan (KonfirmasiService.php).
        if ("perlu_reschedule".equals(hasil)) {
            execute(c, """
                    UPDATE reservasi
                       SET status = 'dibatalkan', alasan_batal = 'pasien'
                     WHERE id = ? AND status IN ('menunggu', 'dikonfirmasi')
                    """, reservasiId);
            execute(c, """
                    UPDATE inbox
                       SET aksi_selesai_at = NOW(), dibaca_at = COALESCE(dibaca_at, NOW())
                     WHERE tipe = 'konfirmasi_kehadiran' AND ref_tipe = 'reservasi'
                       AND ref_id = ? AND aksi_selesai_at IS NULL
                    """, reservasiId);
            hasil = "dibatalkan";
        }

        if (catatan != null && !catatan.isBlank()) {
            execute(c, """
                    UPDATE reservasi
                       SET keluhan = concat(COALESCE(keluhan, ''), ' [Catatan Konfirmasi: ', ?, ']')
                     WHERE id = ?
                    """, catatan.trim(), reservasiId);
        }
        return hasil;
    }
}
