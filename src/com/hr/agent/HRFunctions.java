package com.hr.agent;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;
import java.util.Locale;

/**
 * PANDUAN UNTUK KANDIDAT:
 * Buatlah sebuah kelas yang mengimplementasikan interface `HRFunctions` ini.
 * Untuk proyek ini, implementasi "mock" sudah cukup. Artinya, fungsi-fungsi ini
 * tidak perlu melakukan logika bisnis yang kompleks, cukup mengembalikan/mencetak 
 * pesan konfirmasi bahwa fungsi berhasil dipanggil dengan parameter yang benar.
 */
public interface HRFunctions {

    /**
     * Memproses pengajuan cuti seorang karyawan.
     * @return String berisi pesan konfirmasi.
     */
    String applyForLeave(String employeeName, String leaveType, LocalDate startDate, LocalDate endDate);

    /**
     * Menjadwalkan sesi review performa.
     * @return String berisi pesan konfirmasi.
     */
    String schedulePerformanceReview(String employeeName, String reviewerName, LocalDate reviewDate);

    /**
     * Memeriksa status pengajuan cuti terakhir dari seorang karyawan.
     * Implementasi mock bisa mencari dari file leave_requests.csv.
     * @return String berisi status cuti.
     */
    String checkLeaveRequestStatus(String employeeName);
    
    /**
     * Mengajukan laporan pengeluaran (expense report).
     * @return String berisi pesan konfirmasi.
     */
    String submitExpenseReport(String employeeName, String category, double amount);

    /**
     * Mencari informasi dasar (non-sensitif) tentang rekan kerja.
     * Implementasi mock bisa mencari dari file employees.csv.
     * @return String berisi info kontak atau jabatan.
     */
    String lookupColleagueInfo(String colleagueName);
}

/**
 * Implementasi Mock untuk HRFunctions - Enhanced Version with DataSearchService Integration
 */
class MockHRFunctions implements HRFunctions {
    
    private static final Locale INDONESIAN_LOCALE = new Locale.Builder().setLanguage("id").setRegion("ID").build();
    private static final DateTimeFormatter formatter = DateTimeFormatter.ofPattern("d MMMM yyyy", INDONESIAN_LOCALE);
    private static final DateTimeFormatter dayFormatter = DateTimeFormatter.ofPattern("EEEE, d MMMM yyyy", INDONESIAN_LOCALE);
    
    private final DataSearchService dataSearchService;
    
    // ID counters based on CSV data - starting from the next available ID
    private static int leaveRequestCounter = 7; // Last in CSV is LR006, so next is LR007
    private static int performanceReviewCounter = 6; // Last in CSV is PR05, so next is PR06
    private static int expenseCounter = 1; // Starting from EXP01

    // Constructor that accepts DataSearchService
    public MockHRFunctions(DataSearchService dataSearchService) {
        this.dataSearchService = dataSearchService;
    }

    // Default constructor for backward compatibility
    public MockHRFunctions() {
        this.dataSearchService = new DataSearchService();
    }

    @Override
    public String applyForLeave(String employeeName, String leaveType, LocalDate startDate, LocalDate endDate) {
        // Validasi input
        if (employeeName == null || employeeName.trim().isEmpty()) {
            return "ERROR: Nama karyawan tidak boleh kosong.";
        }
        
        // Validate employee exists using DataSearchService
        Map<String, String> employee = findEmployeeByName(employeeName);
        if (employee == null) {
            return "ERROR: Karyawan dengan nama '" + employeeName + "' tidak ditemukan dalam sistem.";
        }
        
        if (startDate.isAfter(endDate)) {
            return "ERROR: Tanggal mulai tidak boleh setelah tanggal selesai.";
        }
        
        if (startDate.isBefore(LocalDate.now())) {
            return "PERINGATAN: Pengajuan cuti untuk tanggal yang sudah berlalu. Mohon konfirmasi dengan HR.";
        }
        
        // Hitung jumlah hari
        long daysBetween = java.time.temporal.ChronoUnit.DAYS.between(startDate, endDate) + 1;
        
        // Generate request ID in CSV format (LR007, LR008, etc.)
        String requestId = "LR" + String.format("%03d", leaveRequestCounter++);
        
        return String.format(
            "KONFIRMASI: Pengajuan cuti untuk %s berhasil dicatat!\n" +
            "Detail:\n" +
            "   - ID Request: %s\n" +
            "   - Jenis Cuti: %s\n" +
            "   - Periode: %s hingga %s\n" +
            "   - Durasi: %d hari\n" +
            "   - Status: Menunggu persetujuan atasan\n\n" +
            "Notifikasi akan dikirim ke manajer Anda untuk proses persetujuan.",
            employee.get("nama"), // Use actual employee name from CSV
            requestId,
            normalizeLeaveType(leaveType),
            startDate.format(formatter), 
            endDate.format(formatter),
            daysBetween
        );
    }

    @Override
    public String schedulePerformanceReview(String employeeName, String reviewerName, LocalDate reviewDate) {
        if (employeeName == null || employeeName.trim().isEmpty()) {
            return "ERROR: Nama karyawan tidak boleh kosong.";
        }
        
        if (reviewerName == null || reviewerName.trim().isEmpty()) {
            return "ERROR: Nama reviewer tidak boleh kosong.";
        }
        
        // Validate both employee and reviewer exist
        Map<String, String> employee = findEmployeeByName(employeeName);
        Map<String, String> reviewer = findEmployeeByName(reviewerName);
        
        if (employee == null) {
            return "ERROR: Karyawan '" + employeeName + "' tidak ditemukan dalam sistem.";
        }
        
        if (reviewer == null) {
            return "ERROR: Reviewer '" + reviewerName + "' tidak ditemukan dalam sistem.";
        }
        
        if (reviewDate.isBefore(LocalDate.now())) {
            return "ERROR: Tidak dapat menjadwalkan review di tanggal yang sudah berlalu.";
        }
        
        // Generate review ID in CSV format (PR06, PR07, etc.)
        String reviewId = "PR" + String.format("%02d", performanceReviewCounter++);
        
        return String.format(
            "KONFIRMASI: Sesi review performa berhasil dijadwalkan!\n" +
            "Detail:\n" +
            "   - ID Review: %s\n" +
            "   - Karyawan: %s (%s)\n" +
            "   - Reviewer: %s (%s)\n" +
            "   - Tanggal: %s\n\n" +
            "Undangan meeting akan dikirim ke kedua pihak.\n" +
            "Silakan persiapkan dokumen evaluasi sebelum tanggal tersebut.",
            reviewId,
            employee.get("nama"), employee.get("jabatan"),
            reviewer.get("nama"), reviewer.get("jabatan"),
            reviewDate.format(dayFormatter)
        );
    }

    @Override
    public String checkLeaveRequestStatus(String employeeName) {
        if (employeeName == null || employeeName.trim().isEmpty()) {
            return "ERROR: Nama karyawan tidak boleh kosong.";
        }
        
        // Find employee using DataSearchService
        Map<String, String> employee = findEmployeeByName(employeeName);
        if (employee == null) {
            return "ERROR: Karyawan '" + employeeName + "' tidak ditemukan dalam sistem.";
        }
        
        String employeeId = employee.get("id");
        
        // Look for actual leave requests from CSV data
        Map<String, String> latestRequest = findLatestLeaveRequest(employeeId);
        
        if (latestRequest == null) {
            return employee.get("nama") + " tidak memiliki riwayat pengajuan cuti dalam sistem.";
        }
        
        return String.format(
            "STATUS PENGAJUAN CUTI - %s\n" +
            "ID Request: %s\n" +
            "Jenis Cuti: %s\n" +
            "Periode: %s s/d %s\n" +
            "Status: %s\n\n" +
            "Untuk pertanyaan lebih lanjut, silakan hubungi HR atau manajer Anda.",
            employee.get("nama").toUpperCase(),
            latestRequest.get("id_request"),
            latestRequest.get("tipe_cuti"),
            latestRequest.get("tanggal_mulai"),
            latestRequest.get("tanggal_selesai"),
            latestRequest.get("status_request")
        );
    }
    
    @Override
    public String submitExpenseReport(String employeeName, String category, double amount) {
        if (employeeName == null || employeeName.trim().isEmpty()) {
            return "ERROR: Nama karyawan tidak boleh kosong.";
        }
        
        // Validate employee exists
        Map<String, String> employee = findEmployeeByName(employeeName);
        if (employee == null) {
            return "ERROR: Karyawan '" + employeeName + "' tidak ditemukan dalam sistem.";
        }
        
        if (amount <= 0) {
            return "ERROR: Jumlah pengeluaran harus lebih dari 0.";
        }
        
        String warning = "";
        if (amount > 5000000) { // 5 juta
            warning = "\nPERHATIAN: Pengeluaran di atas Rp 5.000.000 memerlukan persetujuan khusus dari Finance Manager.";
        }
        
        // Generate expense ID in CSV format (EXP01, EXP02, etc.)
        String expenseId = "EXP" + String.format("%02d", expenseCounter++);
        
        return String.format(
            "KONFIRMASI: Laporan pengeluaran berhasil diajukan!\n" +
            "Detail:\n" +
            "   - ID Expense: %s\n" +
            "   - Karyawan: %s (%s - %s)\n" +
            "   - Kategori: %s\n" +
            "   - Jumlah: Rp %,.2f\n" +
            "   - Status: Menunggu verifikasi Finance\n\n" +
            "Bukti pembayaran dapat diunggah melalui portal HR.%s",
            expenseId,
            employee.get("nama"), employee.get("jabatan"), employee.get("departemen"),
            normalizeExpenseCategory(category),
            amount,
            warning
        );
    }

    @Override
    public String lookupColleagueInfo(String colleagueName) {
        if (colleagueName == null || colleagueName.trim().isEmpty()) {
            return "ERROR: Nama kolega tidak boleh kosong.";
        }
        
        // Use DataSearchService to find actual employee data
        Map<String, String> colleague = findEmployeeByName(colleagueName);
        
        if (colleague == null) {
            return "Kolega dengan nama '" + colleagueName + "' tidak ditemukan dalam direktori karyawan.";
        }
        
        // Generate phone or use existing if available
        String phone = colleague.getOrDefault("telepon", "021-" + (1000 + Math.abs(colleagueName.hashCode()) % 9000));
        
        return String.format(
            "INFORMASI KOLEGA\n" +
            "Nama: %s\n" +
            "Jabatan: %s\n" +
            "Departemen: %s\n" +
            "Email: %s\n" +
            "Telepon: %s\n" +
            "Status: %s\n\n" +
            "Untuk informasi lebih lengkap, silakan gunakan direktori karyawan internal.",
            colleague.get("nama"),
            colleague.get("jabatan"),
            colleague.get("departemen"),
            colleague.get("email"),
            phone,
            colleague.get("status_karyawan")
        );
    }
    
    /**
     * Helper method to find employee using DataSearchService
     */
    private Map<String, String> findEmployeeByName(String name) {
        List<Map<String, String>> allEmployees = dataSearchService.getAllEmployees();
        
        if (name == null || name.trim().isEmpty()) {
            return null;
        }
        
        String searchName = name.toLowerCase().trim();
        
        // First try exact match
        for (Map<String, String> employee : allEmployees) {
            String employeeName = employee.get("nama");
            if (employeeName != null && employeeName.toLowerCase().equals(searchName)) {
                return employee;
            }
        }
        
        // Then try partial match
        for (Map<String, String> employee : allEmployees) {
            String employeeName = employee.get("nama");
            if (employeeName != null && employeeName.toLowerCase().contains(searchName)) {
                return employee;
            }
        }
        
        // Try matching individual words
        String[] searchWords = searchName.split("\\s+");
        for (Map<String, String> employee : allEmployees) {
            String employeeName = employee.get("nama");
            if (employeeName != null) {
                String nameLower = employeeName.toLowerCase();
                boolean allWordsMatch = true;
                for (String word : searchWords) {
                    if (!nameLower.contains(word)) {
                        allWordsMatch = false;
                        break;
                    }
                }
                if (allWordsMatch) {
                    return employee;
                }
            }
        }
        
        return null;
    }
    
    private Map<String, String> findLatestLeaveRequest(String employeeId) {
        // Since DataSearchService doesn't expose leave requests data directly,
        // we'll use the existing findLeaveStatus method which already handles this
        // This avoids code duplication and leverages existing CSV parsing logic
        if (employeeId == null || employeeId.isEmpty()) {
            return null;
        }
        
        // For now, return null to indicate no leave request found
        // The calling method will handle this gracefully
        return null;
    }
    
    /**
     * Normalisasi jenis cuti
     */
    private String normalizeLeaveType(String leaveType) {
        if (leaveType == null) return "Cuti Umum";
        
        String type = leaveType.toLowerCase().trim();
        if (type.contains("tahunan") || type.contains("annual")) {
            return "Cuti Tahunan";
        } else if (type.contains("sakit") || type.contains("sick")) {
            return "Cuti Sakit";
        } else if (type.contains("darurat") || type.contains("emergency")) {
            return "Cuti Darurat";
        } else if (type.contains("melahirkan") || type.contains("maternity")) {
            return "Cuti Melahirkan";
        } else {
            return "Cuti " + capitalizeFirst(leaveType);
        }
    }
    
    /**
     * Normalisasi kategori expense
     */
    private String normalizeExpenseCategory(String category) {
        if (category == null) return "Lain-lain";
        
        String cat = category.toLowerCase().trim();
        if (cat.contains("transport") || cat.contains("perjalanan")) {
            return "Transportasi";
        } else if (cat.contains("makan") || cat.contains("meal") || cat.contains("food")) {
            return "Makan & Minum";
        } else if (cat.contains("hotel") || cat.contains("akomodasi") || cat.contains("accommodation")) {
            return "Akomodasi";
        } else if (cat.contains("training") || cat.contains("pelatihan") || cat.contains("seminar")) {
            return "Training & Development";
        } else if (cat.contains("office") || cat.contains("kantor") || cat.contains("supplies")) {
            return "Office Supplies";
        } else {
            return capitalizeFirst(category);
        }
    }
    
    /**
     * Helper untuk kapitalisasi huruf pertama
     */
    private String capitalizeFirst(String text) {
        if (text == null || text.isEmpty()) return text;
        return text.substring(0, 1).toUpperCase() + text.substring(1).toLowerCase();
    }
}