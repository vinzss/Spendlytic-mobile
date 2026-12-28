# Fase 2 – Dokumen Pemodelan Sistem (UML) – Spendlytic Mobile (Kotlin)

Dokumen ini disusun oleh **Tech Lead** berdasarkan hasil pemetaan knowledge graph **`graphify`** terhadap codebase Spendlytic (**199 file, 1.023 node, 2.915 edge, 37 komunitas Leiden, 0 siklus impor**) dan metodologi **`superpowers`**.

---

## 1. Use Case Diagram

![Spendlytic Mobile Use Case Diagram](./images/01_use_case_diagram.png)

### Penjelasan
- **Aktor Primer**: **Tamu (Guest)** untuk registrasi 2-langkah (`UC01`), login (`UC03`), reset password (`UC05`), preferensi (`UC18`), dan kontak/privasi (`UC19`); serta **Mahasiswa (Pengguna)** yang mewarisi kapabilitas Guest ditambah CRUD Pemasukan (`UC08`), Pengeluaran (`UC09`), Budget 5 kategori AI (`UC11`), Simpanan (`UC12`), Dashboard 6 mode filter (`UC13`), Analisis AI (`UC14`), dan Laporan CSV/PDF (`UC17`).
- **Relasi**: `<<include>>` untuk Verifikasi OTP 6-digit (`UC02`), serta `<<extend>>` untuk Login OAuth (`UC04`), Scan Struk OCR (`UC10`), Narasi GenAI (`UC15`), dan Riwayat Snapshot (`UC16`).

<details>
<summary>Kode PlantUML – Use Case Diagram</summary>

```plantuml
@startuml Spendlytic_UseCase
!theme plain
skinparam dpi 135
skinparam shadowing false
skinparam backgroundColor #FFFFFF
skinparam defaultFontName Roboto
skinparam defaultFontSize 12
skinparam nodesep 14
skinparam ranksep 36
skinparam packageStyle rectangle
skinparam packageBorderColor #4C175A
skinparam packageBackgroundColor #FAF7FC
skinparam usecase {
  BackgroundColor #FFFFFF
  BorderColor #4C175A
  FontColor #1E1B2E
  ArrowColor #4C175A
}
skinparam actor {
  BackgroundColor #F3E8FF
  BorderColor #4C175A
  FontColor #1E1B2E
}

left to right direction

title **Spendlytic Mobile (Kotlin) - Use Case Diagram**

actor "Tamu\n(Guest)" as Guest
actor "Mahasiswa\n(Pengguna)" as User

Guest <|-- User

rectangle "Aplikasi Mobile Spendlytic (Kotlin - Jetpack Compose)" {

  package "Autentikasi & Akun" {
    usecase "UC01: Registrasi\n2-Langkah" as UC01
    usecase "UC02: Verifikasi\nOTP 6-Digit" as UC02
    usecase "UC03: Login Email\n& Password" as UC03
    usecase "UC04: Login OAuth\n(Google / GitHub)" as UC04
    usecase "UC05: Reset\nPassword" as UC05
    usecase "UC06: Ubah\nPassword" as UC06
    usecase "UC07: Logout &\nHapus Sesi" as UC07
  }

  package "Keuangan Harian" {
    usecase "UC08: Kelola Pemasukan\n(CRUD, Batch, Tren)" as UC08
    usecase "UC09: Kelola Pengeluaran\n(CRUD, Batch, Tren)" as UC09
    usecase "UC10: Scan Struk OCR\n(Multi-Foto)" as UC10
    usecase "UC11: Kelola Budget\n(5 Kategori AI)" as UC11
    usecase "UC12: Kelola Target\nSimpanan (Savings)" as UC12
  }

  package "Dashboard, AI & Laporan" {
    usecase "UC13: Dashboard &\nFilter Periode (6 Mode)" as UC13
    usecase "UC14: Analisis Keuangan\nAI (TensorFlow)" as UC14
    usecase "UC15: Narasi Insight\nGenAI (Opsional)" as UC15
    usecase "UC16: Riwayat Snapshot\nAnalisis" as UC16
    usecase "UC17: Laporan Bulanan &\nEkspor CSV / PDF" as UC17
  }

  package "Preferensi & Bantuan" {
    usecase "UC18: Atur Tema (Light/Dark)\n& Bahasa (ID/EN)" as UC18
    usecase "UC19: Kontak &\nPrivasi / Syarat" as UC19
  }
}

actor "SMTP Email\nService" as Email #FFF7ED
actor "OAuth Provider\n(Google/GitHub)" as OAuth #FFF7ED
actor "OCR Service\n(:8002)" as OCR #FFF7ED
actor "TensorFlow API\n(:8000)" as TF #ECFDF5
actor "GenAI API\n(:8001)" as GenAI #ECFDF5

' Guest
Guest --> UC01
Guest --> UC03
Guest --> UC05
Guest --> UC18
Guest --> UC19

' Mahasiswa
User --> UC06
User --> UC07
User --> UC08
User --> UC09
User --> UC11
User --> UC12
User --> UC13
User --> UC14
User --> UC17

' Include & Extend
UC01 ..> UC02 : <<include>>
UC05 ..> UC02 : <<include>>
UC04 ..> UC03 : <<extend>>
UC10 ..> UC09 : <<extend>>
UC15 ..> UC14 : <<extend>>
UC16 ..> UC14 : <<extend>>

' External Systems (Right)
UC02 --> Email
UC04 --> OAuth
UC10 --> OCR
UC14 --> TF
UC15 --> GenAI

@enduml
```

</details>

---

## 2. Activity Diagram (Alur Kerja Fitur Inti)

### 2A. Pencatatan Pengeluaran & Scan Struk OCR

![Activity Diagram A - Expense & OCR](./images/02a_activity_expense_ocr.png)

**Penjelasan:** Menjelaskan cabang input manual multi-item vs scan struk OCR (validasi MIME, ukuran `<= 10 MB`, strip EXIF GPS, upload multipart ke `/expenses/scan-receipt`, normalisasi nominal + status `needs_review`, hapus file cache sementara, review pengguna, simpan batch ke PostgreSQL & Room cache).

<details>
<summary>Kode PlantUML – Activity Diagram A (Pengeluaran & OCR)</summary>

```plantuml
@startuml Spendlytic_Activity_Expense_OCR
!theme plain
skinparam dpi 140
skinparam shadowing false
skinparam backgroundColor #FFFFFF
skinparam defaultFontName Roboto
skinparam defaultFontSize 11
skinparam activity {
  BackgroundColor #FFFFFF
  BorderColor #4C175A
  DiamondBackgroundColor #F6EEFA
  DiamondBorderColor #4C175A
  StartColor #4C175A
  EndColor #FF6B00
  ArrowColor #4C175A
}
skinparam swimlane {
  BorderColor #9A52A3
  TitleBackgroundColor #F6EEFA
  TitleFontColor #4C175A
}

title **Spendlytic Mobile - Activity Diagram A: Pencatatan Pengeluaran & Scan Struk OCR**

|Mahasiswa|
start
:Buka Tab Pengeluaran &\nTekan "Tambah Pengeluaran";
if (Metode Input?) then (Scan Struk OCR)
  :Ambil Foto Kamera / Pilih\nMulti-Foto Struk dari Galeri;
  |Spendlytic Mobile (Compose + VM)|
  :Validasi MIME (JPG/PNG/WEBP),\nUkuran <= 10MB & Strip EXIF GPS;
  if (File Valid?) then (Tidak)
    :Tampilkan Pesan Error\nValidasi File;
    stop
  else (Ya)
    :Kirim Multipart Request\nPOST /expenses/scan-receipt\n(Bearer JWT);
    |Backend Express & OCR (:8002)|
    :Verifikasi JWT & Teruskan\nke OCR Receipt Service;
    :Ekstrak Item, Nominal,\nTanggal & Kategori AI;
    |Spendlytic Mobile (Compose + VM)|
    :Normalisasi Nominal &\nIsi Form Multi-Item (needs_review);
    :Hapus File Sementara di cacheDir;
    |Mahasiswa|
    :Review & Perbaiki Item\nHasil Scan jika Diperlukan;
  endif
else (Input Manual)
  :Isi Form Multi-Item\n(Judul, Nominal, Tanggal,\nKategori AI, Catatan);
endif

:Tekan "Simpan Pengeluaran";
|Spendlytic Mobile (Compose + VM)|
:Validasi Field Wajib &\nNominal > 0 pada Semua Baris;
if (Valid?) then (Tidak)
  :Tampilkan Pesan Validasi Form;
  stop
else (Ya)
  |Backend Express & OCR (:8002)|
  :POST /expenses (Batch)\nSimpan ke Tabel PostgreSQL;
  |Spendlytic Mobile (Compose + VM)|
  :Upsert ke Room Local Cache,\nPerbarui Metrik & Grafik Tren;
endif

|Mahasiswa|
:Lihat Riwayat & Tren\nPengeluaran Terbaru;
stop
@enduml
```

</details>

### 2B. Analisis Keuangan AI (TensorFlow + GenAI) & Ekspor Laporan

![Activity Diagram B - AI Financial Analysis](./images/02b_activity_ai_analysis.png)

**Penjelasan:** Menjelaskan pemilihan periode bulan/tahun, pratinjau dataset 12 metrik, pemanggilan TensorFlow `/predict` (`:8000`) dan GenAI opsional `/generate-insight` (`:8001`), rendering grafik perbandingan Actual vs AI, penyimpanan snapshot ke `/analysis/history`, serta ekspor PDF native (`PdfDocument`) dan CSV.

<details>
<summary>Kode PlantUML – Activity Diagram B (Analisis AI & Ekspor)</summary>

```plantuml
@startuml Spendlytic_Activity_AI_Analysis
!theme plain
skinparam dpi 140
skinparam shadowing false
skinparam backgroundColor #FFFFFF
skinparam defaultFontName Roboto
skinparam defaultFontSize 11
skinparam activity {
  BackgroundColor #FFFFFF
  BorderColor #4C175A
  DiamondBackgroundColor #F6EEFA
  DiamondBorderColor #4C175A
  StartColor #4C175A
  EndColor #10B981
  ArrowColor #4C175A
}
skinparam swimlane {
  BorderColor #9A52A3
  TitleBackgroundColor #F6EEFA
  TitleFontColor #4C175A
}

title **Spendlytic Mobile - Activity Diagram B: Analisis Keuangan AI & Ekspor Laporan**

|Mahasiswa|
start
:Buka Dashboard &\nTekan Tombol "Analisis AI";
:Pilih Periode Bulan & Tahun;

|Spendlytic Mobile (Compose + VM)|
:Bangun Preview Dataset\n12 Metrik Keuangan Periode Aktif;

|Mahasiswa|
:Tekan "Mulai Analisis";

|Backend Express & AI (:8000/:8001)|
:Verify JWT & Agregasi Data\nIncome, Expense, Budget, Saving;
:Panggil TensorFlow Finance API\nPOST :8000/predict;
if (Layanan TensorFlow Aktif?) then (Tidak)
  |Spendlytic Mobile (Compose + VM)|
  :Tampilkan Status Error 503\n& Opsi Coba Lagi;
  stop
else (Ya)
  |Backend Express & AI (:8000/:8001)|
  if (GENAI_FINANCE_ENABLED = true?) then (Ya)
    :Panggil GenAI Insight API\nPOST :8001/generate-insight;
  else (Tidak)
    :Tandai Narasi Opsional\n= Nonaktif (disabled);
  endif
  :Kembalikan AnalysisResult\n(Actual %, AI %, Budget, Saving);
endif

|Spendlytic Mobile (Compose + VM)|
:Tampilkan Grafik Actual vs AI,\nStatus Finansial & Panel GenAI;

|Mahasiswa|
if (Pilih Aksi Lanjutan?) then (Simpan Riwayat)
  |Backend Express & AI (:8000/:8001)|
  :POST /analysis/history\nSimpan Snapshot ke PostgreSQL (JSONB);
  |Spendlytic Mobile (Compose + VM)|
  :Perbarui Tab Riwayat Analisis;
elseif (Ekspor Laporan?) then (PDF / CSV)
  |Spendlytic Mobile (Compose + VM)|
  :Generate PDF (Android PdfDocument)\natau CSV & Buka Share Sheet;
else (Tutup)
endif

|Mahasiswa|
stop
@enduml
```

</details>

### 2C. Registrasi 2-Langkah (OTP) & Login Aman

![Activity Diagram C - Auth OTP & Login](./images/02c_activity_auth_otp.png)

**Penjelasan:** Menjelaskan alur registrasi 2-langkah dengan verifikasi email OTP 6-digit (timer 120 detik) dan validasi 4 aturan password, login email/password atau OAuth Google/GitHub via Custom Tabs, serta penyimpanan JWT terenkripsi di `SecureTokenStorage`.

<details>
<summary>Kode PlantUML – Activity Diagram C (Auth OTP & Login)</summary>

```plantuml
@startuml Spendlytic_Activity_Auth_OTP
!theme plain
skinparam dpi 140
skinparam shadowing false
skinparam backgroundColor #FFFFFF
skinparam defaultFontName Roboto
skinparam defaultFontSize 11
skinparam activity {
  BackgroundColor #FFFFFF
  BorderColor #4C175A
  DiamondBackgroundColor #F6EEFA
  DiamondBorderColor #4C175A
  StartColor #4C175A
  EndColor #4C175A
  ArrowColor #4C175A
}
skinparam swimlane {
  BorderColor #9A52A3
  TitleBackgroundColor #F6EEFA
  TitleFontColor #4C175A
}

title **Spendlytic Mobile - Activity Diagram C: Registrasi 2-Langkah (OTP) & Login Aman**

|Mahasiswa (Tamu)|
start
:Buka Aplikasi Spendlytic;
if (Sudah Punya Akun?) then (Belum - Registrasi)
  :Langkah 1: Masukkan Alamat Email\n& Tekan "Kirim Kode OTP";
  |Spendlytic Mobile (Compose + VM)|
  :Validasi Format Email (Regex);
  |Backend Express & SMTP|
  :POST /send-otp -> Generate 6-Digit OTP\n& Kirim ke Email (Berlaku 120s);
  |Mahasiswa (Tamu)|
  :Masukkan 6-Digit OTP\n& Tekan "Verifikasi OTP";
  |Backend Express & SMTP|
  :POST /verify-otp -> Cek Kecocokan &\nMasa Berlaku OTP di otp_requests;
  if (OTP Valid?) then (Tidak)
    |Spendlytic Mobile (Compose + VM)|
    :Tampilkan Error OTP &\nOpsi Kirim Ulang (Timer 120s);
    stop
  else (Ya)
    |Mahasiswa (Tamu)|
    :Langkah 2: Isi Nama Lengkap,\nPassword & Konfirmasi Password;
    |Spendlytic Mobile (Compose + VM)|
    :Cek 4 Aturan Password\n(>=8 char, huruf, angka, spesial);
    |Backend Express & SMTP|
    :POST /register -> Hash Password (bcrypt)\n& Simpan User ke PostgreSQL;
  endif
else (Sudah - Login)
  |Mahasiswa (Tamu)|
  if (Metode Login?) then (OAuth Google / GitHub)
    :Klik "Lanjutkan dengan Google/GitHub";
    |Spendlytic Mobile (Compose + VM)|
    :Buka Chrome Custom Tabs ke /auth/{provider};
    |Backend Express & SMTP|
    :Tukar Auth Code -> Profil OAuth\n& Redirect Deep Link + JWT;
  else (Email & Password)
    |Mahasiswa (Tamu)|
    :Isi Email, Password &\nOpsi "Tetap Masuk (Keep Signed In)";
    |Backend Express & SMTP|
    :POST /login -> Verifikasi bcrypt\n& Terbitkan JWT Access Token;
  endif
endif

|Spendlytic Mobile (Compose + VM)|
:Simpan JWT di SecureTokenStorage\n(EncryptedSharedPreferences jika Keep Signed In,\natau In-Memory jika tidak);
:GET /users/me -> Muat Profil & Navigasi ke Dashboard;

|Mahasiswa (Tamu)|
stop
@enduml
```

</details>

---

## 3. Sequence Diagram

![Spendlytic Mobile Sequence Diagram](./images/03_sequence_diagram.png)

### Penjelasan
Memodelkan alur interaksi sinkron/asinkron antara **Mahasiswa → Compose UI → ViewModel → Repository → Keystore/Room DB → Retrofit+AuthInterceptor → Backend Express (`:5000`) → PostgreSQL → AI/OCR Microservices (`:8000–8002`)** pada tiga skenario utama: Autentikasi JWT Aman, Scan Struk OCR + Simpan Pengeluaran Batch, serta Analisis Keuangan AI + Simpan Riwayat.

<details>
<summary>Kode PlantUML – Sequence Diagram</summary>

```plantuml
@startuml Spendlytic_Sequence
!theme plain
skinparam dpi 125
skinparam shadowing false
skinparam backgroundColor #FFFFFF
skinparam defaultFontName Roboto
skinparam defaultFontSize 10
skinparam sequenceMessageAlign center
skinparam responseMessageBelowArrow true
skinparam sequence {
  ArrowColor #4C175A
  ActorBorderColor #4C175A
  ActorBackgroundColor #F6EEFA
  LifeLineBorderColor #9A52A3
  LifeLineBackgroundColor #FAF7FC
  ParticipantBorderColor #4C175A
  ParticipantBackgroundColor #FFFFFF
  GroupBorderColor #FF6B00
  GroupHeaderFontColor #4C175A
  GroupBackgroundColor #FFF7ED
}

title **Spendlytic Mobile - Sequence Diagram (Auth JWT, OCR Pengeluaran & Analisis AI)**

actor "Mahasiswa" as User
participant "Compose UI" as UI
participant "ViewModel" as VM
participant "Repository" as Repo
participant "Keystore /\nRoom DB" as Local
participant "Retrofit +\nAuthInterceptor" as Net
participant "Backend API\n(:5000)" as API
database "PostgreSQL" as DB
participant "AI / OCR\n(:8000-8002)" as AI

group 1. Autentikasi JWT Aman
  User -> UI : Input email, password, keepSignedIn & klik Masuk
  UI -> VM : login(email, password, keepSignedIn)
  VM -> Repo : login(email, password, keepSignedIn)
  Repo -> Net : POST /login
  Net -> API : POST /login
  API -> DB : SELECT user WHERE email = ?
  DB --> API : User (bcrypt hash)
  API --> Net : 200 OK { accessToken, user }
  Net --> Repo : ApiResponse<LoginData>
  Repo -> Local : saveToken(token, keepSignedIn) [EncryptedPrefs/Memory]
  Repo --> VM : Result.Success(user)
  VM --> UI : AuthUiState.Authenticated(user)
  UI --> User : Navigasi ke Dashboard
end

group 2. Scan Struk OCR & Simpan Pengeluaran Batch
  User -> UI : Pilih foto struk (Kamera / Galeri)
  UI -> VM : onReceiptImagesSelected(uris)
  VM -> Repo : scanReceipt(sanitizedFile <= 10MB, EXIF stripped)
  Repo -> Net : POST /expenses/scan-receipt (Multipart + Bearer JWT)
  Net -> API : verifyToken() & multer check
  API -> AI : POST :8002/scan-receipt
  AI --> API : Extracted items [{title, amount, category, date}]
  API --> Net : 200 OK { items[] }
  Net --> Repo : Result.Success(scannedItems)
  Repo --> VM : Normalisasi nominal & status needs_review
  VM --> UI : Isi Form Multi-Item otomatis
  User -> UI : Review item & klik Simpan
  UI -> VM : submitExpenseItems()
  VM -> Repo : addExpenses(validItems)
  loop Setiap item pengeluaran
    Repo -> Net : POST /expenses (Bearer JWT)
    Net -> API : POST /expenses
    API -> DB : INSERT INTO expenses
    DB --> API : Saved Expense
    API --> Net : 201 Created
  end
  Repo -> Local : expenseDao.upsertAll(expenses)
  Repo --> VM : Result.Success(updatedList)
  VM --> UI : Update metrik, grafik tren & riwayat
end

group 3. Analisis Keuangan AI (TensorFlow + GenAI) & Simpan Snapshot
  User -> UI : Pilih Bulan & Tahun, klik Analisis
  UI -> VM : runAnalysis(month, year, locale)
  VM -> Repo : analyzeMonthlyFinance(month, year, locale)
  Repo -> Net : POST /analysis/analyze (Bearer JWT)
  Net -> API : POST /analysis/analyze
  API -> DB : Query incomes, expenses, budgets, savings
  DB --> API : Dataset 12+ metrik periode aktif
  API -> AI : POST :8000/predict (TensorFlow)
  AI --> API : Rekomendasi % & Rp per 5 kategori + status
  opt GENAI_FINANCE_ENABLED == true
    API -> AI : POST :8001/generate-insight (Groq LLM)
    AI --> API : Narasi rekomendasi personal
  end
  API --> Net : 200 OK { AnalysisResult }
  Net --> Repo : Result.Success(analysisResult)
  Repo --> VM : Hitung perbandingan Actual vs AI
  VM --> UI : Render grafik Actual vs AI & Insight
  opt Simpan ke Riwayat Analisis
    User -> UI : Klik Simpan Analisis
    UI -> VM : saveCurrentAnalysis()
    VM -> Repo : saveAnalysisHistory(snapshot)
    Repo -> Net : POST /analysis/history
    Net -> API : INSERT INTO analysis_histories (JSONB)
    API --> Repo : 201 Created
    Repo --> VM : Refresh Tab Riwayat
  end
end

@enduml
```

</details>

---

## 4. Class Diagram (Arsitektur MVVM Kotlin)

![Spendlytic Mobile Class Diagram](./images/04_class_diagram.png)

### Penjelasan
Memodelkan arsitektur 4 lapis **MVVM Kotlin**:
1. **Presentation Layer (`ui.viewmodel`)**: `AuthViewModel`, `DashboardViewModel`, `TransactionViewModel`, `BudgetSavingsViewModel`.
2. **Data Layer (`data.repository` & `data.local`)**: `AuthRepository`, `FinanceRepository`, `SpendlyticApiService`, `SpendlyticDatabase`.
3. **Core Security, Calc & Export (`core`)**: `SecureTokenStorage`, `AuthInterceptor`, `PasswordValidator`, `FileSanitizer`, `DashboardCalculator`, `PdfReportGenerator`.
4. **Domain Models (`domain.model`)**: `User`, `Income`, `Expense`, `Budget`, `SavingGoal`, `AnalysisResult`, `AnalysisHistory`, `PeriodFilter` beserta enum `IncomeCategory`, `ExpenseCategory`, dan `BudgetStatus`.

<details>
<summary>Kode PlantUML – Class Diagram</summary>

```plantuml
@startuml Spendlytic_Class
!theme plain
skinparam dpi 130
skinparam shadowing false
skinparam backgroundColor #FFFFFF
skinparam defaultFontName Roboto
skinparam defaultFontSize 10
skinparam classAttributeIconSize 0
skinparam nodesep 16
skinparam ranksep 24
skinparam packageStyle rectangle
skinparam packageBorderColor #4C175A
skinparam packageBackgroundColor #FAF7FC
skinparam class {
  BackgroundColor #FFFFFF
  BorderColor #4C175A
  HeaderBackgroundColor #F3E8FF
  FontColor #1E1B2E
  ArrowColor #4C175A
}

scale max 2600 width
top to bottom direction

title **Spendlytic Mobile (Kotlin - MVVM) - Class Diagram**

package "Presentation Layer (ui.viewmodel)" as UILayer {
  class AuthViewModel {
    -authRepo: AuthRepository
    -validator: PasswordValidator
    +uiState: StateFlow<AuthUiState>
    +login(email: String, pass: String, keep: Boolean): Unit
    +sendOtp(email: String): Unit
    +verifyOtp(email: String, otp: String): Unit
    +register(name: String, email: String, pass: String): Unit
    +resetPassword(email: String, otp: String, pass: String): Unit
    +changePassword(oldPass: String, newPass: String): Unit
    +logout(): Unit
  }

  class DashboardViewModel {
    -financeRepo: FinanceRepository
    -calculator: DashboardCalculator
    -pdfGenerator: PdfReportGenerator
    +uiState: StateFlow<DashboardUiState>
    +updatePeriod(filter: PeriodFilter): Unit
    +runAnalysis(month: String, year: String): Unit
    +saveAnalysisSnapshot(): Unit
    +exportReportPdf(): Unit
    +exportReportCsv(): Unit
  }

  class TransactionViewModel {
    -financeRepo: FinanceRepository
    -fileSanitizer: FileSanitizer
    +incomeState: StateFlow<TransactionUiState>
    +expenseState: StateFlow<TransactionUiState>
    +scanReceipts(uris: List<Uri>): Unit
    +submitIncomeBatch(): Unit
    +submitExpenseBatch(): Unit
    +updateTransaction(id: String): Unit
    +deleteTransaction(id: String): Unit
  }

  class BudgetSavingsViewModel {
    -financeRepo: FinanceRepository
    +budgetState: StateFlow<BudgetUiState>
    +savingState: StateFlow<SavingUiState>
    +saveBudget(budget: Budget): Unit
    +deleteBudget(id: String): Unit
    +saveSavingGoal(goal: SavingGoal): Unit
    +deleteSavingGoal(id: String): Unit
  }
}

package "Data Layer (data.repository & data.local)" as DataLayer {
  interface SpendlyticApiService {
    +login(req: LoginRequest): ApiResponse<LoginDto>
    +register(req: RegisterRequest): ApiResponse<Unit>
    +sendOtp(req: OtpRequest): ApiResponse<Unit>
    +verifyOtp(req: VerifyOtpRequest): ApiResponse<Unit>
    +getMe(): ApiResponse<UserDto>
    +getIncomes(): ApiResponse<List<IncomeDto>>
    +getExpenses(): ApiResponse<List<ExpenseDto>>
    +scanReceipt(part: MultipartBody.Part): ApiResponse<ScanDto>
    +getBudgets(m: String?, y: String?): ApiResponse<List<BudgetDto>>
    +getSavings(): ApiResponse<SavingsListDto>
    +analyzeFinance(req: AnalyzeReq): ApiResponse<AnalysisDto>
    +getMonthlyReport(q: Map<String,String>): ApiResponse<ReportDto>
  }

  class SpendlyticDatabase {
    +incomeDao(): IncomeDao
    +expenseDao(): ExpenseDao
    +budgetDao(): BudgetDao
    +savingDao(): SavingDao
    +clearAllUserData(): Unit
  }

  class AuthRepository {
    -api: SpendlyticApiService
    -tokenStorage: SecureTokenStorage
    -db: SpendlyticDatabase
    +login(email: String, pass: String, keep: Boolean): Result<User>
    +register(name: String, email: String, pass: String): Result<Unit>
    +verifyOtp(email: String, otp: String): Result<String>
    +logout(): Unit
  }

  class FinanceRepository {
    -api: SpendlyticApiService
    -db: SpendlyticDatabase
    +getIncomes(): Flow<List<Income>>
    +getExpenses(): Flow<List<Expense>>
    +scanReceipt(file: File): Result<List<Expense>>
    +getBudgets(m: String?, y: String?): Flow<List<Budget>>
    +getSavings(): Flow<List<SavingGoal>>
    +analyze(m: String, y: String, lang: String): Result<AnalysisResult>
    +getMonthlyReport(f: PeriodFilter): Result<MonthlyReport>
  }
}

package "Core Security, Calc & Export (core)" as CoreLayer {
  class SecureTokenStorage {
    -encryptedPrefs: SharedPreferences
    -inMemoryToken: String?
    +saveToken(token: String, keep: Boolean): Unit
    +getToken(): String?
    +clearToken(): Unit
  }

  class AuthInterceptor {
    -tokenStorage: SecureTokenStorage
    +intercept(chain: Interceptor.Chain): Response
  }

  class PasswordValidator {
    +MIN_LENGTH: Int = 8
    +validate(password: String): PasswordRuleResult
  }

  class FileSanitizer {
    +MAX_BYTES: Long = 10485760
    +validateAndStripExif(ctx: Context, uri: Uri): File
    +cleanupTempFiles(files: List<File>): Unit
  }

  class PdfReportGenerator {
    +generateReportPdf(ctx: Context, r: MonthlyReport): File
    +generateAnalysisPdf(ctx: Context, a: AnalysisResult): File
  }

  class DashboardCalculator {
    +buildSummary(snapshot: FinanceSnapshot, filter: PeriodFilter): DashboardSummary
  }
}

package "Domain Models (domain.model)" as DomainLayer {
  enum IncomeCategory {
    SALARY
    FREELANCE
    INVESTMENT
    GIFT
    OTHER
  }

  enum ExpenseCategory {
    HOUSING
    TRANSPORTATION
    FOOD
    UTILITIES
    ENTERTAINMENT
  }

  enum BudgetStatus {
    SAFE
    NEAR_LIMIT
    OVER_BUDGET
    NOT_SET
  }

  class User {
    +id: String
    +name: String
    +email: String
  }

  class Income {
    +id: String
    +title: String
    +amount: Long
    +date: String
    +category: IncomeCategory
  }

  class Expense {
    +id: String
    +title: String
    +amount: Long
    +date: String
    +category: ExpenseCategory
  }

  class Budget {
    +id: String
    +category: ExpenseCategory
    +month: String
    +year: String
    +plannedAmount: Long
    +usedAmount: Long
    +usagePercentage(): Double
    +status(): BudgetStatus
  }

  class SavingGoal {
    +id: String
    +title: String
    +targetAmount: Long
    +currentAmount: Long
    +deadline: String?
    +remaining(): Long
    +progressPercentage(): Double
  }

  class AnalysisResult {
    +summary: String
    +actualPercentage: Map<String, Double>
    +aiRecommendation: Map<String, Double>
    +financialStatus: String
    +financialLevel: String
    +genAiInsight: String
  }

  class AnalysisHistory {
    +id: String
    +periodLabel: String
    +createdAt: String
    +result: AnalysisResult
  }

  class PeriodFilter {
    +mode: PeriodMode
    +year: String
    +month: String
    +startDate: String
    +endDate: String
  }
}

' Susunan vertikal rapi agar tidak melebar horizontal
UILayer -[hidden]down-> DataLayer
DataLayer -[hidden]down-> CoreLayer
CoreLayer -[hidden]down-> DomainLayer

' Relasi Utama
AuthViewModel --> AuthRepository
AuthViewModel --> PasswordValidator
DashboardViewModel --> FinanceRepository
DashboardViewModel --> DashboardCalculator
DashboardViewModel --> PdfReportGenerator
TransactionViewModel --> FinanceRepository
TransactionViewModel --> FileSanitizer
BudgetSavingsViewModel --> FinanceRepository

AuthRepository --> SpendlyticApiService
AuthRepository --> SecureTokenStorage
AuthRepository --> SpendlyticDatabase
FinanceRepository --> SpendlyticApiService
FinanceRepository --> SpendlyticDatabase
AuthInterceptor --> SecureTokenStorage

Income --> IncomeCategory
Expense --> ExpenseCategory
Budget --> ExpenseCategory
Budget ..> BudgetStatus
AnalysisHistory *-- AnalysisResult
FinanceRepository ..> Income
FinanceRepository ..> Expense
FinanceRepository ..> Budget
FinanceRepository ..> SavingGoal
FinanceRepository ..> AnalysisResult
DashboardCalculator ..> PeriodFilter
AuthRepository ..> User

@enduml
```

</details>
