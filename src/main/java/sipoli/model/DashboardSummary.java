package sipoli.model;

import java.util.List;

/** Angka ringkas di dashboard admin. */
public record DashboardSummary(
        long reservasiHariIni,
        long menungguKonfirmasi,
        long resepMenunggu,
        long notifikasiBelumDibaca,
        List<KuotaPoli> kuotaPerPoli,
        List<ReservasiView> reservasiHariIniList) {
}
