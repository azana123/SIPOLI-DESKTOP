package sipoli.model;

/** Profil admin; super admin dibatasi oleh DatamasterService di sisi PHP. */
public class Admin {
    private long id;
    private long userId;
    private String nama;
    private String nimNip;
    private boolean superAdmin;
    private boolean active = true;
    private String noHp;
    private String email;

    public long getId() { return id; }
    public void setId(long id) { this.id = id; }
    public long getUserId() { return userId; }
    public void setUserId(long userId) { this.userId = userId; }
    public String getNama() { return nama; }
    public void setNama(String nama) { this.nama = nama; }
    public String getNimNip() { return nimNip; }
    public void setNimNip(String nimNip) { this.nimNip = nimNip; }
    public boolean isSuperAdmin() { return superAdmin; }
    public void setSuperAdmin(boolean superAdmin) { this.superAdmin = superAdmin; }
    public boolean isActive() { return active; }
    public void setActive(boolean active) { this.active = active; }
    public String getNoHp() { return noHp; }
    public void setNoHp(String noHp) { this.noHp = noHp; }
    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }
}
