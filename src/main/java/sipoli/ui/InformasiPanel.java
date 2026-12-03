package sipoli.ui;

import sipoli.model.Actor;
import sipoli.model.InformasiRiwayat;
import sipoli.service.InformasiService;
import sipoli.ui.common.DialogUtil;
import sipoli.ui.common.TableModelUtil;
import sipoli.ui.common.UiTask;

import javax.swing.*;
import java.awt.*;
import java.util.ArrayList;
import java.util.List;

/** Kirim informasi massal ke pasien aktif dan lihat riwayatnya. */
public class InformasiPanel extends JPanel {
    private final InformasiService service = new InformasiService();
    private final Actor actor;
    private final JTextField judul = new JTextField(24);
    private final JTextArea pesan = new JTextArea(3, 24);
    private final JComboBox<String> target = new JComboBox<>(
            new String[]{"semua", "mahasiswa", "dosen", "staf"});
    private final JTable tabel = new JTable();
    private final List<InformasiRiwayat> data = new ArrayList<>();

    public InformasiPanel(Actor actor) {
        this.actor = actor;
        setLayout(new BorderLayout(10, 10));
        setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));

        pesan.setLineWrap(true);
        pesan.setWrapStyleWord(true);

        JPanel form = new JPanel(new GridBagLayout());
        GridBagConstraints c = new GridBagConstraints();
        c.insets = new Insets(4, 4, 4, 4);
        c.anchor = GridBagConstraints.WEST;
        c.fill = GridBagConstraints.HORIZONTAL;
        c.gridx = 0; c.gridy = 0; form.add(new JLabel("Judul"), c);
        c.gridx = 1; form.add(judul, c);
        c.gridx = 0; c.gridy = 1; c.anchor = GridBagConstraints.NORTHWEST;
        form.add(new JLabel("Pesan"), c);
        c.gridx = 1; form.add(new JScrollPane(pesan), c);
        c.gridx = 0; c.gridy = 2; c.anchor = GridBagConstraints.WEST;
        form.add(new JLabel("Target"), c);
        c.gridx = 1; form.add(target, c);

        JButton kirim = new JButton("Kirim");
        JButton segarkan = new JButton("Segarkan riwayat");
        JPanel tombol = new JPanel();
        tombol.add(kirim);
        tombol.add(segarkan);
        c.gridx = 1; c.gridy = 3; form.add(tombol, c);

        add(form, BorderLayout.NORTH);
        add(new JScrollPane(tabel), BorderLayout.CENTER);

        kirim.addActionListener(e -> kirim());
        segarkan.addActionListener(e -> muat());
        muat();
    }

    private void kirim() {
        String judulPesan = judul.getText().trim();
        String isiPesan = pesan.getText().trim();
        String targetPenerima = String.valueOf(target.getSelectedItem());
        new UiTask<>(() -> service.kirim(judulPesan, isiPesan, targetPenerima, actor),
                jumlah -> {
                    DialogUtil.info(this, "Informasi terkirim ke " + jumlah + " akun pasien.");
                    judul.setText("");
                    pesan.setText("");
                    muat();
                },
                e -> DialogUtil.error(this, e.getMessage())).execute();
    }

    private void muat() {
        new UiTask<>(service::riwayat, this::tampilkan,
                e -> DialogUtil.error(this, e.getMessage())).execute();
    }

    private void tampilkan(List<InformasiRiwayat> baris) {
        data.clear();
        data.addAll(baris);
        tabel.setModel(TableModelUtil.model(
                new String[]{"Judul", "Pesan", "Waktu", "Penerima"},
                data,
                i -> new Object[]{i.judul(), i.pesan(), i.createdAt(), i.jumlahPenerima()}));
    }
}
