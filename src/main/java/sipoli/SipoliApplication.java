package sipoli;

import sipoli.config.Database;
import sipoli.config.DatabaseConfig;
import sipoli.ui.LoginFrame;

import javax.swing.SwingUtilities;
import javax.swing.UIManager;

/** Entry point aplikasi desktop admin SIPOLI. */
public final class SipoliApplication {
    private SipoliApplication() { }

    public static void main(String[] args) {
        try {
            UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
        } catch (Exception ignored) {
            // pakai look and feel default Java
        }

        Database.init(DatabaseConfig.fromEnvironment());

        SwingUtilities.invokeLater(() -> new LoginFrame().setVisible(true));
    }
}
