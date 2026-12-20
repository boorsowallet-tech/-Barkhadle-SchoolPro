package com.example.data

import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class BarkhadleRepository(
    private val db: FirebaseFirestore,
    private val userId: String,
    private val auth: FirebaseAuth = Firebase.auth,
) {
    private val userDoc get() = db.collection("users").document(userId)

    private fun requireOwner(): String {
        val uid = auth.currentUser?.uid
            ?: throw IllegalStateException("Please sign in with Google before saving changes.")
        check(uid == userId) { "Active account changed; refusing cross-user write." }
        return uid
    }

    private fun todayDate(): String =
        SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())

    // --- Real-time Flows (ServerTimestampBehavior.ESTIMATE) ---
    fun observeProfile(): Flow<UserProfile?> =
        userDoc.snapshots().map { snap ->
            if (snap.exists()) snap.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            else null
        }

    fun observeStudents(): Flow<List<Student>> =
        userDoc.collection("students").snapshots().map { snap ->
            snap.toObjects(Student::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                .sortedBy { it.studentId }
        }

    fun observeTeachers(): Flow<List<Teacher>> =
        userDoc.collection("teachers").snapshots().map { snap ->
            snap.toObjects(Teacher::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                .sortedBy { it.teacherId }
        }

    fun observeClasses(): Flow<List<SchoolClass>> =
        userDoc.collection("classes").snapshots().map { snap ->
            snap.toObjects(SchoolClass::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                .sortedBy { it.className }
        }

    fun observeAttendance(): Flow<List<AttendanceRecord>> =
        userDoc.collection("attendance").snapshots().map { snap ->
            snap.toObjects(AttendanceRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                .sortedByDescending { it.date }
        }

    fun observeFees(): Flow<List<StudentFee>> =
        userDoc.collection("student_fees").snapshots().map { snap ->
            snap.toObjects(StudentFee::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                .sortedByDescending { it.createdAt?.seconds ?: 0L }
        }

    fun observePayments(): Flow<List<PaymentRecord>> =
        userDoc.collection("payments").snapshots().map { snap ->
            snap.toObjects(PaymentRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                .sortedByDescending { it.createdAt?.seconds ?: 0L }
        }

    fun observeExpenses(): Flow<List<ExpenseRecord>> =
        userDoc.collection("expenses").snapshots().map { snap ->
            snap.toObjects(ExpenseRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                .sortedByDescending { it.expenseDate }
        }

    fun observeExams(): Flow<List<Exam>> =
        userDoc.collection("exams").snapshots().map { snap ->
            snap.toObjects(Exam::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                .sortedByDescending { it.createdAt?.seconds ?: 0L }
        }

    fun observeExamResults(): Flow<List<ExamResult>> =
        userDoc.collection("exam_results").snapshots().map { snap ->
            snap.toObjects(ExamResult::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
        }

    fun observeAnnouncements(): Flow<List<Announcement>> =
        userDoc.collection("announcements").snapshots().map { snap ->
            snap.toObjects(Announcement::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                .sortedByDescending { it.createdAt?.seconds ?: 0L }
        }

    fun observeAuditLogs(): Flow<List<AuditLog>> =
        userDoc.collection("audit_logs").snapshots().map { snap ->
            snap.toObjects(AuditLog::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                .sortedByDescending { it.createdAt?.seconds ?: 0L }
                .take(80)
        }

    // --- Bootstrap Profile & Idempotent Barkhadle 100 Students / 20 Teachers Seeder ---
    suspend fun ensureProfileAndSeedData(): Result<Unit> = runSafe(OperationType.WRITE, userDoc.path) {
        val uid = requireOwner()
        val user = auth.currentUser
        val existingSnap = userDoc.get().await()
        val isBootstrappedAdmin = user?.isEmailVerified == true && user.email == "zaakirzakariye@gmail.com"
        val initialRole = if (isBootstrappedAdmin) UserRole.SUPER_ADMIN.name else UserRole.SCHOOL_ADMIN.name

        if (!existingSnap.exists()) {
            val payload = mapOf(
                "userId" to uid,
                "email" to (user?.email ?: ""),
                "displayName" to (user?.displayName?.takeIf { it.isNotBlank() } ?: "School Admin"),
                "role" to initialRole,
                "schoolName" to BarkhadleSeedData.SCHOOL_NAME,
                "academicYear" to BarkhadleSeedData.DEFAULT_ACADEMIC_YEAR,
                "currentTerm" to BarkhadleSeedData.DEFAULT_TERM,
                "seededVersion" to 0L,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            ).filterValues { it != null }
            userDoc.set(payload).await()
        }

        val currentSeedVer = existingSnap.getLong("seededVersion") ?: 0L
        if (currentSeedVer < BarkhadleSeedData.SEED_VERSION) {
            seedBarkhadleDataNonDestructively()
            userDoc.update(
                mapOf(
                    "seededVersion" to BarkhadleSeedData.SEED_VERSION,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            writeAuditLogInternal("SEED", "DATABASE", "barkhadle_v1", "Loaded 100 students (S204450-S204549), 20 teachers (BPT-01 to BPT-20), and 8 classes")
        }
    }

    private suspend fun seedBarkhadleDataNonDestructively() {
        val today = todayDate()
        // Check existing IDs so we never overwrite or delete modified records
        val existingStudentIds = userDoc.collection("students").get().await().documents.map { it.id }.toSet()
        val existingTeacherIds = userDoc.collection("teachers").get().await().documents.map { it.id }.toSet()
        val existingClassIds = userDoc.collection("classes").get().await().documents.map { it.id }.toSet()

        // Seed Students in Firestore batches (max 450 ops per batch)
        val missingStudents = BarkhadleSeedData.STUDENTS_100.filter { sanitizeFirestoreId(it.studentId) !in existingStudentIds }
        missingStudents.chunked(200).forEach { chunk ->
            val batch = db.batch()
            chunk.forEach { s ->
                val ref = userDoc.collection("students").document(sanitizeFirestoreId(s.studentId))
                batch.set(
                    ref,
                    mapOf(
                        "studentId" to s.studentId,
                        "fullName" to s.fullName,
                        "gender" to s.gender,
                        "className" to s.grade,
                        "parentPhone" to s.parentPhone,
                        "admissionDate" to today,
                        "status" to "ACTIVE",
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                )
            }
            batch.commit().await()
        }

        // Seed Teachers (BPT-01 .. BPT-20)
        val missingTeachers = BarkhadleSeedData.TEACHERS_20.filter { sanitizeFirestoreId(it.teacherId) !in existingTeacherIds }
        if (missingTeachers.isNotEmpty()) {
            val batch = db.batch()
            missingTeachers.forEachIndexed { idx, t ->
                val assignedClasses = listOf("Grade ${(idx % 8) + 1}")
                val ref = userDoc.collection("teachers").document(sanitizeFirestoreId(t.teacherId))
                batch.set(
                    ref,
                    mapOf(
                        "teacherId" to t.teacherId,
                        "fullName" to t.fullName,
                        "gender" to "Unspecified",
                        "subject" to t.subject,
                        "phone" to t.phone,
                        "assignedClasses" to assignedClasses,
                        "assignedSubjects" to listOf(t.subject),
                        "salary" to 0.0,
                        "employmentDate" to today,
                        "status" to "ACTIVE",
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                )
            }
            batch.commit().await()
        }

        // Seed 8 Classes (Grade 1..Grade 8)
        val classBatch = db.batch()
        var classWrites = 0
        BarkhadleSeedData.GRADES.forEachIndexed { idx, grade ->
            val docId = sanitizeFirestoreId(grade.lowercase())
            if (docId !in existingClassIds) {
                val leadTeacher = BarkhadleSeedData.TEACHERS_20[idx % BarkhadleSeedData.TEACHERS_20.size]
                val ref = userDoc.collection("classes").document(docId)
                classBatch.set(
                    ref,
                    mapOf(
                        "className" to grade,
                        "gradeLevel" to grade,
                        "section" to "A",
                        "teacherId" to leadTeacher.teacherId,
                        "teacherName" to leadTeacher.fullName,
                        "academicYear" to BarkhadleSeedData.DEFAULT_ACADEMIC_YEAR,
                        "capacity" to 40L,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                )
                classWrites++
            }
        }
        if (classWrites > 0) classBatch.commit().await()

        // Seed Welcome Announcement if empty
        val annCount = userDoc.collection("announcements").limit(1).get().await().size()
        if (annCount == 0) {
            userDoc.collection("announcements").document("welcome_term_1").set(
                mapOf(
                    "title" to "Welcome to Barkhadle Primary School SMS",
                    "body" to "Official records loaded: 100 students (S204450–S204549) across Grades 1–8 and 20 teachers (BPT-01 to BPT-20). Use Reports to export BARKHADLE_PRIMARY_SCHOOL_DATABASE.xlsx with live formulas.",
                    "targetRole" to "ALL",
                    "priority" to "IMPORTANT",
                    "category" to "Administration",
                    "postedBy" to "System",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
        }
    }

    // --- Profile & Role Management ---
    suspend fun updateProfileRoleAndLinks(
        role: UserRole,
        linkedStudentId: String,
        linkedTeacherId: String,
        academicYear: String,
        currentTerm: String,
    ): Result<Unit> = runSafe(OperationType.UPDATE, userDoc.path) {
        requireOwner()
        userDoc.update(
            mapOf(
                "role" to role.name,
                "linkedStudentId" to linkedStudentId.trim().take(64),
                "linkedTeacherId" to linkedTeacherId.trim().take(64),
                "academicYear" to academicYear.trim().ifBlank { BarkhadleSeedData.DEFAULT_ACADEMIC_YEAR }.take(30),
                "currentTerm" to currentTerm.trim().ifBlank { BarkhadleSeedData.DEFAULT_TERM }.take(40),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
        ).await()
        writeAuditLogInternal("UPDATE", "PROFILE", userId, "Switched active role view to ${role.label}")
    }

    // --- Students CRUD ---
    suspend fun saveStudent(student: Student, isNew: Boolean): Result<Unit> {
        val docId = sanitizeFirestoreId(student.studentId)
        val ref = userDoc.collection("students").document(docId)
        return runSafe(if (isNew) OperationType.CREATE else OperationType.UPDATE, ref.path) {
            requireOwner()
            require(student.studentId.trim().length in 2..40) { "Student ID must be 2–40 characters." }
            require(student.fullName.trim().length in 1..140) { "Full name is required." }
            if (isNew) {
                if (ref.get().await().exists()) error("Student ID ${student.studentId} already exists.")
                val payload = mapOf(
                    "studentId" to student.studentId.trim(),
                    "fullName" to student.fullName.trim(),
                    "gender" to if (student.gender == "Female") "Female" else "Male",
                    "dateOfBirth" to student.dateOfBirth.trim().take(32),
                    "className" to student.className.trim().ifBlank { "Grade 1" }.take(60),
                    "parentName" to student.parentName.trim().take(140),
                    "parentPhone" to student.parentPhone.trim().take(40),
                    "address" to student.address.trim().take(240),
                    "photoUri" to student.photoUri.trim().take(500),
                    "admissionDate" to student.admissionDate.trim().ifBlank { todayDate() }.take(32),
                    "status" to student.status.ifBlank { "ACTIVE" },
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
                ref.set(payload).await()
                writeAuditLogInternal("CREATE", "STUDENT", student.studentId, "Registered student ${student.fullName} (${student.className})")
            } else {
                ref.update(
                    mapOf(
                        "fullName" to student.fullName.trim(),
                        "gender" to if (student.gender == "Female") "Female" else "Male",
                        "dateOfBirth" to student.dateOfBirth.trim().take(32),
                        "className" to student.className.trim().ifBlank { "Grade 1" }.take(60),
                        "parentName" to student.parentName.trim().take(140),
                        "parentPhone" to student.parentPhone.trim().take(40),
                        "address" to student.address.trim().take(240),
                        "photoUri" to student.photoUri.trim().take(500),
                        "admissionDate" to student.admissionDate.trim().take(32),
                        "status" to student.status.ifBlank { "ACTIVE" },
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
                writeAuditLogInternal("UPDATE", "STUDENT", student.studentId, "Updated student ${student.fullName}")
            }
        }
    }

    suspend fun importStudentsSkipDuplicates(records: List<Student>): Result<Int> =
        runSafe(OperationType.WRITE, userDoc.collection("students").path) {
            requireOwner()
            val existing = userDoc.collection("students").get().await().documents.map { it.id }.toSet()
            var imported = 0
            records.filter { sanitizeFirestoreId(it.studentId) !in existing }.chunked(200).forEach { chunk ->
                val batch = db.batch()
                chunk.forEach { s ->
                    val ref = userDoc.collection("students").document(sanitizeFirestoreId(s.studentId))
                    batch.set(
                        ref,
                        mapOf(
                            "studentId" to s.studentId.trim().take(40),
                            "fullName" to s.fullName.trim().ifBlank { s.studentId }.take(140),
                            "gender" to if (s.gender.equals("Female", true)) "Female" else "Male",
                            "dateOfBirth" to s.dateOfBirth.trim().take(32),
                            "className" to s.className.trim().ifBlank { "Grade 1" }.take(60),
                            "parentName" to s.parentName.trim().take(140),
                            "parentPhone" to s.parentPhone.trim().take(40),
                            "address" to s.address.trim().take(240),
                            "admissionDate" to s.admissionDate.trim().ifBlank { todayDate() }.take(32),
                            "status" to "ACTIVE",
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp(),
                        )
                    )
                    imported++
                }
                batch.commit().await()
            }
            if (imported > 0) {
                writeAuditLogInternal("IMPORT", "STUDENT", "batch_$imported", "Imported $imported new student records (duplicates skipped)")
            }
            imported
        }

    suspend fun deleteStudent(student: Student): Result<Unit> {
        val ref = userDoc.collection("students").document(student.id.ifBlank { sanitizeFirestoreId(student.studentId) })
        return runSafe(OperationType.DELETE, ref.path) {
            requireOwner()
            ref.delete().await()
            writeAuditLogInternal("DELETE", "STUDENT", student.studentId, "Deleted student record ${student.fullName}")
        }
    }

    // --- Teachers CRUD ---
    suspend fun saveTeacher(teacher: Teacher, isNew: Boolean): Result<Unit> {
        val docId = sanitizeFirestoreId(teacher.teacherId)
        val ref = userDoc.collection("teachers").document(docId)
        return runSafe(if (isNew) OperationType.CREATE else OperationType.UPDATE, ref.path) {
            requireOwner()
            require(teacher.teacherId.trim().length in 2..40) { "Teacher ID must be 2–40 characters." }
            require(teacher.fullName.trim().isNotEmpty()) { "Teacher full name is required." }
            if (isNew) {
                if (ref.get().await().exists()) error("Teacher ID ${teacher.teacherId} already exists.")
                ref.set(
                    mapOf(
                        "teacherId" to teacher.teacherId.trim(),
                        "fullName" to teacher.fullName.trim().take(140),
                        "gender" to teacher.gender.ifBlank { "Unspecified" },
                        "subject" to teacher.subject.trim().ifBlank { "Mathematics" }.take(80),
                        "phone" to teacher.phone.trim().take(40),
                        "email" to teacher.email.trim().take(160),
                        "address" to teacher.address.trim().take(240),
                        "qualification" to teacher.qualification.trim().take(140),
                        "assignedClasses" to teacher.assignedClasses.take(20),
                        "assignedSubjects" to teacher.assignedSubjects.ifEmpty { listOf(teacher.subject) }.take(20),
                        "salary" to teacher.salary.coerceAtLeast(0.0),
                        "employmentDate" to teacher.employmentDate.trim().ifBlank { todayDate() }.take(32),
                        "status" to teacher.status.ifBlank { "ACTIVE" },
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
                writeAuditLogInternal("CREATE", "TEACHER", teacher.teacherId, "Added teacher ${teacher.fullName} (${teacher.subject})")
            } else {
                ref.update(
                    mapOf(
                        "fullName" to teacher.fullName.trim().take(140),
                        "gender" to teacher.gender.ifBlank { "Unspecified" },
                        "subject" to teacher.subject.trim().ifBlank { "Mathematics" }.take(80),
                        "phone" to teacher.phone.trim().take(40),
                        "email" to teacher.email.trim().take(160),
                        "address" to teacher.address.trim().take(240),
                        "qualification" to teacher.qualification.trim().take(140),
                        "assignedClasses" to teacher.assignedClasses.take(20),
                        "assignedSubjects" to teacher.assignedSubjects.ifEmpty { listOf(teacher.subject) }.take(20),
                        "salary" to teacher.salary.coerceAtLeast(0.0),
                        "employmentDate" to teacher.employmentDate.trim().take(32),
                        "status" to teacher.status.ifBlank { "ACTIVE" },
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
                writeAuditLogInternal("UPDATE", "TEACHER", teacher.teacherId, "Updated teacher ${teacher.fullName}")
            }
        }
    }

    // --- Classes CRUD ---
    suspend fun saveClass(schoolClass: SchoolClass, existingId: String? = null): Result<Unit> {
        val docId = existingId?.takeIf { it.isNotBlank() } ?: sanitizeFirestoreId("${schoolClass.className}_${schoolClass.section}".lowercase())
        val ref = userDoc.collection("classes").document(docId)
        return runSafe(if (existingId == null) OperationType.CREATE else OperationType.UPDATE, ref.path) {
            requireOwner()
            require(schoolClass.className.trim().isNotEmpty()) { "Class name is required." }
            if (existingId == null) {
                ref.set(
                    mapOf(
                        "className" to schoolClass.className.trim().take(60),
                        "gradeLevel" to schoolClass.gradeLevel.ifBlank { schoolClass.className }.take(40),
                        "section" to schoolClass.section.ifBlank { "A" }.take(20),
                        "teacherId" to schoolClass.teacherId.take(40),
                        "teacherName" to schoolClass.teacherName.take(140),
                        "academicYear" to schoolClass.academicYear.ifBlank { BarkhadleSeedData.DEFAULT_ACADEMIC_YEAR }.take(30),
                        "capacity" to schoolClass.capacity.coerceIn(1L, 500L),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            } else {
                ref.update(
                    mapOf(
                        "className" to schoolClass.className.trim().take(60),
                        "gradeLevel" to schoolClass.gradeLevel.ifBlank { schoolClass.className }.take(40),
                        "section" to schoolClass.section.ifBlank { "A" }.take(20),
                        "teacherId" to schoolClass.teacherId.take(40),
                        "teacherName" to schoolClass.teacherName.take(140),
                        "academicYear" to schoolClass.academicYear.ifBlank { BarkhadleSeedData.DEFAULT_ACADEMIC_YEAR }.take(30),
                        "capacity" to schoolClass.capacity.coerceIn(1L, 500L),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            }
        }
    }

    // --- Attendance (Deterministic ID prevents duplicate student+date) ---
    suspend fun saveBulkAttendance(
        records: List<AttendanceRecord>,
        recordedBy: String,
    ): Result<Unit> = runSafe(OperationType.WRITE, userDoc.collection("attendance").path) {
        requireOwner()
        if (records.isEmpty()) return@runSafe
        val existingDocs = userDoc.collection("attendance")
            .whereEqualTo("date", records.first().date)
            .get().await().documents.map { it.id }.toSet()

        records.chunked(200).forEach { chunk ->
            val batch = db.batch()
            chunk.forEach { rec ->
                val docId = sanitizeFirestoreId("${rec.studentId}_${rec.date}")
                val ref = userDoc.collection("attendance").document(docId)
                if (docId in existingDocs) {
                    batch.update(
                        ref,
                        mapOf(
                            "studentName" to rec.studentName.take(140),
                            "className" to rec.className.take(60),
                            "status" to rec.status,
                            "recordedBy" to recordedBy.ifBlank { "Admin" }.take(120),
                            "remarks" to rec.remarks.take(240),
                            "updatedAt" to FieldValue.serverTimestamp(),
                        )
                    )
                } else {
                    batch.set(
                        ref,
                        mapOf(
                            "studentId" to rec.studentId.take(40),
                            "studentName" to rec.studentName.take(140),
                            "className" to rec.className.take(60),
                            "date" to rec.date,
                            "status" to rec.status,
                            "recordedBy" to recordedBy.ifBlank { "Admin" }.take(120),
                            "remarks" to rec.remarks.take(240),
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp(),
                        )
                    )
                }
            }
            batch.commit().await()
        }
        writeAuditLogInternal("ATTENDANCE", "CLASS", records.first().className, "Saved ${records.size} attendance entries for ${records.first().date}")
    }

    // --- Fees & Append-Only Payments ---
    suspend fun assignFeeToStudents(
        students: List<Student>,
        feeTitle: String,
        feeType: String,
        amountDue: Double,
        term: String,
        academicYear: String,
        dueDate: String,
    ): Result<Int> = runSafe(OperationType.CREATE, userDoc.collection("student_fees").path) {
        requireOwner()
        require(feeTitle.isNotBlank()) { "Fee title is required." }
        require(amountDue > 0.0) { "Amount due must be greater than 0." }
        var created = 0
        students.chunked(200).forEach { chunk ->
            val batch = db.batch()
            chunk.forEach { s ->
                val docId = sanitizeFirestoreId("${s.studentId}_${feeTitle}_${term}_${academicYear}".lowercase())
                val ref = userDoc.collection("student_fees").document(docId)
                batch.set(
                    ref,
                    mapOf(
                        "studentId" to s.studentId,
                        "studentName" to s.fullName,
                        "className" to s.className,
                        "feeTitle" to feeTitle.trim().take(120),
                        "feeType" to feeType,
                        "amountDue" to amountDue,
                        "term" to term.ifBlank { BarkhadleSeedData.DEFAULT_TERM },
                        "academicYear" to academicYear.ifBlank { BarkhadleSeedData.DEFAULT_ACADEMIC_YEAR },
                        "dueDate" to dueDate.take(32),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                )
                created++
            }
            batch.commit().await()
        }
        writeAuditLogInternal("CREATE", "FEE", feeTitle, "Assigned $feeTitle ($$amountDue) to $created student(s)")
        created
    }

    suspend fun recordPayment(payment: PaymentRecord): Result<PaymentRecord> {
        val docId = sanitizeFirestoreId(payment.receiptNumber)
        val ref = userDoc.collection("payments").document(docId)
        return runSafe(OperationType.CREATE, ref.path) {
            requireOwner()
            require(payment.amount > 0.0) { "Payment amount must be greater than zero." }
            db.runTransaction { tx ->
                val existing = tx.get(ref)
                if (existing.exists()) {
                    throw IllegalStateException("Duplicate receipt number ${payment.receiptNumber} blocked.")
                }
                tx.set(
                    ref,
                    mapOf(
                        "receiptNumber" to payment.receiptNumber.trim(),
                        "studentId" to payment.studentId.trim(),
                        "studentName" to payment.studentName.trim().take(140),
                        "className" to payment.className.trim().take(60),
                        "amount" to payment.amount,
                        "paymentDate" to payment.paymentDate.ifBlank { todayDate() },
                        "paymentMethod" to payment.paymentMethod,
                        "receivedBy" to payment.receivedBy.ifBlank { "Accountant" }.take(120),
                        "description" to payment.description.trim().take(240),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                )
            }.await()
            writeAuditLogInternal("PAYMENT", "PAYMENT", payment.receiptNumber, "Received $${payment.amount} from ${payment.studentId} (${payment.studentName})")
            payment
        }
    }

    // --- Expenses ---
    suspend fun saveExpense(expense: ExpenseRecord): Result<Unit> {
        val ref = userDoc.collection("expenses").document()
        return runSafe(OperationType.CREATE, ref.path) {
            requireOwner()
            require(expense.title.isNotBlank()) { "Expense title is required." }
            require(expense.amount > 0.0) { "Amount must be greater than 0." }
            ref.set(
                mapOf(
                    "title" to expense.title.trim().take(140),
                    "category" to expense.category,
                    "amount" to expense.amount,
                    "expenseDate" to expense.expenseDate.ifBlank { todayDate() },
                    "description" to expense.description.trim().take(300),
                    "authorizedBy" to expense.authorizedBy.ifBlank { "Admin" }.take(120),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            writeAuditLogInternal("CREATE", "EXPENSE", ref.id, "Recorded expense ${expense.title} ($${expense.amount})")
        }
    }

    suspend fun deleteExpense(expenseId: String): Result<Unit> {
        val ref = userDoc.collection("expenses").document(expenseId)
        return runSafe(OperationType.DELETE, ref.path) {
            requireOwner()
            ref.delete().await()
        }
    }

    // --- Exams & Exam Results ---
    suspend fun saveExam(exam: Exam): Result<String> {
        val docId = sanitizeFirestoreId("${exam.title}_${exam.term}_${exam.academicYear}".lowercase())
        val ref = userDoc.collection("exams").document(docId)
        return runSafe(OperationType.CREATE, ref.path) {
            requireOwner()
            require(exam.title.isNotBlank()) { "Exam title is required." }
            ref.set(
                mapOf(
                    "title" to exam.title.trim().take(120),
                    "term" to exam.term.ifBlank { BarkhadleSeedData.DEFAULT_TERM },
                    "academicYear" to exam.academicYear.ifBlank { BarkhadleSeedData.DEFAULT_ACADEMIC_YEAR },
                    "startDate" to exam.startDate.take(32),
                    "endDate" to exam.endDate.take(32),
                    "status" to exam.status.ifBlank { "ACTIVE" },
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            writeAuditLogInternal("CREATE", "EXAM", docId, "Created exam ${exam.title} (${exam.term})")
            docId
        }
    }

    suspend fun saveExamResult(result: ExamResult): Result<Unit> {
        val docId = sanitizeFirestoreId("${result.examId}_${result.studentId}_${result.subjectName}".lowercase())
        val ref = userDoc.collection("exam_results").document(docId)
        return runSafe(OperationType.WRITE, ref.path) {
            requireOwner()
            require(result.maxMarks > 0.0) { "Max marks must be greater than zero." }
            require(result.marksObtained in 0.0..result.maxMarks) { "Marks must be between 0 and ${result.maxMarks}." }
            val grade = computeLetterGrade(result.marksObtained, result.maxMarks)
            val exists = ref.get().await().exists()
            if (exists) {
                ref.update(
                    mapOf(
                        "examTitle" to result.examTitle.take(120),
                        "term" to result.term.take(40),
                        "academicYear" to result.academicYear.take(30),
                        "studentName" to result.studentName.take(140),
                        "className" to result.className.take(60),
                        "marksObtained" to result.marksObtained,
                        "maxMarks" to result.maxMarks,
                        "grade" to grade,
                        "remarks" to result.remarks.take(200),
                        "enteredBy" to result.enteredBy.ifBlank { "Teacher" }.take(120),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            } else {
                ref.set(
                    mapOf(
                        "examId" to result.examId.take(80),
                        "examTitle" to result.examTitle.take(120),
                        "term" to result.term.take(40),
                        "academicYear" to result.academicYear.take(30),
                        "studentId" to result.studentId.take(40),
                        "studentName" to result.studentName.take(140),
                        "className" to result.className.take(60),
                        "subjectName" to result.subjectName.take(80),
                        "marksObtained" to result.marksObtained,
                        "maxMarks" to result.maxMarks,
                        "grade" to grade,
                        "remarks" to result.remarks.take(200),
                        "enteredBy" to result.enteredBy.ifBlank { "Teacher" }.take(120),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            }
        }
    }

    // --- Announcements ---
    suspend fun postAnnouncement(announcement: Announcement): Result<Unit> {
        val ref = userDoc.collection("announcements").document()
        return runSafe(OperationType.CREATE, ref.path) {
            requireOwner()
            require(announcement.title.isNotBlank() && announcement.body.isNotBlank()) { "Title and message are required." }
            ref.set(
                mapOf(
                    "title" to announcement.title.trim().take(160),
                    "body" to announcement.body.trim().take(2000),
                    "targetRole" to announcement.targetRole,
                    "priority" to announcement.priority,
                    "category" to announcement.category.ifBlank { "General" }.take(60),
                    "postedBy" to announcement.postedBy.ifBlank { "Admin" }.take(120),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            writeAuditLogInternal("CREATE", "ANNOUNCEMENT", ref.id, "Posted notice: ${announcement.title}")
        }
    }

    suspend fun deleteAnnouncement(id: String): Result<Unit> {
        val ref = userDoc.collection("announcements").document(id)
        return runSafe(OperationType.DELETE, ref.path) {
            requireOwner()
            ref.delete().await()
        }
    }

    private suspend fun writeAuditLogInternal(action: String, entityType: String, entityId: String, summary: String) {
        try {
            val user = auth.currentUser
            val ref = userDoc.collection("audit_logs").document()
            ref.set(
                mapOf(
                    "action" to action.take(60),
                    "entityType" to entityType.take(60),
                    "entityId" to sanitizeFirestoreId(entityId),
                    "summary" to summary.take(400),
                    "actorEmail" to (user?.email ?: "").take(160),
                    "actorRole" to "ADMIN",
                    "createdAt" to FieldValue.serverTimestamp(),
                )
            ).await()
        } catch (_: Exception) {
            // Audit log failures should not crash the primary operation
        }
    }

    private suspend inline fun <T> runSafe(
        op: OperationType,
        path: String,
        block: () -> T,
    ): Result<T> = try {
        Result.success(block())
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, op, path)
        Result.failure(e)
    }
}
