package com.example.data

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao
interface GhaithDao {
    @Query("SELECT * FROM ghaith_jobs ORDER BY timestamp DESC")
    fun getAllJobsFlow(): Flow<List<GhaithJob>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertJob(job: GhaithJob): Long

    @Update
    suspend fun updateJob(job: GhaithJob)

    @Query("DELETE FROM ghaith_jobs WHERE id = :id")
    suspend fun deleteJobById(id: Int)

    @Query("DELETE FROM ghaith_jobs")
    suspend fun clearAllJobs()
}
