package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.AttendanceRecord
import com.example.data.BarkhadleSeedData
import com.example.data.ExamResult
import com.example.data.PaymentRecord
import com.example.data.Student
import com.example.data.StudentFee
import com.example.ui.components.AvatarInitials
import com.example.ui.components.ConfirmActionDialog
import com.example.ui.components.EmptyIllustrationState
import com.example.ui.components.StatusPill
import com.example.ui.theme.ForestEmerald
import com.example.ui.theme.ForestEmeraldSoft
import com.example.ui.theme.SchoolGoldSoft
import com.example.ui.theme.SchoolNavy
import com.example.ui.theme.SchoolNavySoft
import java.io.BufferedReader
import java.io.InputStreamReader

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StudentsScreen(
    students: List<Student>,
    attendance: List<AttendanceRecord>,
    fees: List<StudentFee>,
    payments: List<PaymentRecord>,
    results: List<ExamResult>,
    canEdit: Boolean,
    onSaveStudent: (Student, Boolean, (Boolean) -> Unit) -> Unit,
    onDeleteStudent: (Student) -> Unit,
    onImportStudents: (List<Student>) -> Unit,
    onOpenIdCard: (Student) -> Unit,
    onShowMessage: (String) -> Unit,
) {
    val context = LocalContext.current
    var search by remember { mutableStateOf("") }
    var selectedGrade by remember { mutableStateOf("All") }
    var selectedGender by remember { mutableStateOf("All") }

    var editingStudent by remember { mutableStateOf<Student?>(null) }
    var showCreateDialog by remember { mutableStateOf(false) }
    var viewingStudent by remember { mutableStateOf<Student?>(null) }
    var pendingDelete by remember { mutableStateOf<Student?>(null) }

    val csvPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        if (uri != null) {
            try {
                val parsed = parseStudentsCsv(context.contentResolver.openInputStream(uri)?.let { BufferedReader(InputStreamReader(it)) })
                if (parsed.isEmpty()) onShowMessage("No valid student rows found in CSV file.")
                else onImportStudents(parsed)
            } catch (e: Exception) {
                onShowMessage("Failed to read CSV: ${e.localizedMessage}")
            }
        }
    }

    val filtered = remember(students, search, selectedGrade, selectedGender) {
        students.filter { s ->
            (selectedGrade == "All" || s.className == selectedGrade) &&
                (selectedGender == "All" || s.gender.equals(selectedGender, true)) &&
                (search.isBlank() ||
                    s.fullName.contains(search, true) ||
                    s.studentId.contains(search, true) ||
                    s.parentPhone.contains(search, true))
        }
    }

    Scaffold(
        floatingActionButton = {
            if (canEdit) {
                FloatingActionButton(
                    onClick = { showCreateDialog = true },
                    containerColor = ForestEmerald,
                    contentColor = Color.White,
                    modifier = Modifier.testTag("add_student_fab"),
                ) {
                    Icon(Icons.Default.Add, contentDescription = "Register Student")
                }
            }
        },
        containerColor = MaterialTheme.colorScheme.background,
    ) { innerPadding ->
        Column(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
            Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column {
                        Text("Students Directory", style = MaterialTheme.typography.headlineMedium)
                        Text(
                            "${filtered.size} of ${students.size} students shown",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    if (canEdit) {
                        OutlinedButton(
                            onClick = { csvPicker.launch(arrayOf("text/*", "application/csv", "application/vnd.ms-excel")) },
                            modifier = Modifier.testTag("import_csv_button"),
                        ) {
                            Icon(Icons.Default.UploadFile, contentDescription = "Import CSV", modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Import CSV")
                        }
                    }
                }
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(
                    value = search,
                    onValueChange = { search = it },
                    modifier = Modifier.fillMaxWidth().testTag("student_search_input"),
                    placeholder = { Text("Search name, ID (S204450), or phone") },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                )
                Spacer(Modifier.height(8.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    item {
                        FilterChip(
                            selected = selectedGender == "All",
                            onClick = { selectedGender = "All" },
                            label = { Text("All Genders") },
                        )
                    }
                    item {
                        FilterChip(
                            selected = selectedGender == "Male",
                            onClick = { selectedGender = if (selectedGender == "Male") "All" else "Male" },
                            label = { Text("Male") },
                        )
                    }
                    item {
                        FilterChip(
                            selected = selectedGender == "Female",
                            onClick = { selectedGender = if (selectedGender == "Female") "All" else "Female" },
                            label = { Text("Female") },
                        )
                    }
                }
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(listOf("All") + BarkhadleSeedData.GRADES) { g ->
                        FilterChip(
                            selected = selectedGrade == g,
                            onClick = { selectedGrade = g },
                            label = { Text(if (g == "All") "All Grades" else g) },
                        )
                    }
                }
            }

            if (filtered.isEmpty()) {
                EmptyIllustrationState(
                    title = "No matching students",
                    subtitle = "Try clearing your filters or register a new student.",
                )
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 88.dp, top = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    items(filtered, key = { it.id.ifBlank { it.studentId } }) { student ->
                        StudentListCard(
                            student = student,
                            canEdit = canEdit,
                            onClick = { viewingStudent = student },
                            onEdit = { editingStudent = student },
                            onDelete = { pendingDelete = student },
                            onIdCard = { onOpenIdCard(student) },
                        )
                    }
                }
            }
        }
    }

    if (showCreateDialog) {
        val nextId = remember(students) {
            val maxNum = students.mapNotNull {
                it.studentId.removePrefix("S").toIntOrNull()
            }.maxOrNull() ?: 204549
            "S${maxNum + 1}"
        }
        StudentFormDialog(
            initial = Student(studentId = nextId, parentPhone = BarkhadleSeedData.PARENT_PHONE_ALL),
            isNew = true,
            onDismiss = { showCreateDialog = false },
            onSave = { st -> onSaveStudent(st, true) { ok -> if (ok) showCreateDialog = false } },
        )
    }

    editingStudent?.let { st ->
        StudentFormDialog(
            initial = st,
            isNew = false,
            onDismiss = { editingStudent = null },
            onSave = { updated -> onSaveStudent(updated, false) { ok -> if (ok) editingStudent = null } },
        )
    }

    pendingDelete?.let { st ->
        ConfirmActionDialog(
            title = "Delete Student Record",
            message = "Are you sure you want to permanently remove ${st.fullName} (${st.studentId})?",
            confirmLabel = "Delete",
            destructive = true,
            onConfirm = {
                onDeleteStudent(st)
                pendingDelete = null
            },
            onDismiss = { pendingDelete = null },
        )
    }

    viewingStudent?.let { st ->
        val stAtt = attendance.filter { it.studentId == st.studentId }
        val stFees = fees.filter { it.studentId == st.studentId }.sumOf { it.amountDue }
        val stPaid = payments.filter { it.studentId == st.studentId }.sumOf { it.amount }
        val stResults = results.filter { it.studentId == st.studentId }

        ModalBottomSheet(onDismissRequest = { viewingStudent = null }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp)
                    .verticalScroll(rememberScrollState()),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (st.photoUri.isNotBlank()) {
                        AsyncImage(
                            model = st.photoUri,
                            contentDescription = st.fullName,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.size(64.dp).clip(CircleShape),
                        )
                    } else {
                        AvatarInitials(st.fullName, size = 64.dp)
                    }
                    Spacer(Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(st.fullName, style = MaterialTheme.typography.titleLarge)
                        Text("${st.studentId}  •  ${st.className}  •  ${st.gender}", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(Modifier.height(4.dp))
                        StatusPill(st.status, ForestEmeraldSoft, ForestEmerald)
                    }
                }
                Spacer(Modifier.height(16.dp))
                ProfileInfoRow("Parent / Guardian", st.parentName.ifBlank { "—" })
                ProfileInfoRow("Parent Phone", st.parentPhone.ifBlank { "—" })
                ProfileInfoRow("Date of Birth", st.dateOfBirth.ifBlank { "—" })
                ProfileInfoRow("Address", st.address.ifBlank { "—" })
                ProfileInfoRow("Admission Date", st.admissionDate.ifBlank { "—" })
                Spacer(Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    SummaryMiniBox("Present", "${stAtt.count { it.status == "PRESENT" }}", Modifier.weight(1f))
                    SummaryMiniBox("Balance", "$${String.format("%.0f", (stFees - stPaid).coerceAtLeast(0.0))}", Modifier.weight(1f))
                    SummaryMiniBox("Subjects", "${stResults.size}", Modifier.weight(1f))
                }
                Spacer(Modifier.height(16.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    Button(
                        onClick = { viewingStudent = null; onOpenIdCard(st) },
                        modifier = Modifier.weight(1f),
                    ) {
                        Icon(Icons.Default.Badge, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("ID Card")
                    }
                    if (canEdit) {
                        OutlinedButton(
                            onClick = { viewingStudent = null; editingStudent = st },
                            modifier = Modifier.weight(1f),
                        ) {
                            Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Edit")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StudentListCard(
    student: Student,
    canEdit: Boolean,
    onClick: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onIdCard: () -> Unit,
) {
    Card(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Row(
            modifier = Modifier.padding(12.dp).fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (student.photoUri.isNotBlank()) {
                AsyncImage(
                    model = student.photoUri,
                    contentDescription = student.fullName,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.size(46.dp).clip(CircleShape),
                )
            } else {
                AvatarInitials(
                    name = student.fullName,
                    size = 46.dp,
                    containerColor = if (student.gender == "Female") ForestEmeraldSoft else SchoolNavySoft,
                    contentColor = if (student.gender == "Female") ForestEmerald else SchoolNavy,
                )
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = student.fullName,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = student.studentId,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    Text("•", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(
                        text = "${student.className} • ${student.gender}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Phone, contentDescription = null, modifier = Modifier.size(12.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = student.parentPhone.ifBlank { "No phone" },
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            IconButton(onClick = onIdCard) {
                Icon(Icons.Default.Badge, contentDescription = "View ID Card", tint = MaterialTheme.colorScheme.tertiary, modifier = Modifier.size(20.dp))
            }
            if (canEdit) {
                IconButton(onClick = onEdit) {
                    Icon(Icons.Default.Edit, contentDescription = "Edit Student", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                }
                IconButton(onClick = onDelete) {
                    Icon(Icons.Default.Delete, contentDescription = "Delete Student", tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(20.dp))
                }
            }
        }
    }
}

@Composable
private fun StudentFormDialog(
    initial: Student,
    isNew: Boolean,
    onDismiss: () -> Unit,
    onSave: (Student) -> Unit,
) {
    var studentId by remember { mutableStateOf(initial.studentId) }
    var fullName by remember { mutableStateOf(initial.fullName) }
    var gender by remember { mutableStateOf(initial.gender) }
    var className by remember { mutableStateOf(initial.className) }
    var parentName by remember { mutableStateOf(initial.parentName) }
    var parentPhone by remember { mutableStateOf(initial.parentPhone) }
    var dob by remember { mutableStateOf(initial.dateOfBirth) }
    var address by remember { mutableStateOf(initial.address) }
    var photoUri by remember { mutableStateOf(initial.photoUri) }

    val photoPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri: Uri? ->
        if (uri != null) photoUri = uri.toString()
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (isNew) "Register Student" else "Edit Student") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedButton(
                    onClick = { photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Icon(Icons.Default.PhotoCamera, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(if (photoUri.isBlank()) "Pick Student Photo" else "Photo Selected • Change")
                }
                OutlinedTextField(
                    value = studentId,
                    onValueChange = { if (isNew) studentId = it },
                    label = { Text("Student ID") },
                    enabled = isNew,
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = fullName,
                    onValueChange = { fullName = it },
                    label = { Text("Full Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("student_name_input"),
                )
                Text("Gender", style = MaterialTheme.typography.labelMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(selected = gender == "Male", onClick = { gender = "Male" }, label = { Text("Male") })
                    FilterChip(selected = gender == "Female", onClick = { gender = "Female" }, label = { Text("Female") })
                }
                Text("Grade / Class", style = MaterialTheme.typography.labelMedium)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(BarkhadleSeedData.GRADES) { g ->
                        FilterChip(selected = className == g, onClick = { className = g }, label = { Text(g) })
                    }
                }
                OutlinedTextField(value = parentName, onValueChange = { parentName = it }, label = { Text("Parent Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = parentPhone, onValueChange = { parentPhone = it }, label = { Text("Parent Phone (Text)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = dob, onValueChange = { dob = it }, label = { Text("Date of Birth (YYYY-MM-DD)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = address, onValueChange = { address = it }, label = { Text("Address") }, modifier = Modifier.fillMaxWidth())
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(
                        initial.copy(
                            studentId = studentId.trim(),
                            fullName = fullName.trim(),
                            gender = gender,
                            className = className,
                            parentName = parentName.trim(),
                            parentPhone = parentPhone.trim(),
                            dateOfBirth = dob.trim(),
                            address = address.trim(),
                            photoUri = photoUri,
                        )
                    )
                },
                enabled = studentId.isNotBlank() && fullName.isNotBlank(),
            ) {
                Text(if (isNew) "Register" else "Save")
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}

@Composable
private fun ProfileInfoRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 5.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurface)
    }
}

@Composable
private fun SummaryMiniBox(label: String, value: String, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(SchoolGoldSoft)
            .padding(12.dp),
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(value, style = MaterialTheme.typography.titleLarge, color = ForestEmerald, fontWeight = FontWeight.Bold)
            Text(label, style = MaterialTheme.typography.labelMedium, color = SchoolNavy)
        }
    }
}

private fun parseStudentsCsv(reader: BufferedReader?): List<Student> {
    if (reader == null) return emptyList()
    val lines = reader.useLines { it.toList() }.filter { it.isNotBlank() }
    if (lines.size < 2) return emptyList()
    val headers = lines.first().split(",").map { it.trim().trim('"').lowercase() }
    fun idxOf(vararg keys: String): Int = headers.indexOfFirst { h -> keys.any { h.contains(it) } }
    val idIdx = idxOf("student_id", "student id", "id")
    val nameIdx = idxOf("full_name", "student name", "name")
    val genderIdx = idxOf("gender", "sex")
    val dobIdx = idxOf("date_of_birth", "dob", "birth")
    val classIdx = idxOf("class_name", "grade", "class")
    val pNameIdx = idxOf("parent_name", "parent name", "guardian")
    val pPhoneIdx = idxOf("parent_phone", "parent phone", "phone")
    val addrIdx = idxOf("address")

    return lines.drop(1).mapNotNull { line ->
        val cols = line.split(",").map { it.trim().trim('"') }
        val sid = cols.getOrNull(idIdx).orEmpty()
        if (sid.isBlank()) return@mapNotNull null
        Student(
            studentId = sid,
            fullName = cols.getOrNull(nameIdx).orEmpty().ifBlank { sid },
            gender = if (cols.getOrNull(genderIdx)?.equals("Female", true) == true) "Female" else "Male",
            dateOfBirth = cols.getOrNull(dobIdx).orEmpty(),
            className = cols.getOrNull(classIdx).orEmpty().ifBlank { "Grade 1" },
            parentName = cols.getOrNull(pNameIdx).orEmpty(),
            parentPhone = cols.getOrNull(pPhoneIdx).orEmpty(),
            address = cols.getOrNull(addrIdx).orEmpty(),
        )
    }
}
