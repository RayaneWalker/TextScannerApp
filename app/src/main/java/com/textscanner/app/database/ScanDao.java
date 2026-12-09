package com.textscanner.app.database;

import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Delete;
import androidx.room.Insert;
import androidx.room.Query;
import androidx.room.Update;

import java.util.List;

@Dao
public interface ScanDao {

    @Insert
    long insert(ScanEntity scan);

    @Update
    void update(ScanEntity scan);

    @Delete
    void delete(ScanEntity scan);

    @Query("SELECT * FROM scan_history ORDER BY timestamp DESC")
    LiveData<List<ScanEntity>> getAllScans();

    @Query("SELECT * FROM scan_history ORDER BY timestamp DESC")
    List<ScanEntity> getAllScansSync();

    @Query("SELECT * FROM scan_history WHERE id = :id")
    ScanEntity getScanById(int id);

    @Query("DELETE FROM scan_history WHERE id = :id")
    void deleteById(int id);

    @Query("DELETE FROM scan_history")
    void deleteAll();

    @Query("SELECT * FROM scan_history WHERE extractedText LIKE '%' || :query || '%' ORDER BY timestamp DESC")
    List<ScanEntity> searchScans(String query);
}
