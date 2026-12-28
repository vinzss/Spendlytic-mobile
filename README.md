# Spendlytic Mobile (Android – Kotlin & Jetpack Compose)

Aplikasi mobile Android native **100% Standalone (Offline-First)** untuk melacak dan mengelola keuangan mahasiswa — dibangun dengan **Kotlin, Jetpack Compose, Material 3, MVVM, Room SQLite, dan On-Device AI Engine**.

> **Langsung Siap Pakai di HP Android!** Tidak perlu menjalankan server backend, database eksternal, atau koneksi internet. Instal APK, ketuk **"Masuk Mode Demo Mahasiswa"** (atau daftar akun lokal Anda sendiri), dan seluruh fitur langsung aktif.

## Fitur Utama
- **Autentikasi Lokal & Mode Demo 1-Klik**:
  - **Mode Demo Mahasiswa**: Langsung masuk dengan contoh transaksi, budget, dan target tabungan mahasiswa yang realistis.
  - **Akun Lokal Aman**: Register 2-Langkah (OTP lokal 6-digit, TTL 2 menit, maks 5 percobaan), Login Email/Password (+ Keep Signed In terenkripsi AES256-GCM Android Keystore), Forgot Password, dan Change Password dengan hashing `PBKDF2WithHmacSHA256` (120.000 iterasi) serta isolasi data ketat per akun (`ownerId`).
- **Dashboard Analitik**: Sapaan personal, filter periode fleksibel (Semua Tahun, Tahun, Bulan, Rentang Tahun/Bulan/Tanggal), Net Balance & Burn Rate, 4 metrik utama, grafik Cash Flow & Earning Overview, pengeluaran per kategori, transaksi terbaru (sort 4 mode), serta Laporan Bulanan + **Ekspor CSV & PDF Native (`PdfDocument`)**.
- **Pemasukan & Pengeluaran**: CRUD lengkap tersimpan permanen di Room SQLite, input batch multi-baris (*Tambah Baris*), filter bulan/tahun, grafik tren (Harian/Mingguan/Bulanan/Tahunan), ekspor CSV, serta **Input Struk Galeri** (validasi MIME, ukuran <= 10MB, anti decompression-bomb, strip EXIF GPS otomatis).
- **Budget 5 Kategori**: Pengaturan batas pengeluaran (*Housing, Transportation, Food, Utilities, Entertainment*) dengan status otomatis (*Safe*, *Near Limit >=80%*, *Over Budget >100%*).
- **Saving Goals**: Kelola target simpanan mahasiswa dengan metrik total target, terkumpul, sisa, dan progress bar.
- **Analisis Keuangan AI (On-Device Engine)**: Pratinjau dataset 12 metrik, perbandingan pengeluaran aktual vs rekomendasi optimal mahasiswa, skor kesehatan (*Surplus/Deficit/Balanced*, *Healthy/Watch/Risk*), narasi saran otomatis ID/EN, riwayat snapshot tersimpan di Room, dan ekspor CSV/PDF.
- **Preferensi**: Mode Terang/Gelap persisten (DataStore), Bahasa Indonesia/Inggris, Kontak Spendlytic, serta Kebijakan Privasi & Syarat Layanan.

## Cara Instal & Jalankan
- **Langsung di HP Android**: Build atau unduh `app-debug.apk` dari workflow GitHub Actions / `./gradlew assembleDebug`, instal di perangkat Android (minSdk 26 / Android 8.0+), lalu tekan **Masuk Mode Demo Mahasiswa**.
- **Di Android Studio**: Buka folder `Spendlytic-Mobile` dengan JDK 17 → **Sync Gradle** → **Run `app`**. Tidak perlu konfigurasi backend apa pun.

## Dokumentasi Sistem & Audit
- **Knowledge Graph (`graphify`)**: `docs/graphify/GRAPH_REPORT.md` & `docs/graphify-kotlin/GRAPH_REPORT.md`
- **Pemodelan UML (PlantUML + PNG)**: `docs/uml/UML_DESIGN.md` & `docs/uml/images/`
- **Laporan Security Audit**: `docs/SECURITY_AUDIT_REPORT.md`
