# SIPOLI Desktop — Sistem Informasi Manajemen Poliklinik POLINEMA

Aplikasi desktop berbasis Java Swing & PostgreSQL untuk membantu operasional admin Poliklinik Politeknik Negeri Malang (POLINEMA), mulai dari manajemen antrean, kuota layanan (maksimal 5 layanan/hari), hingga pengelolaan stok obat dan resep.

## Teknologi yang Digunakan
- **Bahasa & Runtime:** Java (JDK 21)
- **GUI:** Java Swing
- **Build Tool:** Apache Maven
- **Database:** PostgreSQL (JDBC)

## Fitur Utama Admin
- **Beranda:** Ringkasan data harian, monitor kuota poli, dan pendaftaran pasien offline (*walk-in*).
- **Jadwal & Kuota:** Pengaturan jadwal dokter dan batas kuota layanan harian.
- **Reservasi & Konfirmasi:** Verifikasi pendaftaran pasien dan manajemen antrean.
- **Data Master:** Pengelolaan data admin, dokter, pasien, dan poli.
- **Obat & Stok:** Manajemen data obat, stok menipis, serta persetujuan permintaan obat.
- **Resep:** Pencatatan detail item resep, penyerahan obat, dan cetak resep.
- **Kirim Informasi:** Pengiriman pengumuman/notifikasi ke pengguna.

## Cara Menjalankan Proyek
1. Salin file `.env.example` menjadi `.env`, lalu sesuaikan kredensial koneksi PostgreSQL (`DB_URL`, `DB_USER`, `DB_PASS`).
2. Pastikan PostgreSQL aktif dan tabel database sudah tersedia.
3. Jalankan lewat terminal:
   ```bash
   mvn clean compile exec:java