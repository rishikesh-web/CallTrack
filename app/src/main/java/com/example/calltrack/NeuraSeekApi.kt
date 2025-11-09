package com.example.calltrack

import android.util.Log
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody
import org.json.JSONObject

class NeuraSeekApi {

    fun callNeuralSeekApi(
        apiKey: String,
        transcript: String,
        emailRecipients: String? = null,
        featurePrompt: String? = null,
        featureId: String? = null,
        agent: String? = null
    ): String? {
        val apiUrl = "https://stagingapi.neuralseek.com/v1/stony21/maistro"
        val agentToUse = agent ?: "email_agent" // fallback agent

        // Build params
        val params = JSONObject().apply {
            put("callTranscript", transcript)
            put("emailRecipients", emailRecipients ?: "")
            if (featurePrompt != null) {
                put("featurePrompt", featurePrompt)
                put("featureId", featureId)
            }
        }

        // Build final body
        val jsonBody = JSONObject().apply {
            put("agent", agentToUse)
            put("params", params)
            put("options", JSONObject().apply {
                put("returnVariables", true)
                put("returnVariablesExpanded", true)
                put("streaming", false)
            })
        }

        val client = OkHttpClient()
        val request = Request.Builder()
            .url(apiUrl)
            .post(
                RequestBody.create(
                    "application/json".toMediaTypeOrNull(),
                    jsonBody.toString()
                )
            )
            .addHeader("Content-Type", "application/json")
            .addHeader("apikey", apiKey)
            .build()

        Log.i("NeuraSeek", "request: $request")
        // Synchronous call for demonstration; use enqueue for async
        client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) {
                throw Exception("HTTP error: ${response.code}: ${response.body?.string()}")
            }
            return response.body?.string()
        }
    }
}