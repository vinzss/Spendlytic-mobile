# Laporan Security Audit & Hardening – Spendlytic Mobile (Kotlin)

**Peran:** Security Engineer (`graphify` + `security-audit` skill — `DESKTOP-MOBILE-AND-LOCAL-IPC.md` & `ATTACK-CLASSES.md`)  
**Target Audit:** `d:\github\Spendlytic-Mobile\app\src` (Mode 100% Standalone Offline-First: Kotlin, Room SQLite, Keystore, AndroidManifest, Network Security Config, ProGuard)  
**Cakupan Graf (`graphify`):** Seluruh titik masuk/keluar data sensitif (Kredensial Lokal PBKDF2, Sesi Keystore, OTP 6-digit, OAuth Deep Link Guard, Transaksi Keuangan Terisolasi `ownerId`, Foto Struk EXIF-Stripped, Ekspor CSV/PDF).

---

## 1. Peta Aliran Data Sensitif (`graphify` Taint & Sink Map)

| Aset Sensitif | Titik Masuk (Source) | Transformasi & Proteksi | Titik Simpan / Keluar (Sink) |
| --- | --- | --- | --- |
| **Kredensial Lokal & Password** | `LoginScreen`, `RegisterScreen`, `ForgotPasswordScreen`, `ChangePasswordScreen` | Validasi 4 aturan (`PasswordValidator`) + `LocalPasswordHasher` (`PBKDF2WithHmacSHA256`, 120.000 iterasi, 16-byte `SecureRandom` salt, `PBEKeySpec.clearPassword()`, constant-time `MessageDigest.isEqual`) | Tabel `local_users` di `SpendlyticDatabase` (hanya hash tersimpan, bukan plaintext) |
| **Sesi Pengguna Aktif** | `AuthRepository.login` / `loginDemoAccount` | Disimpan di `SecureTokenStorage` (AES256-GCM Android Keystore jika `keepSignedIn`, atau strictly in-memory; fail-closed tanpa plaintext fallback) | `EncryptedSharedPreferences` (`spendlytic_secure_session`), dikecualikan dari backup |
| **Kode OTP 6-Digit** | `AuthRepository.sendOtp` / `forgotPassword` | Dihasilkan `SecureRandom`, TTL 2 menit, maksimal 5 percobaan, perbandingan constant-time `MessageDigest.isEqual`, wajib terverifikasi sebelum `register`/`resetPassword` | In-memory `ConcurrentHashMap` (tidak pernah ditulis ke disk/log) |
| **Catatan Keuangan & Riwayat AI** | CRUD Income/Expense/Budget/Saving + `LocalFinancialAiEngine` | Validasi tanggal ISO & nominal di ViewModel; **isolasi ketat multi-akun via kolom `ownerId`** pada setiap DAO (`WHERE ownerId = :ownerId`) | `SpendlyticDatabase` (`spendlytic_standalone.db`, `android:allowBackup="false"`) |
| **Foto Struk (Galeri)** | Photo Picker (`content://`) | `FileSanitizer`: wajib `content://`, tolak self-authority, validasi MIME, <= 10 MB, anti-decompression-bomb <= 8000px, re-encode strip EXIF GPS | Proses lokal offline → auto-delete di `finally` |
| **Ekspor CSV & PDF** | `CsvExporter`, `PdfReportGenerator` | Netralisasi CSV Formula Injection (`= + - @ \t \r`), `FileProvider` `exported="false"` | `cacheDir/exports/` → dibersihkan pada logout & startup (>15 menit) |

---

## 2. Daftar Temuan & Mitigasi yang Telah Diterapkan

| ID | Severity | Kategori (`security-audit`) | Temuan pada Kode Awal / Konversi | Perbaikan Hardening yang Diterapkan | Status |
| :---: | :---: | --- | --- | --- | :---: |
| **SEC-01** | **HIGH** | Deep-Link & OAuth Handoff Confusion | `MainActivity.consumeOAuthIntent()` menerima deep link tanpa verifikasi asal alur OAuth (risiko Login CSRF). | Single-use `beginOAuthFlow()` / `consumePendingOAuth()` (TTL 5 menit) di `SecureTokenStorage.kt`, validasi format JWT `isPlausibleJwt()`, dan pembersihan segera `intent.data = null`. | **FIXED** |
| **SEC-02** | **MEDIUM** | Screen-Capture & Task-Switcher Surface | `MainActivity.kt` belum menetapkan `FLAG_SECURE`, sehingga OS menyimpan screenshot saldo & transaksi di Recents switcher. | Menetapkan `WindowManager.LayoutParams.FLAG_SECURE` pada `MainActivity.onCreate()` untuk build release. | **FIXED** |
| **SEC-03** | **MEDIUM** | Account Switch & Logout Leakage | File ekspor CSV/PDF dan sisa file struk di `cacheDir/exports/` & `cacheDir/receipts/` masih tertinggal di disk saat logout. | `CacheCleaner.kt` (`clearAllSensitiveCaches` + `pruneExpiredExports` TTL 15 menit) dipanggil otomatis saat `logout()` dan startup aplikasi. | **FIXED** |
| **SEC-04** | **MEDIUM** | Incoming URI & Image Parser DoS | `FileSanitizer.kt` belum membatasi skema `content://`, self-authority `FileProvider`, atau dimensi bitmap (risiko OOM/decompression bomb). | Memperkeras `FileSanitizer.kt`: wajib `content://`, tolak `${packageName}.fileprovider`, cek `inJustDecodeBounds` (maks `8000x8000 px`), batas `10 MB`, re-encode JPEG untuk strip EXIF GPS. | **FIXED** |
| **SEC-05** | **LOW** | Stale Session Cache | Saat sesi pengguna tidak lagi valid, state sesi harus dibersihkan tuntas. | `AuthRepository.getCurrentUser()` memanggil `logout()` (hapus sesi Keystore + cache ekspor) jika profil akun tidak ditemukan. | **FIXED** |
| **SEC-06** | **LOW** | Trust-Boundary Input Validation | Input tanggal `YYYY-MM-DD` dan batas non-negatif belum divalidasi ketat sebelum persistensi. | Validasi `DateUtils.parseLocalDate(...) != null` dan nominal valid pada `TransactionViewModel.kt` & `BudgetSavingsViewModel.kt`. | **FIXED** |
| **SEC-07** | **HIGH** | Local Credential Storage (Standalone) | Mode standalone menyimpan akun lokal di perangkat sehingga berisiko jika password disimpan plaintext atau hash cepat (MD5/SHA-256). | Mengimplementasikan `LocalPasswordHasher.kt` menggunakan `PBKDF2WithHmacSHA256` (120.000 iterasi, 16-byte `SecureRandom` salt, `spec.clearPassword()`, perbandingan constant-time `MessageDigest.isEqual`) + unit test `LocalPasswordHasherTest.kt`. | **FIXED** |
| **SEC-08** | **HIGH** | Multi-Account Data Isolation (Standalone) | Saat beberapa akun dipakai bergantian di satu perangkat, query Room tanpa cakupan pemilik berisiko mencampur data antar akun (cross-account data leak). | Menambahkan kolom terindeks `ownerId` pada seluruh entitas (`incomes`, `expenses`, `budgets`, `savings`, `analysis_histories`), menyaring seluruh query/delete dengan `WHERE ownerId = :ownerId`, dan mengikat `Flow` ke `SecureTokenStorage.activeUserIdFlow` via `flatMapLatest` (otomatis `emptyList()` saat logout). | **FIXED** |
| **SEC-09** | **MEDIUM** | Offline OTP Brute-Force & Bypass | Alur registrasi & reset password offline membutuhkan proteksi terhadap brute-force dan pemanggilan `register`/`resetPassword` tanpa verifikasi OTP. | `AuthRepository` menggunakan `SecureRandom` 6-digit OTP in-memory dengan TTL 2 menit, batas 5 percobaan, perbandingan constant-time `MessageDigest.isEqual`, serta pengecekan wajib flag `verified == true` sebelum membuat akun / mengganti password. | **FIXED** |

---

## 3. Kontrol Keamanan Baseline yang Sudah Terverifikasi

1. **Zero Backend Dependency (100% On-Device Privacy)**: Seluruh transaksi, budget, tabungan, analisis AI, dan laporan PDF/CSV diproses 100% di dalam perangkat pengguna tanpa mengirimkan data pribadi ke server eksternal.
2. **Transport Security (`network_security_config.xml`)**: Build `release` memblokir 100% HTTP cleartext (`cleartextTrafficPermitted="false"`) dan hanya mempercayai System CA.
3. **Zero Secret Logging (`proguard-rules.pro`)**: R8/ProGuard meng-strip `android.util.Log` pada build release; OTP dan password tidak pernah dicatat ke log.
4. **Backup & Device Transfer Exclusion (`AndroidManifest.xml`, `backup_rules.xml`, `data_extraction_rules.xml`)**: `android:allowBackup="false"` serta pengecualian eksplisit untuk `sharedpref`, `database`, dan `datastore`.
5. **CSV Formula Injection Neutralization (`CsvExporter.kt` & `CsvExporterSecurityTest.kt`)**: Seluruh sel yang diawali `=`, `+`, `-`, `@`, `\t`, atau `\r` otomatis diprefiks tanda petik tunggal sebelum ditulis ke CSV.
