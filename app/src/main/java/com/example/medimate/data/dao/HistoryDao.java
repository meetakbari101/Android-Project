package com.example.medimate.data.dao;

import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.Query;

import com.example.medimate.data.entities.HistoryEntity;

import java.util.List;

@Dao
public interface HistoryDao {

    @Insert
    long insert(HistoryEntity history);

    @Query("SELECT * FROM history WHERE medId = :medicineId ORDER BY takenTime DESC")
    LiveData<List<HistoryEntity>> getHistoryForMedicine(int medicineId);

    @Query("SELECT * FROM history WHERE takenTime >= :startTime AND takenTime <= :endTime ORDER BY takenTime DESC")
    LiveData<List<HistoryEntity>> getHistoryForDateRange(long startTime, long endTime);

    @Query("SELECT * FROM history WHERE takenTime >= :startTime AND takenTime <= :endTime ORDER BY takenTime DESC")
    List<HistoryEntity> getHistoryForDateRangeSync(long startTime, long endTime);

    @Query("SELECT * FROM history WHERE status = :status ORDER BY takenTime DESC")
    LiveData<List<HistoryEntity>> getHistoryByStatus(String status);

    @Query("SELECT COUNT(*) FROM history WHERE status = 'Taken' AND takenTime >= :startTime AND takenTime <= :endTime")
    int getTakenCountForDate(long startTime, long endTime);

    @Query("SELECT COUNT(*) FROM history WHERE takenTime >= :startTime AND takenTime <= :endTime")
    int getTotalCountForDate(long startTime, long endTime);

    @Query("SELECT * FROM history ORDER BY takenTime DESC LIMIT 50")
    LiveData<List<HistoryEntity>> getRecentHistory();

    @Query("DELETE FROM history WHERE takenTime < :timestamp")
    void deleteOldHistory(long timestamp);

    @Query("DELETE FROM history")
    void deleteAll();
}