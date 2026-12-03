package sipoli.ui;

import sipoli.model.User;
import sipoli.service.AuthService;
import sipoli.ui.common.DialogUtil;
import sipoli.ui.common.UiTask;

import javax.swing.*;
import java.awt.*;

/** Form login desktop. Session tidak disimpan: setiap aksi memakai koneksi + audit user_id. */
public class LoginFrame extends JFrame {
    private final JTextField username = new JTextField(18);
    private final JPasswordField password = new JPasswordField(18);
    private final JButton masuk = new JButton("Masuk");
    private final AuthService auth = new AuthService();

    public LoginFrame() {
        super("SIPOLI — Login Admin");
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setResizable(false);

        JLabel judul = new JLabel("Sistem Informasi Poliklinik", SwingConstants.CENTER);
        judul.setFont(judul.getFont().deriveFont(Font.BOLD, 18f));

        JPanel form = new JPanel(new GridLayout(0, 2, 8, 8));
        form.setBorder(BorderFactory.createEmptyBorder(8, 16, 8, 16));
        form.add(new JLabel("Username"));
        form.add(username);
        form.add(new JLabel("Password"));
        form.add(password);

        JPanel tombol = new JPanel();
        tombol.add(masuk);

        JPanel root = new JPanel(new BorderLayout(10, 10));
        root.setBorder(BorderFactory.createEmptyBorder(20, 20, 20, 20));
        root.add(judul, BorderLayout.NORTH);
        root.add(form, BorderLayout.CENTER);
        root.add(tombol, BorderLayout.SOUTH);
        setContentPane(root);

        masuk.addActionListener(e -> login());
        getRootPane().setDefaultButton(masuk);
        pack();
        setLocationRelativeTo(null);
    }

    private void login() {
        String user = username.getText().trim();
        String pass = new String(password.getPassword());
        masuk.setEnabled(false);
        new UiTask<>(
                () -> auth.login(user, pass),
                this::berhasil,
                e -> {
                    masuk.setEnabled(true);
                    DialogUtil.error(this, e.getMessage());
                }).execute();
    }

    private void berhasil(User user) {
        if (user.isMustChangePassword() && !gantiPasswordWajib(user)) {
            masuk.setEnabled(true);
            return;
        }
        dispose();
        new MainFrame(user).setVisible(true);
    }

    /** Dialog wajib ganti password sebelum masuk ke aplikasi. */
    private boolean gantiPasswordWajib(User user) {
        while (true) {
            JPasswordField baru = new JPasswordField(18);
            JPasswordField ulang = new JPasswordField(18);
            JPanel form = new JPanel(new GridLayout(0, 2, 8, 8));
            form.add(new JLabel("Password baru"));
            form.add(baru);
            form.add(new JLabel("Ulangi password"));
            form.add(ulang);

            int pilihan = JOptionPane.showConfirmDialog(this, form, "Wajib ganti password",
                    JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
            if (pilihan != JOptionPane.OK_OPTION) {
                return false;
            }
            String sandi = new String(baru.getPassword());
            if (sandi.length() < 8) {
                DialogUtil.error(this, "Password baru minimal 8 karakter.");
                continue;
            }
            if (!sandi.equals(new String(ulang.getPassword()))) {
                DialogUtil.error(this, "Ulangi password tidak sama.");
                continue;
            }
            try {
                auth.changePassword(user.getId(), sandi);
                user.setMustChangePassword(false);
                return true;
            } catch (sipoli.util.DbException e) {
                DialogUtil.error(this, e.getMessage());
            }
        }
    }
}
