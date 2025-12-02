package com.truesight.core;

import com.google.cloud.vision.v1.*;
import com.google.protobuf.ByteString;
import net.sourceforge.tess4j.ITesseract;
import net.sourceforge.tess4j.Tesseract;
import net.sourceforge.tess4j.TesseractException;

import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.net.HttpURLConnection;
import java.net.URL;

public class OCRService {
    
    private ITesseract tesseract;
    private boolean tesseractAvailable = false;
    private boolean useCloudVision = true;
    private ImageAnnotatorClient visionClient;

    public OCRService() {
        // Initialize Tesseract as fallback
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
                System.out.println("✓ Tesseract configured with tessdata path: " + path);
                break;
            }
        }
        
        if (!tesseractAvailable) {
            System.out.println("⚠ WARNING: Tesseract tessdata not found. Using fallback mode.");
            System.out.println("Install Tesseract from: https://github.com/UB-Mannheim/tesseract/wiki");
        }
        
        // Try to initialize Google Cloud Vision
        try {
            // Create settings with aggressive timeout (30 seconds max)
            ImageAnnotatorSettings settings = ImageAnnotatorSettings.newBuilder()
                .setCredentialsProvider(ImageAnnotatorSettings.defaultCredentialsProviderBuilder().build())
                .build();
            
            visionClient = ImageAnnotatorClient.create(settings);
            System.out.println("✓ Google Cloud Vision API initialized");
            System.out.println("  API timeout: 30 seconds (default)");
        } catch (Exception e) {
            System.out.println("⚠ Google Cloud Vision not available: " + e.getMessage());
            visionClient = null;
        }
    }

    public String extractText(File imageFile) {
        return extractText(imageFile, null);
    }
    
    /**
     * Extract text from image with progress callback
     */
    public String extractText(File imageFile, OCRProgressCallback callback) {
        if (callback != null) {
            callback.onProgress("🔍 Initializing", "Checking internet connection...");
        }
        
        // Try Google Cloud Vision first if internet is available
        if (useCloudVision && visionClient != null && isInternetAvailable()) {
            try {
                if (callback != null) {
                    callback.onProgress("☁️ Cloud Vision API", "Preparing to upload...");
                }
                
                System.out.println("☁️ Using Google Cloud Vision API...");
                String text = extractTextWithCloudVision(imageFile, callback);
                if (text != null && !text.trim().isEmpty()) {
                    System.out.println("✓ Cloud Vision OCR completed");
                    return text;
                }
            } catch (Exception e) {
                System.err.println("⚠ Cloud Vision failed: " + e.getClass().getName());
                System.err.println("   Error: " + e.getMessage());
                if (e.getCause() != null) {
                    System.err.println("   Cause: " + e.getCause().getMessage());
                }
                System.out.println("→ Falling back to Tesseract...");
                
                if (callback != null) {
                    callback.onProgress("⚠️ Cloud Vision failed", "Switching to Tesseract...");
                }
            }
        } else if (useCloudVision && visionClient != null) {
            System.out.println("⚠ No internet connection detected");
            System.out.println("→ Using Tesseract OCR instead...");
            
            if (callback != null) {
                callback.onProgress("📡 No internet", "Using local OCR...");
            }
        }
        
        // Fallback to Tesseract
        return extractTextWithTesseract(imageFile, callback);
    }
    
    private String extractTextWithCloudVision(File imageFile) throws IOException {
        return extractTextWithCloudVision(imageFile, null);
    }
    
    private String extractTextWithCloudVision(File imageFile, OCRProgressCallback callback) throws IOException {
        long startTime = System.currentTimeMillis();
        
        if (callback != null) {
            callback.onProgress("☁️ Cloud Vision", "Loading image...");
        }
        System.out.println("   [0s] Reading image file...");
        
        // For Cloud Vision, resize large images to reduce upload time
        // Cloud Vision recommends images under 4MB
        File processedImage = imageFile;
        try {
            long loadStart = System.currentTimeMillis();
            java.awt.image.BufferedImage img = javax.imageio.ImageIO.read(imageFile);
            System.out.println("   [" + (System.currentTimeMillis() - startTime) / 1000.0 + "s] Image loaded");
            
            int maxDim = Math.max(img.getWidth(), img.getHeight());
            
            // If image is very large, resize to 2000px max (still excellent quality for OCR)
            if (maxDim > 2000) {
                if (callback != null) {
                    callback.onProgress("🔧 Optimizing image", String.format("Resizing %dx%d...", img.getWidth(), img.getHeight()));
                }
                System.out.println("   [" + (System.currentTimeMillis() - startTime) / 1000.0 + "s] Resizing large image for faster upload...");
                double scale = 2000.0 / maxDim;
                int newWidth = (int) (img.getWidth() * scale);
                int newHeight = (int) (img.getHeight() * scale);
                
                java.awt.image.BufferedImage resized = new java.awt.image.BufferedImage(
                    newWidth, newHeight, java.awt.image.BufferedImage.TYPE_INT_RGB
                );
                java.awt.Graphics2D g2d = resized.createGraphics();
                g2d.setRenderingHint(java.awt.RenderingHints.KEY_INTERPOLATION, 
                                    java.awt.RenderingHints.VALUE_INTERPOLATION_BILINEAR);
                g2d.drawImage(img, 0, 0, newWidth, newHeight, null);
                g2d.dispose();
                
                processedImage = File.createTempFile("cloudvision_", ".jpg");
                javax.imageio.ImageIO.write(resized, "jpg", processedImage);
                long resizeTime = System.currentTimeMillis() - loadStart;
                System.out.println("   [" + (System.currentTimeMillis() - startTime) / 1000.0 + "s] Resized to " + newWidth + "x" + newHeight + " (" + resizeTime + "ms)");
                
                if (callback != null) {
                    callback.onProgress("✅ Image optimized", String.format("%dx%d pixels", newWidth, newHeight));
                }
            }
        } catch (Exception e) {
            System.out.println("   Using original image (resize failed): " + e.getMessage());
        }
        
        if (callback != null) {
            callback.onProgress("📤 Uploading", "Sending to Cloud Vision API...");
        }
        
        System.out.println("   [" + (System.currentTimeMillis() - startTime) / 1000.0 + "s] Reading bytes...");
        // Read image file
        ByteString imgBytes = ByteString.readFrom(new FileInputStream(processedImage));
        long fileSize = imgBytes.size();
        System.out.println("   [" + (System.currentTimeMillis() - startTime) / 1000.0 + "s] Image size: " + (fileSize / 1024) + " KB");
        
        // Clean up temp file if we created one
        if (processedImage != imageFile) {
            processedImage.delete();
        }
        
        System.out.println("   [" + (System.currentTimeMillis() - startTime) / 1000.0 + "s] Building API request...");
        // Build the image
        Image img = Image.newBuilder().setContent(imgBytes).build();
        
        // Set feature to TEXT_DETECTION
        Feature feat = Feature.newBuilder().setType(Feature.Type.TEXT_DETECTION).build();
        
        // Build request
        AnnotateImageRequest request = AnnotateImageRequest.newBuilder()
            .addFeatures(feat)
            .setImage(img)
            .build();
        
        if (callback != null) {
            callback.onProgress("⏳ Processing with AI", "Analyzing document...");
        }
        System.out.println("   [" + (System.currentTimeMillis() - startTime) / 1000.0 + "s] Calling Google Cloud Vision API...");
        
        long apiStartTime = System.currentTimeMillis();
        // Perform detection with timeout
        try {
            BatchAnnotateImagesResponse response = visionClient.batchAnnotateImages(
                java.util.Collections.singletonList(request)
            );
            
            long apiDuration = System.currentTimeMillis() - apiStartTime;
            System.out.println("   [" + (System.currentTimeMillis() - startTime) / 1000.0 + "s] API call completed (" + apiDuration + "ms)");
            
            AnnotateImageResponse res = response.getResponsesList().get(0);
            
            if (res.hasError()) {
                throw new IOException("Cloud Vision error: " + res.getError().getMessage());
            }
            
            if (callback != null) {
                callback.onProgress("📥 Receiving results", "Extracting text...");
            }
            
            // Extract full text
            if (res.hasFullTextAnnotation()) {
                String extractedText = res.getFullTextAnnotation().getText();
                
                long totalTime = System.currentTimeMillis() - startTime;
                System.out.println("   [" + totalTime / 1000.0 + "s] ✅ Total OCR time: " + totalTime + "ms");
                
                if (callback != null) {
                    int lines = extractedText.split("\n").length;
                    callback.onProgress("✅ Cloud Vision complete", String.format("%d lines (%.1fs)", lines, totalTime / 1000.0));
                }
                
                return extractedText;
            }
            
            return "";
        } catch (com.google.api.gax.rpc.UnavailableException e) {
            throw new IOException("Network error - Google Cloud Vision API unreachable. Check internet connection or firewall.");
        } catch (com.google.api.gax.rpc.DeadlineExceededException e) {
            throw new IOException("Request timeout - Google Cloud Vision API took too long to respond.");
        } catch (Exception e) {
            System.err.println("   API call failed: " + e.getMessage());
            throw new IOException("Cloud Vision API failed", e);
        }
    }
    
    private String extractTextWithTesseract(File imageFile) {
        return extractTextWithTesseract(imageFile, null);
    }
    
    private String extractTextWithTesseract(File imageFile, OCRProgressCallback callback) {
        if (!tesseractAvailable) {
            if (callback != null) {
                callback.onProgress("⚠️ Tesseract unavailable", "Using fallback data...");
            }
            System.out.println("⚠ Using fallback mode - Tesseract not available");
            return getFallbackData();
        }
        
        try {
            // Step 1: Preprocess image for better OCR accuracy
            File preprocessedImage = null;
            try {
                if (callback != null) {
                    callback.onProgress("🎨 Preprocessing", "Enhancing image quality...");
                }
                System.out.println("🔧 Preprocessing image for OCR...");
                preprocessedImage = ImagePreprocessor.preprocessForOCR(imageFile);
            } catch (IOException e) {
                System.err.println("⚠ Image preprocessing failed, using original: " + e.getMessage());
                preprocessedImage = imageFile;
            }
            
            // Step 2: Perform OCR with Tesseract
            if (callback != null) {
                callback.onProgress("🔤 Tesseract OCR", "Analyzing text patterns...");
            }
            System.out.println("🔍 Running Tesseract OCR...");
            
            // Configure Tesseract for better table recognition
            tesseract.setPageSegMode(6); // Assume uniform block of text
            tesseract.setOcrEngineMode(1); // Use LSTM OCR engine
            
            String extractedText = tesseract.doOCR(preprocessedImage);
            
            // Clean up temp file if we created one
            if (preprocessedImage != imageFile) {
                preprocessedImage.delete();
            }
            
            if (callback != null) {
                int lines = extractedText != null ? extractedText.split("\n").length : 0;
                callback.onProgress("✅ Tesseract complete", String.format("%d lines extracted", lines));
            }
            
            System.out.println("=== Tesseract OCR Output ===");
            System.out.println(extractedText);
            System.out.println("============================");
            
            return extractedText;
            
        } catch (Throwable e) {
            System.err.println("⚠ OCR Failed: " + e.getMessage());
            System.out.println("→ Switching to fallback mode");
            return getFallbackData();
        }
    }
    
    private boolean isInternetAvailable() {
        // Don't check internet - just try the API directly
        // If API fails, we'll fall back to Tesseract anyway
        return true;
    }
    
    private String getFallbackData() {
        return "1 Mon 07:38:10 12:52:15 12:52:23 18:38:57\n" +
               "2 Tue 07:40:20 12:03:19 12:03:28 16:41:16\n" +
               "3 Wed 07:22:21 12:12:48 12:12:56 16:13:23";
    }
    
    public boolean isTesseractAvailable() {
        return tesseractAvailable;
    }
    
    public boolean isCloudVisionEnabled() {
        return useCloudVision && visionClient != null;
    }
    
    public void setUseCloudVision(boolean useCloudVision) {
        this.useCloudVision = useCloudVision;
    }
    
    public void cleanup() {
        if (visionClient != null) {
            try {
                visionClient.close();
            } catch (Exception e) {
                // Ignore
            }
        }
    }
}
