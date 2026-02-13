package expo.modules.appusage

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.app.usage.UsageStatsManager
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import androidx.core.app.NotificationCompat
import java.util.Calendar

class AppGuardService : Service() {

  private val handler = Handler(Looper.getMainLooper())
  private var monitoringRunnable: Runnable? = null
  private var blockList: List<String> = emptyList()
  private var limitMinutes: Int = 0
  private var blockingOverlay: BlockingOverlay? = null

  companion object {
    const val ACTION_START_MONITORING = "START_MONITORING"
    const val CHANNEL_ID = "AppGuardChannel"
    const val NOTIFICATION_ID = 1001
    
    private var running = false
    
    fun isRunning(): Boolean = running
  }

  override fun onCreate() {
    super.onCreate()
    running = true
    createNotificationChannel()
    blockingOverlay = BlockingOverlay(applicationContext)
  }

  override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
    if (intent?.action == ACTION_START_MONITORING) {
      blockList = intent.getStringArrayListExtra("packages") ?: emptyList()
      limitMinutes = intent.getIntExtra("limitMinutes", 60)
      
      startForeground(NOTIFICATION_ID, createNotification())
      startMonitoring()
    }
    
    return START_STICKY
  }

  private fun startMonitoring() {
    monitoringRunnable = object : Runnable {
      override fun run() {
        checkAppUsage()
        handler.postDelayed(this, 30_000) // 30 segundos
      }
    }
    handler.post(monitoringRunnable!!)
  }

  private fun checkAppUsage() {
    val usageStatsManager = getSystemService(Context.USAGE_STATS_SERVICE) as UsageStatsManager
    val calendar = Calendar.getInstance()
    val endTime = calendar.timeInMillis
    
    calendar.apply {
      set(Calendar.HOUR_OF_DAY, 0)
      set(Calendar.MINUTE, 0)
      set(Calendar.SECOND, 0)
      set(Calendar.MILLISECOND, 0)
    }
    val startTime = calendar.timeInMillis

    val usageStatsList = usageStatsManager.queryUsageStats(
      UsageStatsManager.INTERVAL_DAILY,
      startTime,
      endTime
    )

    val limitMillis = limitMinutes * 60 * 1000L

    usageStatsList?.forEach { usageStats ->
      if (blockList.contains(usageStats.packageName)) {
        if (usageStats.totalTimeInForeground > limitMillis) {
          val minutes = usageStats.totalTimeInForeground / 60000
          blockingOverlay?.show(
            "Has excedido el límite de $limitMinutes minutos.\n" +
            "Tiempo usado: $minutes minutos.\n\n" +
            "Toma un descanso 🧘"
          )
        }
      }
    }
  }

  private fun createNotificationChannel() {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
      val channel = NotificationChannel(
        CHANNEL_ID,
        "App Guard Service",
        NotificationManager.IMPORTANCE_LOW
      ).apply {
        description = "Monitorea el uso de aplicaciones"
      }
      
      val notificationManager = getSystemService(NotificationManager::class.java)
      notificationManager.createNotificationChannel(channel)
    }
  }

  private fun createNotification(): Notification {
    return NotificationCompat.Builder(this, CHANNEL_ID)
      .setContentTitle("Digital Pause Activo")
      .setContentText("Monitoreando uso de aplicaciones...")
      .setSmallIcon(android.R.drawable.ic_lock_idle_lock)
      .setPriority(NotificationCompat.PRIORITY_LOW)
      .build()
  }

  override fun onDestroy() {
    super.onDestroy()
    running = false
    monitoringRunnable?.let { handler.removeCallbacks(it) }
    blockingOverlay?.hide()
  }

  override fun onBind(intent: Intent?): IBinder? = null
}