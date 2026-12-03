package sipoli.util;

import java.sql.Connection;

/** Satu unit kerja SQL yang dijalankan di dalam transaksi. */
@FunctionalInterface
public interface SqlWork<T> {
    T run(Connection connection) throws Exception;
}
