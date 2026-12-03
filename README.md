# SIPOLI Admin Desktop (PBO)

Versi **Java Swing** untuk modul admin SIPOLI. Aplikasi terhubung langsung ke PostgreSQL melalui JDBC dan memakai schema serta aturan di folder `sql/` sebagai sumber kebenaran—terutama `sql/install.sql`, `sql/tables/`, dan `sql/features/`.

> **Catatan:** seluruh kode PBO sengaja **belum di-commit**.

## 1. Prasyarat

- Java 17 atau lebih baru (proyek dikompilasi dengan `release=17`; sudah diuji dengan Java 27).
- Maven 3.9+.
- PostgreSQL dengan database SIPOLI yang sudah di-install memakai:

```powershell
psql -U postgres -d db_sipoli -f sql/install.sql
```

- Dependency diunduh otomatis Maven: PostgreSQL JDBC Driver, jBCrypt, JUnit 5.

## 2. Konfigurasi environment

Salin contoh konfigurasi di folder `PBO`:

```powershell
Copy-Item PBO\.env.example PBO\.env
```

Isi `PBO/.env` sesuai lokal:

```dotenv
SIPOLI_DB_HOST=localhost
SIPOLI_DB_PORT=5432
SIPOLI_DB_NAME=db_sipoli
SIPOLI_DB_USER=postgres
SIPOLI_DB_PASSWORD=postgres
SIPOLI_DB_SSLMODE=prefer
```

Nama variabel memakai awalan `SIPOLI_DB_` supaya konfigurasi desktop ini tidak bertabrakan dengan aplikasi lain di mesin yang sama.

Urutan pembacaan konfigurasi:

1. Environment variable sistem dengan nama yang sama.
2. File `.env` yang ditunjuk `-Dsipoli.envFile=...` atau `SIPOLI_ENV_FILE`.
3. File `.env` di `PBO/.env`, direktori kerja, lalu `../.env`.
4. Nilai default (`localhost:5432/db_sipoli`, user `postgres`).

Environment variable selalu menang atas isi file. Contoh menimpa host tanpa mengubah `.env`:

```powershell
$env:SIPOLI_DB_HOST = "localhost"
$env:SIPOLI_DB_PASSWORD = "postgres"
mvn -f PBO\pom.xml exec:java
```

File `.env` dan `target/` masuk `.gitignore`; yang di-commit hanya `.env.example`.

## 3. Menjalankan aplikasi

Dari root repository:

```powershell
mvn -f PBO\pom.xml test
mvn -f PBO\pom.xml exec:java
```

`exec:java` menjalankan `sipoli.SipoliApplication`, menampilkan `LoginFrame`, lalu `MainFrame` berbentuk `JTabbedPane` (satu tab per modul admin).

Aplikasi ini **khusus admin**:

- Akun dengan role `dokter` atau `pasien` ditolak saat login.
- Jika `users.must_change_password = TRUE`, aplikasi meminta password baru sebelum masuk.
- Lockout tetap memakai `fn_login_gagal()` / `fn_login_berhasil()` (5 kali gagal → kunci 15 menit).

## 4. Arsitektur

```text
View (Swing)  ->  Service  ->  DAO  ->  PostgreSQL
                    |           |
                    |           +-- SQL + function + trigger
                    +-- transaksi, audit, bcrypt, penerjemahan error
```

Alasan tidak memakai API HTTP: endpoint admin PHP sebagian besar me-render HTML, sedangkan desktop ini hanya membutuhkan JDBC. Aturan bisnis tetap ditaruh di database supaya tidak diduplikasi di Java.

### Package

| Package | Isi |
|---|---|
| `sipoli` | `SipoliApplication`, entry point Swing |
| `sipoli.config` | `Env`, `DatabaseConfig`, `Database` (koneksi + `inTransaction`) |
| `sipoli.model` | Entity/DTO/record, termasuk `Actor` dan view Datamaster |
| `sipoli.dao` | `CrudDao<T, ID>`, `BaseJdbcDao`, implementasi JDBC per modul |
| `sipoli.service` | Orkestrasi transaksi, bcrypt, audit, validasi input ringan |
| `sipoli.ui` | `LoginFrame`, `MainFrame`, panel per modul |
| `sipoli.ui.datamaster` | Panel pasien, dokter, poli, dan admin |
| `sipoli.ui.common` | `UiTask`, `DialogUtil`, `TableModelUtil` |
| `sipoli.util` | `DbException`, `TransactionRunner`, `SqlWork` |

### Kontrak yang dipakai bersama

- `CrudDao<T, ID>`: kontrak CRUD generik; `Connection` dikirim eksplisit supaya beberapa DAO bisa memakai satu transaksi.
- `TransactionRunner.run(...)` dan `Database.inTransaction(...)`: satu jalur transaksi untuk seluruh service; bisa di-fake saat tes.
- `Actor(userId, adminId)`: memisahkan **`users.id`** untuk `app.user_id` (dibaca `fn_audit()`) dari **`admin.id`** untuk kolom `admin_id`. Keduanya tidak boleh tertukar.
- `Env`: parser `.env` ringan tanpa dependency tambahan; nilai environment sistem diprioritaskan.

## 5. Aturan penting database yang dipertahankan

- Login memakai **bcrypt**. `fn_login_gagal()` dipanggil di transaksi **terpisah** agar tidak ikut ter-rollback saat `DbException` dilempar. `fn_login_berhasil()` dipanggil setelah profil ditemukan.
- Semua tanggal "hari ini" memakai `fn_today()` (WIB), bukan `LocalDate.now()`.
- Setiap transaksi tulis memanggil `SET LOCAL app.user_id = <users.id>` melalui `Database.inTransaction(actor.userId(), ...)`.
- Reschedule, konfirmasi, dan stok obat memanggil function database:
  - `fn_reschedule_reservasi(...)`
  - `fn_konfirmasi_reservasi(...)`
  - `fn_tambah_stok_obat(...)` / `fn_ubah_stok(...)`
- Stok obat **tidak pernah** di-`UPDATE` langsung dari UI/Java.
- Check-in antrean mengirim `no_antrean = 0`; `fn_no_antrean_otomatis` yang mengisi nomor per poli per hari.
- Tutup jadwal hanya melakukan `status='tutup', dipublikasi=FALSE`; trigger database yang membatalkan reservasi dan mengirim notifikasi.
- Pasien baru cukup diisi NIM/NIP; trigger `trg_validasi_civitas` mengisi nama, jenis kelamin, tanggal lahir, dan status dari `data_civitas`.
- Pembuatan akun dokter/admin membuat `users` + profil dalam **satu transaksi**; password di-hash bcrypt di service.
- Operasi poli dan admin dibatasi **Super Admin**. Super Admin terakhir tidak dapat dinonaktifkan dan peran Super Admin sendiri tidak dapat diturunkan.
- `DbException.from(SQLException)` menerjemahkan:
  - `P0001` → pesan `RAISE EXCEPTION` PostgreSQL,
  - `23505` → "Data yang sama sudah terdaftar.",
  - check/FK/format → pesan validasi umum,
  - lainnya → pesan umum tanpa membocorkan detail server.
- Query dijalankan di background dengan `UiTask`; update tabel/dialog terjadi di EDT.

## 6. Status modul

| Tab | Status | Catatan |
|---|---|---|
| Dashboard | Implemented | Ringkasan + reservasi hari ini |
| Jadwal | Implemented | Tambah/ubah, pilih poli & dokter, tutup jadwal |
| Reservasi | Implemented | Check-in, reschedule, batal |
| Konfirmasi | Implemented | Respons hadir / tidak bisa hadir (Konseling) |
| Obat | Implemented | Tambah obat, tambah/kurang stok, aktif/nonaktif |
| Datamaster | Implemented | Pasien, dokter, poli, admin + validasi civitas & Super Admin |
| Resep | Implemented | Siapkan / serahkan / batalkan; stok tidak diubah |
| Notifikasi | Implemented | Baca, tandai selesai, baca semua |
| Informasi | Implemented | Kirim ke semua/mahasiswa/dosen/staf + riwayat |

## 7. Tes

Tes JUnit berjalan **tanpa PostgreSQL**: DAO dan `TransactionRunner` diganti fake, sehingga yang diuji adalah alur service, konteks audit, lockout login, aturan Datamaster, parser `.env`, dan penerjemahan error.

```powershell
mvn -f PBO\pom.xml clean test
```

Ringkasan terakhir: **29 tests, 0 failure, 0 error** (Auth 7, DatabaseConfig 3, Dashboard 1, Datamaster 9, Obat 3, Resep 2, Reservasi 1, DbException 3).

Contoh yang diuji:

- login sukses mengisi `profileId`; password salah menambah lockout di transaksi terpisah; akun terkunci/nonaktif/non-admin ditolak;
- `Actor.userId` masuk ke `tx.auditIds`, `Actor.adminId` masuk ke parameter DAO;
- ganti password menyimpan hash bcrypt baru;
- aturan Datamaster: NIM wajib, goldar tidak dikenal menjadi `NULL`, password dokter minimal 8 karakter, validasi civitas, dan Super Admin terakhir tidak dapat dinonaktifkan;
- stok nol/negatif ditolak sebelum DAO dipanggil;
- status resep di luar daftar ditolak;
- pesan trigger `P0001` dibersihkan dari `CONTEXT`.

Verifikasi terhadap PostgreSQL juga sudah dilakukan secara manual: query baca seluruh DAO, serta uji tulis pasien/dokter/admin/poli/update pasien di dalam transaksi yang sengaja di-rollback sehingga data tidak berubah.

## 8. Pembagian kerja 3 orang

| Orang | Fokus | File utama |
|---|---|---|
| Person 1 | Infrastruktur, auth, shell, dashboard, Datamaster | `config/`, `util/`, `AuthService`, `LoginFrame`, `MainFrame`, `Dashboard*`, `Datamaster*` |
| Person 2 | Jadwal, reservasi, antrean, konfirmasi | `Jadwal*`, `Reservasi*`, `Konfirmasi*` di `dao/`, `service/`, `ui/` |
| Person 3 | Datamaster pendukung, obat, resep, notifikasi, informasi | `Obat*`, `Resep*`, `Notifikasi*`, `Informasi*` |

Urutan yang disarankan: Person 1 menyelesaikan `Database`, `TransactionRunner`, `DbException`, `CrudDao`, `Actor`, dan shell dulu; setelah itu Person 2 dan Person 3 mengikuti pola `Dao -> Service -> Panel` yang sama.
