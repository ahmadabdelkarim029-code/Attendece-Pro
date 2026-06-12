package com.example.ui

import android.app.Application
import android.content.Context
import android.net.Uri
import android.os.Vibrator
import android.os.VibrationEffect
import android.os.Build
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.*
import com.example.util.BackupHelper
import com.example.util.FileExportHelper
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

class AttendanceViewModel(application: Application, private val repository: AttendanceRepository) : AndroidViewModel(application) {

    val searchQuery = MutableStateFlow("")
    
    // Core state flows from database
    val students: StateFlow<List<Student>> = repository.allStudents
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val sessions: StateFlow<List<AttendanceSession>> = repository.allSessions
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val studentsStats: StateFlow<List<StudentStats>> = repository.studentsStats
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Combined search flow
    val searchedStudents: StateFlow<List<Student>> = combine(students, searchQuery) { list, query ->
        if (query.isBlank()) {
            list
        } else {
            list.filter { 
                it.name.contains(query, ignoreCase = true) || 
                it.classLevel.contains(query, ignoreCase = true) ||
                it.id.contains(query, ignoreCase = true)
            }
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Active scan session states
    private val _activeSession = MutableStateFlow<AttendanceSession?>(null)
    val activeSession: StateFlow<AttendanceSession?> = _activeSession.asStateFlow()

    private val _scannedStudentIds = MutableStateFlow<Set<String>>(emptySet())
    val scannedStudentIds: StateFlow<Set<String>> = _scannedStudentIds.asStateFlow()

    private val _scannedStudentName = MutableStateFlow<String?>(null)
    val scannedStudentName: StateFlow<String?> = _scannedStudentName.asStateFlow()

    // History Session Details State
    private val _selectedSessionId = MutableStateFlow<Int?>(null)
    val selectedSessionId: StateFlow<Int?> = _selectedSessionId.asStateFlow()

    @OptIn(experimental = kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    val selectedSessionAttendance: StateFlow<List<StudentAttendance>> = _selectedSessionId
        .flatMapLatest { sessionId ->
            if (sessionId != null) {
                repository.getStudentAttendanceForSession(sessionId)
            } else {
                flowOf(emptyList())
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // UI feedback
    private val _uiMessage = MutableSharedFlow<String>()
    val uiMessage: SharedFlow<String> = _uiMessage.asSharedFlow()

    fun showMessage(msg: String) {
        viewModelScope.launch {
            _uiMessage.emit(msg)
        }
    }

    // --- Student Actions ---
    fun addStudent(name: String, classLevel: String, parentPhone: String?) {
        viewModelScope.launch {
            try {
                val nextId = repository.generateNextStudentId()
                val student = Student(
                    id = nextId,
                    name = name.trim(),
                    classLevel = classLevel.trim(),
                    parentPhone = if (parentPhone.orEmpty().isBlank()) null else parentPhone!!.trim()
                )
                repository.insertStudent(student)
                _uiMessage.emit("تم إضافة الطالب نجاح بالرقم: $nextId")
            } catch (e: Exception) {
                _uiMessage.emit("خطأ أثناء إضافة الطالب")
            }
        }
    }

    fun updateStudent(student: Student) {
        viewModelScope.launch {
            try {
                repository.updateStudent(student)
                _uiMessage.emit("تم تحديث بيانات الطالب بنجاح")
            } catch (e: Exception) {
                _uiMessage.emit("خطأ أثناء تحديث بيانات الطالب")
            }
        }
    }

    fun deleteStudent(student: Student) {
        viewModelScope.launch {
            try {
                repository.deleteStudent(student)
                _uiMessage.emit("تم حذف الطالب بنجاح")
            } catch (e: Exception) {
                _uiMessage.emit("خطأ أثناء حذف الطالب")
            }
        }
    }

    // --- Session / Scanning Actions ---
    fun startNewSession(title: String) {
        viewModelScope.launch {
            try {
                val session = AttendanceSession(title = title.trim(), isCompleted = false)
                val id = repository.insertSession(session)
                _activeSession.value = session.copy(id = id)
                _scannedStudentIds.value = emptySet()
                _scannedStudentName.value = null
                _uiMessage.emit("تم بدء الحصة: ${session.title}")
            } catch (e: Exception) {
                _uiMessage.emit("فشل في بدء حصة جديدة")
            }
        }
    }

    fun cancelActiveSession() {
        viewModelScope.launch {
            val session = _activeSession.value
            if (session != null) {
                repository.deleteSession(session)
                _activeSession.value = null
                _scannedStudentIds.value = emptySet()
                _scannedStudentName.value = null
                _uiMessage.emit("تم إلغاء الحصة الحالية")
            }
        }
    }

    fun scanStudentQR(studentCode: String): Boolean {
        val currentSession = _activeSession.value ?: return false
        
        // Find if student exists in the system
        val student = students.value.find { it.id == studentCode }
        if (student == null) {
            viewModelScope.launch {
                _uiMessage.emit("رمز طالب غير مسجل!")
            }
            return false
        }

        // Prevent double registering
        if (_scannedStudentIds.value.contains(studentCode)) {
            return false // already scanned
        }

        // Add to scanned list
        val updated = _scannedStudentIds.value.toMutableSet()
        updated.add(studentCode)
        _scannedStudentIds.value = updated
        _scannedStudentName.value = student.name
        
        // Trigger vibration feedback
        vibrateFeedback()
        return true
    }

    fun clearScannedNameMessage() {
        _scannedStudentName.value = null
    }

    fun finishActiveSession() {
        viewModelScope.launch {
            val session = _activeSession.value ?: return@launch
            val allStudentsList = students.value
            
            if (allStudentsList.isEmpty()) {
                _uiMessage.emit("لا يوجد طلاب مسجلون لحفظ غيابهم!")
                return@launch
            }

            val scannedIds = _scannedStudentIds.value
            val presentCount = scannedIds.size
            val absentCount = allStudentsList.size - presentCount

            // Create attendance records
            val records = allStudentsList.map { student ->
                val status = if (scannedIds.contains(student.id)) "حاضر" else "غائب"
                AttendanceRecord(
                    sessionId = session.id,
                    studentId = student.id,
                    status = status
                )
            }

            val completedSession = session.copy(
                isCompleted = true,
                presentCount = presentCount,
                absentCount = absentCount
            )

            repository.saveAttendanceRecords(records, completedSession)
            
            // Clean active state
            _activeSession.value = null
            _scannedStudentIds.value = emptySet()
            _scannedStudentName.value = null
            _uiMessage.emit("تم إنهاء الحصة بنجاح وحفظ السجل.")
        }
    }

    fun selectSessionForDetails(sessionId: Int?) {
        _selectedSessionId.value = sessionId
    }

    // --- Export Actions ---
    fun exportToExcel() {
        FileExportHelper.exportStatsToCSV(getApplication(), studentsStats.value)
    }

    fun exportToPDF() {
        FileExportHelper.exportStatsToPDF(getApplication(), studentsStats.value)
    }

    fun printAllQRSheets() {
        FileExportHelper.printQRSheetsToPDF(getApplication(), students.value)
    }

    // --- Backup & Restore Actions ---
    fun exportBackup() {
        viewModelScope.launch {
            try {
                val recs = repository.allRecords.first()
                BackupHelper.exportToJsonFile(getApplication(), students.value, sessions.value, recs)
            } catch (e: Exception) {
                _uiMessage.emit("فشل تصدير النسخة الاحتياطية")
            }
        }
    }

    fun importBackup(uri: Uri) {
        viewModelScope.launch {
            try {
                val jsonStr = BackupHelper.readUriContent(getApplication(), uri)
                if (jsonStr == null) {
                    _uiMessage.emit("تعذر قراءة ملف النسخة الاحتياطية")
                    return@launch
                }
                val backupData = BackupHelper.importFromJson(jsonStr)
                repository.restoreDatabaseBackup(backupData)
                _uiMessage.emit("تم استعادة النسخة الاحتياطية بنجاح!")
            } catch (e: Exception) {
                e.printStackTrace()
                _uiMessage.emit("فشل استيراد النسخة الاحتياطية: ${e.localizedMessage}")
            }
        }
    }

    private fun vibrateFeedback() {
        try {
            val vibrator = getApplication<Application>().getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vibrator.vibrate(VibrationEffect.createOneShot(120, VibrationEffect.DEFAULT_AMPLITUDE))
            } else {
                @Suppress("DEPRECATION")
                vibrator.vibrate(120)
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }
}

// ViewModel Factory
class AttendanceViewModelFactory(
    private val application: Application,
    private val repository: AttendanceRepository
) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(AttendanceViewModel::class.java)) {
            @Suppress("UNCHECKED_CAST")
            return AttendanceViewModel(application, repository) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}
