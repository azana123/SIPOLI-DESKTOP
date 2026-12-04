package sipoli.config;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class DatabaseConfigTest {
    @Test
    void membacaNilaiDariEnv() {
        Env env = new Env(Map.of(
                "SIPOLI_DB_HOST", "db.contoh.test",
                "SIPOLI_DB_PORT", "6543",
                "SIPOLI_DB_NAME", "sipoli_uji",
                "SIPOLI_DB_USER", "aplikasi",
                "SIPOLI_DB_PASSWORD", "rahasia",
                "SIPOLI_DB_SSLMODE", "require"));

        DatabaseConfig config = DatabaseConfig.fromEnvironment(env);

        assertEquals("jdbc:postgresql://db.contoh.test:6543/sipoli_uji?sslmode=require", config.jdbcUrl());
        assertEquals("aplikasi", config.user());
        assertEquals("rahasia", config.password());
    }

    @Test
    void nilaiKosongMemakaiDefault() {
        DatabaseConfig config = DatabaseConfig.fromEnvironment(new Env(Map.of()));

        assertEquals("jdbc:postgresql://localhost:5432/db_sipoli?sslmode=prefer", config.jdbcUrl());
        assertEquals("postgres", config.user());
    }

    @Test
    void parserMengabaikanKomentarDanMembacaKutip() {
        Map<String, String> hasil = Env.parse(List.of(
                "# komentar",
                "",
                "SIPOLI_DB_HOST=localhost",
                "export SIPOLI_DB_NAME=\"db_sipoli\"",
                "SIPOLI_DB_PASSWORD='rahasia # bukan komentar'",
                "SIPOLI_DB_SSLMODE=require # komentar akhir",
                "baris tanpa sama dengan"));

        assertEquals("localhost", hasil.get("SIPOLI_DB_HOST"));
        assertEquals("db_sipoli", hasil.get("SIPOLI_DB_NAME"));
        assertEquals("rahasia # bukan komentar", hasil.get("SIPOLI_DB_PASSWORD"));
        assertEquals("require", hasil.get("SIPOLI_DB_SSLMODE"));
        assertNull(hasil.get("baris tanpa sama dengan"));
    }
}
