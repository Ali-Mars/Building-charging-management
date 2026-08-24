package com.example.data.models

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "activity_logs")
data class ActivityLogEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val actionType: String,
    val description: String,
    val entityType: String,
    val entityJsonData: String? = null,
    val timestamp: Long = System.currentTimeMillis(),
    val isTrashItem: Boolean = false,
    val isRestored: Boolean = false
)
