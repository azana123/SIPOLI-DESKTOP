package sipoli.dao;

import java.sql.Connection;
import java.sql.SQLException;

/** Aksi admin pada reservasi & antrean (mirror ReservasiService.php). */
public interface ReservasiDao {
    void checkin(Connection connection, long reservasiId, long adminId) throws SQLException;

    void reschedule(Connection connection, long reservasiId, long jadwalBaruId) throws SQLException;

    void batal(Connection connection, long reservasiId, String alasan) throws SQLException;

    void batalWalkin(Connection connection, long antreanId) throws SQLException;
}
