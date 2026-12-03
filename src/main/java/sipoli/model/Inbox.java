package sipoli.model;

import java.time.Instant;

/** Notifikasi in-app. */
public class Inbox {
    private long id;
    private long userId;
    private String tipe;
    private String judul;
    private String pesan;
    private String refTipe;
    private Long refId;
    private boolean butuhAksi;
    private Instant aksiSelesaiAt;
    private Instant dibacaAt;
    private Instant createdAt;

    public long getId() { return id; }
    public void setId(long id) { this.id = id; }
    public long getUserId() { return userId; }
    public void setUserId(long userId) { this.userId = userId; }
    public String getTipe() { return tipe; }
    public void setTipe(String tipe) { this.tipe = tipe; }
    public String getJudul() { return judul; }
    public void setJudul(String judul) { this.judul = judul; }
    public String getPesan() { return pesan; }
    public void setPesan(String pesan) { this.pesan = pesan; }
    public String getRefTipe() { return refTipe; }
    public void setRefTipe(String refTipe) { this.refTipe = refTipe; }
    public Long getRefId() { return refId; }
    public void setRefId(Long refId) { this.refId = refId; }
    public boolean isButuhAksi() { return butuhAksi; }
    public void setButuhAksi(boolean butuhAksi) { this.butuhAksi = butuhAksi; }
    public Instant getAksiSelesaiAt() { return aksiSelesaiAt; }
    public void setAksiSelesaiAt(Instant aksiSelesaiAt) { this.aksiSelesaiAt = aksiSelesaiAt; }
    public Instant getDibacaAt() { return dibacaAt; }
    public void setDibacaAt(Instant dibacaAt) { this.dibacaAt = dibacaAt; }
    public Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }
}
