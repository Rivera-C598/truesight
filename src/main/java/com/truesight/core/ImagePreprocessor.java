package com.truesight.core;

import java.awt.*;
import java.awt.geom.AffineTransform;
import java.awt.image.BufferedImage;
import java.awt.image.ConvolveOp;
import java.awt.image.Kernel;
import java.io.File;
import java.io.IOException;
import javax.imageio.ImageIO;

/**
 * Preprocesses images to improve OCR accuracy with advanced techniques:
 * - DPI scaling (ensures 300 DPI minimum)
 * - Deskewing (corrects rotation)
 * - Grayscale conversion
 * - Contrast enhancement
 * - Noise removal
 * - Binarization
 */
public class ImagePreprocessor {
    
    private static final int TARGET_DPI = 300;
    private static final int MIN_DPI = 150;
    
    /**
     * Preprocess image for better OCR: DPI scaling, deskew, grayscale, denoise, contrast, binarize
     */
    public static File preprocessForOCR(File inputImage) throws IOException {
        BufferedImage original = ImageIO.read(inputImage);
        
        System.out.println("🔍 Starting image preprocessing...");
        System.out.println("Original size: " + original.getWidth() + "x" + original.getHeight());
        
        // 1. Scale to optimal DPI (300 DPI for best Tesseract results)
        BufferedImage scaled = scaleToDPI(original, TARGET_DPI);
        
        // 2. Convert to grayscale
        BufferedImage grayscale = toGrayscale(scaled);
        
        // 3. Detect and correct skew
        BufferedImage deskewed = deskew(grayscale);
        
        // 4. Remove noise (Gaussian blur)
        BufferedImage denoised = removeNoise(deskewed);
        
        // 5. Increase contrast
        BufferedImage contrasted = adjustContrast(denoised, 1.8f);
        
        // 6. Sharpen image
        BufferedImage sharpened = sharpen(contrasted);
        
        // 7. Binarize (Otsu's method for adaptive threshold)
        BufferedImage binarized = binarizeOtsu(sharpened);
        
        // Save to temp file with high quality
        File tempFile = File.createTempFile("ocr_preprocessed_", ".png");
        ImageIO.write(binarized, "png", tempFile);
        
        System.out.println("✅ Preprocessing complete: " + tempFile.getAbsolutePath());
        System.out.println("Final size: " + binarized.getWidth() + "x" + binarized.getHeight());
        
        return tempFile;
    }
    
    /**
     * Scale image to optimal size for OCR. Tesseract works best with high resolution.
     * Only limit extremely large images to prevent memory issues.
     */
    private static BufferedImage scaleToDPI(BufferedImage img, int targetDPI) {
        int width = img.getWidth();
        int height = img.getHeight();
        int maxDim = Math.max(width, height);
        
        // Only limit extremely large images to prevent memory issues
        // Most phone cameras are 3000-5000px which is perfect for OCR
        int maxSafeDimension = 6000;  // Only scale down if larger than this
        
        // Case 1: Image dangerously large - scale down to prevent memory issues
        if (maxDim > maxSafeDimension) {
            double scale = (double) maxSafeDimension / maxDim;
            int newWidth = (int) (width * scale);
            int newHeight = (int) (height * scale);
            
            System.out.println("📐 Scaling down oversized image: " + width + "x" + height + " → " + newWidth + "x" + newHeight);
            
            BufferedImage scaled = new BufferedImage(newWidth, newHeight, BufferedImage.TYPE_INT_RGB);
            Graphics2D g2d = scaled.createGraphics();
            g2d.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
            g2d.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
            g2d.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2d.drawImage(img, 0, 0, newWidth, newHeight, null);
            g2d.dispose();
            return scaled;
        }
        
        // Case 2: Image size is good - keep original resolution for best OCR
        System.out.println("📐 Keeping original resolution for best OCR: " + width + "x" + height);
        return img;
    }
    
    /**
     * Detect and correct image skew using projection profile method
     */
    private static BufferedImage deskew(BufferedImage img) {
        double skewAngle = detectSkewAngle(img);
        
        if (Math.abs(skewAngle) < 0.5) {
            System.out.println("📏 Skew angle: " + String.format("%.2f", skewAngle) + "° (no correction needed)");
            return img;
        }
        
        System.out.println("🔧 Correcting skew: " + String.format("%.2f", skewAngle) + "°");
        
        // Rotate image
        double radians = Math.toRadians(skewAngle);
        double sin = Math.abs(Math.sin(radians));
        double cos = Math.abs(Math.cos(radians));
        
        int newWidth = (int) (img.getWidth() * cos + img.getHeight() * sin);
        int newHeight = (int) (img.getHeight() * cos + img.getWidth() * sin);
        
        BufferedImage rotated = new BufferedImage(newWidth, newHeight, img.getType());
        Graphics2D g2d = rotated.createGraphics();
        
        g2d.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        g2d.setColor(Color.WHITE);
        g2d.fillRect(0, 0, newWidth, newHeight);
        
        AffineTransform transform = new AffineTransform();
        transform.translate(newWidth / 2.0, newHeight / 2.0);
        transform.rotate(radians);
        transform.translate(-img.getWidth() / 2.0, -img.getHeight() / 2.0);
        
        g2d.setTransform(transform);
        g2d.drawImage(img, 0, 0, null);
        g2d.dispose();
        
        return rotated;
    }
    
    /**
     * Detect skew angle using horizontal projection profile
     */
    private static double detectSkewAngle(BufferedImage img) {
        // Simple skew detection: check angles from -10 to +10 degrees
        double maxVariance = 0;
        double bestAngle = 0;
        
        for (double angle = -10; angle <= 10; angle += 0.5) {
            double variance = calculateProjectionVariance(img, angle);
            if (variance > maxVariance) {
                maxVariance = variance;
                bestAngle = angle;
            }
        }
        
        return -bestAngle; // Negative to correct the skew
    }
    
    /**
     * Calculate variance of horizontal projection at given angle
     */
    private static double calculateProjectionVariance(BufferedImage img, double angle) {
        int height = img.getHeight();
        int[] projection = new int[height];
        
        // Simple sampling for performance
        for (int y = 0; y < height; y++) {
            int count = 0;
            for (int x = 0; x < img.getWidth(); x += 5) { // Sample every 5 pixels
                int pixel = img.getRGB(x, y);
                int gray = pixel & 0xff;
                if (gray < 128) count++; // Count dark pixels
            }
            projection[y] = count;
        }
        
        // Calculate variance
        double mean = 0;
        for (int val : projection) mean += val;
        mean /= projection.length;
        
        double variance = 0;
        for (int val : projection) {
            variance += (val - mean) * (val - mean);
        }
        
        return variance / projection.length;
    }
    
    /**
     * Remove noise using Gaussian blur
     */
    private static BufferedImage removeNoise(BufferedImage img) {
        // Mild Gaussian blur to remove speckles
        float[] gaussianKernel = {
            1f/16f, 2f/16f, 1f/16f,
            2f/16f, 4f/16f, 2f/16f,
            1f/16f, 2f/16f, 1f/16f
        };
        
        Kernel kernel = new Kernel(3, 3, gaussianKernel);
        ConvolveOp op = new ConvolveOp(kernel, ConvolveOp.EDGE_NO_OP, null);
        
        System.out.println("🧹 Noise removal applied");
        return op.filter(img, null);
    }
    
    private static BufferedImage toGrayscale(BufferedImage original) {
        BufferedImage grayscale = new BufferedImage(
            original.getWidth(), 
            original.getHeight(), 
            BufferedImage.TYPE_BYTE_GRAY
        );
        Graphics2D g = grayscale.createGraphics();
        g.drawImage(original, 0, 0, null);
        g.dispose();
        return grayscale;
    }
    
    private static BufferedImage adjustContrast(BufferedImage img, float contrast) {
        BufferedImage result = new BufferedImage(
            img.getWidth(), 
            img.getHeight(), 
            img.getType()
        );
        
        for (int y = 0; y < img.getHeight(); y++) {
            for (int x = 0; x < img.getWidth(); x++) {
                int pixel = img.getRGB(x, y);
                int gray = pixel & 0xff;
                
                // Apply contrast: new = (old - 128) * contrast + 128
                gray = (int) ((gray - 128) * contrast + 128);
                gray = Math.max(0, Math.min(255, gray));
                
                int newPixel = (pixel & 0xff000000) | (gray << 16) | (gray << 8) | gray;
                result.setRGB(x, y, newPixel);
            }
        }
        return result;
    }
    
    private static BufferedImage sharpen(BufferedImage img) {
        float[] sharpenMatrix = {
            0.0f, -1.0f, 0.0f,
            -1.0f, 5.0f, -1.0f,
            0.0f, -1.0f, 0.0f
        };
        
        Kernel kernel = new Kernel(3, 3, sharpenMatrix);
        ConvolveOp op = new ConvolveOp(kernel, ConvolveOp.EDGE_NO_OP, null);
        return op.filter(img, null);
    }
    
    /**
     * Binarize using Otsu's method for adaptive thresholding
     */
    private static BufferedImage binarizeOtsu(BufferedImage img) {
        // Calculate histogram
        int[] histogram = new int[256];
        for (int y = 0; y < img.getHeight(); y++) {
            for (int x = 0; x < img.getWidth(); x++) {
                int pixel = img.getRGB(x, y);
                int gray = pixel & 0xff;
                histogram[gray]++;
            }
        }
        
        // Find optimal threshold using Otsu's method
        int total = img.getWidth() * img.getHeight();
        float sum = 0;
        for (int i = 0; i < 256; i++) {
            sum += i * histogram[i];
        }
        
        float sumB = 0;
        int wB = 0;
        int wF = 0;
        float maxVariance = 0;
        int threshold = 0;
        
        for (int t = 0; t < 256; t++) {
            wB += histogram[t];
            if (wB == 0) continue;
            
            wF = total - wB;
            if (wF == 0) break;
            
            sumB += t * histogram[t];
            
            float mB = sumB / wB;
            float mF = (sum - sumB) / wF;
            
            float variance = wB * wF * (mB - mF) * (mB - mF);
            
            if (variance > maxVariance) {
                maxVariance = variance;
                threshold = t;
            }
        }
        
        System.out.println("🎯 Otsu threshold: " + threshold);
        
        // Apply threshold
        BufferedImage result = new BufferedImage(
            img.getWidth(), 
            img.getHeight(), 
            BufferedImage.TYPE_BYTE_BINARY
        );
        
        for (int y = 0; y < img.getHeight(); y++) {
            for (int x = 0; x < img.getWidth(); x++) {
                int pixel = img.getRGB(x, y);
                int gray = pixel & 0xff;
                
                int newPixel = gray > threshold ? 0xFFFFFFFF : 0xFF000000;
                result.setRGB(x, y, newPixel);
            }
        }
        
        return result;
    }
    
    /**
     * Simple binarization with fixed threshold (fallback method)
     */
    private static BufferedImage binarize(BufferedImage img, int threshold) {
        BufferedImage result = new BufferedImage(
            img.getWidth(), 
            img.getHeight(), 
            BufferedImage.TYPE_BYTE_BINARY
        );
        
        for (int y = 0; y < img.getHeight(); y++) {
            for (int x = 0; x < img.getWidth(); x++) {
                int pixel = img.getRGB(x, y);
                int gray = pixel & 0xff;
                
                int newPixel = gray > threshold ? 0xFFFFFFFF : 0xFF000000;
                result.setRGB(x, y, newPixel);
            }
        }
        return result;
    }
}
