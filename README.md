# HR Agent - AI-Powered HR Assistant

Sebuah aplikasi AI yang dapat memahami dan memproses permintaan HR dalam bahasa Indonesia natural menggunakan LLM Llama 3.2:3b.

## 🎯 Fitur Utama

### 1. **Pencarian Data Cerdas**
- Mencari informasi manajer karyawan
- Mengecek saldo cuti
- Mencari informasi kontak kolega
- Mengecek status pengajuan cuti

### 2. **Eksekusi Perintah dengan Bahasa Natural**
- Pengajuan cuti dengan bahasa informal
- Penjadwalan review performa
- Pengajuan laporan pengeluaran
- Penanganan berbagai format tanggal dan nama

### 3. **Pemrosesan Bahasa Natural**
- Menggunakan Llama 3.2:3b untuk analisis intent
- Mendukung typo dan bahasa informal
- Ekstraksi informasi otomatis dari kalimat kompleks
- Sistem fallback yang robust ketika LLM tidak tersedia

## 🏗️ Arsitektur Sistem

```
HRAgentMain (CLI Interface)
    ↓
HRAgent (Core Logic)
    ↓
┌─────────────────┬─────────────────┐
│   LLMService    │ DataSearchService│
│ (Llama 3.2:3b)  │   (CSV Parser)   │
└─────────────────┴─────────────────┘
    ↓
MockHRFunctions (Action Executor)
```

### Komponen Utama:

1. **HRAgentMain**: Interface CLI untuk interaksi user
2. **HRAgent**: Logika inti yang mengklasifikasi dan memproses request
3. **LLMService**: Integrasi dengan Llama 3.2:3b via Ollama API
4. **DataSearchService**: Parser dan pencari data CSV
5. **MockHRFunctions**: Implementasi fungsi-fungsi HR

## 🚀 Cara Menjalankan

### Prerequisites

1. **Java 17+** 
```bash
java -version
```

2. **Maven 3.6+ (Optional)**
```bash
mvn -version
```

3. **Ollama dengan Llama 3.2:3b (Optional)**
```bash
# Install Ollama
curl -fsSL https://ollama.ai/install.sh | sh

# Download Llama 3.2:3b
ollama pull llama3.2:3b

# Start Ollama server
ollama serve
```

### Instalasi dan Menjalankan

#### Opsi 1: Menggunakan Maven (Recommended)

1. **Clone Project**
```bash
git clone [your-repo-url]
cd hr-agent
```

2. **Build dan Jalankan dengan Maven**
```bash
# Compile dan download dependencies
mvn clean compile

# Jalankan aplikasi
mvn exec:java

# Atau build JAR dan jalankan
mvn clean package
java -jar target/hr-agent-1.0.0.jar
```

#### Opsi 2: Kompilasi Manual dengan Java

1. **Clone Project**
```bash
git clone [your-repo-url]
cd hr-agent
```

2. **Kompilasi dan Jalankan Manual**
```bash
# Pastikan folder lib/ berisi dependencies yang diperlukan
# (jackson-core, jackson-databind, jackson-annotations)

# Buat folder compiled jika belum ada
mkdir -p compiled

# Kompilasi semua file Java
javac -cp "lib/*" -d compiled src/com/hr/agent/*.java

# Jalankan aplikasi (Windows)
java -cp "compiled;lib/*" com.hr.agent.HRAgentMain

# Jalankan aplikasi (Linux/Mac)
java -cp "compiled:lib/*" com.hr.agent.HRAgentMain
```

**Note**: Pastikan file dependencies JAR berada di folder `lib/`:
- `jackson-core-2.15.2.jar`
- `jackson-databind-2.15.2.jar`
- `jackson-annotations-2.15.2.jar`

## 💬 Contoh Penggunaan

### Pertanyaan (Query)

```
HR Agent> siapa manajer rina?
Manajer dari Rina Dewi adalah Budi Santoso (Senior Software Engineer) dari departemen IT Development.

HR Agent> sisa cuti budi ada berapa ya?
Sisa cuti untuk Budi Santoso:
- Cuti Tahunan: 12 hari
- Cuti Sakit: 5 hari

HR Agent> info kontak santi
INFORMASI KOLEGA
Nama: Santi
Jabatan: HR Business Partner
Departemen: Human Resources
Email: santi@examplecorp.com
Telepon: 021-5432
```

### Perintah (Command)

```
HR Agent> tolong apply cuti tahunan buat budi dari tgl 3 okt sampe 5 okt
KONFIRMASI: Pengajuan cuti untuk budi berhasil dicatat!
Detail:
   - ID Request: REQ1234
   - Jenis Cuti: Cuti Tahunan
   - Periode: 3 Oktober 2025 hingga 5 Oktober 2025
   - Durasi: 3 hari
   - Status: Menunggu persetujuan atasan

HR Agent> jadwalkan review performa utk rina dgn bu santi jumat depan
KONFIRMASI: Sesi review performa berhasil dijadwalkan!
Detail:
   - ID Review: REV5678
   - Karyawan: rina
   - Reviewer: bu santi
   - Tanggal: Jumat, 19 September 2025

HR Agent> submit expense report makan 150000
KONFIRMASI: Laporan pengeluaran berhasil diajukan!
Detail:
   - ID Expense: EXP12345
   - Kategori: Makan & Minum
   - Jumlah: Rp 150,000.00
   - Status: Menunggu verifikasi Finance
```

## 📁 Struktur File

```
hr-agent/
├── src/main/java/com/hr/agent/
│   ├── HRAgentMain.java          # CLI Interface
│   ├── HRAgent.java              # Core Logic
│   ├── LLMService.java           # Ollama Integration
│   ├── DataSearchService.java    # CSV Data Handler
│   └── HRFunctions.java          # Interface + MockHRFunctions Implementation
├── data/                         # CSV data files
│   ├── employees.csv
│   ├── leave_balances.csv
│   ├── leave_requests.csv
│   └── performance_reviews.csv
├── lib/                          # Downloaded dependencies
│   ├── jackson-core-2.15.2.jar
│   ├── jackson-databind-2.15.2.jar
│   └── jackson-annotations-2.15.2.jar
├── compiled/                     # Manual compilation output
├── target/                       # Maven build output
├── pom.xml                       # Maven configuration
└── README.md
```

## 🧠 Cara Kerja LLM Integration

### 1. Klasifikasi Intent
LLM menganalisis input dan menentukan apakah itu:
- **Query**: Pencarian informasi 
- **Command**: Perintah untuk melakukan aksi

### 2. Ekstraksi Data Terstruktur
LLM mengubah bahasa natural menjadi JSON terstruktur:

**Input**: `"tolong apply cuti tahunan buat budi dari tgl 3 okt sampe 5 okt"`

**Output LLM**:
```json
{
    "action_type": "apply_leave",
    "employee_name": "budi", 
    "leave_type": "tahunan",
    "start_date": "2025-10-03",
    "end_date": "2025-10-05"
}
```

### 3. Sistem Fallback
Aplikasi memiliki sistem fallback yang robust:
- Jika LLM tidak tersedia, menggunakan rule-based processing
- Tetap dapat memproses permintaan dasar tanpa LLM
- Graceful degradation untuk user experience yang baik

## 🧪 Testing

```bash
# Run unit tests (jika menggunakan Maven)
mvn test

# Manual testing dengan sample inputs
mvn exec:java

# Atau jika kompilasi manual
java -cp "compiled;lib/*" com.hr.agent.HRAgentMain  # Windows
java -cp "compiled:lib/*" com.hr.agent.HRAgentMain  # Linux/Mac
```

## ⚙️ Konfigurasi

### LLM Configuration
Edit `LLMService.java` untuk menyesuaikan:
- URL Ollama API (default: `http://localhost:11434`)
- Model name (default: `llama3.2:3b`)
- Temperature dan parameter lainnya

### Data Configuration  
File CSV dapat dikustomisasi sesuai kebutuhan dengan mempertahankan struktur kolom.

## 🚨 Troubleshooting

### Compilation Issues
```bash
# Pastikan semua dependencies ada di folder lib/
ls -la lib/

# Pastikan Java classpath benar
# Windows: gunakan semicolon (;)
# Linux/Mac: gunakan colon (:)
```

### Ollama Connection Issues
```bash
# Pastikan Ollama berjalan
curl http://localhost:11434/api/tags

# Restart Ollama jika perlu  
pkill ollama
ollama serve
```

### Memory Issues
```bash
# Jalankan dengan heap lebih besar
java -Xmx2g -cp "compiled;lib/*" com.hr.agent.HRAgentMain  # Windows
java -Xmx2g -cp "compiled:lib/*" com.hr.agent.HRAgentMain  # Linux/Mac

# Atau via Maven
mvn exec:java -Dexec.args="-Xmx2g"
```

### CSV Loading Issues
- Pastikan file CSV ada di folder `data/`
- Periksa encoding file CSV adalah UTF-8
- Periksa format header sesuai dengan dokumentasi
- Cek log aplikasi untuk error detail

## 🎯 Demo Script

Untuk demo wawancara, gunakan skenario berikut:

1. **Query Examples**:
   - `"siapa manajer rina?"`
   - `"sisa cuti budi berapa?"`
   - `"info kontak ahmad"`
   
2. **Command Examples**:
   - `"apply cuti tahunan budi 3-5 oktober"`
   - `"jadwalkan review rina dengan pak joko minggu depan"`
   - `"submit expense makan 200000"`

3. **Edge Cases**:
   - Input dengan typo: `"siapa manjer rina?"`
   - Format tanggal informal: `"cuti besok sampai lusa"`
   - Nama dengan variasi: `"bu rina"`, `"pak budi"`

## 🔧 Development Notes

### Fallback Mechanism
Jika LLM service tidak tersedia, aplikasi akan:
1. Log warning
2. Return fallback response menggunakan rule-based processing
3. Tetap dapat melayani query dan command dasar

### Error Handling
- Comprehensive logging untuk debugging
- User-friendly error messages
- Graceful degradation saat service unavailable

### Performance Considerations
- CSV data dimuat ke memory saat startup
- HTTP client dengan connection pooling  
- Timeout configuration untuk LLM calls
- Efficient JSON parsing dan response handling

## 📊 Data Format

### employees.csv
- `id`, `nama`, `email`, `jabatan`, `departemen`, `id_manajer`, `tanggal_bergabung`, `status_karyawan`

### leave_balances.csv
- `id_karyawan`, `tipe_cuti`, `sisa_hari`

### leave_requests.csv
- `id_request`, `id_karyawan`, `tipe_cuti`, `tanggal_mulai`, `tanggal_selesai`, `status_request`

### performance_reviews.csv
- `id_review`, `id_karyawan`, `id_reviewer`, `tanggal_review`, `skor_performa`, `status_review`

## 🚀 Production Considerations

Untuk deployment production, pertimbangkan:
- Database integration menggantikan CSV files
- Authentication dan authorization
- Rate limiting untuk LLM calls
- Monitoring dan logging yang lebih comprehensive
- Security scanning dan input validation

## 📝 License

MIT License - Feel free to use and modify for your needs.

---

**Developed for HR Agent Technical Test**  
*Using Llama 3.2:3b for Natural Language Processing*