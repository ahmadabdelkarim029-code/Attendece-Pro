package com.example.data

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao
interface AttendanceDao {
    // --- Student Queries ---
    @Query("SELECT * FROM students ORDER BY name ASC")
    fun getAllStudents(): Flow<List<Student>>

    @Query("SELECT * FROM students WHERE name LIKE '%' || :query || '%' OR classLevel LIKE '%' || :query || '%' ORDER BY name ASC")
    fun searchStudents(query: String): Flow<List<Student>>

    @Query("SELECT * FROM students WHERE id = :id LIMIT 1")
    suspend fun getStudentById(id: String): Student?

    @Query("SELECT max(id) FROM students")
    suspend fun getMaxStudentId(): String?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertStudent(student: Student)

    @Update
    suspend fun updateStudent(student: Student)

    @Delete
    suspend fun deleteStudent(student: Student)

    @Query("DELETE FROM students WHERE id = :id")
    suspend fun deleteStudentById(id: String)

    @Query("SELECT COUNT(*) FROM students")
    suspend fun getStudentCount(): Int

    // --- Session Queries ---
    @Query("SELECT * FROM attendance_sessions ORDER BY date DESC")
    fun getAllSessions(): Flow<List<AttendanceSession>>

    @Query("SELECT * FROM attendance_sessions WHERE id = :id LIMIT 1")
    suspend fun getSessionById(id: Int): AttendanceSession?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSession(session: AttendanceSession): Long

    @Update
    suspend fun updateSession(session: AttendanceSession)

    @Delete
    suspend fun deleteSession(session: AttendanceSession)

    // --- Attendance Record Queries ---
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRecords(records: List<AttendanceRecord>)

    @Query("DELETE FROM attendance_records WHERE sessionId = :sessionId")
    suspend fun deleteRecordsForSession(sessionId: Int)

    @Query("SELECT * FROM attendance_records")
    fun getAllRecords(): Flow<List<AttendanceRecord>>

    // --- Joins and Stats ---
    @Query("""
        SELECT s.id as studentId, s.name as studentName, s.classLevel as classLevel, s.parentPhone as parentPhone,
               COALESCE(r.status, '') as status
        FROM students s
        LEFT JOIN attendance_records r ON s.id = r.studentId AND r.sessionId = :sessionId
        ORDER BY s.name ASC
    """)
    fun getStudentAttendanceForSession(sessionId: Int): Flow<List<StudentAttendance>>

    @Query("""
        SELECT s.id as studentId, s.name as studentName, s.classLevel as classLevel, s.parentPhone as parentPhone,
               COALESCE(SUM(CASE WHEN r.status = 'حاضر' THEN 1 ELSE 0 END), 0) as presentCount,
               COALESCE(SUM(CASE WHEN r.status = 'غائب' THEN 1 ELSE 0 END), 0) as absentCount,
               MAX(CASE WHEN r.status = 'حاضر' THEN sn.date END) as lastPresentDate,
               MAX(CASE WHEN r.status = 'غائب' THEN sn.date END) as lastAbsentDate
        FROM students s
        LEFT JOIN attendance_records r ON s.id = r.studentId
        LEFT JOIN attendance_sessions sn ON r.sessionId = sn.id
        GROUP BY s.id
        ORDER BY s.name ASC
    """)
    fun getStudentsStats(): Flow<List<StudentStats>>

    @Query("DELETE FROM students")
    suspend fun deleteAllStudents()

    @Query("DELETE FROM attendance_sessions")
    suspend fun deleteAllSessions()

    @Query("DELETE FROM attendance_records")
    suspend fun deleteAllRecords()

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertStudentsList(students: List<Student>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSessionsList(sessions: List<AttendanceSession>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRecordsList(records: List<AttendanceRecord>)

    @Transaction
    suspend fun restoreDatabaseBackup(
        students: List<Student>,
        sessions: List<AttendanceSession>,
        records: List<AttendanceRecord>
    ) {
        deleteAllStudents()
        deleteAllSessions()
        deleteAllRecords()
        
        if (students.isNotEmpty()) insertStudentsList(students)
        if (sessions.isNotEmpty()) insertSessionsList(sessions)
        if (records.isNotEmpty()) insertRecordsList(records)
    }
}
