package sipoli.model;

import java.time.LocalTime;

/** DTO baca untuk tabel Reservasi admin. */
public record ReservasiView(
        long id,
        String noReservasi,
        String pasien,
        String poli,
        LocalTime jamMulai,
        String status) {
}
