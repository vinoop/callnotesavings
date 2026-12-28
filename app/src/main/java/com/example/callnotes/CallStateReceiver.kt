package com.example.callnotes

import android.Manifest
import android.app.BroadcastOptions
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.provider.CallLog
import android.provider.MediaStore
import android.telephony.TelephonyManager
import android.util.Log

class CallStateReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != TelephonyManager.ACTION_PHONE_STATE_CHANGED) return
        val state = intent.getStringExtra(TelephonyManager.EXTRA_STATE) ?: return
        val prefs = context.getSharedPreferences("call_state", Context.MODE_PRIVATE)
        Log.i(TAG, "Phone state: $state")

        when (state) {
            TelephonyManager.EXTRA_STATE_RINGING,
            TelephonyManager.EXTRA_STATE_OFFHOOK -> {
                prefs.edit().putBoolean("call_active", true).apply()
                intent.getStringExtra(TelephonyManager.EXTRA_INCOMING_NUMBER)
                    ?.takeIf { it.isNotBlank() }
                    ?.let { prefs.edit().putString("last_number", it).apply() }
            }
            TelephonyManager.EXTRA_STATE_IDLE -> {
                if (!prefs.getBoolean("call_active", false)) return
                prefs.edit().putBoolean("call_active", false).apply()
                val async = goAsync()
                Thread {
                    try {
                        Thread.sleep(1800)
                        readLatestCall(context)
                        showCallEndedNotification(context)
                    } catch (e: Exception) {
                        Log.e(TAG, "Could not process completed call", e)
                    } finally {
                        async.finish()
                    }
                }.start()
            }
        }
    }

    private fun readLatestCall(context: Context) {
        if (context.checkSelfPermission(Manifest.permission.READ_CALL_LOG) != PackageManager.PERMISSION_GRANTED) return
        try {
            context.contentResolver.query(
                CallLog.Calls.CONTENT_URI,
                arrayOf(CallLog.Calls.NUMBER, CallLog.Calls.CACHED_NAME, CallLog.Calls.TYPE, CallLog.Calls.DATE),
                null, null, "${CallLog.Calls.DATE} DESC"
            )?.use { c ->
                if (c.moveToFirst()) {
                    context.getSharedPreferences("call_state", Context.MODE_PRIVATE).edit()
                        .putString("last_number", c.getString(0) ?: "Unknown")
                        .putString("last_caller_name", c.getString(1) ?: "")
                        .putInt("last_call_type", c.getInt(2))
                        .putLong("last_call_date", c.getLong(3))
                        .apply()
                }
            }
        } catch (e: Exception) { Log.w(TAG, "Call log unavailable", e) }
    }

    private fun showCallEndedNotification(context: Context) {
        if (Build.VERSION.SDK_INT >= 33 && context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
            Log.w(TAG, "Notification permission not granted")
            return
        }
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (Build.VERSION.SDK_INT >= 26) {
            manager.createNotificationChannel(NotificationChannel(CHANNEL, "Call Notes", NotificationManager.IMPORTANCE_HIGH).apply {
                description = "Reminder to save notes after a phone call"
            })
        }
        val open = Intent(context, PopupActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra("from_call_notification", true)
        }
        val pending = PendingIntent.getActivity(context, 42, open, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        val notification = androidx.core.app.NotificationCompat.Builder(context, CHANNEL)
            .setSmallIcon(android.R.drawable.ic_menu_edit)
            .setContentTitle("Call finished — save your notes")
            .setContentText("Tap to add a note or record a personal voice memo")
            .setCategory(androidx.core.app.NotificationCompat.CATEGORY_REMINDER)
            .setPriority(androidx.core.app.NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(pending)
            .build()
        manager.notify(42, notification)
        Log.i(TAG, "Call-ended notification posted")
    }

    companion object {
        private const val TAG = "CallNotesReceiver"
        private const val CHANNEL = "call_notes_after_call"
    }
}
