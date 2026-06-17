package com.example.data

import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.util.concurrent.TimeUnit

class GhaithRepository(private val ghaithDao: GhaithDao) {

    val allJobs: Flow<List<GhaithJob>> = ghaithDao.getAllJobsFlow()

    private val okHttpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .writeTimeout(15, TimeUnit.SECONDS)
        .build()

    suspend fun insert(job: GhaithJob): Long = withContext(Dispatchers.IO) {
        ghaithDao.insertJob(job)
    }

    suspend fun update(job: GhaithJob) = withContext(Dispatchers.IO) {
        ghaithDao.updateJob(job)
    }

    suspend fun deleteById(id: Int) = withContext(Dispatchers.IO) {
        ghaithDao.deleteJobById(id)
    }

    suspend fun clearAll() = withContext(Dispatchers.IO) {
        ghaithDao.clearAllJobs()
    }

    /**
     * Executes an actual dynamic POST webhook call or logs simulation details.
     * Returns a string representing the server response logs or a descriptive error format.
     */
    suspend fun triggerWebhook(
        url: String,
        token: String,
        style: String,
        resolution: String,
        videoTitle: String,
        tempJobId: Int
    ): String = withContext(Dispatchers.IO) {
        if (url.isBlank() || !url.startsWith("http")) {
            return@withContext """
                [SIMULATED WEBHOOK TRACE]
                Webhook triggered: SUCCESS (Offline Mode)
                Target Url: (Local Sandboxed Sandbox)
                Payload: {
                  "event": "video.processing",
                  "job_id": "ghaith_sim_$tempJobId",
                  "title": "$videoTitle",
                  "style": "$style",
                  "resolution": "$resolution",
                  "status": "processing",
                  "timestamp": ${System.currentTimeMillis() / 1000}
                }
                
                Response Status: 200 OK
                Response Data: {
                  "success": true,
                  "message": "Simulated local environment conversion request accepted."
                }
            """.trimIndent()
        }

        val jsonMediaType = "application/json; charset=utf-8".toMediaType()
        val jsonPayload = """
            {
              "event": "video.processing",
              "job_id": "ghaith_job_$tempJobId",
              "title": "$videoTitle",
              "style": "$style",
              "resolution": "$resolution",
              "status": "processing",
              "timestamp": ${System.currentTimeMillis() / 1000},
              "api_token": "${token.take(6)}***"
            }
        """.trimIndent()

        try {
            val requestBuilder = Request.Builder()
                .url(url)
                .post(jsonPayload.toRequestBody(jsonMediaType))
                .header("User-Agent", "Ghaith-Anime-Studio-Android-Client")
                .header("Content-Type", "application/json")
            
            if (token.isNotBlank()) {
                requestBuilder.header("Authorization", "Bearer $token")
            }

            val request = requestBuilder.build()
            okHttpClient.newCall(request).execute().use { response ->
                val body = response.body?.string() ?: "Empty body response"
                val responseHeaders = response.headers.joinToString(separator = "\n") { "${it.first}: ${it.second}" }
                
                """
                    [REAL WEBHOOK NETWORK TRACE]
                    Request URL: $url
                    Request Methods: POST
                    
                    >> Request Headers:
                    Content-Type: application/json
                    ${if (token.isNotBlank()) "Authorization: Bearer *****" else ""}
                    
                    >> Request Body:
                    $jsonPayload
                    
                    << Response Status: ${response.code} ${response.message}
                    
                    << Response Headers:
                    $responseHeaders
                    
                    << Response Body:
                    $body
                """.trimIndent()
            }
        } catch (e: Exception) {
            Log.e("GhaithRepository", "Webhook trigger failed: ", e)
            """
                [WEBHOOK CONNECTION ERROR]
                Target URL: $url
                Exception: ${e.localizedMessage ?: e.message ?: "Unknown Connection Timeout"}
                
                Troubleshooting guide:
                1. Ensure Webhook Endpoint is publicly accessible (e.g. using ngrok or native cloud services).
                2. Check your client device network connectivity configuration.
            """.trimIndent()
        }
    }
}
