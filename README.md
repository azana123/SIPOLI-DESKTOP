# SIPOLI Admin Desktop (PBO)

Aplikasi desktop **Java Swing** untuk modul admin SIPOLI. Aplikasi terhubung langsung dengan database SIPOLI (PostgreSQL) di Neon melalui **JDBC** dan memakai schema database yang sama dengan SIPOLI.

Aplikasi mencakup sembilan modul admin: Dashboard, Jadwal, Reservasi, Konfirmasi, Obat, Datamaster, Resep, Notifikasi, dan Informasi. Login dibatasi untuk akun dengan role `admin`. Akun dokter dan pasien tidak dapat masuk ke aplikasi desktop ini.

## 1. Dependency

| Komponen | Versi | Kegunaan |
|---|---|---|
| Java | 17 atau lebih baru | Bahasa dan runtime aplikasi; proyek dikompilasi dengan `release=17` |
| Maven | 3.9 atau lebih baru | Build, dependency management, dan menjalankan aplikasi |
| PostgreSQL | Sesuai schema `sql/` di project SIPOLI| Database utama aplikasi. Project ini tidak memakai database lokal karena sudah terhubung dengan database SIPOLI |
| `org.postgresql:postgresql` | 42.7.4 | Driver JDBC PostgreSQL |
| `org.mindrot:jbcrypt` | 0.4 | Hash dan verifikasi password |
| `org.junit.jupiter:junit-jupiter` | 5.11.4 | Unit test dengan scope `test` |
| `maven-surefire-plugin` | 3.5.2 | Menjalankan test JUnit |
| `exec-maven-plugin` | 3.5.0 | Menjalankan `sipoli.SipoliApplication` |

Proyek menggunakan encoding `UTF-8` dan mendefinisikan dependency pada `pom.xml`.

## 2. Struktur Folder

```text
SIPOLI-DESKTOP/
├── pom.xml
├── .env.example
├── .gitignore
├── README.md
└── src/
    ├── main/java/sipoli/
    │   ├── SipoliApplication.java
    │   ├── config/
    │   │   ├── Database.java
    │   │   ├── DatabaseConfig.java
    │   │   └── Env.java
    │   ├── model/
    │   ├── dao/
    │   ├── service/
    │   ├── ui/
    │   │   ├── common/
    │   │   └── datamaster/
    │   └── util/
    └── test/java/sipoli/
        ├── config/
        ├── service/
        ├── testutil/
        └── util/
```

| Package | Peran |
|---|---|
| `pom.xml` | Konfigurasi Maven, dependency, compiler, dan plugin aplikasi |
| `.env.example` | Contoh konfigurasi koneksi database dengan prefix `SIPOLI_DB_` |
| `sipoli` | Entry point aplikasi melalui `SipoliApplication` |
| `sipoli.config` | Konfigurasi environment, pembacaan `.env`, koneksi database, dan transaksi |
| `sipoli.model` | Entity, DTO, record, dan objek bantu yang dipakai seluruh layer |
| `sipoli.dao` | Kontrak dan implementasi JDBC untuk akses database |
| `sipoli.service` | Orkestrasi transaksi, validasi, keamanan password, dan aturan aplikasi |
| `sipoli.ui` | Frame dan panel Swing untuk setiap modul admin |
| `sipoli.ui.common` | Komponen UI bersama: dialog, model tabel, dan task background |
| `sipoli.ui.datamaster` | Panel khusus modul Datamaster: pasien, dokter, poli, dan admin |
| `sipoli.util` | Exception, kontrak transaksi, dan unit kerja SQL |
| `src/test/java/sipoli` | Unit test untuk service, konfigurasi, dan util dengan fake DAO |

## 3. Arsitektur

```text
UI (Swing)  ->  Service  ->  DAO  ->  PostgreSQL
                    |          |
                    |          +-- SQL, function, trigger, view
                    +-- transaksi, audit, bcrypt, validasi, error mapping
```

Alur aplikasi mengikuti pemisahan tanggung jawab berikut:

- **UI** hanya menangani tampilan, input pengguna, dan pemanggilan Service. Panel tidak menjalankan SQL secara langsung.
- **Service** membuka batas transaksi, memvalidasi input, melakukan hash password, mengirim konteks audit, dan memanggil DAO.
- **DAO** menjalankan query JDBC, memanggil function database, dan memetakan `ResultSet` menjadi Model atau DTO.
- **Model** membawa data antar-layer tanpa bergantung pada komponen Swing atau JDBC.
- **Database** menyimpan aturan domain utama melalui function dan trigger, sehingga aturan yang sama tidak diduplikasi di Java.

Komponen lintas layer:

- `CrudDao<T, ID>` menyediakan kontrak CRUD generik. `Connection` dikirim eksplisit agar beberapa DAO dapat memakai satu transaksi.
- `TransactionRunner` menjadi abstraksi transaksi. Implementasi produksi memakai `Database.inTransaction`; unit test dapat memakai fake.
- `Database.inTransaction` membuka koneksi, menonaktifkan autocommit, menjalankan `SqlWork`, lalu commit atau rollback.
- `Database.inTransaction(auditUserId, ...)` mengisi `app.user_id` melalui `set_config` agar `fn_audit()` mencatat pelaku aksi.
- `Actor(userId, adminId)` memisahkan `users.id` untuk audit dari `admin.id` untuk kolom `admin_id`.
- `DbException` menjadi satu tempat penerjemahan error SQL menjadi pesan pengguna.
- `UiTask` menjalankan query di background dan memperbarui UI di Event Dispatch Thread.

Aturan database yang dipertahankan aplikasi:

- Semua tanggal "hari ini" memakai `fn_today()` dengan zona waktu WIB, bukan `LocalDate.now()`.
- Login memakai bcrypt, `fn_login_gagal()`, dan `fn_login_berhasil()` dengan lockout 5 kali gagal selama 15 menit.
- Reschedule memakai `fn_reschedule_reservasi()`; konfirmasi kehadiran memakai `fn_konfirmasi_reservasi()`.
- Stok obat tidak diubah dengan `UPDATE` langsung. Perubahan stok memakai `fn_tambah_stok_obat()`, `fn_ubah_stok()`, dan `fn_proses_resep_item()`.
- Status efektif jadwal dihitung oleh `fn_status_efektif_jadwal()` tanpa mengubah kolom `jadwal.status`.
- Nomor antrean diisi otomatis oleh trigger database; aplikasi mengirim nilai awal `0`.
- Penutupan jadwal memicu trigger yang membatalkan reservasi terkait dan membuat notifikasi.
- Pembuatan akun dokter atau admin membuat baris `users` dan baris profil dalam satu transaksi.
- Email dokter dan admin disimpan dalam huruf kecil. Perubahan email mereset `email_verified_at`.

## 4. Konfigurasi

Salin `.env.example` menjadi `.env`, lalu sesuaikan nilai berikut:

| Variabel | Default | Keterangan |
|---|---|---|
| `SIPOLI_DB_HOST` | `localhost` | Host PostgreSQL |
| `SIPOLI_DB_PORT` | `5432` | Port PostgreSQL |
| `SIPOLI_DB_NAME` | `db_sipoli` | Nama database |
| `SIPOLI_DB_USER` | `postgres` | User database |
| `SIPOLI_DB_PASSWORD` | `postgres` | Password database |
| `SIPOLI_DB_SSLMODE` | `prefer` | Mode SSL koneksi JDBC |

Urutan pembacaan konfigurasi:

1. Environment variable sistem.
2. File `.env` yang ditunjuk `-Dsipoli.envFile=...` atau `SIPOLI_ENV_FILE`.
3. File `PBO/.env`, `.env` di direktori kerja, lalu `../.env`.
4. Nilai default pada `DatabaseConfig`.

Environment variable sistem selalu menang atas isi file `.env`.

## 5. Menjalankan Aplikasi

Siapkan database memakai schema dari SIPOLI melalui folder `sql/` di repository SIPOLI `https://github.com/azana123/SIPOLI/sql`:

```powershell
psql -U postgres -d db_sipoli -f sql/install.sql
```

Jika menggunakan database dari provider online salin .env.example menjadi .env kemudian isi dengan kredensial database cloud

Jalankan test dan aplikasi dari root repository:

```powershell
mvn -f PBO\pom.xml clean test
mvn -f PBO\pom.xml exec:java
```

```bash
mvn -f PBO/pom.xml clean test
mvn -f PBO/pom.xml exec:java
```
Perintah `exec:java` menjalankan `sipoli.SipoliApplication`, menampilkan `LoginFrame`, lalu membuka `MainFrame` dengan satu tab untuk setiap modul admin.

## 6. Class Model

| Nama file | Fungsi | Atribut |
|---|---|---|
| `Actor.java` | Identitas pelaku aksi untuk audit dan kolom `admin_id` | `userId`, `adminId` |
| `Admin.java` | Profil admin | `id`, `userId`, `nama`, `nimNip`, `superAdmin`, `active`, `noHp`, `email` |
| `AdminView.java` | DTO baca admin beserta data akun login | `id`, `userId`, `username`, `nama`, `nimNip`, `superAdmin`, `noHp`, `email`, `emailVerified`, `active` |
| `Antrean.java` | Data antrean pasien pada semua poli | `id`, `tanggal`, `noAntrean`, `pasienId`, `poliId`, `jadwalId`, `reservasiId`, `adminId`, `dokterId`, `status`, `waktuDaftar`, `waktuMulai`, `waktuSelesai` |
| `DashboardSummary.java` | Ringkasan angka dan daftar reservasi untuk dashboard | `reservasiHariIni`, `menungguKonfirmasi`, `resepMenunggu`, `notifikasiBelumDibaca`, `kuotaPerPoli`, `reservasiHariIniList` |
| `DataCivitas.java` | Data civitas akademika untuk validasi pembuatan akun admin | `nimNip`, `nama`, `jenisKelamin`, `tanggalLahir`, `statusCivitas`, `unit`, `angkatan`, `statusKeanggotaan` |
| `Dokter.java` | Profil dokter atau psikolog | `id`, `userId`, `poliId`, `nama`, `noStr`, `noHp`, `email`, `profesi`, `active` |
| `DokterView.java` | DTO baca dokter beserta data akun login | `id`, `userId`, `username`, `nama`, `poliId`, `poli`, `profesi`, `noStr`, `noHp`, `email`, `emailVerified`, `active` |
| `HasilPenyerahan.java` | Ringkasan hasil penyerahan item resep | `jumlahDiserahkan`, `jumlahPerluLuar` |
| `Inbox.java` | Notifikasi in-app | `id`, `userId`, `tipe`, `judul`, `pesan`, `refTipe`, `refId`, `butuhAksi`, `aksiSelesaiAt`, `dibacaAt`, `createdAt` |
| `InformasiRiwayat.java` | Ringkasan informasi yang pernah dikirim | `judul`, `pesan`, `createdAt`, `jumlahPenerima` |
| `Jadwal.java` | Jadwal praktik per tanggal | `id`, `poliId`, `dokterId`, `tanggal`, `jamMulai`, `jamSelesai`, `kuota`, `status`, `dipublikasi` |
| `JadwalView.java` | DTO baca jadwal gabungan dengan poli, dokter, dan kuota terpakai | `id`, `poliId`, `dokterId`, `poli`, `dokter`, `tanggal`, `jamMulai`, `jamSelesai`, `kuota`, `terpakai`, `status`, `statusEfektif`, `dipublikasi` |
| `KonfirmasiView.java` | DTO konfirmasi kehadiran reservasi Konseling | `reservasiId`, `noReservasi`, `status`, `pasien`, `nimNip`, `noHp`, `tanggal`, `jamMulai`, `jamSelesai`, `dokter`, `konfirmasiDimintaAt`, `dikonfirmasiAt` |
| `KuotaPoli.java` | Ringkasan keterisian kuota per poli pada satu jadwal | `poli`, `jamMulai`, `kuota`, `terpakai` |
| `NotifikasiView.java` | DTO notifikasi inbox milik user yang sedang login | `id`, `tipe`, `judul`, `pesan`, `refTipe`, `refId`, `butuhAksi`, `aksiSelesai`, `dibacaAt`, `createdAt` |
| `Obat.java` | Inventaris obat | `id`, `kodeObat`, `namaObat`, `bentuk`, `satuan`, `stok`, `stokMinimum`, `tanggalKadaluarsa`, `keterangan`, `active` |
| `Pasien.java` | Data pasien, termasuk pasien walk-in tanpa akun | `id`, `userId`, `nimNip`, `nama`, `jenisKelamin`, `tanggalLahir`, `noHp`, `statusCivitas`, `golonganDarah`, `riwayatAlergi`, `active` |
| `PengaturanKlinik.java` | Identitas klinik untuk kop dan catatan kaki resep | `nama`, `alamat`, `telepon`, `email`, `kota`, `catatan` |
| `PermintaanObat.java` | Status penyiapan obat di apotek | `id`, `pemeriksaanId`, `status`, `diprosesOleh`, `waktuDiserahkan`, `catatan` |
| `Poli.java` | Data poli layanan | `id`, `nama`, `butuhReservasi`, `kuotaHarian`, `durasiMenit` |
| `ResepDetailView.java` | Header dan item resep untuk penyerahan serta cetak resep luar | `permintaanId`, `kodeResep`, `status`, `createdAt`, `waktuDiserahkan`, `dicetakAt`, `jumlahCetak`, `namaAdmin`, `pemeriksaanId`, `tanggal`, `diagnosa`, `catatanDokter`, `pasienId`, `namaPasien`, `nimNip`, `riwayatAlergi`, `namaDokter`, `noStr`, `namaPoli`, `catatanApotek`, `items` |
| `ResepItemView.java` | Satu item resep beserta status dan ketersediaan stok | `id`, `pemeriksaanId`, `obatId`, `kodeObat`, `namaItem`, `satuanItem`, `bentukItem`, `jumlah`, `aturanPakai`, `statusItem`, `stokDipotong`, `stokSaatIni`, `ketersediaan`, `diprosesAt` |
| `ResepObat.java` | Detail obat per pemeriksaan | `id`, `pemeriksaanId`, `obatId`, `jumlah`, `aturanPakai` |
| `ResepView.java` | DTO daftar permintaan obat di apotek | `permintaanId`, `kodeResep`, `status`, `createdAt`, `waktuDiserahkan`, `pasien`, `nimNip`, `dokter`, `jumlahObat`, `jumlahLuar` |
| `Reservasi.java` | Reservasi poli Gigi dan Konseling | `id`, `noReservasi`, `pasienId`, `jadwalId`, `keluhan`, `status`, `rescheduleCount`, `jadwalAwalId`, `konfirmasiDimintaAt`, `dikonfirmasiAt`, `dibatalkanAt`, `alasanBatal` |
| `ReservasiView.java` | DTO baca reservasi untuk tabel admin dan dashboard | `id`, `noReservasi`, `pasien`, `poli`, `jamMulai`, `status` |
| `User.java` | Akun login dan status keamanan akun | `id`, `username`, `passwordHash`, `role`, `active`, `mustChangePassword`, `failedLoginCount`, `lockedUntil`, `lastLoginAt`, `profileId` |

## 7. Class DAO

| Nama file | Fungsi |
|---|---|
| `AuthDao.java` | Kontrak akses data autentikasi: cari user, catat login gagal atau berhasil, ubah password, dan cari profile id |
| `BaseJdbcDao.java` | Template method untuk query JDBC berulang: `queryList`, `queryOne`, `execute`, `call`, binding parameter, dan konversi tipe |
| `CrudDao.java` | Kontrak CRUD generik `findAll`, `findById`, `insert`, `update`, dan `delete` |
| `DashboardDao.java` | Kontrak query ringkasan dashboard, kuota per poli, dan reservasi hari ini |
| `DatamasterDao.java` | Kontrak data master pasien, dokter, poli, admin, civitas, dan status aktif |
| `InformasiDao.java` | Kontrak pengiriman informasi massal dan riwayat informasi |
| `JadwalDao.java` | Kontrak CRUD jadwal, tampilan gabungan, tutup jadwal, dan status efektif |
| `JdbcAuthDao.java` | Implementasi JDBC autentikasi dan pemanggilan `fn_login_gagal()` serta `fn_login_berhasil()` |
| `JdbcDashboardDao.java` | Implementasi query dashboard dengan `fn_today()` |
| `JdbcDatamasterDao.java` | Implementasi data master; membuat `users` dan profil dalam satu transaksi, membaca civitas, serta mereset verifikasi email |
| `JdbcInformasiDao.java` | Implementasi pengiriman inbox massal ke pasien aktif dan pembacaan riwayat |
| `JdbcJadwalDao.java` | Implementasi CRUD jadwal dan query `JadwalView` dengan `fn_status_efektif_jadwal()` |
| `JdbcKonfirmasiDao.java` | Implementasi daftar konfirmasi Konseling dan pemanggilan `fn_konfirmasi_reservasi()` |
| `JdbcNotifikasiDao.java` | Implementasi inbox milik user, baca semua, dan tandai dibaca |
| `JdbcObatDao.java` | Implementasi inventaris obat; perubahan stok melalui `fn_tambah_stok_obat()` dan `fn_ubah_stok()` |
| `JdbcResepDao.java` | Implementasi apotek: detail resep, `fn_proses_resep_item()`, pencatatan cetak, dan pengaturan klinik |
| `JdbcReservasiDao.java` | Implementasi check-in, reschedule, pembatalan reservasi, dan pembatalan antrean walk-in |
| `KonfirmasiDao.java` | Kontrak konfirmasi kehadiran reservasi Konseling |
| `NotifikasiDao.java` | Kontrak inbox notifikasi milik user yang login |
| `ObatDao.java` | Kontrak inventaris obat dan operasi stok |
| `ResepDao.java` | Kontrak penyiapan, penyerahan item resep, pencatatan cetak, dan pengaturan klinik |
| `ReservasiDao.java` | Kontrak aksi admin pada reservasi dan antrean |

## 8. Class Service

| Nama file | Fungsi |
|---|---|
| `AuthService.java` | Login bcrypt, lockout, pembatasan role admin, pengambilan profile id, dan perubahan password |
| `DashboardService.java` | Memuat ringkasan dashboard admin |
| `DatamasterService.java` | Validasi dan penyimpanan pasien, dokter, poli, serta admin; normalisasi email dan golongan darah; pembatasan aksi poli/admin untuk Super Admin |
| `InformasiService.java` | Validasi judul dan pesan lalu mengirim informasi massal ke target penerima |
| `JadwalService.java` | Menambah, mengubah, dan menutup jadwal; menolak jadwal yang sudah lewat dan jadwal yang sudah selesai |
| `KonfirmasiService.java` | Menampilkan daftar dan mencatat respons konfirmasi kehadiran |
| `NotifikasiService.java` | Menampilkan, menandai dibaca, dan menandai selesai notifikasi milik user |
| `ObatService.java` | Menambah obat, menambah atau mengurangi stok, serta mengaktifkan atau menonaktifkan obat |
| `ResepService.java` | Menampilkan daftar dan detail resep, mengubah status selain `diserahkan`, memproses penyerahan per item, dan mencatat cetak |
| `ReservasiService.java` | Check-in, reschedule, pembatalan reservasi, dan pembatalan antrean walk-in |

## 9. Class UI

| Nama file | Fungsi |
|---|---|
| `LoginFrame.java` | Form login dan dialog wajib ganti password sebelum masuk aplikasi |
| `MainFrame.java` | Frame utama dengan satu tab untuk setiap modul admin |
| `DashboardPanel.java` | Menampilkan ringkasan angka dan tabel reservasi hari ini |
| `JadwalPanel.java` | Menampilkan, menambah, mengubah, dan menutup jadwal beserta status efektifnya |
| `ReservasiPanel.java` | Check-in, reschedule, dan pembatalan reservasi atau antrean walk-in |
| `KonfirmasiPanel.java` | Mencatat respons kehadiran reservasi Konseling |
| `ObatPanel.java` | Menampilkan inventaris, menambah obat, menyesuaikan stok, dan mengubah status aktif obat |
| `InformasiPanel.java` | Form pengiriman informasi massal dan tabel riwayat informasi |
| `NotifikasiPanel.java` | Inbox notifikasi admin dengan aksi baca dan selesai |
| `ResepPanel.java` | Antrean resep, aksi siapkan atau batalkan, penyerahan per item, serta pratinjau dan cetak resep luar |
| `ResepCetak.java` | Menyusun teks resep luar dan mengirimkannya ke printer sistem |
| `datamaster/DatamasterPanel.java` | Tab Datamaster untuk pasien, dokter, poli, dan admin |
| `datamaster/PasienPanel.java` | Menambah pasien dari data civitas dan mengubah kontak, golongan darah, serta riwayat alergi |
| `datamaster/DokterPanel.java` | Menambah dan mengubah data dokter atau psikolog beserta akun login |
| `datamaster/PoliPanel.java` | Menambah dan mengubah data poli layanan |
| `datamaster/AdminPanel.java` | Menambah dan mengubah data admin beserta akun login |
| `common/DialogUtil.java` | Dialog informasi, error, konfirmasi, input teks, dan input angka |
| `common/TableModelUtil.java` | Membuat `DefaultTableModel` read-only dari koleksi DTO |
| `common/UiTask.java` | Menjalankan query di background dan meneruskan hasil atau error ke UI |

## 10. Class Util

| Nama file | Fungsi |
|---|---|
| `DbException.java` | Exception aplikasi dan penerjemahan `SQLException` berdasarkan SQLState |
| `TransactionRunner.java` | Abstraksi eksekusi transaksi dengan implementasi JDBC dan fake untuk test |
| `SqlWork.java` | Functional interface untuk satu unit kerja SQL di dalam transaksi |
| `config/Env.java` | Memuat dan membaca file `.env` dengan prioritas environment variable sistem |
| `config/DatabaseConfig.java` | Menyimpan konfigurasi `SIPOLI_DB_*` dan menyusun JDBC URL |
| `config/Database.java` | Factory koneksi, transaksi, konteks audit, helper `fn_today()`, dan penutupan koneksi |
