package com.example.data

import kotlinx.coroutines.flow.Flow
import java.io.InputStream
import java.io.OutputStream

class AttendanceRepository(private val dao: AttendanceDao) {

    val allStudents: Flow<List<Student>> = dao.getAllStudents()
    val allSessions: Flow<List<AttendanceSession>> = dao.getAllSessions()
    val studentsStats: Flow<List<StudentStats>> = dao.getStudentsStats()
    val allRecords: Flow<List<AttendanceRecord>> = dao.getAllRecords()

    fun searchStudents(query: String): Flow<List<Student>> = dao.searchStudents(query)

    suspend fun getStudentById(id: String): Student? = dao.getStudentById(id)

    suspend fun generateNextStudentId(): String {
        val maxIdStr = dao.getMaxStudentId() ?: return "STD_0001"
        return try {
            val numericPart = maxIdStr.substringAfter("STD_").toInt()
            val nextNum = numericPart + 1
            "STD_" + String.format("%04d", nextNum)
        } catch (e: Exception) {
            val count = dao.getStudentCount()
            "STD_" + String.format("%04d", count + 1)
        }
    }

    suspend fun insertStudent(student: Student) = dao.insertStudent(student)

    suspend fun updateStudent(student: Student) = dao.updateStudent(student)

    suspend fun deleteStudent(student: Student) = dao.deleteStudent(student)

    suspend fun deleteStudentById(id: String) = dao.deleteStudentById(id)

    suspend fun getStudentCount(): Int = dao.getStudentCount()

    // --- Sessions ---
    suspend fun getSessionById(id: Int): AttendanceSession? = dao.getSessionById(id)

    suspend fun insertSession(session: AttendanceSession): Int {
        return dao.insertSession(session).toInt()
    }

    suspend fun updateSession(session: AttendanceSession) = dao.updateSession(session)

    suspend fun deleteSession(session: AttendanceSession) = dao.deleteSession(session)

    // --- Records ---
    fun getStudentAttendanceForSession(sessionId: Int): Flow<List<StudentAttendance>> {
        return dao.getStudentAttendanceForSession(sessionId)
    }

    suspend fun saveAttendanceRecords(records: List<AttendanceRecord>, session: AttendanceSession) {
        // Under a manual or sequential operation:
        // 1. Delete old records for this session to rewrite them
        dao.deleteRecordsForSession(session.id)
        // 2. Insert new list
        dao.insertRecords(records)
        // 3. Update the session counts and completion state
        dao.updateSession(session)
    }

    suspend fun restoreDatabaseBackup(backup: com.example.util.BackupData) {
        dao.restoreDatabaseBackup(backup.students, backup.sessions, backup.records)
    }
}
