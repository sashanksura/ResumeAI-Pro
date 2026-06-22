package com.resumeai.pro.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "job_description_cache")
data class JobDescriptionCacheEntity(
    @PrimaryKey val url: String,
    val text: String,
    val timestamp: Long
)
