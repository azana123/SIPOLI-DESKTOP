package sipoli.service;

import sipoli.dao.JdbcObatDao;
import sipoli.dao.ObatDao;
import sipoli.model.Actor;
import sipoli.model.Obat;
import sipoli.util.DbException;
import sipoli.util.TransactionRunner;

import java.util.List;

/** Inventaris obat. Semua perubahan stok lewat function database, bukan UPDATE biasa. */
public class ObatService {
    private final ObatDao dao;
    private final TransactionRunner tx;

    public ObatService() {
        this(new JdbcObatDao(), TransactionRunner.jdbc());
    }

    public ObatService(ObatDao dao, TransactionRunner tx) {
        this.dao = dao;
        this.tx = tx;
    }

    public List<Obat> daftar() throws DbException {
        return tx.run(dao::findAll);
    }

    public List<Obat> perluPerhatian() throws DbException {
        return tx.run(dao::perluPerhatian);
    }

    public Obat tambahObat(Obat obat, int stokAwal, Actor actor) throws DbException {
        if (stokAwal < 0) {
            throw new DbException("Stok awal tidak boleh negatif.");
        }
        return tx.run(actor.userId(), connection -> {
            dao.create(connection, obat, actor.adminId(), stokAwal);
            return obat;
        });
    }

    public void tambahStok(long obatId, int jumlah, Actor actor, String keterangan) throws DbException {
        if (jumlah <= 0) {
            throw new DbException("Jumlah penambahan stok harus lebih dari 0.");
        }
        tx.run(actor.userId(), connection -> {
            dao.tambahStok(connection, obatId, jumlah, actor.adminId(), keterangan);
            return null;
        });
    }

    public void kurangStok(long obatId, int jumlah, Actor actor, String keterangan) throws DbException {
        if (jumlah <= 0) {
            throw new DbException("Jumlah pengeluaran stok harus lebih dari 0.");
        }
        tx.run(actor.userId(), connection -> {
            dao.kurangStok(connection, obatId, jumlah, actor.adminId(), keterangan);
            return null;
        });
    }

    public void toggleActive(long obatId, boolean active, Actor actor) throws DbException {
        tx.run(actor.userId(), connection -> {
            dao.toggleActive(connection, obatId, active);
            return null;
        });
    }
}
