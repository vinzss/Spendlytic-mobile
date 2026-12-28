# Laporan Security Audit & Hardening – Spendlytic Mobile (Kotlin)

**Peran:** Security Engineer (`graphify` + `security-audit` skill — `DESKTOP-MOBILE-AND-LOCAL-IPC.md` & `ATTACK-CLASSES.md`)  
**Target Audit:** `d:\github\Spendlytic-Mobile\app\src` (53+ file Kotlin, AndroidManifest, Network Security Config, ProGuard)  
**Cakupan Graf (`graphify`):** 687 node, 1.951 edge, 26 komunitas — melacak seluruh titik masuk/keluar data sensitif (JWT, Password, OTP 6-digit, OAuth Deep Link, Transaksi Keuangan, Foto Struk OCR, Room Cache, Ekspor CSV/PDF).

---

## 1. Peta Aliran Data Sensitif (`graphify` Taint & Sink Map)

| Aset Sensitif | Titik Masuk (Source) | Transformasi & Proteksi | Titik Simpan / Keluar (Sink) |
| --- | --- | --- | --- |
| **JWT Access Token** | `POST /login`, `spendlytic://oauth/callback` | Validasi format JWT & single-use OAuth pending nonce | `SecureTokenStorage` (AES256-GCM Keystore / In-Memory) + `AuthInterceptor` (terikat host/port/scheme) |
| **Password & OTP** | `LoginScreen`, `RegisterScreen`, `ForgotPasswordScreen`, `ChangePasswordScreen` | Validasi 4 aturan (`PasswordValidator`), tanpa logging body (`HttpLoggingInterceptor.Level.BASIC`) | TLS/HTTPS ke Backend Express (`:5000`) |
| **Catatan Keuangan** | CRUD Income/Expense/Budget/Saving | Validasi tanggal ISO & nominal di ViewModel; Room local cache | `SpendlyticDatabase` (dikecualikan dari backup & dihapus penuh saat logout/401) |
| **Foto Struk OCR** | Photo Picker (`content://`) | `FileSanitizer`: tolak non-`content://` & self-authority, validasi MIME, <= 10 MB, anti-decompression-bomb <= 8000px, re-encode strip EXIF GPS | Multipart ke `/expenses/scan-receipt` → auto-delete di `finally` |
| **Ekspor CSV & PDF** | `CsvExporter`, `PdfReportGenerator` | Netralisasi CSV Formula Injection (`= + - @ \t \r`), `FileProvider` `exported="false"` | `cacheDir/exports/` → dibersihkan pada logout & startup (>15 menit) |

---

## 2. Daftar Temuan & Mitigasi yang Telah Diterapkan

| ID | Severity | Kategori (`security-audit`) | Temuan pada Kode Awal | Perbaikan Hardening yang Diterapkan | Status |
| :---: | :---: | --- | --- | --- | :---: |
| **SEC-01** | **HIGH** | Deep-Link & OAuth Handoff Confusion | `MainActivity.consumeOAuthIntent()` menerima deep link `spendlytic://oauth/callback#accessToken=...` tanpa memverifikasi apakah alur OAuth dimulai oleh aplikasi ini (berpotensi Login CSRF / Session Fixation oleh app lokal lain). | Menambahkan single-use `beginOAuthFlow()` / `consumePendingOAuth()` (TTL 5 menit) di `SecureTokenStorage.kt`, dipanggil saat user menekan tombol Google/GitHub di `LoginScreen.kt`, serta validasi format JWT `isPlausibleJwt()` dan pembersihan segera `intent.data = null`. | **FIXED** |
| **SEC-02** | **MEDIUM** | Screen-Capture & Task-Switcher Surface | `MainActivity.kt` belum menetapkan `FLAG_SECURE`, sehingga Android OS menyimpan screenshot saldo, transaksi, dan input OTP di Recents switcher. | Menetapkan `WindowManager.LayoutParams.FLAG_SECURE` pada `MainActivity.onCreate()` untuk build release guna memblokir snapshot Recents dan perekaman layar tidak sah. | **FIXED** |
| **SEC-03** | **MEDIUM** | Account Switch & Logout Leakage | `AuthRepository.logout()` menghapus token & Room DB, namun file ekspor CSV/PDF dan sisa file struk di `cacheDir/exports/` & `cacheDir/receipts/` masih tertinggal di disk. | Membuat `CacheCleaner.kt` (`clearAllSensitiveCaches` + `pruneExpiredExports` TTL 15 menit), dipanggil otomatis di `AuthRepository.logout()` dan `SpendlyticApplication.onCreate()`. | **FIXED** |
| **SEC-04** | **MEDIUM** | Incoming URI & Image Parser DoS | `FileSanitizer.kt` belum membatasi skema `content://`, belum menolak URI dari `FileProvider` aplikasi sendiri, dan langsung mendecode bitmap penuh tanpa cek dimensi (risiko OOM/decompression bomb). | Memperkeras `FileSanitizer.kt`: wajib `content://`, tolak self-authority `${packageName}.fileprovider`, cek `inJustDecodeBounds` (maks `8000x8000 px`), batas ketat `10 MB`, re-encode JPEG untuk strip EXIF GPS. | **FIXED** |
| **SEC-05** | **LOW** | Stale Session Cache on 401/403 | Saat `AuthRepository.getCurrentUser()` menerima 401/403, token dihapus tetapi data lokal di Room belum dibersihkan. | Memanggil `logout()` penuh (hapus token + Room DB + cache ekspor) saat server mengembalikan 401/403. | **FIXED** |
| **SEC-06** | **LOW** | Trust-Boundary Input Validation | Input tanggal `YYYY-MM-DD` dan batas non-negatif pada transaksi & saving goal belum divalidasi ketat sebelum pengiriman ke API. | Menambahkan validasi `DateUtils.parseLocalDate(...) != null` dan nominal valid pada `TransactionViewModel.kt` dan `BudgetSavingsViewModel.kt`. | **FIXED** |

---

## 3. Kontrol Keamanan Baseline yang Sudah Terverifikasi

1. **Transport Security (`network_security_config.xml`)**: Build `release` (`src/main`) memblokir 100% HTTP cleartext (`cleartextTrafficPermitted="false"`) dan hanya mempercayai System CA. Cleartext `10.0.2.2`/`localhost` diisolasi ketat hanya pada `src/debug`.
2. **Credential-to-Destination Binding (`AuthInterceptor.kt` & `ApiClient.kt`)**: Header `Authorization: Bearer` hanya dikirim ke `scheme + host + port` yang sama persis dengan `API_BASE_URL`; redirect otomatis dinonaktifkan (`followRedirects(false)`).
3. **Zero Secret Logging (`ApiClient.kt` & `proguard-rules.pro`)**: Logging jaringan hanya aktif di `BuildConfig.DEBUG` level `BASIC` dengan `redactHeader("Authorization")`; R8/ProGuard meng-strip `android.util.Log` pada build release.
4. **Backup & Device Transfer Exclusion (`AndroidManifest.xml`, `backup_rules.xml`, `data_extraction_rules.xml`)**: `android:allowBackup="false"` serta pengecualian eksplisit untuk `sharedpref`, `database`, dan `datastore`.
5. **CSV Formula Injection Neutralization (`CsvExporter.kt` & `CsvExporterSecurityTest.kt`)**: Seluruh sel yang diawali `=`, `+`, `-`, `@`, `\t`, atau `\r` otomatis diprefiks tanda petik tunggal sebelum ditulis ke CSV.
