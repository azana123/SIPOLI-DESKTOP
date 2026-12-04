package sipoli.util;

import org.junit.jupiter.api.Test;

import java.sql.SQLException;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DbExceptionTest {
    @Test
    void pesanTriggerDiambilTanpaContext() {
        SQLException sql = new SQLException(
                "ERROR: Kuota jadwal sudah penuh (5/5)\nCONTEXT: PL/pgSQL fn_cek_kuota_reservasi()",
                "P0001");
        DbException error = DbException.from(sql);
        assertEquals("Kuota jadwal sudah penuh (5/5)", error.getUserMessage());
        assertEquals("P0001", error.getSqlState());
    }

    @Test
    void duplikatDiterjemahkan() {
        DbException error = DbException.from(new SQLException("duplicate key", "23505"));
        assertEquals("Data yang sama sudah terdaftar.", error.getUserMessage());
        assertEquals("23505", error.getSqlState());
    }

    @Test
    void errorLainDisamarkan() {
        DbException error = DbException.from(new SQLException("rahasia server", "XX000"));
        assertTrue(error.getUserMessage().contains("kendala"));
        assertTrue(!error.getUserMessage().contains("rahasia"));
    }
}
