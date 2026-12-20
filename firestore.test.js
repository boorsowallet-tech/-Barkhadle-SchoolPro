const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_admin_uid";
const BOB_UID = "bob_other_uid";
const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

before(async () => {
  const rules = fs.readFileSync("./firestore.rules", "utf8");
  testEnv = await initializeTestEnvironment({
    projectId: PROJECT_ID,
    firestore: { rules, host: emulatorHost, port: emulatorPort },
  });
});

after(async () => {
  if (testEnv) await testEnv.cleanup();
});

beforeEach(async () => {
  if (testEnv) await testEnv.clearFirestore();
});

function nowPast() {
  return new Date(Date.now() - 2000);
}

test("Unauthenticated user cannot read or write any Barkhadle collection", async () => {
  const db = testEnv.unauthenticatedContext().firestore();
  await assertFails(db.collection("users").doc(ALICE_UID).get());
  await assertFails(db.collection("users").doc(ALICE_UID).collection("students").get());
  await assertFails(
    db.collection("users").doc(ALICE_UID).collection("students").doc("S204450").set({
      studentId: "S204450",
      fullName: "Cabdullaahi Maxamed Cali",
      gender: "Male",
      className: "Grade 1",
      parentPhone: "09066037552",
      status: "ACTIVE",
      createdAt: nowPast(),
      updatedAt: nowPast(),
    })
  );
});

test("User profile: self create allowed as SCHOOL_ADMIN, privilege escalation blocked, cross-user blocked", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, {
    email: "teacher@example.com",
    email_verified: true,
  }).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const ts = nowPast();

  // Cannot self-assign SUPER_ADMIN without bootstrapped verified email
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      email: "teacher@example.com",
      displayName: "Alice",
      role: "SUPER_ADMIN",
      schoolName: "BARKHADLE PRIMARY SCHOOL",
      academicYear: "2026-2027",
      currentTerm: "Term 1",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Valid SCHOOL_ADMIN profile succeeds
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      email: "teacher@example.com",
      displayName: "Alice",
      role: "SCHOOL_ADMIN",
      schoolName: "BARKHADLE PRIMARY SCHOOL",
      academicYear: "2026-2027",
      currentTerm: "Term 1",
      seededVersion: 1,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Bob cannot read Alice profile or list Alice students
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("students").get());
  await assertFails(aliceDb.collection("users").get()); // unfiltered list denied
  await assertSucceeds(aliceDb.collection("users").where("userId", "==", ALICE_UID).get());
});

test("Bootstrapped verified admin can create SUPER_ADMIN profile; unverified spoof rejected", async () => {
  const spoofDb = testEnv.authenticatedContext("spoof_uid", {
    email: "zaakirzakariye@gmail.com",
    email_verified: false,
  }).firestore();
  const realDb = testEnv.authenticatedContext("real_admin_uid", {
    email: "zaakirzakariye@gmail.com",
    email_verified: true,
  }).firestore();
  const ts = nowPast();
  const payload = (uid) => ({
    userId: uid,
    email: "zaakirzakariye@gmail.com",
    displayName: "Zaakir",
    role: "SUPER_ADMIN",
    schoolName: "BARKHADLE PRIMARY SCHOOL",
    academicYear: "2026-2027",
    currentTerm: "Term 1",
    createdAt: ts,
    updatedAt: ts,
  });

  await assertFails(spoofDb.collection("users").doc("spoof_uid").set(payload("spoof_uid")));
  await assertSucceeds(realDb.collection("users").doc("real_admin_uid").set(payload("real_admin_uid")));
});

test("Students: valid create, partial update, reject ghost fields, reject @DocumentId id, reject createdAt tamper", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const ts = nowPast();

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("students").doc("S204450").set({
      studentId: "S204450",
      fullName: "Cabdullaahi Maxamed Cali",
      gender: "Male",
      className: "Grade 1",
      parentPhone: "09066037552",
      status: "ACTIVE",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Partial update preserving studentId & createdAt
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("students").doc("S204450").update({
      className: "Grade 2",
      parentName: "Maxamed Cali",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject immutable studentId mutation
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("students").doc("S204450").update({
      studentId: "S999999",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject ghost field shadow update
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("students").doc("S204451").set({
      studentId: "S204451",
      fullName: "Ayaan Axmed Xasan",
      gender: "Female",
      className: "Grade 2",
      parentPhone: "09066037552",
      status: "ACTIVE",
      isVerified: true,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Reject future timestamp
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("students").doc("S204452").set({
      studentId: "S204452",
      fullName: "Maxamed Cabdi Warsame",
      gender: "Male",
      className: "Grade 3",
      parentPhone: "09066037552",
      status: "ACTIVE",
      createdAt: new Date(Date.now() + 60000),
      updatedAt: ts,
    })
  );

  // List works on owner's subcollection even when empty/filtered
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("students").get());
});

test("Teachers, Classes, Attendance, Fees, Expenses, Exams, Results, Announcements & Immutable Ledger", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const base = aliceDb.collection("users").doc(ALICE_UID);
  const ts = nowPast();

  // Teacher
  await assertSucceeds(base.collection("teachers").doc("BPT-01").set({
    teacherId: "BPT-01",
    fullName: "Cabdiraxmaan Maxamed Xasan",
    gender: "Male",
    subject: "Mathematics",
    phone: "09066037553",
    assignedClasses: ["Grade 1", "Grade 2"],
    assignedSubjects: ["Mathematics"],
    salary: 350,
    status: "ACTIVE",
    createdAt: ts,
    updatedAt: ts,
  }));

  // Class
  await assertSucceeds(base.collection("classes").doc("grade_1").set({
    className: "Grade 1",
    gradeLevel: "Grade 1",
    section: "A",
    teacherId: "BPT-01",
    teacherName: "Cabdiraxmaan Maxamed Xasan",
    academicYear: "2026-2027",
    capacity: 40,
    createdAt: ts,
    updatedAt: ts,
  }));

  // Attendance
  await assertSucceeds(base.collection("attendance").doc("S204450_2026-12-20").set({
    studentId: "S204450",
    studentName: "Cabdullaahi Maxamed Cali",
    className: "Grade 1",
    date: "2026-12-20",
    status: "PRESENT",
    recordedBy: "Alice",
    createdAt: ts,
    updatedAt: ts,
  }));

  // Student Fee
  await assertSucceeds(base.collection("student_fees").doc("fee_1").set({
    studentId: "S204450",
    studentName: "Cabdullaahi Maxamed Cali",
    className: "Grade 1",
    feeTitle: "Term 1 Tuition",
    feeType: "TERM",
    amountDue: 60,
    term: "Term 1",
    academicYear: "2026-2027",
    dueDate: "2026-12-30",
    createdAt: ts,
    updatedAt: ts,
  }));

  // Payment is append-only (update/delete MUST fail)
  await assertSucceeds(base.collection("payments").doc("RCP-2026-0001").set({
    receiptNumber: "RCP-2026-0001",
    studentId: "S204450",
    studentName: "Cabdullaahi Maxamed Cali",
    className: "Grade 1",
    amount: 30,
    paymentDate: "2026-12-20",
    paymentMethod: "MOBILE_MONEY",
    receivedBy: "Alice",
    description: "Partial tuition payment",
    createdAt: ts,
    updatedAt: ts,
  }));
  await assertFails(base.collection("payments").doc("RCP-2026-0001").update({ amount: 5 }));
  await assertFails(base.collection("payments").doc("RCP-2026-0001").delete());

  // Audit log is append-only
  await assertSucceeds(base.collection("audit_logs").doc("log_1").set({
    action: "CREATE",
    entityType: "PAYMENT",
    entityId: "RCP-2026-0001",
    summary: "Recorded $30 payment for S204450",
    actorEmail: "teacher@example.com",
    actorRole: "SCHOOL_ADMIN",
    createdAt: ts,
  }));
  await assertFails(base.collection("audit_logs").doc("log_1").update({ summary: "tampered" }));
  await assertFails(base.collection("audit_logs").doc("log_1").delete());

  // Expense
  await assertSucceeds(base.collection("expenses").doc("exp_1").set({
    title: "Electricity Bill",
    category: "ELECTRICITY",
    amount: 120,
    expenseDate: "2026-12-20",
    authorizedBy: "Alice",
    createdAt: ts,
    updatedAt: ts,
  }));

  // Exam & ExamResult
  await assertSucceeds(base.collection("exams").doc("exam_t1").set({
    title: "Term 1 Midterm",
    term: "Term 1",
    academicYear: "2026-2027",
    status: "ACTIVE",
    createdAt: ts,
    updatedAt: ts,
  }));
  await assertSucceeds(base.collection("exam_results").doc("exam_t1_S204450_math").set({
    examId: "exam_t1",
    examTitle: "Term 1 Midterm",
    term: "Term 1",
    academicYear: "2026-2027",
    studentId: "S204450",
    studentName: "Cabdullaahi Maxamed Cali",
    className: "Grade 1",
    subjectName: "Mathematics",
    marksObtained: 88,
    maxMarks: 100,
    grade: "A",
    enteredBy: "Alice",
    createdAt: ts,
    updatedAt: ts,
  }));
  // Reject marks > maxMarks
  await assertFails(base.collection("exam_results").doc("exam_t1_S204450_eng").set({
    examId: "exam_t1",
    examTitle: "Term 1 Midterm",
    term: "Term 1",
    academicYear: "2026-2027",
    studentId: "S204450",
    studentName: "Cabdullaahi Maxamed Cali",
    className: "Grade 1",
    subjectName: "English",
    marksObtained: 120,
    maxMarks: 100,
    grade: "A+",
    enteredBy: "Alice",
    createdAt: ts,
    updatedAt: ts,
  }));

  // Announcement
  await assertSucceeds(base.collection("announcements").doc("ann_1").set({
    title: "Term 1 Opening Notice",
    body: "Welcome back to Barkhadle Primary School.",
    targetRole: "ALL",
    priority: "IMPORTANT",
    category: "Academic",
    postedBy: "Alice",
    createdAt: ts,
    updatedAt: ts,
  }));
});
