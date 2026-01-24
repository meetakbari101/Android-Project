package com.example.medimate.data.entities;

import androidx.room.Entity;
import androidx.room.ForeignKey;
import androidx.room.Ignore;
import androidx.room.Index;
import androidx.room.PrimaryKey;

@Entity(tableName = "history",
        foreignKeys = @ForeignKey(
                entity = MedicineEntity.class,
                parentColumns = "id",
                childColumns = "medId",
                onDelete = ForeignKey.CASCADE
        ),
        indices = {@Index("medId")})
public class HistoryEntity {

    @PrimaryKey(autoGenerate = true)
    private int id;

    private int medId;
    private long takenTime;
    private String status; // "Taken", "Missed", "Skipped"
    private String reason; // Optional reason for skipping
    private long scheduledTime; // Original scheduled time

    // Room will use this constructor
    public HistoryEntity() {
    }

    // We tell Room to ignore this constructor (it is only for your usage in code)
    @Ignore
    public HistoryEntity(int medId, long takenTime, String status) {
        this.medId = medId;
        this.takenTime = takenTime;
        this.status = status;
    }

    // Getters and Setters
    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public int getMedId() {
        return medId;
    }

    public void setMedId(int medId) {
        this.medId = medId;
    }

    public long getTakenTime() {
        return takenTime;
    }

    public void setTakenTime(long takenTime) {
        this.takenTime = takenTime;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public String getReason() {
        return reason;
    }

    public void setReason(String reason) {
        this.reason = reason;
    }

    public long getScheduledTime() {
        return scheduledTime;
    }

    public void setScheduledTime(long scheduledTime) {
        this.scheduledTime = scheduledTime;
    }
}