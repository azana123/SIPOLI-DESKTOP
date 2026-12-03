package sipoli.model;

import java.time.Instant;

/** Notifikasi inbox milik user yang sedang login. */
public record NotifikasiView(
        long id,
        String tipe,
        String judul,
        String pesan,
        String refTipe,
        Long refId,
        boolean butuhAksi,
        boolean aksiSelesai,
        Instant dibacaAt,
        Instant createdAt) {
}
