package sipoli.dao;

import sipoli.model.HasilPenyerahan;
import sipoli.model.PengaturanKlinik;
import sipoli.model.ResepDetailView;
import sipoli.model.ResepView;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;
import java.util.Optional;
import java.util.Set;

/**
 * Penyiapan obat di apotek. Stok tidak pernah di-UPDATE langsung dari sini:
 * penyerahan item memakai {@code fn_proses_resep_item()} di database.
 */
public interface ResepDao {
    List<ResepView> daftar(Connection connection) throws SQLException;

    Optional<ResepDetailView> detail(Connection connection, long permintaanId) throws SQLException;

    /** Hanya untuk status {@code disiapkan} dan {@code dibatalkan}. */
    void updateStatus(Connection connection, long permintaanId, String statusBaru,
                      String catatan, long adminId) throws SQLException;

    /** Menyerahkan item terpilih dari stok klinik; item lain menjadi perlu resep luar. */
    HasilPenyerahan prosesPenyerahan(Connection connection, long permintaanId,
                                     Set<Long> serahkanIds, String catatan, long adminId)
            throws SQLException;

    /** Mencatat pembukaan/cetak resep luar dan menambah jumlah_cetak. */
    void catatCetak(Connection connection, long permintaanId, long adminId) throws SQLException;

    PengaturanKlinik pengaturanKlinik(Connection connection) throws SQLException;
}
