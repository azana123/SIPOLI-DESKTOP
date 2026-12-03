package sipoli.dao;

import sipoli.model.KonfirmasiView;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;

/** Konfirmasi kehadiran reservasi Konseling (mirror KonfirmasiService.php). */
public interface KonfirmasiDao {
    List<KonfirmasiView> daftar(Connection connection) throws SQLException;

    /** Mengembalikan hasil fn_konfirmasi_reservasi: hadir | tidak_hadir | perlu_reschedule | dibatalkan. */
    String catatRespons(Connection connection, long reservasiId, boolean hadir, String catatan)
            throws SQLException;
}
