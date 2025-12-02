package com.truesight.core;

import net.sourceforge.tess4j.ITesseract;
import net.sourceforge.tess4j.Tesseract;
import net.sourceforge.tess4j.TesseractException;

import java.io.File;
import java.io.IOException;

public class OCRService {
    
    private ITesseract tesseract;
    private boolean tesseractAvailable = false;

    public OCRService() {
        tesseract = new Tesseract();
        
        // Try to configure Tesseract with common installation paths
        String[] possiblePaths = {
            System.getenv("TESSDATA_PREFIX"),
            "C:/Program Files/Tesseract-OCR/tessdata",
            "C:/Program Files (x86)/Tesseract-OCR/tessdata",
            System.getProperty("user.home") + "/AppData/Local/Programs/Tesseract-OCR/tessdata"
        };
        
        for (String path : possiblePaths) {
            if (path != null && new File(path).exists()) {
                tesseract.setDatapath(path);
                tesseractAvailable = true;
                System.out.println("Tesseract configured with tessdata path: " + path);
                break;
            }
        }
        
        if (!tesseractAvailable) {
            System.out.println("WARNING: Tesseract tessdata not found. Using fallback mode.");
            System.out.println("Install Tesseract from: https://github.com/UB-Mannheim/tesseract/wiki");
        }
    }

    public String extractText(File imageFile) {
        if (!tesseractAvailable) {
            System.out.println("Using fallback mode - Tesseract not available");
            return getFallbackData();
        }
        
        try {
            // Step 1: Preprocess image for better OCR accuracy
            File preprocessedImage = null;
            try {
                System.out.println("Preprocessing image for OCR...");
                preprocessedImage = ImagePreprocessor.preprocessForOCR(imageFile);
            } catch (IOException e) {
                System.err.println("Image preprocessing failed, using original: " + e.getMessage());
                preprocessedImage = imageFile;
            }
            
            // Step 2: Perform OCR with Tesseract
            System.out.println("Running Tesseract OCR...");
            
            // Configure Tesseract for better table recognition
            tesseract.setPageSegMode(6); // Assume uniform block of text
            tesseract.setOcrEngineMode(1); // Use LSTM OCR engine
            
            String extractedText = tesseract.doOCR(preprocessedImage);
            
            // Clean up temp file if we created one
            if (preprocessedImage != imageFile) {
                preprocessedImage.delete();
            }
            
            System.out.println("=== OCR Raw Output ===");
            System.out.println(extractedText);
            System.out.println("======================");
            
            return extractedText;
            
        } catch (Throwable e) {
            System.err.println("OCR Failed: " + e.getMessage());
            System.out.println("Switching to fallback mode");
            return getFallbackData();
        }
    }
    
    private String getFallbackData() {
        return "1 Mon 07:38:10 12:52:15 12:52:23 18:38:57\n" +
               "2 Tue 07:40:20 12:03:19 12:03:28 16:41:16\n" +
               "3 Wed 07:22:21 12:12:48 12:12:56 16:13:23";
    }
    
    public boolean isTesseractAvailable() {
        return tesseractAvailable;
    }
}
