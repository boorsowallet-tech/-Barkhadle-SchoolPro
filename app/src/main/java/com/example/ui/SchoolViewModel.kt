package com.example.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.Announcement
import com.example.data.AttendanceRecord
import com.example.data.AuditLog
import com.example.data.BarkhadleRepository
import com.example.data.BarkhadleSeedData
import com.example.data.Exam
import com.example.data.ExamResult
import com.example.data.ExpenseRecord
import com.example.data.PaymentRecord
import com.example.data.SchoolClass
import com.example.data.Student
import com.example.data.StudentFee
import com.example.data.Teacher
import com.example.data.UiState
import com.example.data.UserProfile
import com.example.data.UserRole
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class DashboardMetrics(
    val totalStudents: Int = 0,
    val maleStudents: Int = 0,
    val femaleStudents: Int = 0,
    val totalTeachers: Int = 0,
    val totalClasses: Int = 0,
    val todayPresent: Int = 0,
    val todayAbsent: Int = 0,
    val todayLate: Int = 0,
    val totalFeesAssigned: Double = 0.0,
    val totalFeesCollected: Double = 0.0,
    val outstandingFees: Double = 0.0,
    val totalExpenses: Double = 0.0,
    val monthlyIncome: Double = 0.0,
    val monthlyExpenses: Double = 0.0,
    val studentsByGrade: List<Pair<String, Int>> = emptyList(),
    val teachersBySubject: List<Pair<String, Int>> = emptyList(),
)

class SchoolViewModel(
    val repository: BarkhadleRepository,
    val currentUserId: String,
) : ViewModel() {

    private val _bootstrapError = MutableStateFlow<String?>(null)
    val bootstrapError: StateFlow<String?> = _bootstrapError.asStateFlow()

    private val _isBootstrapping = MutableStateFlow(true)
    val isBootstrapping: StateFlow<Boolean> = _isBootstrapping.asStateFlow()

    private val _toastMessage = MutableStateFlow<String?>(null)
    val toastMessage: StateFlow<String?> = _toastMessage.asStateFlow()

    init {
        bootstrap()
    }

    fun bootstrap() {
        viewModelScope.launch {
            _isBootstrapping.value = true
            _bootstrapError.value = null
            repository.ensureProfileAndSeedData()
                .onFailure { _bootstrapError.value = it.localizedMessage ?: "Failed to initialize school database" }
            _isBootstrapping.value = false
        }
    }

    fun showToast(msg: String) {
        _toastMessage.value = msg
    }

    fun clearToast() {
        _toastMessage.value = null
    }

    private fun <T> Flow<T>.asUiState(defaultMessage: String): StateFlow<UiState<T>> =
        this.map<T, UiState<T>> { UiState.Success(it) }
            .catch { error ->
                val fsError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (fsError == null && error is CancellationException) throw error
                emit(UiState.Error((fsError ?: error).message ?: defaultMessage))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
                initialValue = UiState.Loading,
            )

    val profileState: StateFlow<UiState<UserProfile?>> =
        repository.observeProfile().asUiState("Failed to load profile")

    val studentsState: StateFlow<UiState<List<Student>>> =
        repository.observeStudents().asUiState("Failed to load students")

    val teachersState: StateFlow<UiState<List<Teacher>>> =
        repository.observeTeachers().asUiState("Failed to load teachers")

    val classesState: StateFlow<UiState<List<SchoolClass>>> =
        repository.observeClasses().asUiState("Failed to load classes")

    val attendanceState: StateFlow<UiState<List<AttendanceRecord>>> =
        repository.observeAttendance().asUiState("Failed to load attendance")

    val feesState: StateFlow<UiState<List<StudentFee>>> =
        repository.observeFees().asUiState("Failed to load fees")

    val paymentsState: StateFlow<UiState<List<PaymentRecord>>> =
        repository.observePayments().asUiState("Failed to load payments")

    val expensesState: StateFlow<UiState<List<ExpenseRecord>>> =
        repository.observeExpenses().asUiState("Failed to load expenses")

    val examsState: StateFlow<UiState<List<Exam>>> =
        repository.observeExams().asUiState("Failed to load exams")

    val examResultsState: StateFlow<UiState<List<ExamResult>>> =
        repository.observeExamResults().asUiState("Failed to load exam results")

    val announcementsState: StateFlow<UiState<List<Announcement>>> =
        repository.observeAnnouncements().asUiState("Failed to load announcements")

    val auditLogsState: StateFlow<UiState<List<AuditLog>>> =
        repository.observeAuditLogs().asUiState("Failed to load audit logs")

    val metricsState: StateFlow<DashboardMetrics> = combine(
        combine(studentsState, teachersState, classesState) { s, t, c ->
            Triple(
                (s as? UiState.Success)?.data ?: emptyList(),
                (t as? UiState.Success)?.data ?: emptyList(),
                (c as? UiState.Success)?.data ?: emptyList(),
            )
        },
        combine(attendanceState, feesState, paymentsState, expensesState) { a, f, p, e ->
            listOf(
                (a as? UiState.Success)?.data ?: emptyList(),
                (f as? UiState.Success)?.data ?: emptyList(),
                (p as? UiState.Success)?.data ?: emptyList(),
                (e as? UiState.Success)?.data ?: emptyList(),
            )
        }
    ) { (students, teachers, classes), lists ->
        @Suppress("UNCHECKED_CAST")
        val attendance = lists[0] as List<AttendanceRecord>
        @Suppress("UNCHECKED_CAST")
        val fees = lists[1] as List<StudentFee>
        @Suppress("UNCHECKED_CAST")
        val payments = lists[2] as List<PaymentRecord>
        @Suppress("UNCHECKED_CAST")
        val expenses = lists[3] as List<ExpenseRecord>

        val today = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
        val monthPrefix = today.take(7)
        val todayAtt = attendance.filter { it.date == today }
        val totalFees = fees.sumOf { it.amountDue }
        val totalPaid = payments.sumOf { it.amount }
        val activeStudents = students.filter { it.status == "ACTIVE" }

        DashboardMetrics(
            totalStudents = activeStudents.size,
            maleStudents = activeStudents.count { it.gender == "Male" },
            femaleStudents = activeStudents.count { it.gender == "Female" },
            totalTeachers = teachers.count { it.status == "ACTIVE" },
            totalClasses = classes.size,
            todayPresent = todayAtt.count { it.status == "PRESENT" },
            todayAbsent = todayAtt.count { it.status == "ABSENT" },
            todayLate = todayAtt.count { it.status == "LATE" },
            totalFeesAssigned = totalFees,
            totalFeesCollected = totalPaid,
            outstandingFees = (totalFees - totalPaid).coerceAtLeast(0.0),
            totalExpenses = expenses.sumOf { it.amount },
            monthlyIncome = payments.filter { it.paymentDate.startsWith(monthPrefix) }.sumOf { it.amount },
            monthlyExpenses = expenses.filter { it.expenseDate.startsWith(monthPrefix) }.sumOf { it.amount },
            studentsByGrade = BarkhadleSeedData.GRADES.map { g -> g to activeStudents.count { it.className == g } },
            teachersBySubject = BarkhadleSeedData.SUBJECTS.map { subj -> subj to teachers.count { it.subject == subj } },
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
        initialValue = DashboardMetrics(),
    )

    // --- Actions ---
    fun saveStudent(student: Student, isNew: Boolean, onDone: (Boolean) -> Unit = {}) {
        viewModelScope.launch {
            repository.saveStudent(student, isNew)
                .onSuccess { showToast(if (isNew) "Student ${student.studentId} registered" else "Student updated"); onDone(true) }
                .onFailure { showToast(it.localizedMessage ?: "Failed to save student"); onDone(false) }
        }
    }

    fun deleteStudent(student: Student) {
        viewModelScope.launch {
            repository.deleteStudent(student)
                .onSuccess { showToast("Deleted ${student.fullName}") }
                .onFailure { showToast(it.localizedMessage ?: "Failed to delete student") }
        }
    }

    fun importStudents(records: List<Student>) {
        viewModelScope.launch {
            repository.importStudentsSkipDuplicates(records)
                .onSuccess { count -> showToast("Imported $count new student(s) (duplicates skipped)") }
                .onFailure { showToast(it.localizedMessage ?: "Import failed") }
        }
    }

    fun saveTeacher(teacher: Teacher, isNew: Boolean, onDone: (Boolean) -> Unit = {}) {
        viewModelScope.launch {
            repository.saveTeacher(teacher, isNew)
                .onSuccess { showToast(if (isNew) "Teacher ${teacher.teacherId} added" else "Teacher updated"); onDone(true) }
                .onFailure { showToast(it.localizedMessage ?: "Failed to save teacher"); onDone(false) }
        }
    }

    fun saveClass(schoolClass: SchoolClass, existingId: String? = null, onDone: (Boolean) -> Unit = {}) {
        viewModelScope.launch {
            repository.saveClass(schoolClass, existingId)
                .onSuccess { showToast("Class saved"); onDone(true) }
                .onFailure { showToast(it.localizedMessage ?: "Failed to save class"); onDone(false) }
        }
    }

    fun saveBulkAttendance(records: List<AttendanceRecord>, recordedBy: String) {
        viewModelScope.launch {
            repository.saveBulkAttendance(records, recordedBy)
                .onSuccess { showToast("Saved attendance for ${records.size} student(s)") }
                .onFailure { showToast(it.localizedMessage ?: "Failed to save attendance") }
        }
    }

    fun assignFee(
        students: List<Student>,
        feeTitle: String,
        feeType: String,
        amountDue: Double,
        term: String,
        academicYear: String,
        dueDate: String,
        onDone: (Boolean) -> Unit = {},
    ) {
        viewModelScope.launch {
            repository.assignFeeToStudents(students, feeTitle, feeType, amountDue, term, academicYear, dueDate)
                .onSuccess { count -> showToast("Assigned fee to $count student(s)"); onDone(true) }
                .onFailure { showToast(it.localizedMessage ?: "Failed to assign fee"); onDone(false) }
        }
    }

    fun recordPayment(payment: PaymentRecord, onSaved: (PaymentRecord?) -> Unit = {}) {
        viewModelScope.launch {
            repository.recordPayment(payment)
                .onSuccess { saved -> showToast("Receipt ${saved.receiptNumber} recorded"); onSaved(saved) }
                .onFailure { showToast(it.localizedMessage ?: "Failed to record payment"); onSaved(null) }
        }
    }

    fun saveExpense(expense: ExpenseRecord, onDone: (Boolean) -> Unit = {}) {
        viewModelScope.launch {
            repository.saveExpense(expense)
                .onSuccess { showToast("Expense recorded"); onDone(true) }
                .onFailure { showToast(it.localizedMessage ?: "Failed to save expense"); onDone(false) }
        }
    }

    fun deleteExpense(id: String) {
        viewModelScope.launch {
            repository.deleteExpense(id)
                .onSuccess { showToast("Expense removed") }
                .onFailure { showToast(it.localizedMessage ?: "Failed to remove expense") }
        }
    }

    fun saveExam(exam: Exam, onDone: (Boolean) -> Unit = {}) {
        viewModelScope.launch {
            repository.saveExam(exam)
                .onSuccess { showToast("Exam ${exam.title} saved"); onDone(true) }
                .onFailure { showToast(it.localizedMessage ?: "Failed to save exam"); onDone(false) }
        }
    }

    fun saveExamResult(result: ExamResult, onDone: (Boolean) -> Unit = {}) {
        viewModelScope.launch {
            repository.saveExamResult(result)
                .onSuccess { showToast("Marks saved (${result.subjectName})"); onDone(true) }
                .onFailure { showToast(it.localizedMessage ?: "Failed to save marks"); onDone(false) }
        }
    }

    fun postAnnouncement(announcement: Announcement, onDone: (Boolean) -> Unit = {}) {
        viewModelScope.launch {
            repository.postAnnouncement(announcement)
                .onSuccess { showToast("Announcement published"); onDone(true) }
                .onFailure { showToast(it.localizedMessage ?: "Failed to post announcement"); onDone(false) }
        }
    }

    fun deleteAnnouncement(id: String) {
        viewModelScope.launch {
            repository.deleteAnnouncement(id)
                .onSuccess { showToast("Announcement removed") }
                .onFailure { showToast(it.localizedMessage ?: "Failed to delete announcement") }
        }
    }

    fun updateRoleAndSettings(
        role: UserRole,
        linkedStudentId: String,
        linkedTeacherId: String,
        academicYear: String,
        currentTerm: String,
    ) {
        viewModelScope.launch {
            repository.updateProfileRoleAndLinks(role, linkedStudentId, linkedTeacherId, academicYear, currentTerm)
                .onSuccess { showToast("Active role updated to ${role.label}") }
                .onFailure { showToast(it.localizedMessage ?: "Failed to update settings") }
        }
    }

    companion object {
        const val STOP_TIMEOUT_MS = 5000L
    }
}
