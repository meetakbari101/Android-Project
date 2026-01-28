package com.example.medimate.viewmodel;

import android.app.Application;
import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.Transformations;
import com.example.medimate.data.entities.HistoryEntity;
import com.example.medimate.data.entities.MedicineEntity;
import com.example.medimate.data.entities.ProfileEntity;
import com.example.medimate.data.repository.MedicineRepository;
import java.util.Calendar;
import java.util.List;
import java.util.concurrent.Executors;

public class MedicineViewModel extends AndroidViewModel {

    private final MedicineRepository repository;
    private final LiveData<List<MedicineEntity>> allMedicines;
    private final LiveData<List<MedicineEntity>> lowStockMedicines;
    private final LiveData<ProfileEntity> profile;

    // Save Status Observer
    private final MutableLiveData<MedicineEntity> saveSuccess = new MutableLiveData<>();

    // Date Logic
    private final MutableLiveData<Long> selectedDate = new MutableLiveData<>();
    private final LiveData<List<HistoryEntity>> historyForSelectedDate;

    public MedicineViewModel(@NonNull Application application) {
        super(application);
        repository = new MedicineRepository(application);
        allMedicines = repository.getAllMedicines();
        lowStockMedicines = repository.getLowStockMedicines();
        profile = repository.getProfile();

        Calendar calendar = Calendar.getInstance();
        calendar.set(Calendar.HOUR_OF_DAY, 0);
        calendar.set(Calendar.MINUTE, 0);
        calendar.set(Calendar.SECOND, 0);
        calendar.set(Calendar.MILLISECOND, 0);
        selectedDate.setValue(calendar.getTimeInMillis());

        historyForSelectedDate = Transformations.switchMap(selectedDate, date -> {
            long end = date + (24 * 60 * 60 * 1000) - 1;
            return repository.getHistoryForDateRange(date, end);
        });
    }

    // --- RESTORED METHOD to fix MainActivity error ---
    public MedicineRepository getRepository() {
        return repository;
    }
    // --------------------------------------------------

    // Safe Insert for Activity (for LiveData observer pattern)
    public void insert(MedicineEntity medicine) {
        repository.insertMedicine(medicine, id -> {
            medicine.setId((int) id);
            saveSuccess.postValue(medicine);
        });
    }

    // NEW: Synchronous insert that returns ID
    public long insertAndGetId(MedicineEntity medicine) {
        return repository.insertMedicineSync(medicine);
    }

    public LiveData<MedicineEntity> getSaveSuccess() { return saveSuccess; }
    public void resetSaveStatus() { saveSuccess.setValue(null); }

    public void update(MedicineEntity medicine) { repository.updateMedicine(medicine); }
    public void delete(MedicineEntity medicine) { repository.deleteMedicine(medicine); }
    public void decrementStock(int medicineId) { repository.decrementStock(medicineId); }

    public LiveData<MedicineEntity> getMedicineById(int medicineId) { return repository.getMedicineById(medicineId); }
    public LiveData<List<MedicineEntity>> getAllMedicines() { return allMedicines; }
    public LiveData<List<MedicineEntity>> getLowStockMedicines() { return lowStockMedicines; }

    public void insertHistory(HistoryEntity history) { repository.insertHistory(history); }
    public LiveData<List<HistoryEntity>> getHistoryForMedicine(int medicineId) { return repository.getHistoryForMedicine(medicineId); }

    public void setSelectedDate(long date) { selectedDate.setValue(date); }
    public LiveData<List<HistoryEntity>> getHistoryForSelectedDate() { return historyForSelectedDate; }
    public LiveData<List<HistoryEntity>> getHistoryForDateRange(long startTime, long endTime) { return repository.getHistoryForDateRange(startTime, endTime); }

    public void insertProfile(ProfileEntity profileEntity) { repository.insertProfile(profileEntity); }
    public void updateProfile(ProfileEntity profileEntity) { repository.updateProfile(profileEntity); }
    public LiveData<ProfileEntity> getProfile() { return profile; }

    // --- NEW METHODS FOR ALARM SYSTEM ---

    public void markAsTaken(int medicineId) {
        repository.markAsTaken(medicineId);
        repository.decrementStock(medicineId);
    }

    public void markAsSkipped(int medicineId) {
        repository.markAsSkipped(medicineId);
    }

    public boolean isMedicineAlreadyTakenOrSkipped(int medicineId) {
        return repository.isMedicineAlreadyTakenOrSkipped(medicineId);
    }

    public void resetMedicineStatus(int medicineId) {
        repository.resetMedicineStatus(medicineId);
    }

    public void resetAllDailyStatus() {
        repository.resetAllDailyStatus();
    }
}