package com.example.medimate.data.dao;

import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Delete;
import androidx.room.Insert;
import androidx.room.Query;
import androidx.room.Update;
import com.example.medimate.data.entities.MedicineEntity;
import java.util.List;

@Dao
public interface MedicineDao {

    // --- Insert / Update / Delete ---
    @Insert
    long insert(MedicineEntity medicine);

    @Update
    void update(MedicineEntity medicine);

    @Delete
    void delete(MedicineEntity medicine);

    @Query("DELETE FROM medicines")
    void deleteAll();

    // --- LiveData Methods (For UI/ViewModels) ---
    @Query("SELECT * FROM medicines WHERE id = :medicineId")
    LiveData<MedicineEntity> getMedicineById(int medicineId);

    @Query("SELECT * FROM medicines ORDER BY name ASC")
    LiveData<List<MedicineEntity>> getAllMedicines();

    @Query("SELECT * FROM medicines WHERE isActive = 1 ORDER BY name ASC")
    LiveData<List<MedicineEntity>> getAllActiveMedicines();

    @Query("SELECT * FROM medicines WHERE currentStock <= lowStockThreshold AND isActive = 1")
    LiveData<List<MedicineEntity>> getLowStockMedicines();

    @Query("SELECT COUNT(*) FROM medicines WHERE isActive = 1")
    LiveData<Integer> getActiveMedicineCount();

    // --- Sync Methods (For Background Services: Alarms & Receivers) ---
    // These are critical for the Alarm system because BroadcastReceivers cannot observe LiveData.

    @Query("SELECT * FROM medicines WHERE id = :medicineId")
    MedicineEntity getMedicineByIdSync(int medicineId);

    @Query("SELECT * FROM medicines WHERE isActive = 1 ORDER BY name ASC")
    List<MedicineEntity> getAllActiveMedicinesSync();

    @Query("SELECT * FROM medicines WHERE currentStock <= lowStockThreshold AND isActive = 1")
    List<MedicineEntity> getLowStockMedicinesSync();

    // --- Stock & Status Updates ---

    @Query("UPDATE medicines SET currentStock = currentStock - 1 WHERE id = :medicineId")
    void decrementStock(int medicineId);

    @Query("UPDATE medicines SET currentStock = :newStock WHERE id = :medicineId")
    void updateStock(int medicineId, int newStock);

    @Query("UPDATE medicines SET isActive = 0 WHERE id = :medicineId")
    void deactivateMedicine(int medicineId);

    // --- NEW METHODS FOR ALARM SYSTEM ---

    @Query("UPDATE medicines SET takenToday = 1 WHERE id = :medicineId")
    void markAsTaken(int medicineId);

    @Query("UPDATE medicines SET skipped = 1, takenToday = 0 WHERE id = :medicineId")
    void markAsSkipped(int medicineId);

    @Query("UPDATE medicines SET takenToday = 0, skipped = 0 WHERE id = :medicineId")
    void resetMedicineStatus(int medicineId);

    @Query("SELECT takenToday FROM medicines WHERE id = :medicineId")
    int isMedicineTakenToday(int medicineId);

    @Query("SELECT skipped FROM medicines WHERE id = :medicineId")
    int isMedicineSkipped(int medicineId);

    @Query("UPDATE medicines SET takenToday = 0, skipped = 0")
    void resetAllDailyStatus();
}