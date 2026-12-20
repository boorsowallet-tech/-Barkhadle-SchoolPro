package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class UserRole(val label: String, val description: String) {
    SUPER_ADMIN("Super Admin", "Full system & security access"),
    SCHOOL_ADMIN("School Administrator", "Manage students, staff & operations"),
    PRINCIPAL("Principal", "Academic oversight, reports & approvals"),
    TEACHER("Teacher", "Assigned classes, attendance & exam marks"),
    ACCOUNTANT("Accountant", "Fees, payments, receipts & expenses"),
    RECEPTIONIST("Receptionist", "Admissions, directory & announcements"),
    PARENT("Parent", "Children's profile, attendance, fees & results"),
    STUDENT("Student", "Personal profile, attendance & report card");

    val canManageStudents: Boolean
        get() = this in listOf(SUPER_ADMIN, SCHOOL_ADMIN, PRINCIPAL, RECEPTIONIST)

    val canManageTeachers: Boolean
        get() = this in listOf(SUPER_ADMIN, SCHOOL_ADMIN, PRINCIPAL)

    val canManageClasses: Boolean
        get() = this in listOf(SUPER_ADMIN, SCHOOL_ADMIN, PRINCIPAL)

    val canRecordAttendance: Boolean
        get() = this in listOf(SUPER_ADMIN, SCHOOL_ADMIN, PRINCIPAL, TEACHER, RECEPTIONIST)

    val canManageFinance: Boolean
        get() = this in listOf(SUPER_ADMIN, SCHOOL_ADMIN, PRINCIPAL, ACCOUNTANT)

    val canManageExams: Boolean
        get() = this in listOf(SUPER_ADMIN, SCHOOL_ADMIN, PRINCIPAL, TEACHER)

    val canPostAnnouncements: Boolean
        get() = this in listOf(SUPER_ADMIN, SCHOOL_ADMIN, PRINCIPAL, TEACHER, RECEPTIONIST)

    companion object {
        fun fromRaw(raw: String?): UserRole =
            entries.firstOrNull { it.name == raw } ?: SCHOOL_ADMIN
    }
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val email: String = "",
    val displayName: String = "",
    val role: String = UserRole.SCHOOL_ADMIN.name,
    val schoolName: String = "BARKHADLE PRIMARY SCHOOL",
    val academicYear: String = "2026-2027",
    val currentTerm: String = "Term 1",
    val phone: String = "",
    val linkedStudentId: String = "",
    val linkedTeacherId: String = "",
    val seededVersion: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    val parsedRole: UserRole get() = UserRole.fromRaw(role)
}

@Keep
@IgnoreExtraProperties
data class Student(
    @DocumentId val id: String = "",
    val studentId: String = "",
    val fullName: String = "",
    val gender: String = "Male",
    val dateOfBirth: String = "",
    val className: String = "Grade 1",
    val parentName: String = "",
    val parentPhone: String = "",
    val address: String = "",
    val photoUri: String = "",
    val admissionDate: String = "",
    val status: String = "ACTIVE",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class Teacher(
    @DocumentId val id: String = "",
    val teacherId: String = "",
    val fullName: String = "",
    val gender: String = "Unspecified",
    val subject: String = "Mathematics",
    val phone: String = "",
    val email: String = "",
    val address: String = "",
    val qualification: String = "",
    val assignedClasses: List<String> = emptyList(),
    val assignedSubjects: List<String> = emptyList(),
    val salary: Double = 0.0,
    val employmentDate: String = "",
    val status: String = "ACTIVE",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class SchoolClass(
    @DocumentId val id: String = "",
    val className: String = "",
    val gradeLevel: String = "",
    val section: String = "A",
    val teacherId: String = "",
    val teacherName: String = "",
    val academicYear: String = "2026-2027",
    val capacity: Long = 40L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class AttendanceRecord(
    @DocumentId val id: String = "",
    val studentId: String = "",
    val studentName: String = "",
    val className: String = "",
    val date: String = "",
    val status: String = "PRESENT",
    val recordedBy: String = "",
    val remarks: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class StudentFee(
    @DocumentId val id: String = "",
    val studentId: String = "",
    val studentName: String = "",
    val className: String = "",
    val feeTitle: String = "",
    val feeType: String = "TERM",
    val amountDue: Double = 0.0,
    val term: String = "Term 1",
    val academicYear: String = "2026-2027",
    val dueDate: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class PaymentRecord(
    @DocumentId val id: String = "",
    val receiptNumber: String = "",
    val studentId: String = "",
    val studentName: String = "",
    val className: String = "",
    val amount: Double = 0.0,
    val paymentDate: String = "",
    val paymentMethod: String = "CASH",
    val receivedBy: String = "",
    val description: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class ExpenseRecord(
    @DocumentId val id: String = "",
    val title: String = "",
    val category: String = "OTHER",
    val amount: Double = 0.0,
    val expenseDate: String = "",
    val description: String = "",
    val authorizedBy: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class Exam(
    @DocumentId val id: String = "",
    val title: String = "",
    val term: String = "Term 1",
    val academicYear: String = "2026-2027",
    val startDate: String = "",
    val endDate: String = "",
    val status: String = "ACTIVE",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class ExamResult(
    @DocumentId val id: String = "",
    val examId: String = "",
    val examTitle: String = "",
    val term: String = "Term 1",
    val academicYear: String = "2026-2027",
    val studentId: String = "",
    val studentName: String = "",
    val className: String = "",
    val subjectName: String = "",
    val marksObtained: Double = 0.0,
    val maxMarks: Double = 100.0,
    val grade: String = "A",
    val remarks: String = "",
    val enteredBy: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class Announcement(
    @DocumentId val id: String = "",
    val title: String = "",
    val body: String = "",
    val targetRole: String = "ALL",
    val priority: String = "NORMAL",
    val category: String = "General",
    val postedBy: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class AuditLog(
    @DocumentId val id: String = "",
    val action: String = "",
    val entityType: String = "",
    val entityId: String = "",
    val summary: String = "",
    val actorEmail: String = "",
    val actorRole: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
)

fun computeLetterGrade(obtained: Double, maxMarks: Double): String {
    if (maxMarks <= 0.0) return "N/A"
    val pct = (obtained / maxMarks) * 100.0
    return when {
        pct >= 90.0 -> "A+"
        pct >= 80.0 -> "A"
        pct >= 70.0 -> "B"
        pct >= 60.0 -> "C"
        pct >= 50.0 -> "D"
        else -> "F"
    }
}

fun sanitizeFirestoreId(raw: String): String =
    raw.trim().replace(Regex("[^a-zA-Z0-9_\\-]"), "_").take(120).ifEmpty { "doc_${System.currentTimeMillis()}" }
