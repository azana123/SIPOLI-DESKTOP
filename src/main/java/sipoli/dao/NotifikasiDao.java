package sipoli.dao;

import sipoli.model.NotifikasiView;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;

/** Inbox notifikasi milik user yang login. */
public interface NotifikasiDao {
    List<NotifikasiView> daftar(Connection connection, long userId) throws SQLException;

    int bacaSemua(Connection connection, long userId) throws SQLException;

    boolean tandaiDibaca(Connection connection, long userId, long inboxId, boolean aksiSelesai)
            throws SQLException;
}
