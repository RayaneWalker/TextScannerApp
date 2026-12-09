package com.textscanner.app.database;

import android.content.Context;

import androidx.lifecycle.LiveData;

import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class ScanRepository {

    private final ScanDao scanDao;
    private final ExecutorService executor;
    private final LiveData<List<ScanEntity>> allScans;

    public ScanRepository(Context context) {
        ScanDatabase db = ScanDatabase.getInstance(context);
        scanDao = db.scanDao();
        executor = Executors.newSingleThreadExecutor();
        allScans = scanDao.getAllScans();
    }

    public LiveData<List<ScanEntity>> getAllScans() {
        return allScans;
    }

    public void insert(ScanEntity scan, InsertCallback callback) {
        executor.execute(() -> {
            long id = scanDao.insert(scan);
            if (callback != null) callback.onInserted((int) id);
        });
    }

    public void delete(ScanEntity scan) {
        executor.execute(() -> scanDao.delete(scan));
    }

    public void deleteById(int id) {
        executor.execute(() -> scanDao.deleteById(id));
    }

    public void deleteAll() {
        executor.execute(scanDao::deleteAll);
    }

    public void searchScans(String query, SearchCallback callback) {
        executor.execute(() -> {
            List<ScanEntity> results = scanDao.searchScans(query);
            if (callback != null) callback.onResults(results);
        });
    }

    public void getScanById(int id, GetScanCallback callback) {
        executor.execute(() -> {
            ScanEntity scan = scanDao.getScanById(id);
            if (callback != null) callback.onResult(scan);
        });
    }

    public interface InsertCallback {
        void onInserted(int id);
    }

    public interface SearchCallback {
        void onResults(List<ScanEntity> results);
    }

    public interface GetScanCallback {
        void onResult(ScanEntity scan);
    }
}
