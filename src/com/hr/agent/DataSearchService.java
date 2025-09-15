package com.hr.agent;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.logging.Logger;
import java.util.logging.Level;

/**
 * Service untuk mencari data dalam file CSV
 */
public class DataSearchService {
    
    private static final Logger logger = Logger.getLogger(DataSearchService.class.getName());
    
    private List<Map<String, String>> employeesData;
    private List<Map<String, String>> leaveBalancesData;
    private List<Map<String, String>> leaveRequestsData;
    private List<Map<String, String>> performanceReviewsData;
    
    public DataSearchService() {
        loadData();
    }
    
    /**
     * Memuat semua data CSV ke dalam memory
     */
    private void loadData() {
        try {
            employeesData = loadCSVData("employees.csv");
            leaveBalancesData = loadCSVData("leave_balances.csv");
            leaveRequestsData = loadCSVData("leave_requests.csv");
            performanceReviewsData = loadCSVData("performance_reviews.csv");
            
            logger.info(String.format("Successfully loaded CSV data: Employees=%d, Leave Balances=%d, Leave Requests=%d, Performance Reviews=%d", 
                    employeesData.size(), leaveBalancesData.size(), leaveRequestsData.size(), performanceReviewsData.size()));
        } catch (Exception e) {
            logger.log(Level.SEVERE, "Failed to load CSV data", e);
            // Initialize empty lists as fallback
            employeesData = new ArrayList<>();
            leaveBalancesData = new ArrayList<>();
            leaveRequestsData = new ArrayList<>();
            performanceReviewsData = new ArrayList<>();
        }
    }
    
    /**
     * Memuat data dari file CSV dengan pencarian di berbagai lokasi
     */
    private List<Map<String, String>> loadCSVData(String filename) throws IOException {
        List<Map<String, String>> data = new ArrayList<>();
        InputStream inputStream = null;
        
        try {
            // 1. Try data folder first (your setup)
            Path dataPath = Paths.get("data", filename);
            if (Files.exists(dataPath)) {
                inputStream = Files.newInputStream(dataPath);
                logger.info("Loading " + filename + " from data/ folder");
            }
            
            // 2. Try classpath resources
            if (inputStream == null) {
                inputStream = getClass().getClassLoader().getResourceAsStream(filename);
                if (inputStream != null) {
                    logger.info("Loading " + filename + " from classpath");
                }
            }
            
            // 3. Try data folder in classpath
            if (inputStream == null) {
                inputStream = getClass().getClassLoader().getResourceAsStream("data/" + filename);
                if (inputStream != null) {
                    logger.info("Loading " + filename + " from classpath data/ folder");
                }
            }
            
            if (inputStream == null) {
                logger.warning("CSV file not found in any location: " + filename);
                return data;
            }
            
            try (BufferedReader reader = new BufferedReader(new InputStreamReader(inputStream, StandardCharsets.UTF_8))) {
                
                String headerLine = reader.readLine();
                if (headerLine == null) {
                    logger.warning("Empty CSV file: " + filename);
                    return data;
                }
                
                // Parse headers
                String[] headers = parseCSVLine(headerLine);
                logger.info("Headers for " + filename + ": " + String.join(", ", headers));
                
                String line;
                int rowCount = 0;
                while ((line = reader.readLine()) != null) {
                    if (line.trim().isEmpty()) continue; // Skip empty lines
                    
                    String[] values = parseCSVLine(line);
                    Map<String, String> row = new HashMap<>();
                    
                    for (int i = 0; i < headers.length; i++) {
                        String header = headers[i].trim();
                        String value = i < values.length ? values[i].trim() : "";
                        
                        // Handle empty values
                        if ("null".equalsIgnoreCase(value) || value.isEmpty()) {
                            value = "";
                        }
                        
                        row.put(header, value);
                    }
                    
                    data.add(row);
                    rowCount++;
                }
                
                logger.info("Loaded " + rowCount + " rows from " + filename);
            }
            
        } finally {
            if (inputStream != null) {
                inputStream.close();
            }
        }
        
        return data;
    }
    
    /**
     * Parse CSV line dengan handling untuk quotes dan commas
     */
    private String[] parseCSVLine(String line) {
        List<String> result = new ArrayList<>();
        boolean inQuotes = false;
        StringBuilder current = new StringBuilder();
        
        for (int i = 0; i < line.length(); i++) {
            char c = line.charAt(i);
            
            if (c == '"') {
                inQuotes = !inQuotes;
            } else if (c == ',' && !inQuotes) {
                result.add(current.toString());
                current.setLength(0);
            } else {
                current.append(c);
            }
        }
        
        result.add(current.toString());
        return result.toArray(new String[0]);
    }
    
    /**
     * Mencari informasi manajer dari seorang karyawan
     */
    public String findManagerInfo(String employeeName) {
        try {
            Map<String, String> employee = findEmployeeByName(employeeName);
            if (employee == null) {
                return "Data karyawan dengan nama '" + employeeName + "' tidak ditemukan.";
            }
            
            String managerId = employee.get("id_manajer");
            if (managerId == null || managerId.isEmpty()) {
                return employeeName + " tidak memiliki manajer atau merupakan level tertinggi.";
            }
            
            // Cari data manajer berdasarkan ID
            Map<String, String> manager = findEmployeeById(managerId);
            if (manager == null) {
                return "Data manajer untuk " + employeeName + " tidak ditemukan (ID: " + managerId + ").";
            }
            
            return String.format("Manajer dari %s adalah %s (%s) dari departemen %s.",
                    employee.get("nama"),
                    manager.get("nama"),
                    manager.get("jabatan"),
                    manager.get("departemen"));
                    
        } catch (Exception e) {
            logger.log(Level.SEVERE, "Error finding manager info", e);
            return "Terjadi kesalahan saat mencari informasi manajer.";
        }
    }
    
    /**
     * Mencari saldo cuti karyawan
     */
    public String findLeaveBalance(String employeeName) {
        try {
            Map<String, String> employee = findEmployeeByName(employeeName);
            if (employee == null) {
                return "Data karyawan dengan nama '" + employeeName + "' tidak ditemukan.";
            }
            
            String employeeId = employee.get("id");
            List<Map<String, String>> balances = new ArrayList<>();
            
            for (Map<String, String> balance : leaveBalancesData) {
                if (employeeId.equals(balance.get("id_karyawan"))) {
                    balances.add(balance);
                }
            }
            
            if (balances.isEmpty()) {
                return "Data saldo cuti untuk " + employee.get("nama") + " tidak ditemukan.";
            }
            
            StringBuilder result = new StringBuilder();
            result.append("Sisa cuti untuk ").append(employee.get("nama")).append(":\n");
            
            for (Map<String, String> balance : balances) {
                result.append("- ").append(balance.get("tipe_cuti"))
                      .append(": ").append(balance.get("sisa_hari"))
                      .append(" hari\n");
            }
            
            return result.toString().trim();
            
        } catch (Exception e) {
            logger.log(Level.SEVERE, "Error finding leave balance", e);
            return "Terjadi kesalahan saat mencari saldo cuti.";
        }
    }
    
    /**
     * Mencari informasi umum karyawan
     */
    public String findEmployeeInfo(String employeeName) {
        try {
            Map<String, String> employee = findEmployeeByName(employeeName);
            if (employee == null) {
                return "Data karyawan dengan nama '" + employeeName + "' tidak ditemukan.";
            }
            
            return String.format("Informasi %s:\n- Jabatan: %s\n- Departemen: %s\n- Email: %s\n- Tanggal Bergabung: %s\n- Status: %s",
                    employee.get("nama"),
                    employee.get("jabatan"),
                    employee.get("departemen"),
                    employee.get("email"),
                    employee.get("tanggal_bergabung"),
                    employee.get("status_karyawan"));
                    
        } catch (Exception e) {
            logger.log(Level.SEVERE, "Error finding employee info", e);
            return "Terjadi kesalahan saat mencari informasi karyawan.";
        }
    }
    
    /**
     * Mencari status pengajuan cuti terbaru
     */
    public String findLeaveStatus(String employeeName) {
        try {
            Map<String, String> employee = findEmployeeByName(employeeName);
            if (employee == null) {
                return "Data karyawan dengan nama '" + employeeName + "' tidak ditemukan.";
            }
            
            String employeeId = employee.get("id");
            Map<String, String> latestRequest = null;
            
            // Find the latest request for this employee
            for (Map<String, String> request : leaveRequestsData) {
                if (employeeId.equals(request.get("id_karyawan"))) {
                    latestRequest = request; // Assumes data is ordered by time
                }
            }
            
            if (latestRequest == null) {
                return employee.get("nama") + " tidak memiliki riwayat pengajuan cuti.";
            }
            
            return String.format("Status pengajuan cuti terakhir untuk %s:\n- ID Request: %s\n- Jenis Cuti: %s\n- Periode: %s s/d %s\n- Status: %s",
                    employee.get("nama"),
                    latestRequest.get("id_request"),
                    latestRequest.get("tipe_cuti"),
                    latestRequest.get("tanggal_mulai"),
                    latestRequest.get("tanggal_selesai"),
                    latestRequest.get("status_request"));
                    
        } catch (Exception e) {
            logger.log(Level.SEVERE, "Error finding leave status", e);
            return "Terjadi kesalahan saat mencari status cuti.";
        }
    }
    
    /**
     * Helper method untuk mencari karyawan berdasarkan nama (fuzzy matching)
     */
    private Map<String, String> findEmployeeByName(String name) {
        if (name == null || name.trim().isEmpty()) {
            return null;
        }
        
        String searchName = name.toLowerCase().trim();
        
        // First try exact match
        for (Map<String, String> employee : employeesData) {
            String employeeName = employee.get("nama");
            if (employeeName != null && employeeName.toLowerCase().equals(searchName)) {
                return employee;
            }
        }
        
        // Then try partial match
        for (Map<String, String> employee : employeesData) {
            String employeeName = employee.get("nama");
            if (employeeName != null && employeeName.toLowerCase().contains(searchName)) {
                return employee;
            }
        }
        
        // Try matching individual words
        String[] searchWords = searchName.split("\\s+");
        for (Map<String, String> employee : employeesData) {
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
    
    /**
     * Helper method untuk mencari karyawan berdasarkan ID
     */
    private Map<String, String> findEmployeeById(String id) {
        if (id == null || id.trim().isEmpty()) {
            return null;
        }
        
        for (Map<String, String> employee : employeesData) {
            if (id.equals(employee.get("id"))) {
                return employee;
            }
        }
        
        return null;
    }
    
    /**
     * Mendapatkan semua data karyawan (untuk debugging)
     */
    public List<Map<String, String>> getAllEmployees() {
        return new ArrayList<>(employeesData);
    }
    
    /**
     * Debug method untuk melihat struktur data yang dimuat
     */
    public void printDataSummary() {
        System.out.println("=== Data Summary ===");
        System.out.println("Employees: " + employeesData.size());
        if (!employeesData.isEmpty()) {
            System.out.println("Employee sample: " + employeesData.get(0));
        }
        
        System.out.println("Leave Balances: " + leaveBalancesData.size());
        if (!leaveBalancesData.isEmpty()) {
            System.out.println("Leave Balance sample: " + leaveBalancesData.get(0));
        }
        
        System.out.println("Leave Requests: " + leaveRequestsData.size());
        if (!leaveRequestsData.isEmpty()) {
            System.out.println("Leave Request sample: " + leaveRequestsData.get(0));
        }
        
        System.out.println("Performance Reviews: " + performanceReviewsData.size());
        if (!performanceReviewsData.isEmpty()) {
            System.out.println("Performance Review sample: " + performanceReviewsData.get(0));
        }
        System.out.println("==================");
    }
}