package com.textscanner.app.utils;

import android.graphics.Bitmap;

import com.google.mlkit.vision.common.InputImage;
import com.google.mlkit.vision.text.TextRecognition;
import com.google.mlkit.vision.text.TextRecognizer;
import com.google.mlkit.vision.text.latin.TextRecognizerOptions;

public class OCRHelper {

    private final TextRecognizer recognizer;

    public OCRHelper() {
        recognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS);
    }

    /**
     * Extract text from a Bitmap using ML Kit
     */
    public void extractText(Bitmap bitmap, OCRCallback callback) {
        if (bitmap == null) {
            if (callback != null) callback.onFailure("Invalid image");
            return;
        }

        InputImage image = InputImage.fromBitmap(bitmap, 0);

        recognizer.process(image)
                .addOnSuccessListener(visionText -> {
                    String extractedText = visionText.getText();
                    if (callback != null) {
                        if (extractedText.isEmpty()) {
                            callback.onSuccess("No text detected in the image.");
                        } else {
                            callback.onSuccess(extractedText);
                        }
                    }
                })
                .addOnFailureListener(e -> {
                    if (callback != null) callback.onFailure("OCR failed: " + e.getMessage());
                });
    }

    /**
     * Close the recognizer when no longer needed
     */
    public void close() {
        recognizer.close();
    }

    public interface OCRCallback {
        void onSuccess(String extractedText);
        void onFailure(String error);
    }
}
