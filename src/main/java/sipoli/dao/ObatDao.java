package sipoli.dao;

import sipoli.model.Obat;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;

/** Kontrak inventaris obat. Stok tidak pernah di-UPDATE langsung. */
public interface ObatDao extends CrudDao<Obat, Long> {
    List<Obat> perluPerhatian(Connection connection) throws SQLException;

    void create(Connection connection, Obat obat, long adminId, int stokAwal) throws SQLException;

    void tambahStok(Connection connection, long obatId, int jumlah, long adminId, String keterangan)
            throws SQLException;

    void kurangStok(Connection connection, long obatId, int jumlah, long adminId, String keterangan)
            throws SQLException;

    void toggleActive(Connection connection, long obatId, boolean active) throws SQLException;
}
