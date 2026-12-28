# Spendlytic Mobile (Android – Kotlin & Jetpack Compose)

Aplikasi mobile Android native untuk melacak dan mengelola keuangan mahasiswa — hasil migrasi penuh 1:1 dari proyek web React **Spendlytic** ke **Kotlin (Jetpack Compose + Material 3 + MVVM + Room + Retrofit)**.

## Fitur Utama (100% Paritas Web React)
- **Autentikasi & Keamanan**: Login email/password (+ Keep Signed In terenkripsi di Android Keystore), Social Login OAuth (Google & GitHub via Custom Tabs + Deep Link), Registrasi 2-Langkah dengan OTP 6-digit & countdown 120s, Forgot Password 2-Langkah, Change Password dengan validasi 4 aturan password, serta Logout bersih (hapus token + Room cache).
- **Dashboard Analitik**: Sapaan personal, filter periode fleksibel, Net Balance & Burn Rate, 4 metrik utama, grafik Cash Flow & Earning Overview, pengeluaran per kategori, transaksi terbaru (sort 4 mode), serta panel Laporan Bulanan + **Ekspor CSV & PDF Native (`PdfDocument`)**.
- **Pemasukan & Pengeluaran**: CRUD lengkap, input batch multi-baris (*Tambah Baris*), filter bulan/tahun, grafik tren (Harian/Mingguan/Bulanan/Tahunan), ekspor CSV, serta **OCR Scan Struk Multi-Foto** khusus Pengeluaran (validasi MIME, ukuran <= 10MB, strip EXIF GPS sebelum upload).
- **Budget 5 Kategori AI**: Pengaturan batas pengeluaran (*Housing, Transportation, Food, Utilities, Entertainment*) dengan status otomatis (*Safe*, *Near Limit >=80%*, *Over Budget >100%*).
- **Saving Goals**: Kelola target simpanan mahasiswa dengan metrik total target, terkumpul, sisa, dan progress bar.
- **Analisis Keuangan AI (TensorFlow + GenAI)**: Pratinjau dataset 12 metrik, perbandingan pengeluaran aktual vs rekomendasi AI, narasi rekomendasi opsional GenAI, riwayat snapshot, dan ekspor CSV/PDF.
- **Preferensi**: Mode Terang/Gelap persisten (DataStore), Bahasa Indonesia/Inggris, Kontak Spendlytic, serta Kebijakan Privasi & Syarat Layanan.

## Menjalankan di Android Studio
1. Buka folder `Spendlytic-Mobile` di **Android Studio (Ladybug / terbaru)** dengan JDK 17.
2. Pastikan Backend Express Spendlytic berjalan di port `5000` (build `debug` otomatis mengarah ke `http://10.0.2.2:5000/` untuk Android Emulator).
3. Untuk perangkat fisik, ubah `API_BASE_URL` di `app/build.gradle.kts` ke IP LAN / domain HTTPS server Anda.
4. Klik **Sync Project with Gradle Files** lalu **Run `app`**.

## Dokumentasi Sistem & Audit
- **Knowledge Graph (`graphify`)**: `docs/graphify/GRAPH_REPORT.md` & `docs/graphify/graph.html`
- **Pemodelan UML (PlantUML + PNG)**: `docs/uml/UML_DESIGN.md` & `docs/uml/images/`
- **Laporan Security Audit**: `docs/SECURITY_AUDIT_REPORT.md` (dihasilkan pada Fase 4)
