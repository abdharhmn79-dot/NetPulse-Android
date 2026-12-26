package com.netpulse.monitor.domain.model

enum class SpeedUnit {
    BYTES, // KB/s, MB/s
    BITS   // Kbps, Mbps
}

enum class ThemeMode {
    SYSTEM,
    DARK,
    LIGHT
}

enum class AppLanguage(val tag: String) {
    SYSTEM(""),
    ARABIC("ar"),
    ENGLISH("en")
}

enum class TimeRange {
    TODAY,
    LAST_7_DAYS,
    LAST_30_DAYS,
    BILLING_CYCLE
}

enum class NetworkFilter {
    ALL,
    WIFI,
    MOBILE
}

enum class AppSortOrder {
    TOTAL_DESC,
    MOBILE_DESC,
    WIFI_DESC,
    NAME_ASC
}

enum class ConnectionType {
    WIFI,
    MOBILE_5G,
    MOBILE_4G,
    MOBILE_3G,
    MOBILE_2G,
    ETHERNET,
    OTHER,
    NONE
}

data class SpeedSnapshot(
    val timestampMs: Long = System.currentTimeMillis(),
    val downloadBytesPerSec: Long = 0L,
    val uploadBytesPerSec: Long = 0L,
    val mobileDownloadBytesPerSec: Long = 0L,
    val mobileUploadBytesPerSec: Long = 0L,
    val wifiDownloadBytesPerSec: Long = 0L,
    val wifiUploadBytesPerSec: Long = 0L
) {
    val totalBytesPerSec: Long
        get() = downloadBytesPerSec + uploadBytesPerSec
}

data class NetworkDetails(
    val isConnected: Boolean = false,
    val connectionType: ConnectionType = ConnectionType.NONE,
    val isVpnActive: Boolean = false,
    val networkLabel: String = "",
    val signalStrengthDbm: Int? = null,
    val signalLevel: Int = 0, // 0..4
    val linkSpeedMbps: Int? = null,
    val frequencyMhz: Int? = null,
    val localIp: String? = null,
    val isMetered: Boolean = false
)

data class UsageTotals(
    val wifiRxBytes: Long = 0L,
    val wifiTxBytes: Long = 0L,
    val mobileRxBytes: Long = 0L,
    val mobileTxBytes: Long = 0L
) {
    val wifiTotalBytes: Long get() = wifiRxBytes + wifiTxBytes
    val mobileTotalBytes: Long get() = mobileRxBytes + mobileTxBytes
    val combinedTotalBytes: Long get() = wifiTotalBytes + mobileTotalBytes
}

data class DailyUsage(
    val dayStartMillis: Long,
    val label: String,
    val wifiBytes: Long,
    val mobileBytes: Long
) {
    val totalBytes: Long get() = wifiBytes + mobileBytes
}

data class AppDataUsage(
    val packageName: String,
    val appName: String,
    val uid: Int,
    val isSystemApp: Boolean,
    val wifiRxBytes: Long,
    val wifiTxBytes: Long,
    val mobileRxBytes: Long,
    val mobileTxBytes: Long,
    val foregroundBytes: Long,
    val backgroundBytes: Long
) {
    val wifiTotalBytes: Long get() = wifiRxBytes + wifiTxBytes
    val mobileTotalBytes: Long get() = mobileRxBytes + mobileTxBytes
    val totalBytes: Long get() = wifiTotalBytes + mobileTotalBytes
}

data class AppSettings(
    val monitorEnabled: Boolean = true,
    val startOnBoot: Boolean = true,
    val refreshIntervalMs: Long = 1000L,
    val speedUnit: SpeedUnit = SpeedUnit.BYTES,
    val showStatusBarIcon: Boolean = true,
    val showDailyUsageInNotification: Boolean = true,
    val overlayEnabled: Boolean = false,
    val overlayOpacity: Float = 0.88f,
    val monthlyMobileLimitGb: Float = 20f,
    val dailyMobileAlertMb: Int = 1024,
    val billingCycleStartDay: Int = 1,
    val alertThresholdPercent: Int = 80,
    val themeMode: ThemeMode = ThemeMode.DARK,
    val language: AppLanguage = AppLanguage.SYSTEM,
    val lastAlertMonthKey: String = "",
    val lastDailyAlertDayKey: String = ""
)

enum class SpeedTestPhase {
    IDLE,
    PING,
    DOWNLOAD,
    UPLOAD,
    DONE,
    ERROR
}

data class SpeedTestState(
    val phase: SpeedTestPhase = SpeedTestPhase.IDLE,
    val progress: Float = 0f,
    val currentSpeedMbps: Float = 0f,
    val pingMs: Float = 0f,
    val jitterMs: Float = 0f,
    val downloadMbps: Float = 0f,
    val uploadMbps: Float = 0f,
    val networkLabel: String = "",
    val errorMessage: String? = null
)

data class SpeedTestResultItem(
    val id: Long = 0,
    val timestampMs: Long,
    val downloadMbps: Float,
    val uploadMbps: Float,
    val pingMs: Float,
    val jitterMs: Float,
    val networkType: String
)
