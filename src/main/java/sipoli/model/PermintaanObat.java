package sipoli.model;

import java.time.Instant;

/** Status penyiapan obat di apotek; dibuat otomatis saat resep pertama masuk. */
public class PermintaanObat {
    private long id;
    private long pemeriksaanId;
    private String status = "menunggu";
    private Long diprosesOleh;
    private Instant waktuDiserahkan;
    private String catatan;

    public long getId() { return id; }
    public void setId(long id) { this.id = id; }
    public long getPemeriksaanId() { return pemeriksaanId; }
    public void setPemeriksaanId(long pemeriksaanId) { this.pemeriksaanId = pemeriksaanId; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public Long getDiprosesOleh() { return diprosesOleh; }
    public void setDiprosesOleh(Long diprosesOleh) { this.diprosesOleh = diprosesOleh; }
    public Instant getWaktuDiserahkan() { return waktuDiserahkan; }
    public void setWaktuDiserahkan(Instant waktuDiserahkan) { this.waktuDiserahkan = waktuDiserahkan; }
    public String getCatatan() { return catatan; }
    public void setCatatan(String catatan) { this.catatan = catatan; }
}
