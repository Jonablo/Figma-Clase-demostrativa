package expo.modules.appusage

import android.app.AppOpsManager
import android.app.usage.UsageStatsManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.ContextCompat
import expo.modules.kotlin.modules.Module
import expo.modules.kotlin.modules.ModuleDefinition
import java.util.Calendar

class ExpoAppusageModule : Module() {
  
  private var blockingOverlay: BlockingOverlay? = null
  private var forceTypingMonitor: ForceTypingMonitor? = null
  
  override fun definition() = ModuleDefinition {
    Name("ExpoAppusage")

    // ==================== FUNCIONES ORIGINALES ====================
    
    AsyncFunction("hasUsagePermission") {
      return@AsyncFunction hasUsageStatsPermission()
    }

    AsyncFunction("requestUsagePermission") {
      openUsageAccessSettings()
    }

    AsyncFunction("getAppUsageStats") { timeRange: String ->
      if (!hasUsageStatsPermission()) {
        throw Exception("Usage stats permission not granted")
      }
      val usageStats = getUsageStatsList(timeRange)
      return@AsyncFunction usageStats
    }

    AsyncFunction("getAppUsage") { packageName: String, timeRange: String ->
      if (!hasUsageStatsPermission()) {
        throw Exception("Usage stats permission not granted")
      }
      val usageStats = getSpecificAppUsage(packageName, timeRange)
      return@AsyncFunction usageStats
    }

    // ==================== NUEVAS FUNCIONES - OVERLAY ====================
    
    AsyncFunction("hasOverlayPermission") {
      return@AsyncFunction checkOverlayPermission()
    }

    AsyncFunction("requestOverlayPermission") {
      openOverlaySettings()
    }

    AsyncFunction("forceInstantBlock") { message: String ->
      if (!checkOverlayPermission()) {
        throw Exception("Overlay permission not granted")
      }
      showBlockingOverlay(message)
    }

    AsyncFunction("unblockDevice") {
      hideBlockingOverlay()
    }

    // ==================== NUEVAS FUNCIONES - FORCE TYPING ====================
    
    AsyncFunction("enableForceTyping") { threshold: Float ->
      if (forceTypingMonitor == null) {
        forceTypingMonitor = ForceTypingMonitor(context, threshold) { pressure ->
          sendEvent("onStressDetected", mapOf(
            "pressure" to pressure,
            "timestamp" to System.currentTimeMillis()
          ))
        }
      }
      forceTypingMonitor?.enable()
    }

    AsyncFunction("disableForceTyping") {
      forceTypingMonitor?.disable()
    }

    AsyncFunction("getForceTypingStatus") {
      return@AsyncFunction forceTypingMonitor?.isEnabled() ?: false
    }

    // ==================== NUEVAS FUNCIONES - APP GUARD SERVICE ====================
    
    AsyncFunction("setBlockList") { packages: List<String>, limitMinutes: Int ->
      val intent = Intent(context, AppGuardService::class.java).apply {
        putStringArrayListExtra("packages", ArrayList(packages))
        putExtra("limitMinutes", limitMinutes)
        action = AppGuardService.ACTION_START_MONITORING
      }
      
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        ContextCompat.startForegroundService(context, intent)
      } else {
        context.startService(intent)
      }
    }

    AsyncFunction("stopBlockList") {
      val intent = Intent(context, AppGuardService::class.java)
      context.stopService(intent)
    }

    AsyncFunction("isGuardServiceRunning") {
      return@AsyncFunction AppGuardService.isRunning()
    }

    // ==================== EVENTOS ====================
    
    Events("onStressDetected", "onAppBlocked", "onBlockListTriggered")
  }

  private val context
    get() = requireNotNull(appContext.reactContext)

  // ==================== FUNCIONES ORIGINALES ====================

  private fun hasUsageStatsPermission(): Boolean {
    return try {
      val appOps = context.getSystemService(Context.APP_OPS_SERVICE) as AppOpsManager
      val mode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
        @Suppress("DEPRECATION")
        appOps.unsafeCheckOpNoThrow(
          AppOpsManager.OPSTR_GET_USAGE_STATS,
          android.os.Process.myUid(),
          context.packageName
        )
      } else {
        @Suppress("DEPRECATION")
        appOps.checkOpNoThrow(
          AppOpsManager.OPSTR_GET_USAGE_STATS,
          android.os.Process.myUid(),
          context.packageName
        )
      }
      mode == AppOpsManager.MODE_ALLOWED
    } catch (e: Exception) {
      false
    }
  }

  private fun openUsageAccessSettings() {
    val intent = Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS)
    intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK
    context.startActivity(intent)
  }

  private fun getTimeRange(timeRange: String): Pair<Long, Long> {
    val calendar = Calendar.getInstance()
    val endTime = calendar.timeInMillis

    calendar.apply {
      when (timeRange) {
        "today" -> {
          set(Calendar.HOUR_OF_DAY, 0)
          set(Calendar.MINUTE, 0)
          set(Calendar.SECOND, 0)
          set(Calendar.MILLISECOND, 0)
        }
        "week" -> add(Calendar.DAY_OF_YEAR, -7)
        "month" -> add(Calendar.MONTH, -1)
        "year" -> add(Calendar.YEAR, -1)
        else -> add(Calendar.DAY_OF_YEAR, -1)
      }
    }

    val startTime = calendar.timeInMillis
    return Pair(startTime, endTime)
  }

  private fun getUsageStatsList(timeRange: String): List<Map<String, Any>> {
    val usageStatsManager = context.getSystemService(Context.USAGE_STATS_SERVICE) as UsageStatsManager
    val (startTime, endTime) = getTimeRange(timeRange)

    val usageStatsList = usageStatsManager.queryUsageStats(
      UsageStatsManager.INTERVAL_DAILY,
      startTime,
      endTime
    )

    val packageManager = context.packageManager
    val appUsageList = mutableListOf<Map<String, Any>>()

    usageStatsList
      ?.filter { it.totalTimeInForeground > 0 }
      ?.sortedByDescending { it.totalTimeInForeground }
      ?.forEach { usageStats ->
        try {
          val appInfo = packageManager.getApplicationInfo(usageStats.packageName, 0)
          val appName = packageManager.getApplicationLabel(appInfo).toString()

          appUsageList.add(
            mapOf(
              "packageName" to usageStats.packageName,
              "appName" to appName,
              "totalTimeInForeground" to usageStats.totalTimeInForeground,
              "firstTimeStamp" to usageStats.firstTimeStamp,
              "lastTimeStamp" to usageStats.lastTimeStamp,
              "lastTimeUsed" to usageStats.lastTimeUsed
            )
          )
        } catch (e: Exception) {
          // Ignorar apps que no se pueden resolver
        }
      }

    return appUsageList
  }

  private fun getSpecificAppUsage(packageName: String, timeRange: String): Map<String, Any>? {
    val usageStatsManager = context.getSystemService(Context.USAGE_STATS_SERVICE) as UsageStatsManager
    val (startTime, endTime) = getTimeRange(timeRange)

    val usageStatsList = usageStatsManager.queryUsageStats(
      UsageStatsManager.INTERVAL_DAILY,
      startTime,
      endTime
    )

    val usageStats = usageStatsList?.find { it.packageName == packageName }

    return if (usageStats != null && usageStats.totalTimeInForeground > 0) {
      try {
        val packageManager = context.packageManager
        val appInfo = packageManager.getApplicationInfo(packageName, 0)
        val appName = packageManager.getApplicationLabel(appInfo).toString()

        mapOf(
          "packageName" to usageStats.packageName,
          "appName" to appName,
          "totalTimeInForeground" to usageStats.totalTimeInForeground,
          "firstTimeStamp" to usageStats.firstTimeStamp,
          "lastTimeStamp" to usageStats.lastTimeStamp,
          "lastTimeUsed" to usageStats.lastTimeUsed
        )
      } catch (e: Exception) {
        null
      }
    } else {
      null
    }
  }

  // ==================== NUEVAS FUNCIONES - OVERLAY ====================

  private fun checkOverlayPermission(): Boolean {
    return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
      Settings.canDrawOverlays(context)
    } else {
      true
    }
  }

  private fun openOverlaySettings() {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
      val intent = Intent(
        Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
        Uri.parse("package:${context.packageName}")
      )
      intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK
      context.startActivity(intent)
    }
  }

  private fun showBlockingOverlay(message: String) {
    if (blockingOverlay == null) {
      blockingOverlay = BlockingOverlay(context)
    }
    blockingOverlay?.show(message)
    
    sendEvent("onAppBlocked", mapOf(
      "message" to message,
      "timestamp" to System.currentTimeMillis()
    ))
  }

  private fun hideBlockingOverlay() {
    blockingOverlay?.hide()
  }
}