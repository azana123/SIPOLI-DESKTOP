package sipoli.dao;

import sipoli.model.InformasiRiwayat;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;

/** Kirim informasi massal ke pasien aktif (mirror InformasiService.php). */
public interface InformasiDao {
    int kirim(Connection connection, String judul, String pesan, String target)
            throws SQLException;

    List<InformasiRiwayat> riwayat(Connection connection) throws SQLException;
}
