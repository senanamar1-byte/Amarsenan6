package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.GhaithDatabase
import com.example.data.GhaithJob
import com.example.data.GhaithRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class GhaithViewModel(application: Application) : AndroidViewModel(application) {
    private val repository: GhaithRepository

    init {
        val database = GhaithDatabase.getDatabase(application)
        repository = GhaithRepository(database.ghaithDao())
    }

    // Expose jobs as state flow collected safely in UI
    val allJobs: StateFlow<List<GhaithJob>> = repository.allJobs
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    fun insertJob(
        title: String,
        style: String,
        resolution: String,
        webhookUrl: String,
        apiToken: String
    ) {
        viewModelScope.launch {
            val job = GhaithJob(
                videoTitle = title,
                style = style,
                resolution = resolution,
                webhookUrl = webhookUrl,
                apiToken = apiToken,
                status = "Queued",
                responseLog = "انتظار بدء المعالجة..."
            )
            repository.insert(job)
        }
    }

    fun triggerJobWebhook(job: GhaithJob) {
        viewModelScope.launch {
            // Set status to processing
            val processingJob = job.copy(
                status = "Processing",
                responseLog = "يتم الآن إرسال طلب الويب هوك..."
            )
            repository.update(processingJob)

            // Fire request
            val logResult = repository.triggerWebhook(
                url = job.webhookUrl,
                token = job.apiToken,
                style = job.style,
                resolution = job.resolution,
                videoTitle = job.videoTitle,
                tempJobId = job.id
            )

            // Determine if request succeeded based on trace contents
            val isSuccess = !logResult.contains("[WEBHOOK CONNECTION ERROR]") && 
                            (logResult.contains("Response Status: 200") || 
                             logResult.contains("Response Status: 201") || 
                             logResult.contains("Response Status: 202") ||
                             logResult.contains("SUCCESS (Offline Mode)"))

            val finalJob = processingJob.copy(
                status = if (isSuccess) "Completed" else "Failed",
                responseLog = logResult,
                timestamp = System.currentTimeMillis()
            )
            repository.update(finalJob)
        }
    }

    fun deleteJob(jobId: Int) {
        viewModelScope.launch {
            repository.deleteById(jobId)
        }
    }

    fun clearAllJobs() {
        viewModelScope.launch {
            repository.clearAll()
        }
    }

    class Factory(private val application: Application) : ViewModelProvider.Factory {
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            if (modelClass.isAssignableFrom(GhaithViewModel::class.java)) {
                @Suppress("UNCHECKED_CAST")
                return GhaithViewModel(application) as T
            }
            throw IllegalArgumentException("Unknown ViewModel class")
        }
    }
}

