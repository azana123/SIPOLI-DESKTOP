package sipoli.ui;

import sipoli.model.Actor;
import sipoli.model.User;
import sipoli.ui.datamaster.DatamasterPanel;

import javax.swing.*;

/** Frame utama: satu tab per modul admin. */
public class MainFrame extends JFrame {
    private final User pengguna;

    public MainFrame(User pengguna) {
        super("SIPOLI Admin Desktop — " + pengguna.getUsername());
        this.pengguna = pengguna;
        setDefaultCloseOperation(EXIT_ON_CLOSE);

        Actor actor = Actor.from(pengguna);
        JTabbedPane tab = new JTabbedPane();
        tab.addTab("Dashboard", new DashboardPanel());
        tab.addTab("Jadwal", new JadwalPanel(actor));
        tab.addTab("Reservasi", new ReservasiPanel(actor));
        tab.addTab("Konfirmasi", new KonfirmasiPanel(actor));
        tab.addTab("Obat", new ObatPanel(actor));
        tab.addTab("Datamaster", new DatamasterPanel(actor));
        tab.addTab("Resep", new ResepPanel(actor));
        tab.addTab("Notifikasi", new NotifikasiPanel(actor));
        tab.addTab("Informasi", new InformasiPanel(actor));

        setContentPane(tab);
        setSize(980, 640);
        setLocationRelativeTo(null);
    }

    public User getPengguna() {
        return pengguna;
    }
}
