package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "ghaith_jobs")
data class GhaithJob(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val videoTitle: String,
    val style: String,
    val resolution: String,
    val webhookUrl: String,
    val apiToken: String,
    val status: String, // Queued, Processing, Completed, Failed
    val responseLog: String, // Truncated raw JSON payload/response log
    val timestamp: Long = System.currentTimeMillis(),
    val sourceVideoResId: Int = 0
)
