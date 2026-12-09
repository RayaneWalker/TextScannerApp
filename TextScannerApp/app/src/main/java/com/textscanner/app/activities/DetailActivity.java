package com.textscanner.app.activities;

import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.os.Bundle;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import com.bumptech.glide.Glide;
import com.textscanner.app.R;
import com.textscanner.app.database.ScanEntity;
import com.textscanner.app.database.ScanRepository;
import com.textscanner.app.databinding.ActivityDetailBinding;
import com.textscanner.app.utils.ImageUtils;

import java.io.File;

public class DetailActivity extends AppCompatActivity {

    public static final String EXTRA_SCAN_ID = "extra_scan_id";

    private ActivityDetailBinding binding;
    private ScanRepository repository;
    private ScanEntity currentScan;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityDetailBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        setSupportActionBar(binding.toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
            getSupportActionBar().setTitle("Scan Details");
        }

        repository = new ScanRepository(this);

        int scanId = getIntent().getIntExtra(EXTRA_SCAN_ID, -1);
        if (scanId == -1) {
            Toast.makeText(this, "Error loading scan", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        loadScan(scanId);
        setupButtons();
    }

    private void loadScan(int scanId) {
        repository.getScanById(scanId, scan -> {
            runOnUiThread(() -> {
                if (scan != null) {
                    currentScan = scan;
                    displayScan(scan);
                } else {
                    Toast.makeText(this, "Scan not found", Toast.LENGTH_SHORT).show();
                    finish();
                }
            });
        });
    }

    private void displayScan(ScanEntity scan) {
        // Load image
        File imageFile = new File(scan.getImagePath());
        if (imageFile.exists()) {
            Glide.with(this)
                    .load(imageFile)
                    .into(binding.ivDetail);
        } else {
            binding.ivDetail.setImageResource(R.drawable.ic_image_placeholder);
        }

        // Display metadata
        binding.tvDateTime.setText(ImageUtils.formatTimestamp(scan.getTimestamp()));

        if (scan.isScanMode()) {
            binding.tvScanMode.setVisibility(View.VISIBLE);
        } else {
            binding.tvScanMode.setVisibility(View.GONE);
        }

        // Display extracted text
        String text = scan.getExtractedText();
        binding.tvExtractedText.setText(text);

        if (text == null || text.isEmpty() || text.equals("No text extracted")) {
            binding.tvNoText.setVisibility(View.VISIBLE);
            binding.tvExtractedText.setVisibility(View.GONE);
        } else {
            binding.tvNoText.setVisibility(View.GONE);
            binding.tvExtractedText.setVisibility(View.VISIBLE);
        }
    }

    private void setupButtons() {
        binding.btnCopyText.setOnClickListener(v -> {
            if (currentScan != null) {
                String text = currentScan.getExtractedText();
                if (text != null && !text.isEmpty()) {
                    ClipboardManager clipboard = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
                    ClipData clip = ClipData.newPlainText("Extracted Text", text);
                    clipboard.setPrimaryClip(clip);
                    Toast.makeText(this, "Text copied to clipboard", Toast.LENGTH_SHORT).show();
                } else {
                    Toast.makeText(this, "No text to copy", Toast.LENGTH_SHORT).show();
                }
            }
        });
    }

    private void showDeleteDialog() {
        new AlertDialog.Builder(this)
                .setTitle("Delete Scan")
                .setMessage("Delete this scan from history?")
                .setPositiveButton("Delete", (dialog, which) -> {
                    if (currentScan != null) {
                        repository.delete(currentScan);
                        Toast.makeText(this, "Scan deleted", Toast.LENGTH_SHORT).show();
                        finish();
                    }
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        getMenuInflater().inflate(R.menu.detail_menu, menu);
        return true;
    }

    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        if (item.getItemId() == android.R.id.home) {
            onBackPressed();
            return true;
        } else if (item.getItemId() == R.id.action_delete) {
            showDeleteDialog();
            return true;
        }
        return super.onOptionsItemSelected(item);
    }
}
