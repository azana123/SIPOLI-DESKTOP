package sipoli.dao;

import sipoli.model.DashboardSummary;
import sipoli.model.KuotaPoli;
import sipoli.model.ReservasiView;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;

/** Semua tanggal memakai fn_today() (WIB), bukan LocalDate.now(). */
public class JdbcDashboardDao extends BaseJdbcDao<DashboardSummary> implements DashboardDao {
    @Override
    public DashboardSummary summary(Connection c) throws SQLException {
        return queryOne(c, """
                SELECT
                  (SELECT COUNT(*) FROM reservasi r JOIN jadwal j ON j.id = r.jadwal_id
                    WHERE j.tanggal = fn_today()) AS reservasi_hari_ini,
                  (SELECT COUNT(*) FROM reservasi r JOIN jadwal j ON j.id = r.jadwal_id
                    WHERE j.tanggal = fn_today() AND r.status = 'menunggu') AS menunggu,
                  (SELECT COUNT(*) FROM permintaan_obat WHERE status = 'menunggu') AS resep_menunggu,
                  (SELECT COUNT(*) FROM inbox WHERE tipe = 'permintaan_obat' AND dibaca_at IS NULL) AS notif
                """, rs -> new DashboardSummary(
                rs.getLong("reservasi_hari_ini"),
                rs.getLong("menunggu"),
                rs.getLong("resep_menunggu"),
                rs.getLong("notif"),
                kuotaPerPoli(c),
                reservasiHariIni(c)))
                .orElseThrow(() -> new SQLException("Dashboard tidak dapat dihitung"));
    }

    @Override
    public List<KuotaPoli> kuotaPerPoli(Connection c) throws SQLException {
        return queryList(c, """
                SELECT po.nama AS poli, j.jam_mulai,
                       COALESCE(j.kuota, 0) AS kuota,
                       COUNT(r.id)::int AS terpakai
                  FROM jadwal j
                  JOIN poli po ON po.id = j.poli_id
                  LEFT JOIN reservasi r ON r.jadwal_id = j.id AND r.status <> 'dibatalkan'
                 WHERE j.tanggal = fn_today()
                 GROUP BY j.id, po.nama, j.jam_mulai, j.kuota
                 ORDER BY j.jam_mulai
                """, rs -> new KuotaPoli(
                rs.getString("poli"),
                localTime(rs, "jam_mulai"),
                rs.getInt("kuota"),
                rs.getInt("terpakai")));
    }

    @Override
    public List<ReservasiView> reservasiHariIni(Connection c) throws SQLException {
        return queryList(c, """
                SELECT r.id, r.no_reservasi, ps.nama AS pasien, po.nama AS poli,
                       j.jam_mulai, r.status
                  FROM reservasi r
                  JOIN pasien ps ON ps.id = r.pasien_id
                  JOIN jadwal j ON j.id = r.jadwal_id
                  JOIN poli po ON po.id = j.poli_id
                 WHERE j.tanggal = fn_today()
                 ORDER BY j.jam_mulai, r.created_at
                """, rs -> new ReservasiView(
                rs.getLong("id"),
                rs.getString("no_reservasi"),
                rs.getString("pasien"),
                rs.getString("poli"),
                localTime(rs, "jam_mulai"),
                rs.getString("status")));
    }
}
