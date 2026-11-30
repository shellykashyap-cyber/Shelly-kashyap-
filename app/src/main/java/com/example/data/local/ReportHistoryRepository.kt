package com.example.data.local

import kotlinx.coroutines.flow.Flow

class ReportHistoryRepository(private val reportDao: ReportDao) {
    val allReports: Flow<List<ReportEntity>> = reportDao.getAllReports()

    suspend fun saveReport(report: ReportEntity): Long {
        return reportDao.insertReport(report)
    }

    suspend fun deleteReport(id: Long) {
        reportDao.deleteReportById(id)
    }

    suspend fun clearAll() {
        reportDao.clearAllReports()
    }
}
