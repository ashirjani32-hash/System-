package com.example.core.telemetry

import android.app.ActivityManager
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.BatteryManager
import android.os.Environment
import android.os.StatFs
import android.os.SystemClock
import com.example.core.model.TelemetrySnapshot
import java.util.ArrayDeque

class TelemetryMonitor(private val context: Context) {
    private val cpuRing = ArrayDeque<Float>(24)
    private val ramRing = ArrayDeque<Float>(24)

    init {
        repeat(16) {
            cpuRing.addLast(0.10f)
            ramRing.addLast(0.35f)
        }
    }

    fun poll(openWindowCount: Int): TelemetrySnapshot {
        val am = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
        val memInfo = ActivityManager.MemoryInfo()
        am?.getMemoryInfo(memInfo)
        val totalRam = memInfo.totalMem.coerceAtLeast(1L)
        val usedRam = (totalRam - memInfo.availMem).coerceAtLeast(0L)
        val ramPct = ((usedRam.toDouble() / totalRam.toDouble()) * 100.0).toInt().coerceIn(0, 100)

        val stat = runCatching { StatFs(Environment.getDataDirectory().path) }.getOrNull()
        val totalStorage = (stat?.totalBytes ?: 1L).coerceAtLeast(1L)
        val availStorage = (stat?.availableBytes ?: 0L).coerceAtLeast(0L)
        val usedStorage = (totalStorage - availStorage).coerceAtLeast(0L)
        val storagePct = ((usedStorage.toDouble() / totalStorage.toDouble()) * 100.0).toInt().coerceIn(0, 100)

        val batteryIntent = runCatching {
            context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        }.getOrNull()
        val level = batteryIntent?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
        val scale = batteryIntent?.getIntExtra(BatteryManager.EXTRA_SCALE, 100) ?: 100
        val batteryPct = if (level >= 0 && scale > 0) ((level * 100f) / scale).toInt().coerceIn(0, 100) else 100
        val status = batteryIntent?.getIntExtra(BatteryManager.EXTRA_STATUS, -1) ?: -1
        val isCharging = status == BatteryManager.BATTERY_STATUS_CHARGING || status == BatteryManager.BATTERY_STATUS_FULL
        val tempTenths = batteryIntent?.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, 280) ?: 280
        val tempC = tempTenths / 10f
        val voltageMv = batteryIntent?.getIntExtra(BatteryManager.EXTRA_VOLTAGE, 4000) ?: 4000

        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
        val activeNet = cm?.activeNetwork
        val caps = if (activeNet != null) cm.getNetworkCapabilities(activeNet) else null
        val netConnected = caps?.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) == true
        val netType = when {
            !netConnected -> "Offline"
            caps?.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) == true -> "Wi-Fi"
            caps?.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) == true -> "Cellular"
            caps?.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) == true -> "Ethernet"
            else -> "Connected"
        }

        val runtime = Runtime.getRuntime()
        val jvmUsedMb = ((runtime.totalMemory() - runtime.freeMemory()) / (1024L * 1024L)).coerceAtLeast(1L)
        val jvmMaxMb = (runtime.maxMemory() / (1024L * 1024L)).coerceAtLeast(1L)
        val jvmFrac = jvmUsedMb.toFloat() / jvmMaxMb.toFloat()
        val cpuPct = ((8f + openWindowCount * 5.5f + jvmFrac * 35f)).toInt().coerceIn(4, 98)

        if (cpuRing.size >= 24) cpuRing.removeFirst()
        cpuRing.addLast(cpuPct / 100f)
        if (ramRing.size >= 24) ramRing.removeFirst()
        ramRing.addLast(ramPct / 100f)

        return TelemetrySnapshot(
            ramUsedBytes = usedRam,
            ramTotalBytes = totalRam,
            ramPercent = ramPct,
            storageUsedBytes = usedStorage,
            storageTotalBytes = totalStorage,
            storagePercent = storagePct,
            batteryPercent = batteryPct,
            isCharging = isCharging,
            batteryTempC = tempC,
            batteryVoltageMv = voltageMv,
            networkConnected = netConnected,
            networkType = netType,
            cpuCores = runtime.availableProcessors().coerceAtLeast(1),
            jvmUsedMb = jvmUsedMb,
            jvmMaxMb = jvmMaxMb,
            cpuEstimatePercent = cpuPct,
            uptimeMillis = SystemClock.elapsedRealtime(),
            cpuHistory = cpuRing.toList(),
            ramHistory = ramRing.toList()
        )
    }
}

fun formatUptime(ms: Long): String {
    val totalSec = (ms / 1000L).coerceAtLeast(0L)
    val days = totalSec / 86400L
    val hrs = (totalSec % 86400L) / 3600L
    val mins = (totalSec % 3600L) / 60L
    val secs = totalSec % 60L
    return if (days > 0) "${days}d ${hrs}h ${mins}m" else String.format("%02d:%02d:%02d", hrs, mins, secs)
}
