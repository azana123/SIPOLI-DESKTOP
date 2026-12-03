package sipoli.ui;

import sipoli.model.Actor;
import sipoli.model.KonfirmasiView;
import sipoli.service.KonfirmasiService;
import sipoli.ui.common.DialogUtil;
import sipoli.ui.common.TableModelUtil;
import sipoli.ui.common.UiTask;

import javax.swing.*;
import java.awt.*;
import java.util.ArrayList;
import java.util.List;

/** Respons konfirmasi kehadiran untuk reservasi Konseling hari ini. */
public class KonfirmasiPanel extends JPanel {
    private final KonfirmasiService service = new KonfirmasiService();
    private final Actor actor;
    private final JTable tabel = new JTable();
    private final List<KonfirmasiView> data = new ArrayList<>();

    public KonfirmasiPanel(Actor actor) {
        this.actor = actor;
        setLayout(new BorderLayout(10, 10));
        setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));

        JButton segarkan = new JButton("Segarkan");
        JButton hadir = new JButton("Hadir");
        JButton tidakHadir = new JButton("Tidak bisa hadir");

        JPanel tombol = new JPanel();
        tombol.add(segarkan);
        tombol.add(hadir);
        tombol.add(tidakHadir);
        add(tombol, BorderLayout.NORTH);
        add(new JScrollPane(tabel), BorderLayout.CENTER);

        segarkan.addActionListener(e -> muat());
        hadir.addActionListener(e -> catat(true));
        tidakHadir.addActionListener(e -> catat(false));
        muat();
    }

    private void catat(boolean hadir) {
        long id = idTerpilih();
        if (id < 0) return;
        String catatan = hadir ? null
                : DialogUtil.input(this, "Catatan respons (opsional):");
        new UiTask<>(() -> service.catat(id, hadir, catatan, actor),
                hasil -> {
                    DialogUtil.info(this, "Hasil konfirmasi: " + hasil);
                    muat();
                },
                e -> DialogUtil.error(this, e.getMessage())).execute();
    }

    private void muat() {
        new UiTask<>(service::daftar, this::tampilkan,
                e -> DialogUtil.error(this, e.getMessage())).execute();
    }

    private void tampilkan(List<KonfirmasiView> baris) {
        data.clear();
        data.addAll(baris);
        tabel.setModel(TableModelUtil.model(
                new String[]{"ID", "No. Reservasi", "Pasien", "NIM/NIP", "Poli", "Jam", "Status", "Dokter"},
                data,
                k -> new Object[]{k.reservasiId(), k.noReservasi(), k.pasien(), k.nimNip(),
                        "Konseling", k.jamMulai(), k.status(), k.dokter()}));
    }

    private long idTerpilih() {
        int baris = tabel.getSelectedRow();
        if (baris < 0) {
            DialogUtil.info(this, "Pilih baris reservasi terlebih dahulu.");
            return -1;
        }
        return (Long) tabel.getValueAt(baris, 0);
    }
}
