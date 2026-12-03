package sipoli.service;

import sipoli.dao.JdbcKonfirmasiDao;
import sipoli.dao.KonfirmasiDao;
import sipoli.model.Actor;
import sipoli.model.KonfirmasiView;
import sipoli.util.DbException;
import sipoli.util.TransactionRunner;

import java.util.List;

/** Mencatat respons konfirmasi kehadiran reservasi Konseling. */
public class KonfirmasiService {
    private final KonfirmasiDao dao;
    private final TransactionRunner tx;

    public KonfirmasiService() {
        this(new JdbcKonfirmasiDao(), TransactionRunner.jdbc());
    }

    public KonfirmasiService(KonfirmasiDao dao, TransactionRunner tx) {
        this.dao = dao;
        this.tx = tx;
    }

    public List<KonfirmasiView> daftar() throws DbException {
        return tx.run(dao::daftar);
    }

    public String catat(long reservasiId, boolean hadir, String catatan, Actor actor)
            throws DbException {
        return tx.run(actor.userId(),
                connection -> dao.catatRespons(connection, reservasiId, hadir, catatan));
    }
}
