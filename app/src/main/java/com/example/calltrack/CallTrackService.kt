package com.example.calltrack

import android.Manifest
import android.R
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.Environment
import android.os.IBinder
import android.telephony.TelephonyCallback
import android.telephony.TelephonyManager
import android.util.Log
import androidx.annotation.RequiresApi
import androidx.annotation.RequiresPermission
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.app.ServiceCompat
import androidx.core.net.toUri
import com.google.firebase.Firebase
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.GenerativeBackend
import com.google.firebase.ai.type.content
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import org.json.JSONObject
import java.io.File

class CallTrackService : Service() {
    override fun onBind(intent: Intent?): IBinder? {
        return null
    }

    @RequiresApi(Build.VERSION_CODES.S)
    class CallStateCallback(private val context: Context): TelephonyCallback(), TelephonyCallback.CallStateListener {
        @RequiresPermission(Manifest.permission.POST_NOTIFICATIONS)
        override fun onCallStateChanged(state: Int) {
            when (state) {
                TelephonyManager.CALL_STATE_IDLE -> {
                    Log.d(TAG, "Call State: IDLE")
                    CoroutineScope(Dispatchers.IO).launch {
                        val audioFile = getCallAudioFilesFromPublicFolder()[1]
                        val model = Firebase.ai(backend = GenerativeBackend.googleAI())
                            .generativeModel("gemini-2.5-flash")
                        val contentResolver = context.contentResolver
                        contentResolver.openInputStream(audioFile.toUri()).use { stream ->
                            stream?.let {
                                val bytes = it.readBytes()

                                val prompt = content {
                                    inlineData(bytes, "audio/m4a") // Specify the appropriate audio MIME type
                                    text("Transcribe this audio recording.")
                                }

                                val response = model.generateContent(prompt)
                                val emailBody  = NeuraSeekApi().callNeuralSeekApi("api-key", response.text ?: "")
                                val heatMap  = NeuraSeekApi().callNeuralSeekApi("api-key", response.text ?: "", agent = "call_scoring_agent")
                                val emailJson = JSONObject(emailBody ?: "")
                                val emailJSONTwo = emailJson.getJSONObject("variables").getString("emailBody")

                                val heatMapJson = JSONObject(heatMap ?: "")
                                Log.i(TAG, heatMapJson.toString())

                                val final = emailJSONTwo
                                    .replace("```json", "", ignoreCase = true)
                                    .replace("```", "")
                                    .trim()

                                val finalJSON = JSONObject(final).getJSONObject("email")

                                sendCallEndedNotification(context, finalJSON.getString("subject"), finalJSON.getString("body"))
                            }
                        }


                    }
                }

                TelephonyManager.CALL_STATE_RINGING -> Log.d(TAG, "Call State: RINGING")
                TelephonyManager.CALL_STATE_OFFHOOK -> Log.d(TAG, "Call State: OFFHOOK")
                else -> Log.d(TAG, "Call State: UNKNOWN ($state)")
            }
        }

        fun getCallAudioFilesFromPublicFolder(): List<File> {
            val publicRecordingsDir = File(Environment.getExternalStorageDirectory(), "Recordings/Call")
            if (!publicRecordingsDir.exists() || !publicRecordingsDir.isDirectory) return emptyList()
            return publicRecordingsDir.listFiles { file ->
                Log.i(TAG, "file: ${file.absolutePath}")
                file.isFile && file.extension.equals("m4a", ignoreCase = true)
            }?.toList() ?: emptyList()
        }

        @RequiresPermission(Manifest.permission.POST_NOTIFICATIONS)
        fun sendCallEndedNotification(context: Context, subject: String, body: String) {
            val uri = "mailto:".toUri()
                .buildUpon()
                .appendQueryParameter("subject", subject)
                .appendQueryParameter("body", body)
                .build()
            val emailIntent = Intent(Intent.ACTION_SENDTO, uri)
            emailIntent.setPackage("com.google.android.gm")  // Target Gmail directly (optional)

            val pendingIntent = PendingIntent.getActivity(
                context,
                0,
                emailIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            val notification = NotificationCompat.Builder(context, "CHANNEL_ID")
                .setSmallIcon(R.drawable.ic_dialog_info)
                .setContentTitle("Call Ended")
                .setContentText("Tap to send email via Gmail.")
                .setPriority(NotificationCompat.PRIORITY_DEFAULT)
                .setContentIntent(pendingIntent)
                .setAutoCancel(true) // dismiss notification after tapped
                .build()

            NotificationManagerCompat.from(context).notify(123, notification)
        }
    }

    @RequiresApi(Build.VERSION_CODES.S)
    @RequiresPermission(Manifest.permission.READ_PHONE_STATE)
    fun registerTelephonyCallback(context: Context, callback: CallStateCallback) {
        val tm = context.getSystemService(TELEPHONY_SERVICE) as TelephonyManager
        tm.registerTelephonyCallback(context.mainExecutor, callback)
    }

    @RequiresApi(Build.VERSION_CODES.S)
    fun unregisterTelephonyCallback(context: Context, callback: CallStateCallback) {
        val tm = context.getSystemService(TELEPHONY_SERVICE) as TelephonyManager
        tm.unregisterTelephonyCallback(callback)
    }

    @RequiresPermission(Manifest.permission.READ_PHONE_STATE)
    @RequiresApi(Build.VERSION_CODES.S)
    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        Log.i("CallTrackService", "Service started")
        val channel = NotificationChannel(
            "CHANNEL_ID",              // Your channel ID
            "Call Tracking",           // User-visible name
            NotificationManager.IMPORTANCE_DEFAULT
        )
        val manager = this.getSystemService(NotificationManager::class.java)
        manager.createNotificationChannel(channel)

        // Build the notification
        val notification = NotificationCompat.Builder(this, "CHANNEL_ID")
            .setContentTitle("Call Tracker Running")
            .setContentText("Tracking your calls...")
            .setSmallIcon(R.drawable.alert_dark_frame)
            .build()

        registerTelephonyCallback(this, CallStateCallback(this))

        // Start foreground depending on API level
        ServiceCompat.startForeground(
            /* service = */ this,
            /* id = */ 100, // Notification ID, cannot be 0
            /* notification = */ notification,
            /* foregroundServiceType = */ ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC            )

        // If killed, restart service if needed
        return START_STICKY
    }

    override fun onDestroy() {
        Log.i("CallTrackService", "onDestroy")
        super.onDestroy()
    }

    companion object {
        const val TAG = "CallTrackService"
    }

}