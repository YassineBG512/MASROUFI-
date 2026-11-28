package com.example.util

import android.Manifest
import android.annotation.SuppressLint
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import kotlin.math.roundToInt

object BudgetNotificationHelper {

  private const val CHANNEL_ID = "masroufi_budget_alerts"
  private const val PREFS_NAME = "masroufi_notifications_prefs"
  private const val KEY_ALERTS_ENABLED = "monthly_budget_alerts_enabled"
  private const val NOTIFICATION_ID_MONTHLY_ALERT = 8001

  private const val LEVEL_NONE = 0
  private const val LEVEL_WARNING_80 = 80
  private const val LEVEL_EXCEEDED_100 = 100

  fun createNotificationChannel(context: Context) {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
      val manager =
        context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
      val channel =
        NotificationChannel(
            CHANNEL_ID,
            "Alertes Budget Mensuel",
            NotificationManager.IMPORTANCE_HIGH,
          )
          .apply {
            description =
              "Notifications locales lorsque vos dépenses dépassent 80 % de votre budget mensuel."
            enableVibration(true)
          }
      manager.createNotificationChannel(channel)
    }
  }

  fun hasNotificationPermission(context: Context): Boolean {
    return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
      ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
        PackageManager.PERMISSION_GRANTED
    } else {
      true
    }
  }

  fun isAlertsEnabled(context: Context): Boolean {
    val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    return prefs.getBoolean(KEY_ALERTS_ENABLED, true)
  }

  fun setAlertsEnabled(context: Context, enabled: Boolean) {
    val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    prefs.edit().putBoolean(KEY_ALERTS_ENABLED, enabled).apply()
  }

  fun evaluateAndNotifyMonthlyThreshold(
    context: Context,
    userId: String,
    moisAnnee: String,
    totalSpent: Double,
    monthlyBudget: Double,
    notificationsEnabled: Boolean = isAlertsEnabled(context),
  ) {
    if (!notificationsEnabled || monthlyBudget <= 0.0) return

    val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    val stateKey = "alert_level_${userId}_${moisAnnee.trim().ifEmpty { "current" }}"
    val previousLevel = prefs.getInt(stateKey, LEVEL_NONE)
    val ratio = totalSpent / monthlyBudget

    if (ratio < 0.80) {
      if (previousLevel != LEVEL_NONE) {
        prefs.edit().putInt(stateKey, LEVEL_NONE).apply()
      }
      return
    }

    val pct = (ratio * 100.0).roundToInt()

    if (ratio >= 1.0) {
      if (previousLevel < LEVEL_EXCEEDED_100 && hasNotificationPermission(context)) {
        sendLocalNotification(
          context = context,
          title = "Budget mensuel dépassé ($pct%)",
          body =
            "${FormatUtils.formatDhCompact(totalSpent)} dépensés sur ${FormatUtils.formatDhCompact(monthlyBudget)} pour $moisAnnee.",
        )
        prefs.edit().putInt(stateKey, LEVEL_EXCEEDED_100).apply()
      }
    } else if (previousLevel < LEVEL_WARNING_80 && hasNotificationPermission(context)) {
      val reste = (monthlyBudget - totalSpent).coerceAtLeast(0.0)
      sendLocalNotification(
        context = context,
        title = "Alerte Budget : $pct% atteints !",
        body =
          "Vous avez utilisé ${FormatUtils.formatDhCompact(totalSpent)} sur ${FormatUtils.formatDhCompact(monthlyBudget)} ($moisAnnee). Il reste ${FormatUtils.formatDhCompact(reste)}.",
      )
      prefs.edit().putInt(stateKey, LEVEL_WARNING_80).apply()
    }
  }

  fun sendTestBudgetNotification(
    context: Context,
    moisAnnee: String,
    totalSpent: Double,
    monthlyBudget: Double,
  ) {
    if (!hasNotificationPermission(context)) return
    val pct =
      if (monthlyBudget > 0.0) ((totalSpent / monthlyBudget) * 100.0).roundToInt().coerceAtLeast(82)
      else 82
    val budgetText =
      if (monthlyBudget > 0.0) FormatUtils.formatDhCompact(monthlyBudget) else "1 800 DH"
    val spentText =
      if (totalSpent > 0.0) FormatUtils.formatDhCompact(totalSpent) else "1 480 DH"

    sendLocalNotification(
      context = context,
      title = "Alerte Budget : $pct% utilisés !",
      body =
        "Attention ($moisAnnee) : $spentText dépensés sur votre budget de $budgetText. Ralentissez les extras !",
    )
  }

  @SuppressLint("MissingPermission")
  private fun sendLocalNotification(
    context: Context,
    title: String,
    body: String,
  ) {
    if (!hasNotificationPermission(context)) return
    createNotificationChannel(context)

    val intent =
      Intent(context, MainActivity::class.java).apply {
        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
      }
    val pendingIntent =
      PendingIntent.getActivity(
        context,
        0,
        intent,
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
      )

    val notification =
      NotificationCompat.Builder(context, CHANNEL_ID)
        .setSmallIcon(R.drawable.ic_notification_wallet)
        .setColor(0xFF2563EB.toInt())
        .setContentTitle(title)
        .setContentText(body)
        .setStyle(NotificationCompat.BigTextStyle().bigText(body))
        .setPriority(NotificationCompat.PRIORITY_HIGH)
        .setCategory(NotificationCompat.CATEGORY_REMINDER)
        .setAutoCancel(true)
        .setContentIntent(pendingIntent)
        .build()

    NotificationManagerCompat.from(context).notify(NOTIFICATION_ID_MONTHLY_ALERT, notification)
  }
}
