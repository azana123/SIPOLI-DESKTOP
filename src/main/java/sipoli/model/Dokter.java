package sipoli.model;

/** Dokter / psikolog. profesi: dokter umum | dokter gigi | psikolog. */
public class Dokter {
    private long id;
    private long userId;
    private int poliId;
    private String nama;
    private String noStr;
    private String noHp;
    private String email;
    private String profesi;
    private boolean active = true;

    public long getId() { return id; }
    public void setId(long id) { this.id = id; }
    public long getUserId() { return userId; }
    public void setUserId(long userId) { this.userId = userId; }
    public int getPoliId() { return poliId; }
    public void setPoliId(int poliId) { this.poliId = poliId; }
    public String getNama() { return nama; }
    public void setNama(String nama) { this.nama = nama; }
    public String getNoStr() { return noStr; }
    public void setNoStr(String noStr) { this.noStr = noStr; }
    public String getNoHp() { return noHp; }
    public void setNoHp(String noHp) { this.noHp = noHp; }
    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }
    public String getProfesi() { return profesi; }
    public void setProfesi(String profesi) { this.profesi = profesi; }
    public boolean isActive() { return active; }
    public void setActive(boolean active) { this.active = active; }
}
