package com.example.utils

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import android.provider.Telephony
import androidx.core.app.NotificationCompat
import com.example.MainActivity
import com.example.R
import com.example.data.database.BuildingDatabase
import com.example.data.models.BankSmsEntity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class SmsReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == Telephony.Sms.Intents.SMS_RECEIVED_ACTION) {
            val messages = Telephony.Sms.Intents.getMessagesFromIntent(intent)
            for (message in messages) {
                val sender = message.displayOriginatingAddress ?: continue
                val body = message.displayMessageBody ?: continue

                // Check if it's likely a bank message (e.g., contains amount, or specific keywords)
                // Also we could check if it matches the settings' bankSmsSender, but to be safe and dynamic:
                if (body.contains("واریز") || body.contains("انتقال") || body.contains("مبلغ")) {
                    // Save to database
                    CoroutineScope(Dispatchers.IO).launch {
                        val db = BuildingDatabase.getInstance(context)
                        db.buildingDao().insertBankSms(
                            BankSmsEntity(
                                sender = sender,
                                rawBody = body,
                                timestamp = message.timestampMillis,
                                status = com.example.data.models.BankSmsStatus.PENDING
                            )
                        )
                    }

                    // Show Notification
                    showNotification(context, sender, body)
                }
            }
        }
    }

    private fun showNotification(context: Context, sender: String, body: String) {
        val channelId = "bank_sms_alerts"
        val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                channelId,
                "اعلان‌های پیامک بانکی",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "هشدار دریافت واریزی جدید از پیامک‌های بانکی"
            }
            notificationManager.createNotificationChannel(channel)
        }

        val launchIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        }
        val pendingIntent = PendingIntent.getActivity(
            context, 0, launchIntent, PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle("واریزی جدید ($sender)")
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)
            .build()

        notificationManager.notify(System.currentTimeMillis().toInt(), notification)
    }
}
