package com.example.medimate.data.entities;

import androidx.room.Entity;
import androidx.room.Ignore; // Import this
import androidx.room.PrimaryKey;
import androidx.room.TypeConverters;
import com.example.medimate.data.converters.StringListConverter;
import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import java.lang.reflect.Type;
import java.util.ArrayList;
import java.util.List;

@Entity(tableName = "medicines")
@TypeConverters(StringListConverter.class)
public class MedicineEntity {

    @PrimaryKey(autoGenerate = true)
    private int id;

    private String name;
    private String dosage;
    private String unit;
    private String category;
    private String frequency;
    private String timeSlots;
    private int currentStock;
    private int lowStockThreshold;
    private String notes;
    private boolean isActive;
    private long createdAt;
    private int mainAlarmLeadTime;

    // --- NEW FIELDS FOR ALARM SYSTEM ---
    private int takenToday = 0; // 0 = not taken, 1 = taken
    private int skipped = 0;    // 0 = not skipped, 1 = skipped
    // ----------------------------------

    // --- NEW FIELD FOR UI ONLY ---
    @Ignore
    private boolean isTaken = false;

    public boolean isTaken() { return isTaken; }
    public void setTaken(boolean taken) { isTaken = taken; }
    // -----------------------------

    public MedicineEntity() {
        this.isActive = true;
        this.createdAt = System.currentTimeMillis();
        this.takenToday = 0;
        this.skipped = 0;
    }

    // Getters and Setters
    public int getId() { return id; }
    public void setId(int id) { this.id = id; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getDosage() { return dosage; }
    public void setDosage(String dosage) { this.dosage = dosage; }

    public String getUnit() { return unit; }
    public void setUnit(String unit) { this.unit = unit; }

    public String getCategory() { return category; }
    public void setCategory(String category) { this.category = category; }

    public String getFrequency() { return frequency; }
    public void setFrequency(String frequency) { this.frequency = frequency; }

    public String getTimeSlots() { return timeSlots; }
    public void setTimeSlots(String timeSlots) { this.timeSlots = timeSlots; }

    public int getCurrentStock() { return currentStock; }
    public void setCurrentStock(int currentStock) {
        this.currentStock = Math.max(currentStock, 0);
    }

    public int getLowStockThreshold() { return lowStockThreshold; }
    public void setLowStockThreshold(int lowStockThreshold) { this.lowStockThreshold = lowStockThreshold; }

    public String getNotes() { return notes; }
    public void setNotes(String notes) { this.notes = notes; }

    public boolean isActive() { return isActive; }
    public void setActive(boolean active) { isActive = active; }

    public long getCreatedAt() { return createdAt; }
    public void setCreatedAt(long createdAt) { this.createdAt = createdAt; }

    public int getMainAlarmLeadTime() { return mainAlarmLeadTime; }
    public void setMainAlarmLeadTime(int mainAlarmLeadTime) { this.mainAlarmLeadTime = mainAlarmLeadTime; }

    // --- NEW GETTERS/SETTERS FOR ALARM SYSTEM ---
    public int getTakenToday() { return takenToday; }
    public void setTakenToday(int takenToday) { this.takenToday = takenToday; }

    public int getSkipped() { return skipped; }  // CHANGED FROM isSkipped() TO getSkipped()
    public void setSkipped(int skipped) { this.skipped = skipped; }
    // ------------------------------------------

    public List<String> getTimeSlotsAsList() {
        if (timeSlots == null || timeSlots.isEmpty()) return new ArrayList<>();
        try {
            return new Gson().fromJson(timeSlots, new TypeToken<List<String>>(){}.getType());
        } catch (Exception e) { return new ArrayList<>(); }
    }

    public void setTimeSlotsFromList(List<String> times) {
        this.timeSlots = new Gson().toJson(times);
    }
}