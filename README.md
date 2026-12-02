# CRM Niaga

Aplikasi CRM (Customer Relationship Management) Android yang berjalan sepenuhnya **offline** di perangkat. Tidak ada login, sinkronisasi cloud, atau pengiriman data ke server. Cocok untuk mencatat calon customer, customer aktif, tahapan penawaran, dan nilai deal.

## Pratinjau

| Dashboard | Data CRM |
| :---: | :---: |
| <img src="docs/screenshots/dashboard.png" width="320" /> | <img src="docs/screenshots/data-crm.png" width="320" /> |

> Data pada tangkapan layar adalah data contoh (fiktif), bukan data pelanggan asli.

## Fitur

- **Dashboard** — KPI jumlah perusahaan, calon customer, customer aktif, dan rata-rata progres pipeline.
- **Data CRM** — daftar perusahaan dengan pencarian, filter kategori, dan filter tanggal.
- **Tambah / Edit** — form dengan validasi nama, email, telepon, dan status; data tersimpan di Room.
- **Impor CSV/XLSX** — maksimal 10 MB, wajib memiliki kolom **Nama PT**, status dinormalisasi, duplikat (nama + email) dilewati.
- **Ekspor CSV** — seluruh data dapat diunduh sebagai file CSV.
- **Cadangan lokal** — impor dari file, tempel teks CSV, dan reset data perangkat.

## Teknologi

- Kotlin
- Jetpack Compose + Material 3
- Room (penyimpanan lokal)
- Gradle

## Arsitektur

- `MainActivity` + `CrmViewModel` (MVVM, `StateFlow` untuk seluruh state UI)
- `CrmRepository` membungkus `CompanyDao`
- `AppDatabase` (Room) menyimpan `CompanyEntity` pada tabel `companies`
- Tiga layar: Dashboard (KPI), Data CRM (daftar + filter), Cadangan Lokal (impor/ekspor/reset)
- Tambah/edit data lewat `CompanyFormBottomSheet` dengan validasi input

## Menjalankan

Prasyarat: Android Studio terbaru, JDK 11+, Android SDK 24+.

1. Clone repository ini.
2. Buka foldernya di Android Studio.
3. Tunggu proses Gradle sync selesai.
4. Jalankan aplikasi pada emulator atau perangkat fisik.

Lewat terminal (Gradle 9.6+):

```bash
gradle assembleDebug
```

APK hasil build ada di `app/build/outputs/apk/debug/app-debug.apk`.

Pasang ke perangkat fisik yang terhubung lewat ADB:

```bash
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

## Tes

```bash
gradle testDebugUnitTest
```

Tes mencakup logika impor CSV/XLSX: validasi format, batas ukuran, pemetaan kolom, normalisasi status, tanggal, dan duplikat.

## Format Impor

- Format file: `.csv` atau `.xlsx`, maksimal 10 MB.
- Wajib ada kolom **Nama PT**. Tanpa kolom ini impor ditolak.
- Kolom opsional: Tipe Pelanggan, PIC Purchasing, Email, Telepon, Alamat, Industri, Status Progres, Nilai Penawaran (IDR), Website, Catatan, Tanggal Update.
- `Tanggal Update` memakai format `yyyy-MM-dd`. Jika kosong atau tidak valid, dipakai tanggal hari ini.
- Status yang tidak dikenal tetap diubah ke **Belum Dihubungi**, dan jumlahnya dilaporkan pada pesan hasil impor.

## Privasi

- Aplikasi tidak meminta izin INTERNET dan tidak mengirim data ke mana pun.
- Semua data tersimpan lokal di perangkat melalui Room.
- Impor dan ekspor file dilakukan manual oleh pengguna.
