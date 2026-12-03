package sipoli.dao;

import sipoli.model.Admin;
import sipoli.model.AdminView;
import sipoli.model.DataCivitas;
import sipoli.model.Dokter;
import sipoli.model.DokterView;
import sipoli.model.Pasien;
import sipoli.model.Poli;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;
import java.util.Optional;

/**
 * Kontrak data master: pasien, dokter, poli, dan admin.
 *
 * <p>Pembuatan dokter/admin selalu membuat baris {@code users} dan baris profil
 * dalam satu transaksi. Password sudah di-hash service sebelum masuk DAO.</p>
 */
public interface DatamasterDao {
    List<Pasien> findPasien(Connection connection) throws SQLException;

    void insertPasien(Connection connection, Pasien pasien) throws SQLException;

    void updatePasien(Connection connection, Pasien pasien) throws SQLException;

    List<DokterView> findDokter(Connection connection) throws SQLException;

    Optional<Long> findUserIdDokter(Connection connection, long dokterId) throws SQLException;

    void insertDokter(Connection connection, Dokter dokter, String username, String passwordHash)
            throws SQLException;

    void updateDokter(Connection connection, Dokter dokter, String username, String passwordHash)
            throws SQLException;

    List<Poli> findPoli(Connection connection) throws SQLException;

    void insertPoli(Connection connection, Poli poli) throws SQLException;

    void updatePoli(Connection connection, Poli poli) throws SQLException;

    List<AdminView> findAdmin(Connection connection) throws SQLException;

    Optional<Long> findUserIdAdmin(Connection connection, long adminId) throws SQLException;

    Optional<DataCivitas> findCivitas(Connection connection, String nimNip) throws SQLException;

    void insertAdmin(Connection connection, Admin admin, String username, String passwordHash)
            throws SQLException;

    void updateAdmin(Connection connection, Admin admin, String username, String passwordHash)
            throws SQLException;

    boolean isSuperAdmin(Connection connection, long adminId) throws SQLException;

    int countSuperAdminAktif(Connection connection) throws SQLException;

    /** Mengubah is_active profil dan akunnya; mengembalikan users.id bila ada. */
    Optional<Long> setActive(Connection connection, String entity, long id, boolean active)
            throws SQLException;

    void setUserActive(Connection connection, long userId, boolean active) throws SQLException;
}
