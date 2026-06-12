package com.example.data

import androidx.room.Entity

@Entity(
    tableName = "attendance_records",
    primaryKeys = ["sessionId", "studentId"]
)
data class AttendanceRecord(
    val sessionId: Int,
    val studentId: String,
    val status: String // "حاضر" or "غائب"
)
