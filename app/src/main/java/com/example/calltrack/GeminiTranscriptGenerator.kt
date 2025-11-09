import android.util.Log
import okhttp3.*
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import java.io.File
import java.io.IOException

class GeminiTranscriptGenerator(private val apiKey: String) {
    private val client = OkHttpClient()

    /**
     * Converts a WAV audio file to transcript text using Gemini API.
     *
     * @param audioFile The WAV file to be transcribed.
     * @param callback A callback with the transcript result or error.
     */
    fun transcribeAudio(audioFile: File, callback: (String?, Exception?) -> Unit) {
        val url = "https://generativelanguage.googleapis.com/v1beta/models/gemini-2.5-flash:generateContent ?key=$apiKey"
        Log.i(TAG, url)
0
        // Prepare multipart request body for audio
        val requestBody = MultipartBody.Builder()
            .setType(MultipartBody.FORM)
            .addFormDataPart(
                "audio",
                audioFile.name,
                RequestBody.create("audio/m4a".toMediaTypeOrNull(), audioFile)
            )
            .addFormDataPart(
                "contents", null,
                RequestBody.create(
                    "application/json".toMediaTypeOrNull(), """
                {
                  "contents": [
                    {
                      "parts": [
                        {
                          "audio": {
                            "mime_type": "audio/m4a"
                          }
                        }
                      ]
                    }
                  ]
                }
                """.trimIndent())
            )
            .build()

        val request = Request.Builder()
            .url(url)
            .post(requestBody)
            .build()

        Log.i(TAG, "request: $request")

        client.newCall(request).enqueue(object : Callback {
            override fun onFailure(call: Call, e: IOException) {
                callback(null, e)
            }

            override fun onResponse(call: Call, response: Response) {
                response.use {
                    if (!response.isSuccessful) {
                        callback(null, IOException("Unexpected code $response"))
                        return
                    }
                    val respBody = response.body?.string() ?: ""
                    // Parse the transcript from response JSON
                    val transcript = extractTranscript(respBody)
                    callback(transcript, null)
                }
            }
        })
    }

    // Helper function to extract transcript from Gemini API response
    private fun extractTranscript(json: String): String {
        // You can use kotlinx.serialization or Moshi to parse JSON.
        // Here's a quick/naive extract using Regex for demo:
        val regex = """"text"\s*:\s*"([^"]+)"""".toRegex()
        return regex.find(json)?.groupValues?.get(1) ?: "No transcript found."
    }

    companion object {
        const val TAG = "GeminiTranscriptGenerator"
    }
}