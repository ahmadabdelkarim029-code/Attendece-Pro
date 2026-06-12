package com.example.data

data class StudentAttendance(
    val studentId: String,
    val studentName: String,
    val classLevel: String,
    val parentPhone: String?,
    val status: String // "حاضر", "غائب", or empty string
)
