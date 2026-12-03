package sipoli.service;

import sipoli.dao.JdbcResepDao;
import sipoli.dao.ResepDao;
import sipoli.model.Actor;
import sipoli.model.HasilPenyerahan;
import sipoli.model.PengaturanKlinik;
import sipoli.model.ResepDetailView;
import sipoli.model.ResepView;
import sipoli.util.DbException;
import sipoli.util.TransactionRunner;

import java.util.List;
import java.util.Set;

/**
 * Alur apotek: siapkan/batalkan, proses penyerahan per item, lalu cetak resep luar.
 * Status {@code diserahkan} tidak boleh lewat {@link #ubahStatus} karena stok harus
 * dipotong oleh fn_proses_resep_item().
 */
public class ResepService {
    private static final Set<String> STATUS = Set.of("disiapkan", "dibatalkan");

    private final ResepDao dao;
    private final TransactionRunner tx;

    public ResepService() {
        this(new JdbcResepDao(), TransactionRunner.jdbc());
    }

    public ResepService(ResepDao dao, TransactionRunner tx) {
        this.dao = dao;
        this.tx = tx;
    }

    public List<ResepView> daftar() throws DbException {
        return tx.run(dao::daftar);
    }

    public ResepDetailView detail(long permintaanId) throws DbException {
        if (permintaanId <= 0) {
            throw new DbException("Data permintaan resep tidak valid.");
        }
        return tx.run(c -> dao.detail(c, permintaanId)
                .orElseThrow(() -> new DbException("Data permintaan resep tidak ditemukan.")));
    }

    public void ubahStatus(long permintaanId, String statusBaru, String catatan, Actor actor)
            throws DbException {
        if ("diserahkan".equals(statusBaru)) {
            throw new DbException("Gunakan proses penyerahan untuk memotong stok obat.");
        }
        if (statusBaru == null || !STATUS.contains(statusBaru)) {
            throw new DbException("Status pemrosesan resep tidak valid.");
        }
        tx.run(actor.userId(), connection -> {
            dao.updateStatus(connection, permintaanId, statusBaru, catatan, actor.adminId());
            return null;
        });
    }

    public HasilPenyerahan prosesPenyerahan(long permintaanId, Set<Long> serahkanIds,
                                             String catatan, Actor actor) throws DbException {
        if (permintaanId <= 0) {
            throw new DbException("Data permintaan resep tidak valid.");
        }
        if (actor == null || actor.adminId() <= 0) {
            throw new DbException("Sesi admin tidak valid.");
        }
        Set<Long> dipilih = serahkanIds == null ? Set.of() : serahkanIds;
        return tx.run(actor.userId(), connection ->
                dao.prosesPenyerahan(connection, permintaanId, dipilih, catatan, actor.adminId()));
    }

    public void catatCetak(long permintaanId, Actor actor) throws DbException {
        if (permintaanId <= 0) {
            throw new DbException("Data cetak resep tidak valid.");
        }
        if (actor == null || actor.adminId() <= 0) {
            throw new DbException("Sesi admin tidak valid.");
        }
        tx.run(actor.userId(), connection -> {
            dao.catatCetak(connection, permintaanId, actor.adminId());
            return null;
        });
    }

    public PengaturanKlinik pengaturanKlinik() throws DbException {
        return tx.run(dao::pengaturanKlinik);
    }
}
