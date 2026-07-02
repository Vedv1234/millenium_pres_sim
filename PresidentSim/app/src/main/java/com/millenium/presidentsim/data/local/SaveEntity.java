package com.millenium.presidentsim.data.local;

import androidx.annotation.NonNull;
import androidx.room.Entity;
import androidx.room.PrimaryKey;

@Entity(tableName = "saves")
public class SaveEntity {
    @PrimaryKey
    @NonNull
    public String saveId = "";
    public String playerCountryId;
    public int month;
    public long updatedAt;
    public String json;

    public SaveEntity() {}
}
