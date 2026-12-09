package com.textscanner.app.activities;

import android.Manifest;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.MediaStore;
import android.util.Log;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;
import androidx.core.content.FileProvider;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.textscanner.app.R;
import com.textscanner.app.adapters.HistoryAdapter;
import com.textscanner.app.database.ScanEntity;
import com.textscanner.app.database.ScanRepository;
import com.textscanner.app.databinding.ActivityMainBinding;
import com.textscanner.app.utils.ImageUtils;
import com.textscanner.app.utils.OCRHelper;

import java.io.File;
import java.io.IOException;

public class MainActivity extends AppCompatActivity {

    private static final String TAG = "MainActivity";
    private static final int PERMISSION_REQUEST_CODE = 100;

    private ActivityMainBinding binding;
    private ScanRepository repository;
    private HistoryAdapter historyAdapter;
    private OCRHelper ocrHelper;

    private Uri photoUri;
    private String currentPhotoPath;
    private Bitmap capturedBitmap;
    private boolean isScanModeEnabled = false;
    private boolean isProcessing = false;

    // Camera launcher
    private final ActivityResultLauncher<Intent> cameraLauncher =
            registerForActivityResult(new ActivityResultContracts.StartActivityForResult(), result -> {
                if (result.getResultCode() == RESULT_OK) {
                    processCapture();
                } else {
                    showMessage("Camera cancelled");
                }
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityMainBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        setSupportActionBar(binding.toolbar);

        repository = new ScanRepository(this);
        ocrHelper = new OCRHelper();

        setupUI();
        setupRecyclerView();
        observeHistory();
    }

    private void setupUI() {
        // Camera Button
        binding.btnOpenCamera.setOnClickListener(v -> {
            if (checkPermissions()) {
                openCamera();
            } else {
                requestPermissions();
            }
        });

        // Scan Mode Toggle
        binding.btnScanMode.setOnClickListener(v -> toggleScanMode());

        // Extract Text Button
        binding.btnExtract.setOnClickListener(v -> {
            if (capturedBitmap != null) {
                performOCR();
            } else {
                showMessage("Please capture an image first");
            }
        });

        // Copy Text Button
        binding.btnCopyText.setOnClickListener(v -> copyTextToClipboard());

        // Clear Button
        binding.btnClear.setOnClickListener(v -> clearAll());

        // History Button
        binding.btnViewHistory.setOnClickListener(v -> {
            startActivity(new Intent(this, HistoryActivity.class));
        });

        // Save to History Button
        binding.btnSaveToHistory.setOnClickListener(v -> saveToHistory());

        updateScanModeUI();
        updateActionButtons();
    }

    private void setupRecyclerView() {
        historyAdapter = new HistoryAdapter(this, scan -> {
            // Open detail view on item click
            Intent intent = new Intent(this, DetailActivity.class);
            intent.putExtra(DetailActivity.EXTRA_SCAN_ID, scan.getId());
            startActivity(intent);
        });

        binding.rvRecentScans.setLayoutManager(new LinearLayoutManager(this,
                LinearLayoutManager.HORIZONTAL, false));
        binding.rvRecentScans.setAdapter(historyAdapter);
    }

    private void observeHistory() {
        repository.getAllScans().observe(this, scans -> {
            if (scans != null && !scans.isEmpty()) {
                // Show only last 5 recent scans in horizontal list
                int end = Math.min(scans.size(), 5);
                historyAdapter.submitList(scans.subList(0, end));
                binding.tvNoHistory.setVisibility(View.GONE);
                binding.rvRecentScans.setVisibility(View.VISIBLE);
            } else {
                binding.tvNoHistory.setVisibility(View.VISIBLE);
                binding.rvRecentScans.setVisibility(View.GONE);
            }
        });
    }

    private void toggleScanMode() {
        isScanModeEnabled = !isScanModeEnabled;
        updateScanModeUI();

        if (capturedBitmap != null) {
            applyCurrentMode();
        }

        showMessage(isScanModeEnabled ? "Scan mode ON" : "Scan mode OFF");
    }

    private void updateScanModeUI() {
        if (isScanModeEnabled) {
            binding.btnScanMode.setBackgroundTintList(
                    ContextCompat.getColorStateList(this, R.color.primary_blue));
            binding.btnScanMode.setText(R.string.scan_mode_on);
            binding.btnScanMode.setIconResource(R.drawable.ic_scan_mode_on);
        } else {
            binding.btnScanMode.setBackgroundTintList(
                    ContextCompat.getColorStateList(this, R.color.button_secondary));
            binding.btnScanMode.setText(R.string.scan_mode_off);
            binding.btnScanMode.setIconResource(R.drawable.ic_scan_mode_off);
        }
    }

    private void openCamera() {
        Intent takePictureIntent = new Intent(MediaStore.ACTION_IMAGE_CAPTURE);
        if (takePictureIntent.resolveActivity(getPackageManager()) != null) {
            File photoFile = null;
            try {
                photoFile = ImageUtils.createImageFile(this);
                currentPhotoPath = photoFile.getAbsolutePath();
            } catch (IOException ex) {
                Log.e(TAG, "Error creating image file", ex);
                showMessage("Error preparing camera");
                return;
            }

            if (photoFile != null) {
                photoUri = FileProvider.getUriForFile(this,
                        getApplicationContext().getPackageName() + ".fileprovider",
                        photoFile);
                takePictureIntent.putExtra(MediaStore.EXTRA_OUTPUT, photoUri);
                cameraLauncher.launch(takePictureIntent);
            }
        } else {
            showMessage("No camera app found");
        }
    }

    private void processCapture() {
        if (currentPhotoPath == null) return;

        binding.progressBar.setVisibility(View.VISIBLE);
        binding.tvStatus.setText(R.string.loading_image);

        new Thread(() -> {
            // Load bitmap from file path
            capturedBitmap = ImageUtils.loadBitmapFromPath(currentPhotoPath, 1920, 1080);

            runOnUiThread(() -> {
                if (capturedBitmap != null) {
                    applyCurrentMode();
                    binding.progressBar.setVisibility(View.GONE);
                    binding.tvStatus.setText(R.string.image_ready);
                    binding.tvExtractedText.setText("");
                    updateActionButtons();
                    // Automatically perform OCR
                    performOCR();
                } else {
                    binding.progressBar.setVisibility(View.GONE);
                    showMessage("Failed to load image");
                }
            });
        }).start();
    }

    private void applyCurrentMode() {
        if (capturedBitmap == null) return;

        new Thread(() -> {
            Bitmap displayBitmap;
            if (isScanModeEnabled) {
                displayBitmap = ImageUtils.applyScanEffect(capturedBitmap);
            } else {
                displayBitmap = capturedBitmap;
            }
            final Bitmap finalBitmap = displayBitmap;
            runOnUiThread(() -> {
                binding.ivCaptured.setImageBitmap(finalBitmap);
                binding.ivCaptured.setVisibility(View.VISIBLE);
                binding.ivPlaceholder.setVisibility(View.GONE);
            });
        }).start();
    }

    private void performOCR() {
        if (capturedBitmap == null || isProcessing) return;

        isProcessing = true;
        binding.progressBar.setVisibility(View.VISIBLE);
        binding.tvStatus.setText(R.string.extracting_text);
        binding.btnExtract.setEnabled(false);

        Bitmap bitmapForOCR = isScanModeEnabled ?
                ImageUtils.applyScanEffect(capturedBitmap) : capturedBitmap;

        ocrHelper.extractText(bitmapForOCR, new OCRHelper.OCRCallback() {
            @Override
            public void onSuccess(String extractedText) {
                runOnUiThread(() -> {
                    isProcessing = false;
                    binding.progressBar.setVisibility(View.GONE);
                    binding.tvExtractedText.setText(extractedText);
                    binding.tvStatus.setText(R.string.extraction_complete);
                    binding.btnExtract.setEnabled(true);
                    binding.cardTextResult.setVisibility(View.VISIBLE);
                    updateActionButtons();
                });
            }

            @Override
            public void onFailure(String error) {
                runOnUiThread(() -> {
                    isProcessing = false;
                    binding.progressBar.setVisibility(View.GONE);
                    binding.tvStatus.setText(R.string.extraction_failed);
                    binding.btnExtract.setEnabled(true);
                    showMessage("OCR Error: " + error);
                });
            }
        });
    }

    private void saveToHistory() {
        if (capturedBitmap == null) {
            showMessage("No image to save");
            return;
        }

        String extractedText = binding.tvExtractedText.getText().toString().trim();

        binding.progressBar.setVisibility(View.VISIBLE);
        binding.tvStatus.setText(R.string.saving);

        new Thread(() -> {
            // Save the processed image
            Bitmap bitmapToSave = isScanModeEnabled ?
                    ImageUtils.applyScanEffect(capturedBitmap) : capturedBitmap;

            String savedPath = ImageUtils.saveBitmapToFile(this, bitmapToSave,
                    isScanModeEnabled ? "SCAN" : "PHOTO");

            if (savedPath != null) {
                ScanEntity scan = new ScanEntity(
                        savedPath,
                        extractedText.isEmpty() ? "No text extracted" : extractedText,
                        System.currentTimeMillis(),
                        isScanModeEnabled
                );

                repository.insert(scan, id -> {
                    runOnUiThread(() -> {
                        binding.progressBar.setVisibility(View.GONE);
                        binding.tvStatus.setText(R.string.saved_success);
                        showMessage("Saved to history!");
                    });
                });
            } else {
                runOnUiThread(() -> {
                    binding.progressBar.setVisibility(View.GONE);
                    showMessage("Failed to save image");
                });
            }
        }).start();
    }

    private void copyTextToClipboard() {
        String text = binding.tvExtractedText.getText().toString().trim();
        if (text.isEmpty()) {
            showMessage("No text to copy");
            return;
        }

        ClipboardManager clipboard = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
        ClipData clip = ClipData.newPlainText("Extracted Text", text);
        clipboard.setPrimaryClip(clip);
        showMessage("Text copied to clipboard");
    }

    private void clearAll() {
        capturedBitmap = null;
        currentPhotoPath = null;
        binding.ivCaptured.setImageBitmap(null);
        binding.ivCaptured.setVisibility(View.GONE);
        binding.ivPlaceholder.setVisibility(View.VISIBLE);
        binding.tvExtractedText.setText("");
        binding.cardTextResult.setVisibility(View.GONE);
        binding.tvStatus.setText(R.string.ready_to_scan);
        updateActionButtons();
    }

    private void updateActionButtons() {
        boolean hasImage = capturedBitmap != null;
        boolean hasText = !binding.tvExtractedText.getText().toString().isEmpty();

        binding.btnExtract.setEnabled(hasImage && !isProcessing);
        binding.btnCopyText.setEnabled(hasText);
        binding.btnSaveToHistory.setEnabled(hasImage);
        binding.btnClear.setEnabled(hasImage);
    }

    private boolean checkPermissions() {
        boolean cameraGranted = ContextCompat.checkSelfPermission(this,
                Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED;

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            return cameraGranted;
        } else {
            boolean storageGranted = ContextCompat.checkSelfPermission(this,
                    Manifest.permission.WRITE_EXTERNAL_STORAGE) == PackageManager.PERMISSION_GRANTED;
            return cameraGranted && storageGranted;
        }
    }

    private void requestPermissions() {
        String[] permissions;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            permissions = new String[]{Manifest.permission.CAMERA};
        } else {
            permissions = new String[]{
                    Manifest.permission.CAMERA,
                    Manifest.permission.WRITE_EXTERNAL_STORAGE
            };
        }
        ActivityCompat.requestPermissions(this, permissions, PERMISSION_REQUEST_CODE);
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == PERMISSION_REQUEST_CODE) {
            boolean allGranted = true;
            for (int result : grantResults) {
                if (result != PackageManager.PERMISSION_GRANTED) {
                    allGranted = false;
                    break;
                }
            }

            if (allGranted) {
                openCamera();
            } else {
                new AlertDialog.Builder(this)
                        .setTitle("Permissions Required")
                        .setMessage("Camera permission is required to capture images. Please grant it in Settings.")
                        .setPositiveButton("OK", null)
                        .show();
            }
        }
    }

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        getMenuInflater().inflate(R.menu.main_menu, menu);
        return true;
    }

    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        if (item.getItemId() == R.id.action_history) {
            startActivity(new Intent(this, HistoryActivity.class));
            return true;
        }
        return super.onOptionsItemSelected(item);
    }

    private void showMessage(String message) {
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        ocrHelper.close();
    }
}
