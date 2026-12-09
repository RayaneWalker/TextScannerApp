package com.textscanner.app.database;

import androidx.room.Entity;
import androidx.room.PrimaryKey;

@Entity(tableName = "scan_history")
public class ScanEntity {

    @PrimaryKey(autoGenerate = true)
    private int id;

    private String imagePath;
    private String extractedText;
    private long timestamp;
    private boolean isScanMode;

    public ScanEntity(String imagePath, String extractedText, long timestamp, boolean isScanMode) {
        this.imagePath = imagePath;
        this.extractedText = extractedText;
        this.timestamp = timestamp;
        this.isScanMode = isScanMode;
    }

    // Getters
    public int getId() { return id; }
    public String getImagePath() { return imagePath; }
    public String getExtractedText() { return extractedText; }
    public long getTimestamp() { return timestamp; }
    public boolean isScanMode() { return isScanMode; }

    // Setters
    public void setId(int id) { this.id = id; }
    public void setImagePath(String imagePath) { this.imagePath = imagePath; }
    public void setExtractedText(String extractedText) { this.extractedText = extractedText; }
    public void setTimestamp(long timestamp) { this.timestamp = timestamp; }
    public void setScanMode(boolean scanMode) { isScanMode = scanMode; }
}
