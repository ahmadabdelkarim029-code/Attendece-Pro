package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "students")
data class Student(
    @PrimaryKey val id: String, // format STD_0001, STD_0002...
    val name: String,
    val classLevel: String,
    val parentPhone: String? = null,
    val timestamp: Long = System.currentTimeMillis()
)
