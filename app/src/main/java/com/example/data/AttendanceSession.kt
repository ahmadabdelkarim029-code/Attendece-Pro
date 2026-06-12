package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "attendance_sessions")
data class AttendanceSession(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val date: Long = System.currentTimeMillis(),
    val title: String,
    val isCompleted: Boolean = false,
    val presentCount: Int = 0,
    val absentCount: Int = 0
)
