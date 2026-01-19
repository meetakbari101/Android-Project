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
    private final ExecutorService executorService;

    private final LiveData<List<MedicineEntity>> allMedicines;
    private final LiveData<List<MedicineEntity>> lowStockMedicines;
    private final LiveData<ProfileEntity> profile;

    public MedicineRepository(Application application) {
        AppDatabase database = AppDatabase.getInstance(application);
        medicineDao = database.medicineDao();
        historyDao = database.historyDao();
        profileDao = database.profileDao();
        executorService = Executors.newFixedThreadPool(4);

        allMedicines = medicineDao.getAllActiveMedicines();
        lowStockMedicines = medicineDao.getLowStockMedicines();
        profile = profileDao.getProfile();
    }

    // Medicine Operations
    public void insertMedicine(MedicineEntity medicine, OnMedicineInsertedListener listener) {
        executorService.execute(() -> {
            long id = medicineDao.insert(medicine);
            if (listener != null) {
                listener.onInserted((int) id);
            }
        });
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

    public MedicineEntity getMedicineByIdSync(int medicineId) {
        return medicineDao.getMedicineByIdSync(medicineId);
    }

    public LiveData<MedicineEntity> getMedicineById(int medicineId) {
        return medicineDao.getMedicineById(medicineId);
    }

    public LiveData<List<MedicineEntity>> getAllMedicines() {
        return allMedicines;
    }

    public LiveData<List<MedicineEntity>> getLowStockMedicines() {
        return lowStockMedicines;
    }

    public List<MedicineEntity> getAllMedicinesSync() {
        return medicineDao.getAllActiveMedicinesSync();
    }

    public List<MedicineEntity> getLowStockMedicinesSync() {
        return medicineDao.getLowStockMedicinesSync();
    }

    // History Operations
    public void insertHistory(HistoryEntity history) {
        executorService.execute(() -> historyDao.insert(history));
    }

    public LiveData<List<HistoryEntity>> getHistoryForMedicine(int medicineId) {
        return historyDao.getHistoryForMedicine(medicineId);
    }

    public LiveData<List<HistoryEntity>> getHistoryForDateRange(long startTime, long endTime) {
        return historyDao.getHistoryForDateRange(startTime, endTime);
    }

    public List<HistoryEntity> getHistoryForDateRangeSync(long startTime, long endTime) {
        return historyDao.getHistoryForDateRangeSync(startTime, endTime);
    }

    public int getTakenCountForDate(long startTime, long endTime) {
        return historyDao.getTakenCountForDate(startTime, endTime);
    }

    public int getTotalCountForDate(long startTime, long endTime) {
        return historyDao.getTotalCountForDate(startTime, endTime);
    }

    // Profile Operations
    public void insertProfile(ProfileEntity profileEntity) {
        executorService.execute(() -> profileDao.insert(profileEntity));
    }

    public void updateProfile(ProfileEntity profileEntity) {
        executorService.execute(() -> profileDao.update(profileEntity));
    }

    public LiveData<ProfileEntity> getProfile() {
        return profile;
    }

    public ProfileEntity getProfileSync() {
        return profileDao.getProfileSync();
    }

    public String getEmergencyContactSync() {
        return profileDao.getEmergencyContactSync();
    }

    // Callback Interface
    public interface OnMedicineInsertedListener {
        void onInserted(int medicineId);
    }
}