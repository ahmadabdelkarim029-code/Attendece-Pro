package com.example.util

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.core.content.FileProvider
import com.example.data.Student
import com.example.data.AttendanceSession
import com.example.data.AttendanceRecord
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream

data class BackupData(
    val students: List<Student>,
    val sessions: List<AttendanceSession>,
    val records: List<AttendanceRecord>
)

object BackupHelper {

    private fun getBackupDir(context: Context): File {
        val dir = File(context.cacheDir, "backups")
        if (!dir.exists()) {
            dir.mkdirs()
        }
        return dir
    }

    fun exportToJsonFile(
        context: Context,
        students: List<Student>,
        sessions: List<AttendanceSession>,
        records: List<AttendanceRecord>
    ) {
        try {
            val sb = StringBuilder()
            sb.append("{\n")
            
            // Export Students
            sb.append("  \"students\": [\n")
            students.forEachIndexed { i, s ->
                sb.append("    {")
                sb.append("\"id\":\"${s.id}\",")
                sb.append("\"name\":\"${escape(s.name)}\",")
                sb.append("\"classLevel\":\"${escape(s.classLevel)}\",")
                sb.append("\"parentPhone\":${if (s.parentPhone == null) "null" else "\"${escape(s.parentPhone)}\""},")
                sb.append("\"timestamp\":${s.timestamp}")
                sb.append("}")
                if (i < students.size - 1) sb.append(",")
                sb.append("\n")
            }
            sb.append("  ],\n")
            
            // Export Sessions
            sb.append("  \"sessions\": [\n")
            sessions.forEachIndexed { i, s ->
                sb.append("    {")
                sb.append("\"id\":${s.id},")
                sb.append("\"date\":${s.date},")
                sb.append("\"title\":\"${escape(s.title)}\",")
                sb.append("\"isCompleted\":${s.isCompleted},")
                sb.append("\"presentCount\":${s.presentCount},")
                sb.append("\"absentCount\":${s.absentCount}")
                sb.append("}")
                if (i < sessions.size - 1) sb.append(",")
                sb.append("\n")
            }
            sb.append("  ],\n")
            
            // Export Records
            sb.append("  \"records\": [\n")
            records.forEachIndexed { i, r ->
                sb.append("    {")
                sb.append("\"sessionId\":${r.sessionId},")
                sb.append("\"studentId\":\"${r.studentId}\",")
                sb.append("\"status\":\"${escape(r.status)}\"")
                sb.append("}")
                if (i < records.size - 1) sb.append(",")
                sb.append("\n")
            }
            sb.append("  ]\n")
            sb.append("}")
            
            val fileName = "حضور_الطلاب_نسخة_احتياطية_${System.currentTimeMillis()}.json"
            val file = File(getBackupDir(context), fileName)
            val fos = FileOutputStream(file)
            fos.write(sb.toString().toByteArray(Charsets.UTF_8))
            fos.close()
            
            // Share file
            val authority = "com.aistudio.studentattendance.kxmpzq.fileprovider"
            val uri = FileProvider.getUriForFile(context, authority, file)
            
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "application/json"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_SUBJECT, "نسخة احتياطية لتطبيق حضور الطلاب")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            
            val chooser = Intent.createChooser(intent, "عرض النسخة الاحتياطية")
            chooser.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(chooser)
            
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    /**
     * Parses the JSON backup string and returns a structured BackupData.
     */
    fun importFromJson(jsonStr: String): BackupData {
        val root = JSONObject(jsonStr)
        
        val studentsList = mutableListOf<Student>()
        if (root.has("students")) {
            val arr = root.getJSONArray("students")
            for (i in 0 until arr.length()) {
                val obj = arr.getJSONObject(i)
                studentsList.add(Student(
                    id = obj.getString("id"),
                    name = obj.getString("name"),
                    classLevel = obj.getString("classLevel"),
                    parentPhone = if (obj.isNull("parentPhone")) null else obj.getString("parentPhone"),
                    timestamp = obj.optLong("timestamp", System.currentTimeMillis())
                ))
            }
        }
        
        val sessionsList = mutableListOf<AttendanceSession>()
        if (root.has("sessions")) {
            val arr = root.getJSONArray("sessions")
            for (i in 0 until arr.length()) {
                val obj = arr.getJSONObject(i)
                sessionsList.add(AttendanceSession(
                    id = obj.optInt("id", 0), // if restored, we can rewrite or use their ids
                    date = obj.getLong("date"),
                    title = obj.getString("title"),
                    isCompleted = obj.getBoolean("isCompleted"),
                    presentCount = obj.optInt("presentCount", 0),
                    absentCount = obj.optInt("absentCount", 0)
                ))
            }
        }

        val recordsList = mutableListOf<AttendanceRecord>()
        if (root.has("records")) {
            val arr = root.getJSONArray("records")
            for (i in 0 until arr.length()) {
                val obj = arr.getJSONObject(i)
                recordsList.add(AttendanceRecord(
                    sessionId = obj.getInt("sessionId"),
                    studentId = obj.getString("studentId"),
                    status = obj.getString("status")
                ))
            }
        }
        
        return BackupData(studentsList, sessionsList, recordsList)
    }

    /**
     * Reads a plain text JSON string from content URI
     */
    fun readUriContent(context: Context, uri: Uri): String? {
        return try {
            context.contentResolver.openInputStream(uri)?.use { inputStream ->
                inputStream.bufferedReader(Charsets.UTF_8).readText()
            }
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }

    private fun escape(text: String): String {
        return text.replace("\\", "\\\\")
            .replace("\"", "\\\"")
            .replace("\n", "\\n")
            .replace("\r", "\\r")
            .replace("\t", "\\t")
    }
}
