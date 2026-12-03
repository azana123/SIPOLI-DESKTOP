package sipoli.model;

import java.time.Instant;

/** Reservasi Gigi & Konseling; aturan status ada di trigger database. */
public class Reservasi {
    private long id;
    private String noReservasi;
    private long pasienId;
    private long jadwalId;
    private String keluhan;
    private String status = "menunggu";
    private int rescheduleCount;
    private Long jadwalAwalId;
    private Instant konfirmasiDimintaAt;
    private Instant dikonfirmasiAt;
    private Instant dibatalkanAt;
    private String alasanBatal;

    public long getId() { return id; }
    public void setId(long id) { this.id = id; }
    public String getNoReservasi() { return noReservasi; }
    public void setNoReservasi(String noReservasi) { this.noReservasi = noReservasi; }
    public long getPasienId() { return pasienId; }
    public void setPasienId(long pasienId) { this.pasienId = pasienId; }
    public long getJadwalId() { return jadwalId; }
    public void setJadwalId(long jadwalId) { this.jadwalId = jadwalId; }
    public String getKeluhan() { return keluhan; }
    public void setKeluhan(String keluhan) { this.keluhan = keluhan; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public int getRescheduleCount() { return rescheduleCount; }
    public void setRescheduleCount(int rescheduleCount) { this.rescheduleCount = rescheduleCount; }
    public Long getJadwalAwalId() { return jadwalAwalId; }
    public void setJadwalAwalId(Long jadwalAwalId) { this.jadwalAwalId = jadwalAwalId; }
    public Instant getKonfirmasiDimintaAt() { return konfirmasiDimintaAt; }
    public void setKonfirmasiDimintaAt(Instant konfirmasiDimintaAt) { this.konfirmasiDimintaAt = konfirmasiDimintaAt; }
    public Instant getDikonfirmasiAt() { return dikonfirmasiAt; }
    public void setDikonfirmasiAt(Instant dikonfirmasiAt) { this.dikonfirmasiAt = dikonfirmasiAt; }
    public Instant getDibatalkanAt() { return dibatalkanAt; }
    public void setDibatalkanAt(Instant dibatalkanAt) { this.dibatalkanAt = dibatalkanAt; }
    public String getAlasanBatal() { return alasanBatal; }
    public void setAlasanBatal(String alasanBatal) { this.alasanBatal = alasanBatal; }
}
