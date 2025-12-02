package com.truesight.core;

/**
 * Callback interface for OCR progress updates
 */
public interface OCRProgressCallback {
    /**
     * Called when OCR progress updates
     * @param stage The current processing stage
     * @param detail Additional detail about the stage
     */
    void onProgress(String stage, String detail);
}
