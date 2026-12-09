package com.textscanner.app.utils;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.ColorMatrix;
import android.graphics.ColorMatrixColorFilter;
import android.graphics.Paint;
import android.net.Uri;
import android.os.Build;
import android.os.Environment;
import android.util.Log;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public class ImageUtils {

    private static final String TAG = "ImageUtils";

    /**
     * Apply document scan effect to a bitmap.
     * Converts image to high-contrast grayscale with improved sharpness,
     * simulating a scanned document appearance.
     */
    public static Bitmap applyScanEffect(Bitmap original) {
        if (original == null) return null;

        int width = original.getWidth();
        int height = original.getHeight();

        // Step 1: Convert to grayscale
        Bitmap grayscale = toGrayscale(original);

        // Step 2: Apply adaptive threshold for document look
        Bitmap thresholded = applyAdaptiveThreshold(grayscale, width, height);

        // Step 3: Enhance contrast
        return enhanceContrast(thresholded, 1.8f, -30f);
    }

    /**
     * Convert bitmap to grayscale
     */
    public static Bitmap toGrayscale(Bitmap src) {
        Bitmap dest = Bitmap.createBitmap(src.getWidth(), src.getHeight(), Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(dest);
        Paint paint = new Paint();
        ColorMatrix colorMatrix = new ColorMatrix();
        colorMatrix.setSaturation(0);
        paint.setColorFilter(new ColorMatrixColorFilter(colorMatrix));
        canvas.drawBitmap(src, 0, 0, paint);
        return dest;
    }

    /**
     * Apply adaptive threshold - simulates scanned document effect
     * by creating high contrast black/white regions
     */
    private static Bitmap applyAdaptiveThreshold(Bitmap src, int width, int height) {
        int[] pixels = new int[width * height];
        src.getPixels(pixels, 0, width, 0, 0, width, height);

        int blockSize = 15;
        int C = 10; // constant subtracted from mean

        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                // Calculate local mean in block
                int sum = 0;
                int count = 0;
                int startX = Math.max(0, x - blockSize / 2);
                int endX = Math.min(width - 1, x + blockSize / 2);
                int startY = Math.max(0, y - blockSize / 2);
                int endY = Math.min(height - 1, y + blockSize / 2);

                // Use a sampling approach for performance
                for (int by = startY; by <= endY; by += 2) {
                    for (int bx = startX; bx <= endX; bx += 2) {
                        int pixel = pixels[by * width + bx];
                        sum += (pixel >> 16) & 0xFF; // Red channel (grayscale)
                        count++;
                    }
                }

                int mean = (count > 0) ? sum / count : 128;
                int pixelValue = (pixels[y * width + x] >> 16) & 0xFF;

                // Threshold
                if (pixelValue > mean - C) {
                    pixels[y * width + x] = 0xFFFFFFFF; // White
                } else {
                    pixels[y * width + x] = 0xFF000000; // Black
                }
            }
        }

        Bitmap result = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888);
        result.setPixels(pixels, 0, width, 0, 0, width, height);
        return result;
    }

    /**
     * Enhance image contrast using ColorMatrix
     */
    public static Bitmap enhanceContrast(Bitmap src, float contrast, float brightness) {
        Bitmap dest = Bitmap.createBitmap(src.getWidth(), src.getHeight(), Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(dest);
        Paint paint = new Paint();

        ColorMatrix cm = new ColorMatrix(new float[]{
                contrast, 0, 0, 0, brightness,
                0, contrast, 0, 0, brightness,
                0, 0, contrast, 0, brightness,
                0, 0, 0, 1, 0
        });

        paint.setColorFilter(new ColorMatrixColorFilter(cm));
        canvas.drawBitmap(src, 0, 0, paint);
        return dest;
    }

    /**
     * Create a unique image file in external storage
     */
    public static File createImageFile(Context context) throws IOException {
        String timeStamp = new SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault())
                .format(new Date());
        String imageFileName = "SCAN_" + timeStamp;
        File storageDir = context.getExternalFilesDir(Environment.DIRECTORY_PICTURES);
        return File.createTempFile(imageFileName, ".jpg", storageDir);
    }

    /**
     * Save a bitmap to a file path
     */
    public static String saveBitmapToFile(Context context, Bitmap bitmap, String prefix) {
        try {
            File storageDir = context.getExternalFilesDir(Environment.DIRECTORY_PICTURES);
            String timeStamp = new SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault())
                    .format(new Date());
            File file = new File(storageDir, prefix + "_" + timeStamp + ".jpg");

            FileOutputStream fos = new FileOutputStream(file);
            bitmap.compress(Bitmap.CompressFormat.JPEG, 95, fos);
            fos.flush();
            fos.close();
            return file.getAbsolutePath();
        } catch (IOException e) {
            Log.e(TAG, "Error saving bitmap: " + e.getMessage());
            return null;
        }
    }

    /**
     * Load bitmap from URI
     */
    public static Bitmap loadBitmapFromUri(Context context, Uri uri) {
        try {
            InputStream inputStream = context.getContentResolver().openInputStream(uri);
            Bitmap bitmap = BitmapFactory.decodeStream(inputStream);
            if (inputStream != null) inputStream.close();
            return bitmap;
        } catch (IOException e) {
            Log.e(TAG, "Error loading bitmap from URI: " + e.getMessage());
            return null;
        }
    }

    /**
     * Load bitmap from file path with downsampling for memory efficiency
     */
    public static Bitmap loadBitmapFromPath(String path, int maxWidth, int maxHeight) {
        BitmapFactory.Options options = new BitmapFactory.Options();
        options.inJustDecodeBounds = true;
        BitmapFactory.decodeFile(path, options);

        int sampleSize = 1;
        while (options.outWidth / (sampleSize * 2) >= maxWidth
                && options.outHeight / (sampleSize * 2) >= maxHeight) {
            sampleSize *= 2;
        }

        options.inJustDecodeBounds = false;
        options.inSampleSize = sampleSize;
        return BitmapFactory.decodeFile(path, options);
    }

    /**
     * Format timestamp to readable date string
     */
    public static String formatTimestamp(long timestamp) {
        SimpleDateFormat sdf = new SimpleDateFormat("MMM dd, yyyy  hh:mm a", Locale.getDefault());
        return sdf.format(new Date(timestamp));
    }
}
