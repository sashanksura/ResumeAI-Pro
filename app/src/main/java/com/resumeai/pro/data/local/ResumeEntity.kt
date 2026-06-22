package com.resumeai.pro.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "resumes")
data class ResumeEntity(
    @PrimaryKey val id: String,
    val userId: String,
    val title: String,
    val targetRole: String? = null,
    val atsScore: Int? = null,
    val status: String = "draft",
    val updatedAt: Long = System.currentTimeMillis(),
    val syncStatus: String = "pending",  // "synced" | "pending" | "failed"
    val dataJson: String = "{}"          // full resume serialized JSON
)
