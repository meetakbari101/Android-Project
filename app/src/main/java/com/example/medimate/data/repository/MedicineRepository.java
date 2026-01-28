package com.example.medimate.data.repository;

import android.app.Application;
import androidx.lifecycle.LiveData;
import com.example.medimate.data.dao.HistoryDao;
import com.example.medimate.data.dao.MedicineDao;
import com.example.medimate.data.dao.ProfileDao;
import com.example.medimate.data.database.AppDatabase;
import com.example.medimate.data.entities.HistoryEntity;
import com.example.medimate.data.entities.MedicineEntity;
import com.example.medimate.data.entities.ProfileEntity;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class MedicineRepository {

    private final MedicineDao medicineDao;
    private final HistoryDao historyDao;
    private final ProfileDao profileDao;
    private final ExecutorService executorService = Executors.newSingleThreadExecutor();

    public MedicineRepository(Application application) {
        AppDatabase database = AppDatabase.getInstance(application);
        this.medicineDao = database.medicineDao();
        this.historyDao = database.historyDao();
        this.profileDao = database.profileDao();
    }

    // --- Medicine Methods ---
    public void insertMedicine(MedicineEntity medicine, OnInsertListener listener) {
        executorService.execute(() -> {
            long id = medicineDao.insert(medicine);
            listener.onInsert(id);
        });
    }

    public long insertMedicineSync(MedicineEntity medicine) {
        return medicineDao.insert(medicine);
    }

    public void updateMedicine(MedicineEntity medicine) {
        executorService.execute(() -> medicineDao.update(medicine));
    }

    public void deleteMedicine(MedicineEntity medicine) {
        executorService.execute(() -> medicineDao.delete(medicine));
    }

    public void decrementStock(int medicineId) {
        executorService.execute(() -> medicineDao.decrementStock(medicineId));
    }

    public LiveData<MedicineEntity> getMedicineById(int medicineId) {
        return medicineDao.getMedicineById(medicineId);
    }

    public MedicineEntity getMedicineByIdSync(int medicineId) {
        return medicineDao.getMedicineByIdSync(medicineId);
    }

    public LiveData<List<MedicineEntity>> getAllMedicines() {
        return medicineDao.getAllMedicines();
    }

    public LiveData<List<MedicineEntity>> getAllActiveMedicines() {
        return medicineDao.getAllActiveMedicines();
    }

    public List<MedicineEntity> getAllActiveMedicinesSync() {
        return medicineDao.getAllActiveMedicinesSync();
    }

    public LiveData<List<MedicineEntity>> getLowStockMedicines() {
        return medicineDao.getLowStockMedicines();
    }

    public List<MedicineEntity> getLowStockMedicinesSync() {
        return medicineDao.getLowStockMedicinesSync();
    }

    // --- NEW METHODS FOR ALARM SYSTEM ---

    public void markAsTaken(int medicineId) {
        executorService.execute(() -> {
            long timestamp = System.currentTimeMillis();
            medicineDao.markAsTaken(medicineId); // CHANGED: Removed timestamp parameter

            // Also add to history
            MedicineEntity medicine = medicineDao.getMedicineByIdSync(medicineId);
            if (medicine != null) {
                HistoryEntity history = new HistoryEntity();
                history.setMedId(medicineId); // Changed to setMedId
                history.setTakenTime(timestamp); // Changed to setTakenTime
                history.setStatus("Taken"); // Changed to setStatus
                historyDao.insert(history);
            }
        });
    }

    public void markAsSkipped(int medicineId) {
        executorService.execute(() -> {
            medicineDao.markAsSkipped(medicineId);

            // Also add to history
            MedicineEntity medicine = medicineDao.getMedicineByIdSync(medicineId);
            if (medicine != null) {
                HistoryEntity history = new HistoryEntity();
                history.setMedId(medicineId); // Changed to setMedId
                history.setTakenTime(System.currentTimeMillis()); // Changed to setTakenTime
                history.setStatus("Skipped"); // Changed to setStatus
                historyDao.insert(history);
            }
        });
    }

    public boolean isMedicineAlreadyTakenOrSkipped(int medicineId) {
        MedicineEntity medicine = medicineDao.getMedicineByIdSync(medicineId);
        if (medicine == null) return true;

        return medicine.getTakenToday() == 1 || medicine.getSkipped() == 1; // CHANGED: isSkipped() to getSkipped()
    }

    public void resetMedicineStatus(int medicineId) {
        executorService.execute(() -> medicineDao.resetMedicineStatus(medicineId));
    }

    public void resetAllDailyStatus() {
        executorService.execute(() -> medicineDao.resetAllDailyStatus());
    }

    // --- History Methods ---
    public void insertHistory(HistoryEntity history) {
        executorService.execute(() -> historyDao.insert(history));
    }

    public LiveData<List<HistoryEntity>> getHistoryForMedicine(int medicineId) {
        return historyDao.getHistoryForMedicine(medicineId);
    }

    public LiveData<List<HistoryEntity>> getHistoryForDateRange(long startTime, long endTime) {
        return historyDao.getHistoryForDateRange(startTime, endTime);
    }

    // --- Profile Methods ---
    public void insertProfile(ProfileEntity profileEntity) {
        executorService.execute(() -> profileDao.insert(profileEntity));
    }

    public void updateProfile(ProfileEntity profileEntity) {
        executorService.execute(() -> profileDao.update(profileEntity));
    }

    public LiveData<ProfileEntity> getProfile() {
        return profileDao.getProfile();
    }

    // --- Interface ---
    public interface OnInsertListener {
        void onInsert(long id);
    }
}