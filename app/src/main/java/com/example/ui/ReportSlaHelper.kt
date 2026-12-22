package com.example.ui

import com.example.model.DispatchReport
import com.example.model.ReportIssueType
import com.example.model.ReportSeverity
import com.example.model.ReportStatus
import com.example.model.WasteReport

object ReportSlaHelper {

    fun ticketCode(reportId: String): String {
        val clean = reportId.replace(Regex("[^a-zA-Z0-9]"), "").uppercase()
        val tail = if (clean.length >= 6) clean.takeLast(6) else clean.padStart(6, '0')
        return "MK-$tail"
    }

    fun targetHours(issueType: ReportIssueType, severity: ReportSeverity): Int = when {
        issueType == ReportIssueType.GARBAGE_BURNING -> 4
        issueType == ReportIssueType.DRAIN_BLOCKAGE -> 8
        issueType == ReportIssueType.WATER_LEAK -> 8
        severity == ReportSeverity.HIGH -> 12
        severity == ReportSeverity.MEDIUM -> 24
        else -> 48
    }

    fun remainingHours(
        createdAtMillis: Long,
        issueType: ReportIssueType,
        severity: ReportSeverity,
        nowMillis: Long = System.currentTimeMillis()
    ): Int {
        if (createdAtMillis <= 0L) return targetHours(issueType, severity)
        val deadline = createdAtMillis + targetHours(issueType, severity) * 3_600_000L
        return ((deadline - nowMillis) / 3_600_000L).toInt()
    }

    fun isOverdue(report: DispatchReport, nowMillis: Long = System.currentTimeMillis()): Boolean {
        val status = ReportStatus.fromRaw(report.status).normalized()
        if (status == ReportStatus.CLEANED) return false
        val createdMs = report.createdAt?.toDate()?.time ?: return false
        return remainingHours(
            createdAtMillis = createdMs,
            issueType = ReportIssueType.fromRaw(report.issueType),
            severity = ReportSeverity.fromRaw(report.severity),
            nowMillis = nowMillis
        ) < 0
    }

    fun isOverdue(report: WasteReport, status: ReportStatus, nowMillis: Long = System.currentTimeMillis()): Boolean {
        if (status == ReportStatus.CLEANED) return false
        val createdMs = report.createdAt?.toDate()?.time ?: return false
        return remainingHours(
            createdAtMillis = createdMs,
            issueType = ReportIssueType.fromRaw(report.issueType),
            severity = ReportSeverity.fromRaw(report.severity),
            nowMillis = nowMillis
        ) < 0
    }
}
