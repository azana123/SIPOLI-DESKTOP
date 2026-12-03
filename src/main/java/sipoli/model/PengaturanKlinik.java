package sipoli.model;

/** Identitas klinik untuk kop dan catatan kaki resep luar. */
public record PengaturanKlinik(
        String nama,
        String alamat,
        String telepon,
        String email,
        String kota,
        String catatan) {
}
