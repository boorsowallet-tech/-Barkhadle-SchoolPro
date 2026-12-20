package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Class
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.BarkhadleSeedData
import com.example.data.SchoolClass
import com.example.data.Student
import com.example.data.Teacher
import com.example.ui.components.AvatarInitials
import com.example.ui.components.StatusPill
import com.example.ui.theme.ForestEmerald
import com.example.ui.theme.ForestEmeraldSoft
import com.example.ui.theme.SchoolGoldSoft
import com.example.ui.theme.SchoolNavy
import com.example.ui.theme.SchoolNavySoft
import com.example.ui.theme.StatusErrorBg
import com.example.ui.theme.StatusError

@Composable
fun TeachersScreen(
    teachers: List<Teacher>,
    canEdit: Boolean,
    onSaveTeacher: (Teacher, Boolean, (Boolean) -> Unit) -> Unit,
) {
    var search by remember { mutableStateOf("") }
    var selectedSubject by remember { mutableStateOf("All") }
    var showCreate by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf<Teacher?>(null) }

    val filtered = remember(teachers, search, selectedSubject) {
        teachers.filter { t ->
            (selectedSubject == "All" || t.subject == selectedSubject) &&
                (search.isBlank() || t.fullName.contains(search, true) || t.teacherId.contains(search, true) || t.subject.contains(search, true))
        }
    }

    Scaffold(
        floatingActionButton = {
            if (canEdit) {
                FloatingActionButton(
                    onClick = { showCreate = true },
                    containerColor = SchoolNavy,
                    contentColor = Color.White,
                ) {
                    Icon(Icons.Default.Add, contentDescription = "Add Teacher")
                }
            }
        },
        containerColor = MaterialTheme.colorScheme.background,
    ) { innerPadding ->
        Column(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
            Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)) {
                Text("Teachers (Macallimiinta)", style = MaterialTheme.typography.headlineMedium)
                Text("${filtered.size} of ${teachers.size} teachers • 6 core subjects", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(
                    value = search,
                    onValueChange = { search = it },
                    modifier = Modifier.fillMaxWidth(),
                    placeholder = { Text("Search name, ID (BPT-01), or subject") },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                )
                Spacer(Modifier.height(8.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(listOf("All") + BarkhadleSeedData.SUBJECTS) { subj ->
                        FilterChip(
                            selected = selectedSubject == subj,
                            onClick = { selectedSubject = subj },
                            label = { Text(subj) },
                        )
                    }
                }
            }
            LazyColumn(
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 88.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                items(filtered, key = { it.id.ifBlank { it.teacherId } }) { teacher ->
                    Card(
                        modifier = Modifier.fillMaxWidth().clickable { if (canEdit) editing = teacher },
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp).fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            AvatarInitials(
                                name = teacher.fullName,
                                size = 46.dp,
                                containerColor = SchoolNavySoft,
                                contentColor = SchoolNavy,
                            )
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(teacher.fullName, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Text(teacher.teacherId, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                                    StatusPill(teacher.subject, SchoolGoldSoft, ForestEmerald)
                                }
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Default.Phone, contentDescription = null, modifier = Modifier.size(12.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Spacer(Modifier.width(4.dp))
                                    Text(teacher.phone, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    if (teacher.salary > 0) {
                                        Text("  •  $${String.format("%.0f", teacher.salary)}/mo", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                            }
                            StatusPill(
                                text = teacher.status,
                                containerColor = if (teacher.status == "ACTIVE") ForestEmeraldSoft else StatusErrorBg,
                                contentColor = if (teacher.status == "ACTIVE") ForestEmerald else StatusError,
                            )
                            if (canEdit) {
                                IconButton(onClick = { editing = teacher }) {
                                    Icon(Icons.Default.Edit, contentDescription = "Edit Teacher", modifier = Modifier.size(20.dp))
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCreate) {
        val nextId = remember(teachers) {
            val maxNum = teachers.mapNotNull { it.teacherId.removePrefix("BPT-").toIntOrNull() }.maxOrNull() ?: 20
            "BPT-${String.format("%02d", maxNum + 1)}"
        }
        TeacherFormDialog(
            initial = Teacher(teacherId = nextId, phone = BarkhadleSeedData.TEACHER_PHONE_ALL),
            isNew = true,
            onDismiss = { showCreate = false },
            onSave = { t -> onSaveTeacher(t, true) { ok -> if (ok) showCreate = false } },
        )
    }

    editing?.let { t ->
        TeacherFormDialog(
            initial = t,
            isNew = false,
            onDismiss = { editing = null },
            onSave = { updated -> onSaveTeacher(updated, false) { ok -> if (ok) editing = null } },
        )
    }
}

@Composable
private fun TeacherFormDialog(
    initial: Teacher,
    isNew: Boolean,
    onDismiss: () -> Unit,
    onSave: (Teacher) -> Unit,
) {
    var teacherId by remember { mutableStateOf(initial.teacherId) }
    var fullName by remember { mutableStateOf(initial.fullName) }
    var subject by remember { mutableStateOf(initial.subject) }
    var phone by remember { mutableStateOf(initial.phone) }
    var email by remember { mutableStateOf(initial.email) }
    var qualification by remember { mutableStateOf(initial.qualification) }
    var salary by remember { mutableStateOf(if (initial.salary > 0) initial.salary.toString() else "") }
    var active by remember { mutableStateOf(initial.status == "ACTIVE") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (isNew) "Add Teacher" else "Edit Teacher") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedTextField(value = teacherId, onValueChange = { if (isNew) teacherId = it }, enabled = isNew, label = { Text("Teacher ID") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = fullName, onValueChange = { fullName = it }, label = { Text("Full Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Text("Primary Subject", style = MaterialTheme.typography.labelMedium)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(BarkhadleSeedData.SUBJECTS) { s ->
                        FilterChip(selected = subject == s, onClick = { subject = s }, label = { Text(s) })
                    }
                }
                OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text("Phone Number (Text)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = email, onValueChange = { email = it }, label = { Text("Email") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = qualification, onValueChange = { qualification = it }, label = { Text("Qualification") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = salary, onValueChange = { salary = it }, label = { Text("Monthly Salary ($)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("Account Active", style = MaterialTheme.typography.bodyMedium)
                    Switch(checked = active, onCheckedChange = { active = it })
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(
                        initial.copy(
                            teacherId = teacherId.trim(),
                            fullName = fullName.trim(),
                            subject = subject,
                            phone = phone.trim(),
                            email = email.trim(),
                            qualification = qualification.trim(),
                            salary = salary.toDoubleOrNull() ?: 0.0,
                            status = if (active) "ACTIVE" else "INACTIVE",
                            assignedSubjects = listOf(subject),
                        )
                    )
                },
                enabled = teacherId.isNotBlank() && fullName.isNotBlank(),
            ) {
                Text(if (isNew) "Add" else "Save")
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}

@Composable
fun ClassesScreen(
    classes: List<SchoolClass>,
    students: List<Student>,
    teachers: List<Teacher>,
    canEdit: Boolean,
    onSaveClass: (SchoolClass, String?, (Boolean) -> Unit) -> Unit,
) {
    var editingClass by remember { mutableStateOf<SchoolClass?>(null) }
    var showCreate by remember { mutableStateOf(false) }

    Scaffold(
        floatingActionButton = {
            if (canEdit) {
                FloatingActionButton(
                    onClick = { showCreate = true },
                    containerColor = ForestEmerald,
                    contentColor = Color.White,
                ) {
                    Icon(Icons.Default.Add, contentDescription = "Create Class")
                }
            }
        },
        containerColor = MaterialTheme.colorScheme.background,
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(innerPadding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                Text("Classes & Grades", style = MaterialTheme.typography.headlineMedium)
                Text("${classes.size} classes • ${students.count { it.status == "ACTIVE" }} enrolled students", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            items(classes, key = { it.id.ifBlank { it.className } }) { cls ->
                val enrolled = students.filter { it.status == "ACTIVE" && it.className == cls.className }
                val males = enrolled.count { it.gender == "Male" }
                val females = enrolled.count { it.gender == "Female" }
                Card(
                    modifier = Modifier.fillMaxWidth().clickable { if (canEdit) editingClass = cls },
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.Class, contentDescription = null, tint = ForestEmerald, modifier = Modifier.size(28.dp))
                                Spacer(Modifier.width(12.dp))
                                Column {
                                    Text("${cls.className} (Sec ${cls.section})", style = MaterialTheme.typography.titleLarge)
                                    Text("Teacher: ${cls.teacherName.ifBlank { "Unassigned" }}", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                            StatusPill("${enrolled.size}/${cls.capacity}", ForestEmeraldSoft, ForestEmerald)
                        }
                        Spacer(Modifier.height(10.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.School, contentDescription = null, tint = SchoolNavy, modifier = Modifier.size(16.dp))
                            Text("Male: $males  •  Female: $females  •  Year: ${cls.academicYear}", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }
    }

    if (showCreate) {
        ClassFormDialog(
            initial = SchoolClass(academicYear = BarkhadleSeedData.DEFAULT_ACADEMIC_YEAR, capacity = 40L),
            teachers = teachers,
            onDismiss = { showCreate = false },
            onSave = { c -> onSaveClass(c, null) { ok -> if (ok) showCreate = false } },
        )
    }

    editingClass?.let { cls ->
        ClassFormDialog(
            initial = cls,
            teachers = teachers,
            onDismiss = { editingClass = null },
            onSave = { updated -> onSaveClass(updated, cls.id) { ok -> if (ok) editingClass = null } },
        )
    }
}

@Composable
private fun ClassFormDialog(
    initial: SchoolClass,
    teachers: List<Teacher>,
    onDismiss: () -> Unit,
    onSave: (SchoolClass) -> Unit,
) {
    var className by remember { mutableStateOf(initial.className) }
    var section by remember { mutableStateOf(initial.section) }
    var capacity by remember { mutableStateOf(initial.capacity.toString()) }
    var selectedTeacherId by remember { mutableStateOf(initial.teacherId) }
    var selectedTeacherName by remember { mutableStateOf(initial.teacherName) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial.id.isBlank()) "Create Class" else "Edit Class") },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = className, onValueChange = { className = it }, label = { Text("Class Name (e.g. Grade 1)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = section, onValueChange = { section = it }, label = { Text("Section") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = capacity, onValueChange = { capacity = it }, label = { Text("Capacity") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Text("Assign Class Teacher", style = MaterialTheme.typography.labelMedium)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(teachers) { t ->
                        FilterChip(
                            selected = selectedTeacherId == t.teacherId,
                            onClick = { selectedTeacherId = t.teacherId; selectedTeacherName = t.fullName },
                            label = { Text("${t.teacherId}: ${t.fullName.split(" ").firstOrNull().orEmpty()}") },
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(
                        initial.copy(
                            className = className.trim(),
                            gradeLevel = className.trim(),
                            section = section.trim().ifBlank { "A" },
                            capacity = capacity.toLongOrNull()?.coerceIn(1L, 500L) ?: 40L,
                            teacherId = selectedTeacherId,
                            teacherName = selectedTeacherName,
                        )
                    )
                },
                enabled = className.isNotBlank(),
            ) {
                Text("Save")
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}
