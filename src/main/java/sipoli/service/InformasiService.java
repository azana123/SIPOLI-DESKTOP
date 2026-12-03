package sipoli.service;

import sipoli.dao.InformasiDao;
import sipoli.dao.JdbcInformasiDao;
import sipoli.model.Actor;
import sipoli.model.InformasiRiwayat;
import sipoli.util.DbException;
import sipoli.util.TransactionRunner;

import java.util.List;

/** Kirim informasi ke pasien aktif (semua/mahasiswa/dosen/staf). */
public class InformasiService {
    private final InformasiDao dao;
    private final TransactionRunner tx;

    public InformasiService() {
        this(new JdbcInformasiDao(), TransactionRunner.jdbc());
    }

    public InformasiService(InformasiDao dao, TransactionRunner tx) {
        this.dao = dao;
        this.tx = tx;
    }

    public List<InformasiRiwayat> riwayat() throws DbException {
        return tx.run(dao::riwayat);
    }

    public int kirim(String judul, String pesan, String target, Actor actor) throws DbException {
        if (judul == null || judul.isBlank() || pesan == null || pesan.isBlank()) {
            throw new DbException("Judul dan isi pesan wajib diisi.");
        }
        return tx.run(actor.userId(),
                connection -> dao.kirim(connection, judul.trim(), pesan.trim(), target));
    }
}
