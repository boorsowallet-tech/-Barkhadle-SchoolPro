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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Print
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.BarkhadleSeedData
import com.example.data.Exam
import com.example.data.ExamResult
import com.example.data.Student
import com.example.data.computeLetterGrade
import com.example.export.PdfExportHelper
import com.example.ui.components.StatusPill
import com.example.ui.theme.ForestEmerald
import com.example.ui.theme.ForestEmeraldSoft
import com.example.ui.theme.SchoolGoldSoft

@Composable
fun ExamsScreen(
    exams: List<Exam>,
    results: List<ExamResult>,
    students: List<Student>,
    enteredBy: String,
    canEdit: Boolean,
    onSaveExam: (Exam, (Boolean) -> Unit) -> Unit,
    onSaveResult: (ExamResult, (Boolean) -> Unit) -> Unit,
) {
    val context = LocalContext.current
    var showCreateExam by remember { mutableStateOf(false) }
    var showEnterMarks by remember { mutableStateOf(false) }
    var selectedExam by remember(exams) { mutableStateOf(exams.firstOrNull()) }

    val examResults = remember(results, selectedExam) {
        val ex = selectedExam ?: return@remember emptyList()
        results.filter { it.examId == ex.id }
    }
    val groupedByStudent = remember(examResults) {
        examResults.groupBy { it.studentId }
            .entries.map { (sid, list) ->
                val totalObt = list.sumOf { it.marksObtained }
                val totalMax = list.sumOf { it.maxMarks }
                val pct = if (totalMax > 0) (totalObt / totalMax) * 100.0 else 0.0
                Triple(sid, list, pct)
            }
            .sortedByDescending { it.third }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Text("Examinations & Results", style = MaterialTheme.typography.headlineMedium)
            Text("Auto-calculated totals, percentages, grades, positions & report cards", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        if (canEdit) {
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(onClick = { showCreateExam = true }, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("New Exam")
                    }
                    Button(
                        onClick = { showEnterMarks = true },
                        enabled = selectedExam != null,
                        modifier = Modifier.weight(1f),
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Enter Marks")
                    }
                }
            }
        }
        if (exams.isNotEmpty()) {
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(exams) { ex ->
                        FilterChip(
                            selected = selectedExam?.id == ex.id,
                            onClick = { selectedExam = ex },
                            label = { Text("${ex.title} (${ex.term})") },
                        )
                    }
                }
            }
        }
        if (groupedByStudent.isEmpty()) {
            item {
                Card(colors = CardDefaults.cardColors(containerColor = SchoolGoldSoft), modifier = Modifier.fillMaxWidth()) {
                    Text(
                        if (exams.isEmpty()) "Create an examination first, then enter student subject scores."
                        else "No marks recorded for ${selectedExam?.title} yet.",
                        modifier = Modifier.padding(16.dp),
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
            }
        } else {
            items(groupedByStudent) { (sid, list, pct) ->
                val rank = groupedByStudent.indexOfFirst { it.first == sid } + 1
                val student = students.firstOrNull { it.studentId == sid }
                val totalObt = list.sumOf { it.marksObtained }
                val totalMax = list.sumOf { it.maxMarks }
                val grade = computeLetterGrade(totalObt, totalMax)

                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            StatusPill("#$rank", ForestEmeraldSoft, ForestEmerald)
                            Spacer(Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(list.first().studentName, style = MaterialTheme.typography.titleMedium)
                                Text("$sid • ${list.first().className} • ${list.size} subject(s)", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text("${String.format("%.1f%%", pct)} ($grade)", style = MaterialTheme.typography.titleMedium, color = ForestEmerald, fontWeight = FontWeight.Bold)
                                Text("${String.format("%.0f", totalObt)}/${String.format("%.0f", totalMax)}", style = MaterialTheme.typography.labelMedium)
                            }
                            IconButton(onClick = {
                                if (student != null && selectedExam != null) {
                                    val pdf = PdfExportHelper.exportReportCardPdf(context, student, selectedExam!!.title, list, selectedExam!!.academicYear)
                                    PdfExportHelper.printPdfFile(context, pdf, "Report Card ${student.studentId}")
                                }
                            }) {
                                Icon(Icons.Default.Print, contentDescription = "Print Report Card", tint = ForestEmerald)
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCreateExam) {
        var title by remember { mutableStateOf("Term 1 Midterm Exam") }
        var term by remember { mutableStateOf(BarkhadleSeedData.DEFAULT_TERM) }
        var year by remember { mutableStateOf(BarkhadleSeedData.DEFAULT_ACADEMIC_YEAR) }
        AlertDialog(
            onDismissRequest = { showCreateExam = false },
            title = { Text("Create Examination") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Exam Title") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = term, onValueChange = { term = it }, label = { Text("Term") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = year, onValueChange = { year = it }, label = { Text("Academic Year") }, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onSaveExam(Exam(title = title, term = term, academicYear = year, status = "ACTIVE")) { ok ->
                            if (ok) showCreateExam = false
                        }
                    },
                    enabled = title.isNotBlank(),
                ) { Text("Create") }
            },
            dismissButton = { TextButton(onClick = { showCreateExam = false }) { Text("Cancel") } },
        )
    }

    if (showEnterMarks && selectedExam != null) {
        val ex = selectedExam!!
        var studentQuery by remember { mutableStateOf("") }
        var selectedStudent by remember { mutableStateOf(students.firstOrNull()) }
        var subject by remember { mutableStateOf(BarkhadleSeedData.SUBJECTS.first()) }
        var marks by remember { mutableStateOf("85") }
        var maxMarks by remember { mutableStateOf("100") }
        val matches = students.filter {
            studentQuery.isBlank() || it.fullName.contains(studentQuery, true) || it.studentId.contains(studentQuery, true)
        }.take(6)

        AlertDialog(
            onDismissRequest = { showEnterMarks = false },
            title = { Text("Enter Student Marks") },
            text = {
                Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = studentQuery, onValueChange = { studentQuery = it }, label = { Text("Find Student") }, modifier = Modifier.fillMaxWidth())
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(matches) { s ->
                            FilterChip(
                                selected = selectedStudent?.studentId == s.studentId,
                                onClick = { selectedStudent = s },
                                label = { Text("${s.studentId}: ${s.fullName.split(" ").firstOrNull().orEmpty()}") },
                            )
                        }
                    }
                    Text("Subject", style = MaterialTheme.typography.labelMedium)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(BarkhadleSeedData.SUBJECTS) { subj ->
                            FilterChip(selected = subject == subj, onClick = { subject = subj }, label = { Text(subj) })
                        }
                    }
                    OutlinedTextField(value = marks, onValueChange = { marks = it }, label = { Text("Marks Obtained") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = maxMarks, onValueChange = { maxMarks = it }, label = { Text("Max Marks") }, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val st = selectedStudent ?: return@Button
                        val obt = marks.toDoubleOrNull() ?: return@Button
                        val max = maxMarks.toDoubleOrNull() ?: 100.0
                        onSaveResult(
                            ExamResult(
                                examId = ex.id,
                                examTitle = ex.title,
                                term = ex.term,
                                academicYear = ex.academicYear,
                                studentId = st.studentId,
                                studentName = st.fullName,
                                className = st.className,
                                subjectName = subject,
                                marksObtained = obt,
                                maxMarks = max,
                                enteredBy = enteredBy,
                            )
                        ) { ok -> if (ok) showEnterMarks = false }
                    },
                ) { Text("Save Marks") }
            },
            dismissButton = { TextButton(onClick = { showEnterMarks = false }) { Text("Cancel") } },
        )
    }
}
