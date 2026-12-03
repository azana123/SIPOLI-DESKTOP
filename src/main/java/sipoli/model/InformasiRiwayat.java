package sipoli.model;

import java.time.Instant;

/** Ringkasan informasi yang pernah dikirim (dikelompokkan per judul/pesan/waktu). */
public record InformasiRiwayat(
        String judul,
        String pesan,
        Instant createdAt,
        long jumlahPenerima) {
}
