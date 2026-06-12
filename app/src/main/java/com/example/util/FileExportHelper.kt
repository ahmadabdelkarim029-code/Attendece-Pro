package com.example.util

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.pdf.PdfDocument
import androidx.core.content.FileProvider
import com.example.data.Student
import com.example.data.StudentStats
import com.example.data.AttendanceSession
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object FileExportHelper {

    // Share helper
    private fun shareFile(context: Context, file: File, mimeType: String, title: String) {
        val authority = "com.aistudio.studentattendance.kxmpzq.fileprovider"
        val uri = FileProvider.getUriForFile(context, authority, file)
        
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = mimeType
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, title)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        
        val chooser = Intent.createChooser(intent, title)
        // Adjust for activity starting flags in non-activity contexts if necessary
        chooser.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(chooser)
    }

    private fun getExportDir(context: Context): File {
        val dir = File(context.cacheDir, "exports")
        if (!dir.exists()) {
            dir.mkdirs()
        }
        return dir
    }

    /**
     * Exports StudentStats list to Excel-compatible CSV with UTF-8 BOM
     */
    fun exportStatsToCSV(context: Context, stats: List<StudentStats>) {
        try {
            val fileName = "تقرير_حضور_الطلاب_${System.currentTimeMillis()}.csv"
            val file = File(getExportDir(context), fileName)
            val fos = FileOutputStream(file)
            
            // Write UTF-8 BOM so Excel opens Arabic correctly
            fos.write(byteArrayOf(0xEF.toByte(), 0xBB.toByte(), 0xBF.toByte()))
            
            val writer = fos.writer(Charsets.UTF_8)
            // Header
            writer.write("رمز الطالب,الاسم بالكامل,الصف الدراسي,رقم ولي الأمر,عدد مرات الحضور,عدد مرات الغياب,نسبة الحضور\n")
            
            for (item in stats) {
                val total = item.presentCount + item.absentCount
                val percentage = if (total > 0) {
                    "${(item.presentCount * 100f / total).toInt()}%"
                } else {
                    "0%"
                }
                
                val line = "${item.studentId}," +
                        "${item.studentName.replace(",", " ")}," +
                        "${item.classLevel.replace(",", " ")}," +
                        "${(item.parentPhone ?: "غير متوفر").replace(",", " ")}," +
                        "${item.presentCount}," +
                        "${item.absentCount}," +
                        "$percentage\n"
                writer.write(line)
            }
            writer.flush()
            writer.close()
            fos.close()
            
            shareFile(context, file, "text/csv", "مشاركة تقرير Excel")
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    /**
     * Exports StudentStats list to a beautiful PDF Report
     */
    fun exportStatsToPDF(context: Context, stats: List<StudentStats>) {
        val pdfDocument = PdfDocument()
        val paint = Paint()
        val textPaint = Paint().apply {
            color = Color.BLACK
            textSize = 12f
            isAntiAlias = true
        }
        
        // Page specification (A4 size is 595 x 842 points)
        val pageWidth = 595
        val pageHeight = 842
        
        var recordIndex = 0
        val itemsPerPage = 20
        var pageNumber = 1
        
        val sdf = SimpleDateFormat("yyyy/MM/dd HH:mm", Locale("ar"))
        val currentDateStr = sdf.format(Date())
        
        while (recordIndex < stats.size || stats.isEmpty()) {
            val pageInfo = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber).create()
            val page = pdfDocument.startPage(pageInfo)
            val canvas = page.canvas
            
            // Draw standard header
            paint.color = Color.rgb(26, 115, 232) // Nice modern blue
            canvas.drawRect(0f, 0f, pageWidth.toFloat(), 60f, paint)
            
            textPaint.apply {
                color = Color.WHITE
                textSize = 18f
                textAlign = Paint.Align.CENTER
                isFakeBoldText = true
            }
            canvas.drawText("تقرير حضور وغياب الطلاب الإجمالي", pageWidth / 2f, 38f, textPaint)
            
            // Footer/Date details
            textPaint.apply {
                color = Color.DKGRAY
                textSize = 10f
                textAlign = Paint.Align.LEFT
                isFakeBoldText = false
            }
            canvas.drawText("التاريخ: $currentDateStr", 30f, 85f, textPaint)
            
            textPaint.textAlign = Paint.Align.RIGHT
            canvas.drawText("صفحة $pageNumber", pageWidth - 30f, 85f, textPaint)
            
            // Draw grid table headers
            val startY = 110f
            val headerHeight = 25f
            paint.color = Color.rgb(230, 240, 255)
            canvas.drawRect(30f, startY, pageWidth - 30f, startY + headerHeight, paint)
            
            paint.color = Color.LTGRAY
            paint.strokeWidth = 1f
            paint.style = Paint.Style.STROKE
            canvas.drawRect(30f, startY, pageWidth - 30f, startY + headerHeight, paint)
            
            textPaint.apply {
                color = Color.rgb(10, 60, 150)
                textSize = 10f
                isFakeBoldText = true
            }
            
            // Columns definition (Right to left as it is Arabic report)
            val colXCode = 35f       // Student code (Left)
            val colXName = 110f      // Student name
            val colXClass = 290f     // Class level
            val colXPresent = 370f   // Present count
            val colXAbsent = 440f    // Absent count
            val colXRate = 510f      // Attendance percentage
            
            textPaint.textAlign = Paint.Align.LEFT
            canvas.drawText("المعرف", colXCode + 5, startY + 17f, textPaint)
            canvas.drawText("الاسم بالكامل", colXName + 5, startY + 17f, textPaint)
            canvas.drawText("الصف", colXClass + 5, startY + 17f, textPaint)
            canvas.drawText("حاضر", colXPresent + 5, startY + 17f, textPaint)
            canvas.drawText("غائب", colXAbsent + 5, startY + 17f, textPaint)
            canvas.drawText("النسبة", colXRate + 5, startY + 17f, textPaint)
            
            // Rows
            var currentY = startY + headerHeight
            paint.style = Paint.Style.FILL
            textPaint.apply {
               color = Color.BLACK
               isFakeBoldText = false
            }
            
            val limit = minOf(recordIndex + itemsPerPage, stats.size)
            if (stats.isEmpty()) {
                textPaint.textAlign = Paint.Align.CENTER
                canvas.drawText("لا يوجد طلاب مسجلين حالياً.", pageWidth / 2f, currentY + 40f, textPaint)
            } else {
                for (i in recordIndex until limit) {
                    val item = stats[i]
                    
                    // alternate row backgrounds
                    if (i % 2 == 1) {
                        paint.color = Color.rgb(248, 249, 250)
                        canvas.drawRect(30f, currentY, pageWidth - 30f, currentY + 22f, paint)
                    }
                    
                    // Draw cell borders
                    paint.color = Color.rgb(230, 230, 230)
                    paint.style = Paint.Style.STROKE
                    canvas.drawRect(30f, currentY, pageWidth - 30f, currentY + 22f, paint)
                    
                    // Draw text values
                    textPaint.textAlign = Paint.Align.LEFT
                    canvas.drawText(item.studentId, colXCode + 5, currentY + 15f, textPaint)
                    
                    // Handle name wrapping or clipping if too long
                    val dispName = if (item.studentName.length > 25) item.studentName.take(23) + ".." else item.studentName
                    canvas.drawText(dispName, colXName + 5, currentY + 15f, textPaint)
                    canvas.drawText(item.classLevel, colXClass + 5, currentY + 15f, textPaint)
                    canvas.drawText(item.presentCount.toString(), colXPresent + 5, currentY + 15f, textPaint)
                    canvas.drawText(item.absentCount.toString(), colXAbsent + 5, currentY + 15f, textPaint)
                    
                    val total = item.presentCount + item.absentCount
                    val percentage = if (total > 0) "${(item.presentCount * 100f / total).toInt()}%" else "0%"
                    canvas.drawText(percentage, colXRate + 5, currentY + 15f, textPaint)
                    
                    currentY += 22f
                }
            }
            
            pdfDocument.finishPage(page)
            recordIndex = limit
            pageNumber++
            
            if (stats.isEmpty()) break
        }
        
        try {
            val fileName = "تقرير_حضور_الطلاب_${System.currentTimeMillis()}.pdf"
            val file = File(getExportDir(context), fileName)
            val fos = FileOutputStream(file)
            pdfDocument.writeTo(fos)
            pdfDocument.close()
            fos.close()
            
            shareFile(context, file, "application/pdf", "مشاركة تقرير PDF")
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    /**
     * Prints all student QR cards in A4 layout (3 columns x 4 rows = 12 cards per page)
     */
    fun printQRSheetsToPDF(context: Context, students: List<Student>) {
        if (students.isEmpty()) return
        
        val pdfDocument = PdfDocument()
        val paint = Paint()
        val textPaint = Paint().apply {
            color = Color.BLACK
            textSize = 10f
            isAntiAlias = true
        }
        
        val pageWidth = 595
        val pageHeight = 842
        
        val cols = 3
        val rows = 4
        val cardsPerPage = cols * rows
        
        val marginX = 25f
        val marginY = 35f
        val cardW = 175f
        val cardH = 180f
        val gapX = 10f
        val gapY = 15f
        
        var index = 0
        var pageNum = 1
        
        while (index < students.size) {
            val pageInfo = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNum).create()
            val page = pdfDocument.startPage(pageInfo)
            val canvas = page.canvas
            
            // Draw background grid helper of cutting lines
            paint.color = Color.rgb(240, 240, 240)
            paint.style = Paint.Style.FILL
            canvas.drawColor(Color.WHITE)
            
            for (r in 0 until rows) {
                for (c in 0 until cols) {
                    val sIdx = index + (r * cols + c)
                    if (sIdx >= students.size) break
                    
                    val student = students[sIdx]
                    
                    val x = marginX + c * (cardW + gapX)
                    val y = marginY + r * (cardH + gapY)
                    
                    // Draw outer border card decoration
                    paint.color = Color.rgb(60, 60, 60)
                    paint.style = Paint.Style.STROKE
                    paint.strokeWidth = 1f
                    canvas.drawRoundRect(x, y, x + cardW, y + cardH, 8f, 8f, paint)
                    
                    // Accent heading line
                    paint.color = Color.rgb(26, 115, 232)
                    paint.style = Paint.Style.FILL
                    canvas.drawRect(x + 1, y + 1, x + cardW - 1, y + 25f, paint)
                    
                    // Card header title
                    textPaint.apply {
                        color = Color.WHITE
                        textSize = 9f
                        textAlign = Paint.Align.CENTER
                        isFakeBoldText = true
                    }
                    canvas.drawText("بطاقة الحضور الذكي", x + cardW / 2f, y + 16f, textPaint)
                    
                    // Generate QR code Bitmap
                    val qrBitmap = QRCodeHelper.generateQRCode(student.id, size = 180)
                    if (qrBitmap != null) {
                        val qrRectDest = Rect(
                            (x + cardW / 2f - 45f).toInt(),
                            (y + 35f).toInt(),
                            (x + cardW / 2f + 45f).toInt(),
                            (y + 125f).toInt()
                        )
                        canvas.drawBitmap(qrBitmap, null, qrRectDest, paint)
                    }
                    
                    // Student details text
                    textPaint.apply {
                        color = Color.BLACK
                        textSize = 9f
                        textAlign = Paint.Align.CENTER
                        isFakeBoldText = true
                    }
                    
                    val nameDisp = if (student.name.length > 20) student.name.take(18) + ".." else student.name
                    canvas.drawText(nameDisp, x + cardW / 2f, y + 140f, textPaint)
                    
                    textPaint.apply {
                        textSize = 8f
                        isFakeBoldText = false
                    }
                    canvas.drawText("الصف: ${student.classLevel}", x + cardW / 2f, y + 155f, textPaint)
                    
                    textPaint.apply {
                        color = Color.BLUE
                        textSize = 9f
                        isFakeBoldText = true
                    }
                    canvas.drawText(student.id, x + cardW / 2f, y + 172f, textPaint)
                }
            }
            
            // Page numbering footer
            textPaint.apply {
                color = Color.GRAY
                textSize = 8f
                textAlign = Paint.Align.CENTER
                isFakeBoldText = false
            }
            canvas.drawText("تطبيق حضور الطلاب - صفحة $pageNum", pageWidth / 2f, pageHeight - 15f, textPaint)
            
            pdfDocument.finishPage(page)
            index += cardsPerPage
            pageNum++
        }
        
        try {
            val fileName = "بطاقات_QR_للطلاب_${System.currentTimeMillis()}.pdf"
            val file = File(getExportDir(context), fileName)
            val fos = FileOutputStream(file)
            pdfDocument.writeTo(fos)
            pdfDocument.close()
            fos.close()
            
            shareFile(context, file, "application/pdf", "مشاركة ملف بطاقات QR")
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }
}
