package com.hr.agent;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.logging.Logger;
import java.util.logging.Level;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

/**
 * Service untuk berkomunikasi dengan Llama 3.2:3b via Ollama API
 */
public class LLMService {
    
    private static final Logger logger = Logger.getLogger(LLMService.class.getName());
    private static final String OLLAMA_API_URL = "http://localhost:11434/api/generate";
    private static final String MODEL_NAME = "llama3.2:3b";
    
    private final HttpClient httpClient;
    private final ObjectMapper objectMapper;
    private boolean serviceAvailable;
    
    public LLMService() {
        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(10))
                .build();
        this.objectMapper = new ObjectMapper();
        this.serviceAvailable = checkServiceAvailability();
    }
    
    /**
     * Check if Ollama service is available on startup
     */
    private boolean checkServiceAvailability() {
        try {
            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create("http://localhost:11434/api/tags"))
                    .timeout(Duration.ofSeconds(5))
                    .GET()
                    .build();
                    
            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
            return response.statusCode() == 200;
        } catch (Exception e) {
            logger.log(Level.INFO, "Ollama service not available on startup: " + e.getMessage());
            return false;
        }
    }
    
    /**
     * Menghasilkan respons dari LLM berdasarkan prompt yang diberikan
     */
    public String generateResponse(String prompt) {
        if (!serviceAvailable) {
            logger.log(Level.INFO, "LLM service not available, using fallback");
            return getFallbackResponse(prompt);
        }
        
        try {
            String requestBody = createRequestBody(prompt);
            
            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(OLLAMA_API_URL))
                    .header("Content-Type", "application/json")
                    .timeout(Duration.ofSeconds(60))
                    .POST(HttpRequest.BodyPublishers.ofString(requestBody))
                    .build();
            
            HttpResponse<String> response = httpClient.send(request, 
                    HttpResponse.BodyHandlers.ofString());
            
            if (response.statusCode() == 200) {
                String result = parseOllamaResponse(response.body());
                return result != null ? result : getFallbackResponse(prompt);
            } else {
                logger.log(Level.WARNING, "LLM API returned status: " + response.statusCode());
                serviceAvailable = false;
                return getFallbackResponse(prompt);
            }
            
        } catch (IOException | InterruptedException e) {
            logger.log(Level.WARNING, "Error calling LLM API: " + e.getMessage());
            serviceAvailable = false;
            return getFallbackResponse(prompt);
        }
    }
    
    /**
     * Membuat request body untuk Ollama API
     */
    private String createRequestBody(String prompt) {
        try {
            var requestMap = new java.util.HashMap<String, Object>();
            requestMap.put("model", MODEL_NAME);
            requestMap.put("prompt", prompt);
            requestMap.put("stream", false);
            requestMap.put("temperature", 0.1); // Low temperature untuk konsistensi
            requestMap.put("top_p", 0.9);
            requestMap.put("max_tokens", 500);
            
            return objectMapper.writeValueAsString(requestMap);
        } catch (Exception e) {
            logger.log(Level.SEVERE, "Error creating request body", e);
            throw new RuntimeException("Failed to create LLM request", e);
        }
    }
    
    /**
     * Mem-parse respons dari Ollama API
     */
    private String parseOllamaResponse(String responseBody) {
        try {
            JsonNode jsonNode = objectMapper.readTree(responseBody);
            if (jsonNode.has("response")) {
                return jsonNode.get("response").asText().trim();
            } else if (jsonNode.has("error")) {
                logger.log(Level.WARNING, "Ollama returned error: " + jsonNode.get("error").asText());
                return null;
            }
            return null;
        } catch (Exception e) {
            logger.log(Level.WARNING, "Error parsing Ollama response: " + e.getMessage());
            return null;
        }
    }
    
    /**
     * Memberikan respons fallback jika LLM tidak tersedia
     */
    private String getFallbackResponse(String prompt) {
        // Analyze prompt to provide appropriate fallback
        String promptLower = prompt.toLowerCase();
        
        if (promptLower.contains("klasifikasikan") || promptLower.contains("analisis")) {
            // Classification prompt
            if (promptLower.contains("apply") || promptLower.contains("ajukan") || 
                promptLower.contains("jadwal") || promptLower.contains("submit")) {
                return """
                {
                    "type": "command",
                    "intent": "user wants to perform an action"
                }
                """;
            } else {
                return """
                {
                    "type": "query", 
                    "intent": "user wants information"
                }
                """;
            }
        } else if (promptLower.contains("ekstrak informasi dari pertanyaan")) {
            // Query extraction prompt
            if (promptLower.contains("manajer") || promptLower.contains("manager")) {
                return """
                {
                    "query_type": "manager_info",
                    "target_name": "unknown"
                }
                """;
            } else if (promptLower.contains("cuti") || promptLower.contains("leave")) {
                return """
                {
                    "query_type": "leave_balance", 
                    "target_name": "unknown"
                }
                """;
            } else {
                return """
                {
                    "query_type": "employee_info",
                    "target_name": "unknown" 
                }
                """;
            }
        } else if (promptLower.contains("ekstrak informasi dari perintah")) {
            // Command extraction prompt
            if (promptLower.contains("cuti") || promptLower.contains("leave")) {
                return """
                {
                    "action_type": "apply_leave",
                    "employee_name": "unknown",
                    "leave_type": "tahunan", 
                    "start_date": "2025-10-01",
                    "end_date": "2025-10-01"
                }
                """;
            } else if (promptLower.contains("review")) {
                return """
                {
                    "action_type": "schedule_review",
                    "employee_name": "unknown",
                    "reviewer_name": "unknown",
                    "review_date": "2025-10-01"
                }
                """;
            } else {
                return """
                {
                    "action_type": "submit_expense",
                    "employee_name": "unknown",
                    "category": "unknown", 
                    "amount": 0
                }
                """;
            }
        }
        
        // Default fallback
        return """
        {
            "type": "query",
            "intent": "fallback_response",
            "error": "LLM service unavailable"
        }
        """;
    }
    
    /**
     * Mengecek apakah LLM service tersedia
     */
    public boolean isServiceAvailable() {
        return serviceAvailable;
    }
    
    /**
     * Retry service availability check
     */
    public void retryServiceCheck() {
        this.serviceAvailable = checkServiceAvailability();
        if (serviceAvailable) {
            logger.log(Level.INFO, "LLM service is now available");
        }
    }
    
    /**
     * Menghasilkan respons dengan retry mechanism
     */
    public String generateResponseWithRetry(String prompt, int maxRetries) {
        for (int i = 0; i < maxRetries; i++) {
            String response = generateResponse(prompt);
            if (response != null && !response.contains("error")) {
                return response;
            }
            
            // Retry service availability check
            if (i < maxRetries - 1) {
                retryServiceCheck();
                
                // Wait sebelum retry
                try {
                    Thread.sleep(1000 * (i + 1));
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    break;
                }
            }
        }
        
        return getFallbackResponse(prompt);
    }
}