package sipoli.service;

import sipoli.dao.JadwalDao;
import sipoli.dao.JdbcJadwalDao;
import sipoli.model.Actor;
import sipoli.model.Jadwal;
import sipoli.model.JadwalView;
import sipoli.util.DbException;
import sipoli.util.TransactionRunner;

import java.util.List;

/** Semua perubahan jadwal memakai transaksi + konteks audit (users.id). */
public class JadwalService {
    private final JadwalDao dao;
    private final TransactionRunner tx;

    public JadwalService() {
        this(new JdbcJadwalDao(), TransactionRunner.jdbc());
    }

    public JadwalService(JadwalDao dao, TransactionRunner tx) {
        this.dao = dao;
        this.tx = tx;
    }

    public List<JadwalView> daftar() throws DbException {
        return tx.run(dao::findView);
    }

    public Jadwal tambah(Jadwal jadwal, Actor actor) throws DbException {
        return tx.run(actor.userId(), connection -> {
            String efektif = dao.statusEfektif(connection, jadwal.getStatus(),
                    jadwal.getTanggal(), jadwal.getJamSelesai());
            if ("selesai".equals(efektif)) {
                throw new DbException(
                        "Jadwal dengan tanggal atau jam yang sudah lewat tidak dapat dibuat.");
            }
            dao.insert(connection, jadwal);
            return jadwal;
        });
    }

    public void ubah(Jadwal jadwal, Actor actor) throws DbException {
        tx.run(actor.userId(), connection -> {
            dao.update(connection, jadwal);
            return null;
        });
    }

    /** Trigger fn_jadwal_ditutup() yang membatalkan reservasi & mengirim notifikasi. */
    public void tutup(long jadwalId, Actor actor) throws DbException {
        tx.run(actor.userId(), connection -> {
            Jadwal jadwal = dao.findById(connection, jadwalId)
                    .orElseThrow(() -> new DbException("Jadwal tidak ditemukan."));
            String efektif = dao.statusEfektif(connection, jadwal.getStatus(),
                    jadwal.getTanggal(), jadwal.getJamSelesai());
            if ("selesai".equals(efektif)) {
                throw new DbException("Jadwal yang sudah selesai tidak dapat ditutup.");
            }
            if ("tutup".equals(efektif)) {
                throw new DbException("Jadwal ini sudah berstatus tutup.");
            }
            dao.tutup(connection, jadwalId);
            return null;
        });
    }
}
