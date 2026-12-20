package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Logout
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.TableChart
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.Announcement
import com.example.data.AttendanceRecord
import com.example.data.BarkhadleSeedData
import com.example.data.ExamResult
import com.example.data.ExpenseRecord
import com.example.data.PaymentRecord
import com.example.data.Student
import com.example.data.StudentFee
import com.example.data.Teacher
import com.example.data.UserProfile
import com.example.data.UserRole
import com.example.export.ExcelXlsxExporter
import com.example.export.PdfExportHelper
import com.example.export.QrCodeGenerator
import com.example.ui.DashboardMetrics
import com.example.ui.components.AvatarInitials
import com.example.ui.components.SchoolLogoBadge
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.theme.ForestEmerald
import com.example.ui.theme.ForestEmeraldSoft
import com.example.ui.theme.SchoolGold
import com.example.ui.theme.SchoolGoldLight
import com.example.ui.theme.SchoolGoldSoft
import com.example.ui.theme.SchoolNavy
import com.example.ui.theme.StatusError
import com.example.ui.theme.StatusSuccess

@Composable
fun IdCardsScreen(
    students: List<Student>,
    initialStudent: Student?,
    academicYear: String,
) {
    val context = LocalContext.current
    var selectedGrade by remember { mutableStateOf("All") }
    var focused by remember(initialStudent, students) { mutableStateOf(initialStudent ?: students.firstOrNull()) }

    val list = remember(students, selectedGrade) {
        if (selectedGrade == "All") students else students.filter { it.className == selectedGrade }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            Text("Student ID Cards", style = MaterialTheme.typography.headlineMedium)
            Text("Official QR-coded printable ID cards (individual & bulk PDF)", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                Button(
                    onClick = {
                        val st = focused ?: return@Button
                        val pdf = PdfExportHelper.exportStudentIdCardsPdf(context, listOf(st), academicYear)
                        PdfExportHelper.printPdfFile(context, pdf, "ID Card ${st.studentId}")
                    },
                    enabled = focused != null,
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(Icons.Default.Print, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Print Selected")
                }
                OutlinedButton(
                    onClick = {
                        if (list.isNotEmpty()) {
                            val pdf = PdfExportHelper.exportStudentIdCardsPdf(context, list, academicYear)
                            PdfExportHelper.shareFile(context, pdf, "application/pdf", "Bulk Student ID Cards")
                        }
                    },
                    enabled = list.isNotEmpty(),
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Bulk PDF (${list.size})")
                }
            }
        }
        focused?.let { st ->
            item {
                StudentIdCardVisual(student = st, academicYear = academicYear)
            }
        }
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                items(listOf("All") + BarkhadleSeedData.GRADES) { g ->
                    FilterChip(selected = selectedGrade == g, onClick = { selectedGrade = g }, label = { Text(g) })
                }
            }
        }
        items(list.take(30), key = { it.id.ifBlank { it.studentId } }) { st ->
            Card(
                onClick = { focused = st },
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(
                    containerColor = if (focused?.studentId == st.studentId) ForestEmeraldSoft else MaterialTheme.colorScheme.surface,
                ),
                border = BorderStroke(1.dp, if (focused?.studentId == st.studentId) ForestEmerald else MaterialTheme.colorScheme.outlineVariant),
            ) {
                Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Badge, contentDescription = null, tint = ForestEmerald)
                    Spacer(Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(st.fullName, style = MaterialTheme.typography.titleMedium)
                        Text("${st.studentId} • ${st.className} • ${st.gender}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
    }
}

@Composable
private fun StudentIdCardVisual(student: Student, academicYear: String) {
    val qrBitmap = remember(student.studentId, student.fullName, student.className) {
        QrCodeGenerator.generateBitmap("BPS|${student.studentId}|${student.fullName.take(20)}|${student.className}", 220)
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        border = BorderStroke(2.dp, ForestEmerald),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
    ) {
        Column {
            // Top Dark Green Band + Gold Rule
            Row(
                modifier = Modifier.fillMaxWidth().background(ForestEmerald).padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                SchoolLogoBadge(size = 42.dp)
                Spacer(Modifier.width(10.dp))
                Column {
                    Text(BarkhadleSeedData.SCHOOL_NAME, style = MaterialTheme.typography.titleMedium, color = Color.White, fontWeight = FontWeight.Bold)
                    Text("OFFICIAL STUDENT IDENTITY CARD • $academicYear", style = MaterialTheme.typography.labelMedium, color = SchoolGoldLight)
                }
            }
            Box(modifier = Modifier.fillMaxWidth().height(4.dp).background(SchoolGold))
            Row(
                modifier = Modifier.fillMaxWidth().padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                AvatarInitials(student.fullName, size = 64.dp, containerColor = SchoolGoldSoft, contentColor = ForestEmerald)
                Spacer(Modifier.width(14.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(student.fullName, style = MaterialTheme.typography.titleLarge, color = SchoolNavy)
                    Spacer(Modifier.height(4.dp))
                    Text("ID: ${student.studentId}", style = MaterialTheme.typography.labelSmall, color = ForestEmerald, fontWeight = FontWeight.Bold)
                    Text("${student.className}  •  ${student.gender}", style = MaterialTheme.typography.bodyMedium, color = Color(0xFF334155))
                    Text("Parent: ${student.parentPhone}", style = MaterialTheme.typography.labelMedium, color = Color(0xFF64748B))
                }
                Spacer(Modifier.width(8.dp))
                Image(
                    bitmap = qrBitmap.asImageBitmap(),
                    contentDescription = "Scannable QR Code for ${student.studentId}",
                    modifier = Modifier.size(76.dp).clip(RoundedCornerShape(8.dp)),
                )
            }
        }
    }
}

@Composable
fun PortalsScreen(
    students: List<Student>,
    attendance: List<AttendanceRecord>,
    fees: List<StudentFee>,
    payments: List<PaymentRecord>,
    results: List<ExamResult>,
    announcements: List<Announcement>,
    profile: UserProfile?,
) {
    val context = LocalContext.current
    var portalType by remember { mutableStateOf("Parent Portal") }
    val defaultStudent = students.firstOrNull { it.studentId == profile?.linkedStudentId } ?: students.firstOrNull()
    var selectedStudent by remember(students, profile?.linkedStudentId) { mutableStateOf(defaultStudent) }

    val st = selectedStudent
    val stAtt = st?.let { s -> attendance.filter { it.studentId == s.studentId } }.orEmpty()
    val stFees = st?.let { s -> fees.filter { it.studentId == s.studentId } }.orEmpty()
    val stPays = st?.let { s -> payments.filter { it.studentId == s.studentId } }.orEmpty()
    val stResults = st?.let { s -> results.filter { it.studentId == s.studentId } }.orEmpty()
    val balance = (stFees.sumOf { it.amountDue } - stPays.sumOf { it.amount }).coerceAtLeast(0.0)

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Text("Parent & Student Portals", style = MaterialTheme.typography.headlineMedium)
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(selected = portalType == "Parent Portal", onClick = { portalType = "Parent Portal" }, label = { Text("Parent Portal") })
                FilterChip(selected = portalType == "Student Portal", onClick = { portalType = "Student Portal" }, label = { Text("Student Portal") })
            }
            Spacer(Modifier.height(8.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                items(students.take(20)) { s ->
                    FilterChip(
                        selected = st?.studentId == s.studentId,
                        onClick = { selectedStudent = s },
                        label = { Text("${s.studentId}") },
                    )
                }
            }
        }
        if (st != null) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(st.fullName, style = MaterialTheme.typography.titleLarge)
                        Text("${st.studentId} • ${st.className} • ${st.gender}", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        if (portalType == "Parent Portal") {
                            Text("Parent Phone: ${st.parentPhone}", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.primary)
                        }
                        Spacer(Modifier.height(10.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            StatusPill("Present: ${stAtt.count { it.status == "PRESENT" }}", ForestEmeraldSoft, ForestEmerald)
                            StatusPill("Exams: ${stResults.size}", SchoolGoldSoft, SchoolNavy)
                            if (portalType == "Parent Portal") {
                                StatusPill("Due: $${String.format("%.0f", balance)}", SchoolGoldSoft, ForestEmerald)
                            }
                        }
                        if (stResults.isNotEmpty()) {
                            Spacer(Modifier.height(12.dp))
                            Button(onClick = {
                                val pdf = PdfExportHelper.exportReportCardPdf(context, st, stResults.first().examTitle, stResults, stResults.first().academicYear)
                                PdfExportHelper.printPdfFile(context, pdf, "Report Card ${st.studentId}")
                            }) {
                                Icon(Icons.Default.Print, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Download Report Card PDF")
                            }
                        }
                    }
                }
            }
        }
        item { SectionHeader("School Announcements") }
        items(announcements.filter { it.targetRole == "ALL" || (portalType == "Parent Portal" && it.targetRole == "PARENT") || (portalType == "Student Portal" && it.targetRole == "STUDENT") }) { ann ->
            Card(modifier = Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                        Text(ann.title, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                        StatusPill(ann.priority, SchoolGoldSoft, ForestEmerald)
                    }
                    Spacer(Modifier.height(4.dp))
                    Text(ann.body, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}

@Composable
fun AnnouncementsScreen(
    announcements: List<Announcement>,
    postedBy: String,
    canEdit: Boolean,
    onPost: (Announcement, (Boolean) -> Unit) -> Unit,
    onDelete: (String) -> Unit,
) {
    var showAdd by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column {
                    Text("Announcements", style = MaterialTheme.typography.headlineMedium)
                    Text("In-app notification center", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                if (canEdit) {
                    Button(onClick = { showAdd = true }) {
                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Post")
                    }
                }
            }
        }
        items(announcements, key = { it.id.ifBlank { it.title } }) { ann ->
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            ) {
                Row(modifier = Modifier.padding(14.dp).fillMaxWidth(), verticalAlignment = Alignment.Top) {
                    Icon(Icons.Default.Campaign, contentDescription = null, tint = ForestEmerald, modifier = Modifier.padding(top = 2.dp))
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(ann.title, style = MaterialTheme.typography.titleMedium)
                        Spacer(Modifier.height(4.dp))
                        Text(ann.body, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(Modifier.height(6.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            StatusPill(ann.targetRole, ForestEmeraldSoft, ForestEmerald)
                            StatusPill(ann.priority, SchoolGoldSoft, SchoolNavy)
                        }
                    }
                    if (canEdit) {
                        IconButton(onClick = { onDelete(ann.id) }) {
                            Icon(Icons.Default.Delete, contentDescription = "Delete", tint = StatusError)
                        }
                    }
                }
            }
        }
    }

    if (showAdd) {
        var title by remember { mutableStateOf("") }
        var body by remember { mutableStateOf("") }
        var target by remember { mutableStateOf("ALL") }
        var priority by remember { mutableStateOf("NORMAL") }
        AlertDialog(
            onDismissRequest = { showAdd = false },
            title = { Text("Publish Announcement") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Title") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = body, onValueChange = { body = it }, label = { Text("Message") }, modifier = Modifier.fillMaxWidth(), minLines = 3)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(listOf("ALL", "TEACHER", "PARENT", "STUDENT", "STAFF")) { r ->
                            FilterChip(selected = target == r, onClick = { target = r }, label = { Text(r) })
                        }
                    }
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(listOf("NORMAL", "IMPORTANT", "URGENT")) { p ->
                            FilterChip(selected = priority == p, onClick = { priority = p }, label = { Text(p) })
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onPost(Announcement(title = title, body = body, targetRole = target, priority = priority, postedBy = postedBy)) { ok ->
                            if (ok) showAdd = false
                        }
                    },
                    enabled = title.isNotBlank() && body.isNotBlank(),
                ) { Text("Publish") }
            },
            dismissButton = { TextButton(onClick = { showAdd = false }) { Text("Cancel") } },
        )
    }
}

@Composable
fun ReportsAndSettingsScreen(
    profile: UserProfile?,
    metrics: DashboardMetrics,
    students: List<Student>,
    teachers: List<Teacher>,
    attendance: List<AttendanceRecord>,
    payments: List<PaymentRecord>,
    expenses: List<ExpenseRecord>,
    onUpdateRole: (UserRole, String, String, String, String) -> Unit,
    onSignOut: () -> Unit,
    onShowMessage: (String) -> Unit,
) {
    val context = LocalContext.current
    var selectedRole by remember(profile?.role) { mutableStateOf(profile?.parsedRole ?: UserRole.SCHOOL_ADMIN) }
    var linkedStudentId by remember(profile?.linkedStudentId) { mutableStateOf(profile?.linkedStudentId.orEmpty()) }
    var academicYear by remember(profile?.academicYear) { mutableStateOf(profile?.academicYear ?: BarkhadleSeedData.DEFAULT_ACADEMIC_YEAR) }
    var term by remember(profile?.currentTerm) { mutableStateOf(profile?.currentTerm ?: BarkhadleSeedData.DEFAULT_TERM) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Text("Reports, Excel & Settings", style = MaterialTheme.typography.headlineMedium)
            Text("Generate real .xlsx workbooks, CSV reports, PDF sheets & role settings", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        // Featured Excel Database Workbook Card
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = ForestEmerald),
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.TableChart, contentDescription = null, tint = SchoolGoldLight, modifier = Modifier.size(30.dp))
                        Spacer(Modifier.width(12.dp))
                        Column {
                            Text("BARKHADLE_PRIMARY_SCHOOL_DATABASE.xlsx", style = MaterialTheme.typography.titleMedium, color = Color.White, fontWeight = FontWeight.Bold)
                            Text("3 Live Sheets: Ardayda 100 • Macallimiinta 20 • Warbixin", style = MaterialTheme.typography.labelMedium, color = SchoolGoldLight)
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    Text(
                        "Includes Excel Tables, AutoFilters, frozen top rows, Dark Green/White/Light Gold styling, text-formatted phone numbers preserving leading 0, and live COUNTA/COUNTIF/SUM formulas.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color.White.copy(alpha = 0.9f),
                    )
                    Spacer(Modifier.height(14.dp))
                    Button(
                        onClick = {
                            try {
                                val file = ExcelXlsxExporter.generateWorkbookFile(context, students, teachers)
                                ExcelXlsxExporter.shareWorkbook(context, file)
                                onShowMessage("Generated ${ExcelXlsxExporter.WORKBOOK_FILE_NAME}")
                            } catch (e: Exception) {
                                onShowMessage("Export failed: ${e.localizedMessage}")
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = SchoolGold, contentColor = SchoolNavy),
                        modifier = Modifier.fillMaxWidth().testTag("export_xlsx_button"),
                    ) {
                        Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Export & Download .xlsx Workbook", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedButton(
                    onClick = {
                        val f = PdfExportHelper.exportCsvFile(
                            context, "STUDENTS_REPORT.csv",
                            listOf("Student ID", "Student Name", "Gender", "Grade", "Parent Phone", "Status"),
                            students.map { listOf(it.studentId, it.fullName, it.gender, it.className, it.parentPhone, it.status) },
                        )
                        PdfExportHelper.shareFile(context, f, "text/csv", "Students Report CSV")
                    },
                    modifier = Modifier.weight(1f),
                ) { Text("Students CSV") }
                OutlinedButton(
                    onClick = {
                        val f = PdfExportHelper.exportCsvFile(
                            context, "FINANCIAL_REPORT.csv",
                            listOf("Type", "Ref/Title", "Date", "Party/Category", "Amount"),
                            payments.map { listOf("INCOME", it.receiptNumber, it.paymentDate, it.studentName, it.amount.toString()) } +
                                expenses.map { listOf("EXPENSE", it.title, it.expenseDate, it.category, it.amount.toString()) },
                        )
                        PdfExportHelper.shareFile(context, f, "text/csv", "Financial Report CSV")
                    },
                    modifier = Modifier.weight(1f),
                ) { Text("Finance CSV") }
            }
        }
        // Summary Table Card (Warbixin)
        item {
            Card(modifier = Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Warbixin — Live School Summary", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = ForestEmerald)
                    Text("Students: ${metrics.totalStudents}  (Male: ${metrics.maleStudents} • Female: ${metrics.femaleStudents})", style = MaterialTheme.typography.bodyMedium)
                    Text("Teachers: ${metrics.totalTeachers}  •  Attendance Logged: ${attendance.size}", style = MaterialTheme.typography.bodyMedium)
                    Text("Fees Collected: $${String.format("%.2f", metrics.totalFeesCollected)}  •  Expenses: $${String.format("%.2f", metrics.totalExpenses)}", style = MaterialTheme.typography.bodyMedium)
                }
            }
        }
        // Role & Academic Settings
        item { SectionHeader("Role & Academic Settings") }
        item {
            Card(modifier = Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Signed in as: ${profile?.email.orEmpty()}", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text("Active Role View", style = MaterialTheme.typography.labelLarge)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(UserRole.entries) { role ->
                            FilterChip(selected = selectedRole == role, onClick = { selectedRole = role }, label = { Text(role.label) })
                        }
                    }
                    OutlinedTextField(value = academicYear, onValueChange = { academicYear = it }, label = { Text("Academic Year") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = term, onValueChange = { term = it }, label = { Text("Current Term") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = linkedStudentId, onValueChange = { linkedStudentId = it }, label = { Text("Linked Student ID (for Portals)") }, modifier = Modifier.fillMaxWidth())
                    Button(
                        onClick = { onUpdateRole(selectedRole, linkedStudentId, "", academicYear, term) },
                        modifier = Modifier.fillMaxWidth(),
                    ) { Text("Save Settings") }
                    Spacer(Modifier.height(4.dp))
                    Surface(
                        onClick = onSignOut,
                        shape = RoundedCornerShape(12.dp),
                        color = Color(0xFFFEE2E2),
                        modifier = Modifier.fillMaxWidth().testTag("sign_out_button"),
                    ) {
                        Row(
                            modifier = Modifier.padding(vertical = 14.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(Icons.Default.Logout, contentDescription = "Sign out", tint = StatusError, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Sign Out", color = StatusError, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}
