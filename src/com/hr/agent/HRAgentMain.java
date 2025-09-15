package com.hr.agent;

import java.util.Scanner;
import java.util.logging.Logger;
import java.util.logging.Level;

/**
 * Aplikasi utama HR Agent yang menggunakan LLM untuk memproses permintaan karyawan
 * dalam bahasa natural Indonesia.
 */
public class HRAgentMain {
    
    private static final Logger logger = Logger.getLogger(HRAgentMain.class.getName());
    private final HRAgent agent;
    
    public HRAgentMain() {
        this.agent = new HRAgent();
    }
    
    public static void main(String[] args) {
        HRAgentMain app = new HRAgentMain();
        app.run();
    }
    
    public void run() {
        Scanner scanner = new Scanner(System.in);
        
        System.out.println("=== HR Agent Cerdas ===");
        System.out.println("Selamat datang! Saya adalah asisten HR yang dapat membantu Anda.");
        System.out.println("Anda dapat bertanya atau memberikan perintah dalam bahasa Indonesia natural.");
        System.out.println();
        System.out.println("Contoh pertanyaan:");
        System.out.println("- 'siapa manajer rina?'");
        System.out.println("- 'sisa cuti budi ada berapa ya?'");
        System.out.println("- 'info kontak john'");
        System.out.println();
        System.out.println("Contoh perintah:");
        System.out.println("- 'tolong apply cuti tahunan buat budi dari tgl 3 okt sampe 5 okt'");
        System.out.println("- 'jadwalkan review performa utk rina dgn bu santi jumat depan'");
        System.out.println("- 'ajukan cuti sakit gw dong besok'");
        System.out.println();
        System.out.println("Ketik 'exit' untuk keluar.");
        System.out.println("==========================================");
        System.out.println();
        
        while (true) {
            System.out.print("HR Agent> ");
            String input = scanner.nextLine().trim();
            
            if (input.equalsIgnoreCase("exit") || input.equalsIgnoreCase("keluar")) {
                System.out.println("Terima kasih telah menggunakan HR Agent. Sampai jumpa!");
                break;
            }
            
            if (input.isEmpty()) {
                continue;
            }
            
            try {
                String response = agent.processRequest(input);
                System.out.println(response);
                System.out.println();
            } catch (Exception e) {
                logger.log(Level.SEVERE, "Error processing request: " + input, e);
                System.out.println("Maaf, terjadi kesalahan dalam memproses permintaan Anda. Silakan coba lagi.");
                System.out.println();
            }
        }
        
        scanner.close();
    }
}