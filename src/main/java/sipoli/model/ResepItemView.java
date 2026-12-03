package sipoli.model;

import java.time.Instant;

/**
 * Satu item resep. {@code obatId} null berarti obat luar yang tidak ada di katalog.
 * Stok hanya dipotong ketika status item menjadi {@code diserahkan}.
 */
public record ResepItemView(
        long id,
        long pemeriksaanId,
        Long obatId,
        String kodeObat,
        String namaItem,
        String satuanItem,
        String bentukItem,
        int jumlah,
        String aturanPakai,
        String statusItem,
        boolean stokDipotong,
        Integer stokSaatIni,
        String ketersediaan,
        Instant diprosesAt) {

    public boolean bisaDiserahkan() {
        return obatId != null && "menunggu".equals(statusItem) && "tersedia".equals(ketersediaan);
    }
}
