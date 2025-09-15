package com.hr.agent;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.LocalDate;
import java.util.logging.Logger;
import java.util.logging.Level;

/**
 * Inti logika HR Agent yang menggunakan LLM untuk memahami dan memproses
 * permintaan dalam bahasa natural Indonesia.
 */
public class HRAgent {
    
    private static final Logger logger = Logger.getLogger(HRAgent.class.getName());
    
    private final LLMService llmService;
    private final DataSearchService dataSearchService;
    private final HRFunctions hrFunctions;
    private final ObjectMapper objectMapper;
    
    public HRAgent() {
        this.llmService = new LLMService();
        this.dataSearchService = new DataSearchService();
        this.hrFunctions = new MockHRFunctions(this.dataSearchService);
        this.objectMapper = new ObjectMapper();
    }
    
    /**
     * Memproses permintaan dari user dan menentukan apakah itu pertanyaan atau perintah
     */
    public String processRequest(String userInput) {
        try {
            // Langkah 1: Klasifikasi menggunakan LLM
            RequestClassification classification = classifyRequest(userInput);
            
            // Langkah 2: Proses berdasarkan jenis request
            if (classification.isQuery()) {
                return processQuery(userInput, classification);
            } else if (classification.isCommand()) {
                return processCommand(userInput, classification);
            } else {
                return fallbackProcessing(userInput);
            }
            
        } catch (Exception e) {
            logger.log(Level.SEVERE, "Error processing request", e);
            return "Maaf, saya tidak dapat memahami permintaan Anda. Silakan coba dengan kata-kata yang lebih jelas.";
        }
    }
    
    /**
     * Mengklasifikasi request menggunakan LLM
     */
    private RequestClassification classifyRequest(String userInput) {
        String prompt = createClassificationPrompt(userInput);
        String llmResponse = llmService.generateResponse(prompt);
        
        try {
            // Extract JSON from response if it contains other text
            String jsonPart = extractJsonFromResponse(llmResponse);
            JsonNode jsonNode = objectMapper.readTree(jsonPart);
            String type = jsonNode.get("type").asText();
            String intent = jsonNode.get("intent").asText();
            
            return new RequestClassification(type, intent);
        } catch (Exception e) {
            logger.log(Level.WARNING, "Failed to parse LLM classification response: " + llmResponse, e);
            // Fallback: analisis sederhana berdasarkan kata kunci
            return fallbackClassification(userInput);
        }
    }
    
    /**
     * Fallback classification jika LLM gagal
     */
    private RequestClassification fallbackClassification(String userInput) {
        String input = userInput.toLowerCase();
        
        // Deteksi perintah
        if (input.contains("apply") || input.contains("ajukan") || input.contains("jadwal") || 
            input.contains("submit") || input.contains("tolong")) {
            return new RequestClassification("command", "action_request");
        }
        
        // Default sebagai query
        return new RequestClassification("query", "information_request");
    }
    
    /**
     * Fallback processing untuk kasus yang tidak terklasifikasi
     */
    private String fallbackProcessing(String userInput) {
        String input = userInput.toLowerCase();
        
        // Coba deteksi manual
        if (input.contains("manajer") || input.contains("manager")) {
            return fallbackQueryProcessing(userInput);
        } else if (input.contains("cuti")) {
            if (input.contains("ajukan") || input.contains("apply")) {
                return fallbackCommandProcessing(userInput);
            } else {
                return fallbackQueryProcessing(userInput);
            }
        } else if (input.contains("info") || input.contains("kontak")) {
            return fallbackQueryProcessing(userInput);
        }
        
        return "Maaf, saya tidak dapat memahami permintaan Anda. Silakan gunakan format yang lebih jelas atau ketik 'help' untuk bantuan.";
    }
    
    /**
     * Memproses pertanyaan pencarian data
     */
    private String processQuery(String userInput, RequestClassification classification) {
        String prompt = createQueryExtractionPrompt(userInput);
        String llmResponse = llmService.generateResponse(prompt);
        
        try {
            String jsonPart = extractJsonFromResponse(llmResponse);
            JsonNode jsonNode = objectMapper.readTree(jsonPart);
            String queryType = jsonNode.get("query_type").asText();
            String targetName = jsonNode.has("target_name") ? jsonNode.get("target_name").asText() : "";
            
            switch (queryType.toLowerCase()) {
                case "manager_info":
                    return dataSearchService.findManagerInfo(targetName);
                    
                case "leave_balance":
                    return dataSearchService.findLeaveBalance(targetName);
                    
                case "employee_info":
                    return dataSearchService.findEmployeeInfo(targetName);
                    
                case "leave_status":
                    return dataSearchService.findLeaveStatus(targetName);
                    
                case "colleague_info":
                    return hrFunctions.lookupColleagueInfo(targetName);
                    
                default:
                    return fallbackQueryProcessing(userInput);
            }
            
        } catch (Exception e) {
            logger.log(Level.WARNING, "Failed to process query: " + llmResponse, e);
            return fallbackQueryProcessing(userInput);
        }
    }
    
    /**
     * Fallback query processing
     */
    private String fallbackQueryProcessing(String userInput) {
        String input = userInput.toLowerCase();
        
        // Extract nama dari input
        String[] words = input.split("\\s+");
        String possibleName = "";
        
        for (String word : words) {
            if (word.length() > 2 && !isStopWord(word)) {
                possibleName = word;
                break;
            }
        }
        
        if (input.contains("manajer") || input.contains("manager")) {
            return dataSearchService.findManagerInfo(possibleName);
        } else if (input.contains("cuti") || input.contains("leave")) {
            return dataSearchService.findLeaveBalance(possibleName);
        } else if (input.contains("info") || input.contains("kontak")) {
            return hrFunctions.lookupColleagueInfo(possibleName);
        }
        
        return "Maaf, saya belum dapat menjawab jenis pertanyaan tersebut.";
    }
    
    /**
     * Memproses perintah aksi
     */
    private String processCommand(String userInput, RequestClassification classification) {
        String prompt = createCommandExtractionPrompt(userInput);
        String llmResponse = llmService.generateResponse(prompt);
        
        try {
            String jsonPart = extractJsonFromResponse(llmResponse);
            JsonNode jsonNode = objectMapper.readTree(jsonPart);
            String actionType = jsonNode.get("action_type").asText();
            
            switch (actionType.toLowerCase()) {
                case "apply_leave":
                    return processLeaveApplication(jsonNode);
                    
                case "schedule_review":
                    return processReviewScheduling(jsonNode);
                    
                case "submit_expense":
                    return processExpenseSubmission(jsonNode);
                    
                case "check_leave_status":
                    String employeeName = jsonNode.get("employee_name").asText();
                    return hrFunctions.checkLeaveRequestStatus(employeeName);
                    
                default:
                    return fallbackCommandProcessing(userInput);
            }
            
        } catch (Exception e) {
            logger.log(Level.WARNING, "Failed to process command: " + llmResponse, e);
            return fallbackCommandProcessing(userInput);
        }
    }
    
    /**
     * Fallback command processing
     */
    private String fallbackCommandProcessing(String userInput) {
        String input = userInput.toLowerCase();
        
        if (input.contains("cuti") || input.contains("leave")) {
            return "Untuk mengajukan cuti, mohon gunakan format: 'ajukan cuti [jenis] untuk [nama] dari [tanggal] sampai [tanggal]'";
        } else if (input.contains("review") || input.contains("evaluasi")) {
            return "Untuk menjadwalkan review, mohon gunakan format: 'jadwalkan review [nama karyawan] dengan [reviewer] pada [tanggal]'";
        } else if (input.contains("expense") || input.contains("pengeluaran")) {
            return "Untuk mengajukan expense, mohon gunakan format: 'ajukan expense [kategori] [jumlah] untuk [nama]'";
        }
        
        return "Maaf, saya belum dapat melakukan aksi tersebut.";
    }
    
    /**
     * Extract JSON from LLM response yang mungkin mengandung teks tambahan
     */
    private String extractJsonFromResponse(String response) {
        // Cari bagian yang dimulai dengan { dan diakhiri dengan }
        int startIndex = response.indexOf('{');
        int endIndex = response.lastIndexOf('}');
        
        if (startIndex != -1 && endIndex != -1 && endIndex > startIndex) {
            return response.substring(startIndex, endIndex + 1);
        }
        
        return response;
    }
    
    /**
     * Check if word is a stop word
     */
    private boolean isStopWord(String word) {
        String[] stopWords = {"yang", "dari", "untuk", "dengan", "pada", "di", "ke", "oleh", "adalah", "ada", "dan", "atau"};
        for (String stopWord : stopWords) {
            if (word.equals(stopWord)) {
                return true;
            }
        }
        return false;
    }
    
    /**
     * Memproses aplikasi cuti
     */
    private String processLeaveApplication(JsonNode commandData) {
        try {
            String employeeName = commandData.get("employee_name").asText();
            String leaveType = commandData.get("leave_type").asText();
            String startDateStr = commandData.get("start_date").asText();
            String endDateStr = commandData.get("end_date").asText();
            
            LocalDate startDate = LocalDate.parse(startDateStr);
            LocalDate endDate = LocalDate.parse(endDateStr);
            
            return hrFunctions.applyForLeave(employeeName, leaveType, startDate, endDate);
            
        } catch (Exception e) {
            logger.log(Level.WARNING, "Failed to process leave application", e);
            return "Maaf, ada kesalahan dalam memproses pengajuan cuti. Pastikan format tanggal benar (YYYY-MM-DD).";
        }
    }
    
    /**
     * Memproses penjadwalan review
     */
    private String processReviewScheduling(JsonNode commandData) {
        try {
            String employeeName = commandData.get("employee_name").asText();
            String reviewerName = commandData.get("reviewer_name").asText();
            String reviewDateStr = commandData.get("review_date").asText();
            
            LocalDate reviewDate = LocalDate.parse(reviewDateStr);
            
            return hrFunctions.schedulePerformanceReview(employeeName, reviewerName, reviewDate);
            
        } catch (Exception e) {
            logger.log(Level.WARNING, "Failed to process review scheduling", e);
            return "Maaf, ada kesalahan dalam memproses penjadwalan review. Pastikan format tanggal benar (YYYY-MM-DD).";
        }
    }
    
    /**
     * Memproses pengajuan expense
     */
    private String processExpenseSubmission(JsonNode commandData) {
        try {
            String employeeName = commandData.get("employee_name").asText();
            String category = commandData.get("category").asText();
            double amount = commandData.get("amount").asDouble();
            
            return hrFunctions.submitExpenseReport(employeeName, category, amount);
            
        } catch (Exception e) {
            logger.log(Level.WARNING, "Failed to process expense submission", e);
            return "Maaf, ada kesalahan dalam memproses pengajuan expense. Pastikan format jumlah benar.";
        }
    }
    
    /**
     * Membuat prompt untuk klasifikasi request
     */
    private String createClassificationPrompt(String userInput) {
        return String.format("""
            Analisis input pengguna berikut dan klasifikasikan apakah ini adalah pertanyaan (query) atau perintah (command).
            
            Input: "%s"
            
            Berikan respons dalam format JSON yang valid:
            {
                "type": "query",
                "intent": "deskripsi singkat apa yang ingin dilakukan user"
            }
            
            atau
            
            {
                "type": "command", 
                "intent": "deskripsi singkat apa yang ingin dilakukan user"
            }
            
            Pertanyaan (query) adalah permintaan informasi, seperti:
            - "siapa manajer rina?"
            - "sisa cuti budi berapa?"
            - "info kontak john"
            
            Perintah (command) adalah instruksi untuk melakukan aksi, seperti:
            - "apply cuti tahunan"
            - "jadwalkan review"  
            - "ajukan expense report"
            """, userInput);
    }
    
    /**
     * Membuat prompt untuk ekstraksi data query
     */
    private String createQueryExtractionPrompt(String userInput) {
        return String.format("""
            Ekstrak informasi dari pertanyaan pengguna berikut:
            
            Input: "%s"
            
            Berikan respons dalam format JSON yang valid:
            {
                "query_type": "manager_info",
                "target_name": "nama karyawan yang ditanyakan"
            }
            
            Jenis query yang tersedia:
            - manager_info: pertanyaan tentang siapa manajer seseorang
            - leave_balance: pertanyaan tentang sisa cuti seseorang  
            - employee_info: pertanyaan tentang informasi umum karyawan
            - leave_status: pertanyaan tentang status pengajuan cuti
            - colleague_info: pertanyaan tentang info kontak kolega
            
            Ekstrak nama karyawan yang ditanyakan dari input.
            """, userInput);
    }
    
    /**
     * Membuat prompt untuk ekstraksi data command
     */
    private String createCommandExtractionPrompt(String userInput) {
        return String.format("""
            Ekstrak informasi dari perintah pengguna berikut:
            
            Input: "%s"
            
            Berikan respons dalam format JSON yang valid. Sesuaikan dengan jenis aksi:
            
            Untuk pengajuan cuti:
            {
                "action_type": "apply_leave",
                "employee_name": "nama karyawan",
                "leave_type": "tahunan",
                "start_date": "2025-10-03",
                "end_date": "2025-10-05"
            }
            
            Untuk jadwal review:
            {
                "action_type": "schedule_review", 
                "employee_name": "nama karyawan",
                "reviewer_name": "nama reviewer",
                "review_date": "2025-10-15"
            }
            
            Untuk expense report:
            {
                "action_type": "submit_expense",
                "employee_name": "nama karyawan", 
                "category": "kategori pengeluaran",
                "amount": 150000
            }
            
            Untuk cek status cuti:
            {
                "action_type": "check_leave_status",
                "employee_name": "nama karyawan"
            }
            
            Catatan:
            - Konversi tanggal informal ke format YYYY-MM-DD
            - Referensi tanggal hari ini: %s
            - Normalisasi nama agar konsisten
            - Jika informasi tidak lengkap, gunakan nilai default yang masuk akal
            """, userInput, LocalDate.now().toString());
    }
    
    /**
     * Kelas untuk menyimpan hasil klasifikasi request
     */
    private static class RequestClassification {
        private final String type;
        
        public RequestClassification(String type, String intent) {
            this.type = type;
        }
        
        public boolean isQuery() {
            return "query".equalsIgnoreCase(type);
        }
        
        public boolean isCommand() {
            return "command".equalsIgnoreCase(type);
        }
    }
}