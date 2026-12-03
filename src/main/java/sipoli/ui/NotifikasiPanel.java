package sipoli.ui;

import sipoli.model.Actor;
import sipoli.model.NotifikasiView;
import sipoli.service.NotifikasiService;
import sipoli.ui.common.DialogUtil;
import sipoli.ui.common.TableModelUtil;
import sipoli.ui.common.UiTask;

import javax.swing.*;
import java.awt.*;
import java.util.ArrayList;
import java.util.List;

/** Inbox notifikasi milik admin yang sedang login. */
public class NotifikasiPanel extends JPanel {
    private final NotifikasiService service = new NotifikasiService();
    private final Actor actor;
    private final JTable tabel = new JTable();
    private final List<NotifikasiView> data = new ArrayList<>();

    public NotifikasiPanel(Actor actor) {
        this.actor = actor;
        setLayout(new BorderLayout(10, 10));
        setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));

        JButton segarkan = new JButton("Segarkan");
        JButton dibaca = new JButton("Tandai dibaca");
        JButton selesai = new JButton("Tandai selesai");
        JButton semua = new JButton("Baca semua");

        JPanel tombol = new JPanel();
        tombol.add(segarkan);
        tombol.add(dibaca);
        tombol.add(selesai);
        tombol.add(semua);
        add(tombol, BorderLayout.NORTH);
        add(new JScrollPane(tabel), BorderLayout.CENTER);

        segarkan.addActionListener(e -> muat());
        dibaca.addActionListener(e -> tandai(false));
        selesai.addActionListener(e -> tandai(true));
        semua.addActionListener(e -> new UiTask<>(() -> service.bacaSemua(actor),
                jumlah -> {
                    DialogUtil.info(this, "Ditandai dibaca: " + jumlah + " notifikasi.");
                    muat();
                },
                err -> DialogUtil.error(this, err.getMessage())).execute());
        muat();
    }

    private void tandai(boolean aksiSelesai) {
        long id = idTerpilih();
        if (id < 0) return;
        new UiTask<>(() -> {
            service.tandaiDibaca(id, aksiSelesai, actor);
            return null;
        }, v -> muat(), e -> DialogUtil.error(this, e.getMessage())).execute();
    }

    private void muat() {
        new UiTask<>(() -> service.daftar(actor), this::tampilkan,
                e -> DialogUtil.error(this, e.getMessage())).execute();
    }

    private void tampilkan(List<NotifikasiView> baris) {
        data.clear();
        data.addAll(baris);
        tabel.setModel(TableModelUtil.model(
                new String[]{"ID", "Tipe", "Judul", "Pesan", "Butuh aksi", "Selesai", "Dibaca", "Waktu"},
                data,
                n -> new Object[]{n.id(), n.tipe(), n.judul(), n.pesan(), n.butuhAksi(),
                        n.aksiSelesai(), n.dibacaAt() != null, n.createdAt()}));
    }

    private long idTerpilih() {
        int baris = tabel.getSelectedRow();
        if (baris < 0) {
            DialogUtil.info(this, "Pilih baris notifikasi terlebih dahulu.");
            return -1;
        }
        return (Long) tabel.getValueAt(baris, 0);
    }
}
