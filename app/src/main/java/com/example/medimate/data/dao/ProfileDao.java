package com.example.medimate.data.dao;

import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.Query;
import androidx.room.Update;
import com.example.medimate.data.entities.ProfileEntity;

@Dao
public interface ProfileDao {

    @Insert
    long insert(ProfileEntity profile);

    @Update
    void update(ProfileEntity profile);

    @Query("SELECT * FROM profile LIMIT 1")
    LiveData<ProfileEntity> getProfile();

    @Query("SELECT * FROM profile LIMIT 1")
    ProfileEntity getProfileSync();

    @Query("SELECT emergencyContact FROM profile LIMIT 1")
    String getEmergencyContactSync();

    @Query("DELETE FROM profile")
    void deleteAll();
}