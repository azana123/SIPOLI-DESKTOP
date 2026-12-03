package sipoli.util;

import sipoli.config.Database;

/**
 * Abstraksi transaksi supaya service bisa diuji tanpa PostgreSQL.
 * Implementasi produksi ada di {@link Database}; tes memakai fake yang memanggil
 * langsung {@link SqlWork#run(java.sql.Connection)} dengan koneksi null.
 */
public interface TransactionRunner {
    <T> T run(SqlWork<T> work) throws DbException;

    /** Menjalankan kerja dengan konteks audit {@code app.user_id} (dipakai fn_audit()). */
    <T> T run(long auditUserId, SqlWork<T> work) throws DbException;

    static TransactionRunner jdbc() {
        return new TransactionRunner() {
            @Override
            public <T> T run(SqlWork<T> work) throws DbException {
                return Database.inTransaction(work);
            }

            @Override
            public <T> T run(long auditUserId, SqlWork<T> work) throws DbException {
                return Database.inTransaction(auditUserId, work);
            }
        };
    }
}
