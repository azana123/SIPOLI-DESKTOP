package sipoli.dao;

import sipoli.model.Jadwal;
import sipoli.model.JadwalView;

import java.sql.Connection;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

/** Kontrak jadwal: CRUD plus tampilan gabungan dan soft-delete (tutup). */
public interface JadwalDao extends CrudDao<Jadwal, Long> {
    List<JadwalView> findView(Connection connection) throws SQLException;

    void tutup(Connection connection, long id) throws SQLException;

    /**
     * Status efektif dihitung database agar zona waktu WIB dan aturan "selesai"
     * selalu sama dengan modul web. Status tersimpan tidak diubah.
     */
    String statusEfektif(Connection connection, String status, LocalDate tanggal,
                         LocalTime jamSelesai) throws SQLException;
}
