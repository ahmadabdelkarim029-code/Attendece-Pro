package com.example.data

data class StudentStats(
    val studentId: String,
    val studentName: String,
    val classLevel: String,
    val parentPhone: String?,
    val presentCount: Int,
    val absentCount: Int,
    val lastPresentDate: Long? = null,
    val lastAbsentDate: Long? = null
)
