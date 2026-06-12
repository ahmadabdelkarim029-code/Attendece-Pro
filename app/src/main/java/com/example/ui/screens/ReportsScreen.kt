package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.AttendanceSession
import com.example.data.StudentStats
import com.example.ui.AttendanceViewModel
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReportsScreen(
    viewModel: AttendanceViewModel,
    onNavigateBack: () -> Unit
) {
    val context = LocalContext.current
    var selectedTab by remember { mutableStateOf(0) } // 0 = الأدوات والتقارير, 1 = سجل الحصص

    val studentsStats by viewModel.studentsStats.collectAsState()
    val sessions by viewModel.sessions.collectAsState()
    val selectedSessionId by viewModel.selectedSessionId.collectAsState()
    val selectedSessionAttendance by viewModel.selectedSessionAttendance.collectAsState()

    var showSessionDetailDialog by remember { mutableStateOf(false) }
    var currentDetailSession by remember { mutableStateOf<AttendanceSession?>(null) }

    // Backup Document Picker Launcher
    val selectBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        if (uri != null) {
            viewModel.importBackup(uri)
        }
    }

    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text("التقارير والسجلات 📊", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack, modifier = Modifier.testTag("back_button")) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "رجوع")
                    }
                },
                colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer
                )
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .padding(innerPadding)
        ) {
            // Elegant Navigation Tabs
            TabRow(selectedTabIndex = selectedTab) {
                Tab(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    text = { Text("الأدوات والتقارير", fontWeight = FontWeight.Bold, fontSize = 14.sp) },
                    icon = { Icon(Icons.Default.CloudDownload, contentDescription = "تصدير") }
                )
                Tab(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    text = { Text("سجل الحصص", fontWeight = FontWeight.Bold, fontSize = 14.sp) },
                    icon = { Icon(Icons.Default.History, contentDescription = "سجل") }
                )
            }

            // Tab Content
            when (selectedTab) {
                0 -> {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        // Section: Exports
                        item {
                            Text(
                                "تصدير التقارير وبطاقات الطلاب 📃",
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.sp,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
                                textAlign = TextAlign.Right
                            )
                            
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                shape = RoundedCornerShape(12.dp),
                                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                            ) {
                                Column(
                                    modifier = Modifier.padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    GridActionRow(
                                        title1 = "تصدير ملف Excel",
                                        subtitle1 = "حفظ إحصاءات حضور الطلاب",
                                        icon1 = Icons.Default.InsertDriveFile,
                                        color1 = Color(30, 150, 80),
                                        onClick1 = { viewModel.exportToExcel() },
                                        
                                        title2 = "تصدير تقرير PDF",
                                        subtitle2 = "تقرير جاهز للطباعة والمشاركة",
                                        icon2 = Icons.Default.PictureAsPdf,
                                        color2 = Color(220, 50, 50),
                                        onClick2 = { viewModel.exportToPDF() }
                                    )

                                    Divider(color = MaterialTheme.colorScheme.outlineVariant)

                                    Button(
                                        onClick = { viewModel.printAllQRSheets() },
                                        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("print_all_qrs_button"),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = MaterialTheme.colorScheme.secondary
                                        ),
                                        shape = RoundedCornerShape(10.dp)
                                    ) {
                                        Icon(Icons.Default.Print, contentDescription = "طباعة")
                                        Spacer(Modifier.width(8.dp))
                                        Text("تحميل جميع بطاقات الـ QR للطباعة (A4 PDF)", fontSize = 13.sp, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }

                        // Section: Backups
                        item {
                            Text(
                                "الأمان والنسخ الاحتياطي 🔒",
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.sp,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
                                textAlign = TextAlign.Right
                            )

                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                shape = RoundedCornerShape(12.dp),
                                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                            ) {
                                Row(
                                    modifier = Modifier.padding(16.dp),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    OutlinedButton(
                                        onClick = { viewModel.exportBackup() },
                                        modifier = Modifier.weight(1f).height(48.dp).testTag("backup_button"),
                                        shape = RoundedCornerShape(10.dp)
                                    ) {
                                        Icon(Icons.Default.Backup, contentDescription = "نسخ", modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("إنشاء نسخة احتياطية", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                    }

                                    Button(
                                        onClick = { selectBackupLauncher.launch("application/json") },
                                        modifier = Modifier.weight(1f).height(48.dp).testTag("restore_button"),
                                        shape = RoundedCornerShape(10.dp)
                                    ) {
                                        Icon(Icons.Default.Restore, contentDescription = "استعادة", modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("استعادة بيانات", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }

                        // Section: Attendance Directory Ratios
                        item {
                            Text(
                                "لوحة نسب حضور الطلاب 🧑‍🎓",
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.sp,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.fillMaxWidth().padding(bottom = 4.dp),
                                textAlign = TextAlign.Right
                            )
                        }

                        if (studentsStats.isEmpty()) {
                            item {
                                Card(
                                    modifier = Modifier.fillMaxWidth(),
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                                ) {
                                    Text(
                                        "لا توجد إحصاءات متوفرة لعدم وجود طلاب في النظام.",
                                        modifier = Modifier.fillMaxWidth().padding(16.dp),
                                        textAlign = TextAlign.Center,
                                        color = Color.Gray,
                                        fontSize = 12.sp
                                    )
                                }
                            }
                        } else {
                            items(studentsStats, key = { it.studentId }) { item ->
                                StudentStatsRow(item)
                            }
                        }
                    }
                }

                1 -> {
                    // Previous Session Logs
                    if (sessions.isEmpty()) {
                        Box(
                            modifier = Modifier.fillMaxSize().padding(32.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Icon(Icons.Default.HistoryToggleOff, contentDescription = "سجل فارغ", tint = Color.LightGray, modifier = Modifier.size(64.dp))
                                Text(
                                    "لا توجد حصص مسجلة بعد.",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 16.sp,
                                    color = Color.Gray
                                )
                                Text(
                                    "الحصص التي تنهيها وتغلقها من الكاميرا ستظهر هنا مع نسب حضور الطلاب وتفاصيل غيابهم.",
                                    fontSize = 12.sp,
                                    color = Color.Gray.copy(alpha = 0.8f),
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.padding(horizontal = 24.dp)
                                )
                            }
                        }
                    } else {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            items(sessions, key = { it.id }) { session ->
                                HistorySessionCard(
                                    session = session,
                                    onClick = {
                                        currentDetailSession = session
                                        viewModel.selectSessionForDetails(session.id)
                                        showSessionDetailDialog = true
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    // Historical Session Attendance Detail Dialog
    if (showSessionDetailDialog && currentDetailSession != null) {
        val session = currentDetailSession!!
        val sdf = SimpleDateFormat("EEEE، dd MMMM yyyy - HH:mm", Locale("ar"))

        AlertDialog(
            onDismissRequest = { 
                showSessionDetailDialog = false
                viewModel.selectSessionForDetails(null)
            },
            title = {
                Column(modifier = Modifier.fillMaxWidth(), horizontalAlignment = Alignment.End) {
                    Text(
                        session.title,
                        fontWeight = FontWeight.Black,
                        fontSize = 18.sp,
                        color = MaterialTheme.colorScheme.primary,
                        textAlign = TextAlign.Right
                    )
                    Text(
                        sdf.format(Date(session.date)),
                        fontSize = 11.sp,
                        color = Color.Gray,
                        textAlign = TextAlign.Right
                    )
                }
            },
            text = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(380.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(8.dp))
                            .padding(10.dp),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("الحاضرون", fontSize = 11.sp, color = Color.Gray)
                            Text("${session.presentCount}", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = Color(30, 150, 80))
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("الغائبون", fontSize = 11.sp, color = Color.Gray)
                            Text("${session.absentCount}", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = Color(220, 50, 50))
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("الإجمالي", fontSize = 11.sp, color = Color.Gray)
                            Text("${session.presentCount + session.absentCount}", fontSize = 16.sp, fontWeight = FontWeight.Bold)
                        }
                    }

                    Text(
                        "قائمة تدقيق الحضور 📋",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Right,
                        modifier = Modifier.fillMaxWidth()
                    )

                    if (selectedSessionAttendance.isEmpty()) {
                        Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator()
                        }
                    } else {
                        LazyColumn(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            items(selectedSessionAttendance) { record ->
                                Card(
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                    shape = RoundedCornerShape(8.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Surface(
                                            color = if (record.status == "حاضر") Color(230, 245, 235) else Color(255, 235, 235),
                                            shape = RoundedCornerShape(6.dp)
                                        ) {
                                            Text(
                                                record.status,
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = if (record.status == "حاضر") Color(30, 150, 80) else Color(220, 50, 50),
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                            )
                                        }
                                        Column(modifier = Modifier.weight(1f), horizontalAlignment = Alignment.End) {
                                            Text(
                                                record.studentName,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 13.sp,
                                                textAlign = TextAlign.Right
                                            )
                                            Text(
                                                "${record.classLevel} - ${record.studentId}",
                                                fontSize = 11.sp,
                                                color = Color.Gray,
                                                textAlign = TextAlign.Right
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = { 
                        showSessionDetailDialog = false
                        viewModel.selectSessionForDetails(null)
                    }
                ) {
                    Text("حسناً")
                }
            }
        )
    }
}

@Composable
fun GridActionRow(
    title1: String, subtitle1: String, icon1: ImageVector, color1: Color, onClick1: () -> Unit,
    title2: String, subtitle2: String, icon2: ImageVector, color2: Color, onClick2: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Card(
            modifier = Modifier
                .weight(1f)
                .height(84.dp)
                .clickable { onClick1() },
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.background),
            shape = RoundedCornerShape(10.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(8.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Icon(icon1, contentDescription = title1, tint = color1, modifier = Modifier.size(24.dp))
                Spacer(Modifier.height(4.dp))
                Text(title1, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                Text(subtitle1, fontSize = 9.sp, color = Color.Gray)
            }
        }

        Card(
            modifier = Modifier
                .weight(1f)
                .height(84.dp)
                .clickable { onClick2() },
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.background),
            shape = RoundedCornerShape(10.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(8.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Icon(icon2, contentDescription = title2, tint = color2, modifier = Modifier.size(24.dp))
                Spacer(Modifier.height(4.dp))
                Text(title2, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                Text(subtitle2, fontSize = 9.sp, color = Color.Gray)
            }
        }
    }
}

@Composable
fun StudentStatsRow(item: StudentStats) {
    val total = item.presentCount + item.absentCount
    val ratio = if (total > 0) item.presentCount * 100 / total else 0

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = RoundedCornerShape(10.dp)
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                // Percentage badge
                Surface(
                    color = if (ratio >= 75) Color(230, 245, 235) else Color(255, 240, 230),
                    shape = RoundedCornerShape(6.dp)
                ) {
                    Text(
                        "$ratio%",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (ratio >= 75) Color(30, 150, 80) else Color(230, 100, 30),
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                    )
                }

                // Student name & ID
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        item.studentName,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp
                    )
                    Text(
                        "${item.classLevel} - ${item.studentId}",
                        fontSize = 11.sp,
                        color = Color.Gray
                    )
                }
            }

            // Small attendance counts details
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("حاضر: ", fontSize = 11.sp, color = Color.Gray)
                Text("${item.presentCount}", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color(30, 150, 80))
                Spacer(Modifier.width(12.dp))
                Text("غائب: ", fontSize = 11.sp, color = Color.Gray)
                Text("${item.absentCount}", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color(220, 50, 50))
            }

            // Proportional Progress Bar
            LinearProgressIndicator(
                progress = { if (total > 0) item.presentCount.toFloat() / total else 0f },
                color = if (ratio >= 75) Color(30, 150, 80) else MaterialTheme.colorScheme.primary,
                trackColor = MaterialTheme.colorScheme.outlineVariant,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(3.dp))
            )
        }
    }
}

@Composable
fun HistorySessionCard(session: AttendanceSession, onClick: () -> Unit) {
    val sdf = SimpleDateFormat("EEEE، dd MMMM yyyy - HH:mm", Locale("ar"))

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .testTag("history_session_card_${session.id}"),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = RoundedCornerShape(12.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Stats summary badge
            Surface(
                color = MaterialTheme.colorScheme.primaryContainer,
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier.size(50.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            "${session.presentCount}",
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        Text(
                            "حاضر",
                            fontSize = 9.sp,
                            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                        )
                    }
                }
            }

            // Session Info
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    session.title,
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    sdf.format(Date(session.date)),
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                )
                Text(
                    "إجمالي الطلاب: ${session.presentCount + session.absentCount} (غائب: ${session.absentCount})",
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
                )
            }

            // Navigation cursor arrow
            Icon(
                imageVector = Icons.Default.ChevronLeft,
                contentDescription = "التفاصيل",
                tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.4f)
            )
        }
    }
}
