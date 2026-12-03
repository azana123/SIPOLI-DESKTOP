package sipoli.model;

import java.time.LocalDate;

/** Data civitas akademika; dipakai untuk validasi pembuatan akun admin. */
public record DataCivitas(
        String nimNip,
        String nama,
        char jenisKelamin,
        LocalDate tanggalLahir,
        String statusCivitas,
        String unit,
        Integer angkatan,
        String statusKeanggotaan) {
}
