package com.example.medimate.viewmodel;

import android.app.Application;
import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;

import com.example.medimate.data.entities.HistoryEntity;
import com.example.medimate.data.entities.MedicineEntity;
import com.example.medimate.data.entities.ProfileEntity;
import com.example.medimate.data.repository.MedicineRepository;
import java.util.List;

public class MedicineViewModel extends AndroidViewModel {

    private final MedicineRepository repository;
    private final LiveData<List<MedicineEntity>> allMedicines;
    private final LiveData<List<MedicineEntity>> lowStockMedicines;
    private final LiveData<ProfileEntity> profile;

    public MedicineViewModel(@NonNull Application application) {
        super(application);
        repository = new MedicineRepository(application);
        allMedicines = repository.getAllMedicines();
        lowStockMedicines = repository.getLowStockMedicines();
        profile = repository.getProfile();
    }

    // Medicine Operations
    public void insert(MedicineEntity medicine, MedicineRepository.OnMedicineInsertedListener listener) {
        repository.insertMedicine(medicine, listener);
    }

    public void update(MedicineEntity medicine) {
        repository.updateMedicine(medicine);
    }

    public void delete(MedicineEntity medicine) {
        repository.deleteMedicine(medicine);
    }

    public void decrementStock(int medicineId) {
        repository.decrementStock(medicineId);
    }

    public LiveData<MedicineEntity> getMedicineById(int medicineId) {
        return repository.getMedicineById(medicineId);
    }

    public LiveData<List<MedicineEntity>> getAllMedicines() {
        return allMedicines;
    }

    public LiveData<List<MedicineEntity>> getLowStockMedicines() {
        return lowStockMedicines;
    }

    // History Operations
    public void insertHistory(HistoryEntity history) {
        repository.insertHistory(history);
    }

    public LiveData<List<HistoryEntity>> getHistoryForMedicine(int medicineId) {
        return repository.getHistoryForMedicine(medicineId);
    }

    public LiveData<List<HistoryEntity>> getHistoryForDateRange(long startTime, long endTime) {
        return repository.getHistoryForDateRange(startTime, endTime);
    }

    // Profile Operations
    public void insertProfile(ProfileEntity profileEntity) {
        repository.insertProfile(profileEntity);
    }

    public void updateProfile(ProfileEntity profileEntity) {
        repository.updateProfile(profileEntity);
    }

    public LiveData<ProfileEntity> getProfile() {
        return profile;
    }

    public MedicineRepository getRepository() {
        return repository;
    }
}