package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DoneAll
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Save
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.AttendanceRecord
import com.example.data.BarkhadleSeedData
import com.example.data.Student
import com.example.export.PdfExportHelper
import com.example.ui.components.StatusPill
import com.example.ui.theme.ForestEmerald
import com.example.ui.theme.ForestEmeraldSoft
import com.example.ui.theme.StatusError
import com.example.ui.theme.StatusErrorBg
import com.example.ui.theme.StatusInfo
import com.example.ui.theme.StatusInfoBg
import com.example.ui.theme.StatusWarning
import com.example.ui.theme.StatusWarningBg
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun AttendanceScreen(
    students: List<Student>,
    attendance: List<AttendanceRecord>,
    recordedBy: String,
    canEdit: Boolean,
    onSaveBulkAttendance: (List<AttendanceRecord>, String) -> Unit,
) {
    val context = LocalContext.current
    val today = remember { SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date()) }
    var selectedDate by remember { mutableStateOf(today) }
    var selectedGrade by remember { mutableStateOf(BarkhadleSeedData.GRADES.first()) }

    val gradeStudents = remember(students, selectedGrade) {
        students.filter { it.status == "ACTIVE" && it.className == selectedGrade }
    }
    val existingMap = remember(attendance, selectedDate, selectedGrade) {
        attendance.filter { it.date == selectedDate && it.className == selectedGrade }
            .associateBy { it.studentId }
    }
    val drafts = remember(selectedDate, selectedGrade, gradeStudents, existingMap) {
        mutableStateMapOf<String, String>().apply {
            gradeStudents.forEach { s ->
                put(s.studentId, existingMap[s.studentId]?.status ?: "PRESENT")
            }
        }
    }

    val presentCount = drafts.values.count { it == "PRESENT" }
    val absentCount = drafts.values.count { it == "ABSENT" }
    val lateCount = drafts.values.count { it == "LATE" }
    val excusedCount = drafts.values.count { it == "EXCUSED" }

    Column(modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 10.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column {
                Text("Attendance Register", style = MaterialTheme.typography.headlineMedium)
                Text("Duplicate-safe per student & date", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            OutlinedButton(
                onClick = {
                    val file = PdfExportHelper.exportCsvFile(
                        context,
                        "ATTENDANCE_${selectedGrade.replace(" ", "_")}_$selectedDate.csv",
                        listOf("Student ID", "Student Name", "Class", "Date", "Status"),
                        gradeStudents.map { s -> listOf(s.studentId, s.fullName, s.className, selectedDate, drafts[s.studentId] ?: "PRESENT") },
                    )
                    PdfExportHelper.shareFile(context, file, "text/csv", "Attendance Sheet")
                },
            ) {
                Icon(Icons.Default.Download, contentDescription = "Export CSV", modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("CSV")
            }
        }
        Spacer(Modifier.height(10.dp))
        OutlinedTextField(
            value = selectedDate,
            onValueChange = { if (it.length <= 10) selectedDate = it },
            label = { Text("Date (YYYY-MM-DD)") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(Modifier.height(8.dp))
        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            items(BarkhadleSeedData.GRADES) { g ->
                FilterChip(selected = selectedGrade == g, onClick = { selectedGrade = g }, label = { Text(g) })
            }
        }
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
            StatusPill("P: $presentCount", ForestEmeraldSoft, ForestEmerald)
            StatusPill("A: $absentCount", StatusErrorBg, StatusError)
            StatusPill("L: $lateCount", StatusWarningBg, StatusWarning)
            StatusPill("E: $excusedCount", StatusInfoBg, StatusInfo)
        }
        if (canEdit) {
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedButton(
                    onClick = { gradeStudents.forEach { drafts[it.studentId] = "PRESENT" } },
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(Icons.Default.DoneAll, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Mark All Present")
                }
                Button(
                    onClick = {
                        if (selectedDate.length == 10) {
                            val records = gradeStudents.map { s ->
                                AttendanceRecord(
                                    studentId = s.studentId,
                                    studentName = s.fullName,
                                    className = s.className,
                                    date = selectedDate,
                                    status = drafts[s.studentId] ?: "PRESENT",
                                    recordedBy = recordedBy,
                                )
                            }
                            onSaveBulkAttendance(records, recordedBy)
                        }
                    },
                    enabled = gradeStudents.isNotEmpty() && selectedDate.length == 10,
                    colors = ButtonDefaults.buttonColors(containerColor = ForestEmerald, contentColor = Color.White),
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(Icons.Default.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Save Register")
                }
            }
        }
        Spacer(Modifier.height(8.dp))
        LazyColumn(
            contentPadding = PaddingValues(bottom = 80.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            items(gradeStudents, key = { it.studentId }) { student ->
                val status = drafts[student.studentId] ?: "PRESENT"
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(student.fullName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                            Text(student.studentId, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                        }
                        Spacer(Modifier.height(6.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf("PRESENT" to "Present", "ABSENT" to "Absent", "LATE" to "Late", "EXCUSED" to "Excused").forEach { (key, label) ->
                                FilterChip(
                                    selected = status == key,
                                    onClick = { if (canEdit) drafts[student.studentId] = key },
                                    label = { Text(label) },
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
