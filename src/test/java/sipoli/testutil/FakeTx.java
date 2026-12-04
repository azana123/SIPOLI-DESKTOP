package sipoli.testutil;

import sipoli.util.DbException;
import sipoli.util.SqlWork;
import sipoli.util.TransactionRunner;

import java.util.ArrayList;
import java.util.List;

/** Transaksi palsu: langsung jalankan work dengan Connection null. */
public class FakeTx implements TransactionRunner {
    public final List<Long> auditIds = new ArrayList<>();
    public int jumlahTransaksi;

    @Override
    public <T> T run(SqlWork<T> work) throws DbException {
        jumlahTransaksi++;
        try {
            return work.run(null);
        } catch (DbException e) {
            throw e;
        } catch (Exception e) {
            throw new DbException(e.getMessage(), e);
        }
    }

    @Override
    public <T> T run(long auditUserId, SqlWork<T> work) throws DbException {
        auditIds.add(auditUserId);
        return run(work);
    }
}
