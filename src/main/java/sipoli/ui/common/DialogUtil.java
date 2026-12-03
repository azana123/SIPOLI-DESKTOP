package sipoli.ui.common;

import javax.swing.JOptionPane;
import java.awt.Component;

/** Helper dialog supaya seluruh panel punya gaya pesan yang sama. */
public final class DialogUtil {
    private DialogUtil() { }

    public static void info(Component parent, String pesan) {
        JOptionPane.showMessageDialog(parent, pesan, "Informasi", JOptionPane.INFORMATION_MESSAGE);
    }

    public static void error(Component parent, String pesan) {
        JOptionPane.showMessageDialog(parent, pesan, "Terjadi kesalahan", JOptionPane.ERROR_MESSAGE);
    }

    public static boolean konfirmasi(Component parent, String pesan) {
        return JOptionPane.showConfirmDialog(parent, pesan, "Konfirmasi",
                JOptionPane.YES_NO_OPTION) == JOptionPane.YES_OPTION;
    }

    public static String input(Component parent, String pesan) {
        return JOptionPane.showInputDialog(parent, pesan);
    }

    public static Integer inputAngka(Component parent, String pesan) {
        String teks = input(parent, pesan);
        if (teks == null || teks.isBlank()) {
            return null;
        }
        try {
            return Integer.parseInt(teks.trim());
        } catch (NumberFormatException e) {
            error(parent, "Harus berupa angka.");
            return null;
        }
    }
}
