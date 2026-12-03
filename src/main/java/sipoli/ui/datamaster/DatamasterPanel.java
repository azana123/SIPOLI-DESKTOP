package sipoli.ui.datamaster;

import sipoli.model.Actor;

import javax.swing.*;
import java.awt.*;

/** Tab Datamaster: data pasien, dokter, poli, dan admin. */
public class DatamasterPanel extends JPanel {
    public DatamasterPanel(Actor actor) {
        super(new BorderLayout());
        JTabbedPane tab = new JTabbedPane();
        tab.addTab("Pasien", new PasienPanel(actor));
        tab.addTab("Dokter", new DokterPanel(actor));
        tab.addTab("Poli", new PoliPanel(actor));
        tab.addTab("Admin", new AdminPanel(actor));
        add(tab, BorderLayout.CENTER);
    }
}
