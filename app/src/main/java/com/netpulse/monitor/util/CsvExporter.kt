package com.netpulse.monitor.util

import android.content.Context
import android.content.Intent
import androidx.core.content.FileProvider
import com.netpulse.monitor.domain.model.AppDataUsage
import com.netpulse.monitor.domain.model.DailyUsage
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object CsvExporter {

    fun exportUsageReport(
        context: Context,
        dailyList: List<DailyUsage>,
        appList: List<AppDataUsage>
    ): Intent? {
        if (dailyList.isEmpty() && appList.isEmpty()) return null

        val exportDir = File(context.cacheDir, "exports").apply { mkdirs() }
        val stamp = SimpleDateFormat("yyyyMMdd_HHmm", Locale.US).format(Date())
        val csvFile = File(exportDir, "netpulse_report_$stamp.csv")

        val sb = StringBuilder()
        sb.appendLine("# NetPulse Usage Report ($stamp)")
        sb.appendLine()
        sb.appendLine("Section,Date/App,Package,WiFi_Bytes,Mobile_Bytes,Total_Bytes,WiFi_Readable,Mobile_Readable,Total_Readable")

        dailyList.forEach { day ->
            sb.appendLine(
                "Daily,${escape(day.label)},-,${day.wifiBytes},${day.mobileBytes},${day.totalBytes}," +
                    "${escape(FormatUtils.formatBytes(day.wifiBytes))}," +
                    "${escape(FormatUtils.formatBytes(day.mobileBytes))}," +
                    escape(FormatUtils.formatBytes(day.totalBytes))
            )
        }

        appList.forEach { app ->
            sb.appendLine(
                "App,${escape(app.appName)},${escape(app.packageName)},${app.wifiTotalBytes},${app.mobileTotalBytes},${app.totalBytes}," +
                    "${escape(FormatUtils.formatBytes(app.wifiTotalBytes))}," +
                    "${escape(FormatUtils.formatBytes(app.mobileTotalBytes))}," +
                    escape(FormatUtils.formatBytes(app.totalBytes))
            )
        }

        csvFile.writeText(sb.toString(), Charsets.UTF_8)

        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            csvFile
        )

        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/csv"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, "NetPulse Usage Report")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }

        return Intent.createChooser(shareIntent, "Export CSV").apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
    }

    private fun escape(value: String): String {
        val cleaned = value.replace("\"", "\"\"")
        return if (cleaned.contains(',') || cleaned.contains('"') || cleaned.contains('\n')) {
            "\"$cleaned\""
        } else {
            cleaned
        }
    }
}
