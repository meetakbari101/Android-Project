package com.example.medimate.data.entities;

import androidx.room.Entity;
import androidx.room.PrimaryKey;
import androidx.room.TypeConverters;
import com.example.medimate.data.converters.StringListConverter;
import java.util.List;

@Entity(tableName = "medicines")
@TypeConverters(StringListConverter.class)
public class MedicineEntity {

    @PrimaryKey(autoGenerate = true)
    private int id;

    private String name;
    private String dosage;
    private String unit; // mg, ml, etc.
    private String category; // Tablet, Syrup, Injection, Capsule
    private String frequency; // Daily, Twice Daily, etc.
    private String timeSlots; // JSON string: ["08:00", "14:00", "20:00"]
    private int currentStock;
    private int lowStockThreshold;
    private String notes; // e.g., "Take after food"
    private boolean isActive;
    private long createdAt;
    private int mainAlarmLeadTime;

    public MedicineEntity() {
        this.isActive = true;
        this.createdAt = System.currentTimeMillis();
    }

    // Getters and Setters
    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getDosage() {
        return dosage;
    }

    public void setDosage(String dosage) {
        this.dosage = dosage;
    }

    public String getUnit() {
        return unit;
    }

    public void setUnit(String unit) {
        this.unit = unit;
    }

    public String getCategory() {
        return category;
    }

    public void setCategory(String category) {
        this.category = category;
    }

    public String getFrequency() {
        return frequency;
    }

    public void setFrequency(String frequency) {
        this.frequency = frequency;
    }

    public String getTimeSlots() {
        return timeSlots;
    }

    public void setTimeSlots(String timeSlots) {
        this.timeSlots = timeSlots;
    }

    public int getCurrentStock() {
        return currentStock;
    }

    public void setCurrentStock(int currentStock) {
        this.currentStock = currentStock;
    }

    public int getLowStockThreshold() {
        return lowStockThreshold;
    }

    public void setLowStockThreshold(int lowStockThreshold) {
        this.lowStockThreshold = lowStockThreshold;
    }

    public String getNotes() {
        return notes;
    }

    public void setNotes(String notes) {
        this.notes = notes;
    }

    public boolean isActive() {
        return isActive;
    }

    public void setActive(boolean active) {
        isActive = active;
    }

    public long getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(long createdAt) {
        this.createdAt = createdAt;
    }

    // Helper method to parse time slots
    public List<String> getTimeSlotsAsList() {
        if (timeSlots == null || timeSlots.isEmpty()) {
            return new java.util.ArrayList<>();
        }
        try {
            com.google.gson.Gson gson = new com.google.gson.Gson();
            java.lang.reflect.Type type = new com.google.gson.reflect.TypeToken<List<String>>(){}.getType();
            return gson.fromJson(timeSlots, type);
        } catch (Exception e) {
            return new java.util.ArrayList<>();
        }
    }

    public int getMainAlarmLeadTime() { return mainAlarmLeadTime; }
    public void setMainAlarmLeadTime(int mainAlarmLeadTime) { this.mainAlarmLeadTime = mainAlarmLeadTime; }

    public void setTimeSlotsFromList(List<String> times) {
        com.google.gson.Gson gson = new com.google.gson.Gson();
        this.timeSlots = gson.toJson(times);
    }
}