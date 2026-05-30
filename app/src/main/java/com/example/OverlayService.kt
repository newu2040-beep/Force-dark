package com.example

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.PixelFormat
import android.os.Build
import android.os.IBinder
import android.view.View
import android.view.WindowManager
import androidx.core.app.NotificationCompat
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.delay
import android.app.usage.UsageStatsManager

class OverlayService : Service() {

    private lateinit var windowManager: WindowManager
    private var overlayView: View? = null
    private val serviceJob = Job()
    private val serviceScope = CoroutineScope(Dispatchers.Main + serviceJob)
    private lateinit var settingsRepository: SettingsRepository
    private val currentPackageName = MutableStateFlow<String>("")

    override fun onCreate() {
        super.onCreate()
        windowManager = getSystemService(Context.WINDOW_SERVICE) as WindowManager
        settingsRepository = SettingsRepository(applicationContext)

        createNotificationChannel()
        startForeground(1, createNotification())

        setupOverlay()
        observeSettings()
        startPackageTracking()
    }

    private fun startPackageTracking() {
        val usageStatsManager = getSystemService(Context.USAGE_STATS_SERVICE) as UsageStatsManager
        serviceScope.launch(Dispatchers.IO) {
            while (true) {
                val time = System.currentTimeMillis()
                val stats = usageStatsManager.queryUsageStats(UsageStatsManager.INTERVAL_DAILY, time - 1000 * 10, time)
                if (stats != null) {
                    val sortedStats = stats.sortedByDescending { it.lastTimeUsed }
                    if (sortedStats.isNotEmpty()) {
                        val packageName = sortedStats.first().packageName
                        currentPackageName.value = packageName
                    }
                }
                delay(1000)
            }
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == "STOP_SERVICE") {
            stopSelf()
        }
        return START_STICKY
    }

    private fun setupOverlay() {
        overlayView = View(this).apply {
            setBackgroundColor(Color.TRANSPARENT)
        }

        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.MATCH_PARENT,
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
            } else {
                @Suppress("DEPRECATION")
                WindowManager.LayoutParams.TYPE_SYSTEM_OVERLAY
            },
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                    WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE or
                    WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                    WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
            PixelFormat.TRANSLUCENT
        )
        
        try {
            windowManager.addView(overlayView, params)
        } catch (e: Exception) {
            e.printStackTrace()
            stopSelf()
        }
    }

    private fun observeSettings() {
        serviceScope.launch {
            val f1 = combine(
                settingsRepository.readingModeEnabled,
                settingsRepository.readingModeIntensity,
                settingsRepository.batterySaverEnabled
            ) { rE, rI, bE -> Triple(rE, rI, bE) }
            
            val f2 = combine(
                settingsRepository.batterySaverIntensity,
                settingsRepository.autoSchedule,
                settingsRepository.extraDimEnabled
            ) { bI, aS, eDE -> Triple(bI, aS, eDE) }

            val f3 = combine(
                settingsRepository.extraDimIntensity,
                settingsRepository.globalForceDark,
                currentPackageName,
                settingsRepository.allPreferences
            ) { eDI, gFD, cPkg, prefs ->
                val isAppEnabled = prefs[androidx.datastore.preferences.core.booleanPreferencesKey("app_$cPkg")] ?: false
                Tuple4(eDI, gFD, cPkg, isAppEnabled)
            }
            
            combine(f1, f2, f3) { (rE, rI, bE), (bI, aS, eDE), (eDI, gFD, cPkg, isAppEnabled) ->
                val readingEnabled = rE
                val readingIntensity = rI
                val batteryEnabled = bE
                val batteryIntensity = bI
                val autoSchedule = aS
                val extraDimEnabled = eDE
                val extraDimIntensity = eDI
                
                // Determine if we should be active based on schedule (mocking sunrise/sunset check)
                val isScheduledActive = if (autoSchedule) {
                    val hour = java.util.Calendar.getInstance().get(java.util.Calendar.HOUR_OF_DAY)
                    hour >= 18 || hour < 6 // 6 PM to 6 AM local time
                } else true

                val isDarkEnabledForApp = gFD || isAppEnabled

                // If this app is supposed to be forced dark, we just reuse the battery saver or extra dim mechanism
                // to turn the screen dark if not using extra dim or reading mode. Wait, actually force dark should be a standard dark transparent overlay
                // if we can't actually change the app theme.
                val darkIntensity = if (isDarkEnabledForApp) 0.5f else 0f

                updateOverlayColor(
                    if (readingEnabled && isScheduledActive) readingIntensity else 0f,
                    if (batteryEnabled && isScheduledActive) maxOf(batteryIntensity, darkIntensity) else darkIntensity,
                    if (extraDimEnabled && isScheduledActive) extraDimIntensity else 0f
                )
            }.collect {}
        }
    }

    data class Tuple4<T1, T2, T3, T4>(val t1: T1, val t2: T2, val t3: T3, val t4: T4)

    private fun updateOverlayColor(readingIntensity: Float, batteryIntensity: Float, extraDimIntensity: Float) {
        // Blending logic:
        // Reading mode is an amber tint #FFAA00
        // Battery saver is pitch black #000000
        // Extra Dim is also pitch black #000000
        
        // Alpha max out at like 0.8 / 0.9 depending on mode
        val rAlpha = (readingIntensity * 0.6f * 255).toInt()
        val bAlpha = (batteryIntensity * 0.9f * 255).toInt()
        val eAlpha = (extraDimIntensity * 0.85f * 255).toInt()
        
        if (bAlpha == 0 && rAlpha == 0 && eAlpha == 0) {
            overlayView?.setBackgroundColor(Color.TRANSPARENT)
            return
        }
        
        var red = 0f
        var green = 0f
        var blue = 0f
        var alpha = 0f

        if (rAlpha > 0) {
            red = 255f
            green = 170f
            blue = 0f
            alpha = readingIntensity * 0.5f // max 0.5 for reading
        }

        if (bAlpha > 0 || eAlpha > 0) {
            val totalBlackIntensity = maxOf(batteryIntensity, extraDimIntensity)
            val ratio = totalBlackIntensity
            red *= (1 - ratio)
            green *= (1 - ratio)
            blue *= (1 - ratio)
            alpha = maxOf(alpha, totalBlackIntensity * 0.85f)
        }

        val finalColor = Color.argb(
            (alpha * 255).toInt().coerceIn(0, 255),
            red.toInt().coerceIn(0, 255),
            green.toInt().coerceIn(0, 255),
            blue.toInt().coerceIn(0, 255)
        )
        overlayView?.setBackgroundColor(finalColor)
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                "overlay_service",
                "Screen Filter Service",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Keeps the screen filter active in the background"
            }
            val manager = getSystemService(NotificationManager::class.java)
            manager.createNotificationChannel(channel)
        }
    }

    private fun createNotification(): Notification {
        val stopIntent = Intent(this, OverlayService::class.java).apply {
            action = "STOP_SERVICE"
        }
        val stopPendingIntent = PendingIntent.getService(this, 0, stopIntent, PendingIntent.FLAG_IMMUTABLE)

        val mainIntent = Intent(this, MainActivity::class.java)
        val mainPendingIntent = PendingIntent.getActivity(this, 0, mainIntent, PendingIntent.FLAG_IMMUTABLE)

        return NotificationCompat.Builder(this, "overlay_service")
            .setContentTitle("Forced Dark Filter Active")
            .setContentText("Tap to configure or disable.")
            .setSmallIcon(R.drawable.ic_launcher_foreground) // Make sure this icon exists
            .setContentIntent(mainPendingIntent)
            .addAction(0, "Stop Filter", stopPendingIntent)
            .setOngoing(true)
            .build()
    }

    override fun onDestroy() {
        super.onDestroy()
        serviceJob.cancel()
        overlayView?.let {
            windowManager.removeView(it)
        }
    }

    override fun onBind(intent: Intent?): IBinder? = null
}
