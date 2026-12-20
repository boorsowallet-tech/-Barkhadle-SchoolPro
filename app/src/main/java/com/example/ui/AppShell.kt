package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Assignment
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.Class
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.FactCheck
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.MoneyOff
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.TableChart
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.R
import com.example.auth.signOutUser
import com.example.data.BarkhadleRepository
import com.example.data.BarkhadleSeedData
import com.example.data.Student
import com.example.data.UiState
import com.example.data.UserRole
import com.example.export.ExcelXlsxExporter
import com.example.ui.components.SchoolLogoBadge
import com.example.ui.screens.AnnouncementsScreen
import com.example.ui.screens.AttendanceScreen
import com.example.ui.screens.ClassesScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.ExamsScreen
import com.example.ui.screens.ExpensesScreen
import com.example.ui.screens.FinanceScreen
import com.example.ui.screens.IdCardsScreen
import com.example.ui.screens.PortalsScreen
import com.example.ui.screens.ReportsAndSettingsScreen
import com.example.ui.screens.StudentsScreen
import com.example.ui.screens.TeachersScreen
import com.example.ui.theme.ForestEmerald
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.launch

private data class NavEntry(
    val route: String,
    val label: String,
    val icon: ImageVector,
)

private val PRIMARY_NAV = listOf(
    NavEntry("dashboard", "Home", Icons.Default.Dashboard),
    NavEntry("students", "Students", Icons.Default.School),
    NavEntry("attendance", "Attend", Icons.Default.FactCheck),
    NavEntry("finance", "Fees", Icons.Default.Payments),
    NavEntry("reports", "Reports", Icons.Default.TableChart),
)

private val ALL_NAV = listOf(
    NavEntry("dashboard", "Dashboard", Icons.Default.Dashboard),
    NavEntry("students", "Students (100)", Icons.Default.School),
    NavEntry("teachers", "Teachers (20)", Icons.Default.Groups),
    NavEntry("classes", "Classes (1–8)", Icons.Default.Class),
    NavEntry("attendance", "Attendance", Icons.Default.FactCheck),
    NavEntry("finance", "Fees & Payments", Icons.Default.Payments),
    NavEntry("expenses", "Expenses", Icons.Default.MoneyOff),
    NavEntry("exams", "Exams & Results", Icons.Default.Assignment),
    NavEntry("id_cards", "Student ID Cards", Icons.Default.Badge),
    NavEntry("portals", "Parent & Student Portals", Icons.Default.Person),
    NavEntry("announcements", "Announcements", Icons.Default.Campaign),
    NavEntry("reports", "Reports, Excel & Settings", Icons.Default.TableChart),
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AuthenticatedSchoolShell(currentUserId: String) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val vm: SchoolViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY])
                val dbId = app.getString(R.string.firestore_database_id)
                SchoolViewModel(BarkhadleRepository(FirebaseFirestore.getInstance(dbId), currentUserId), currentUserId)
            }
        }
    )

    val profile = (vm.profileState.collectAsStateWithLifecycle().value as? UiState.Success)?.data
    val students = (vm.studentsState.collectAsStateWithLifecycle().value as? UiState.Success)?.data.orEmpty()
    val teachers = (vm.teachersState.collectAsStateWithLifecycle().value as? UiState.Success)?.data.orEmpty()
    val classes = (vm.classesState.collectAsStateWithLifecycle().value as? UiState.Success)?.data.orEmpty()
    val attendance = (vm.attendanceState.collectAsStateWithLifecycle().value as? UiState.Success)?.data.orEmpty()
    val fees = (vm.feesState.collectAsStateWithLifecycle().value as? UiState.Success)?.data.orEmpty()
    val payments = (vm.paymentsState.collectAsStateWithLifecycle().value as? UiState.Success)?.data.orEmpty()
    val expenses = (vm.expensesState.collectAsStateWithLifecycle().value as? UiState.Success)?.data.orEmpty()
    val exams = (vm.examsState.collectAsStateWithLifecycle().value as? UiState.Success)?.data.orEmpty()
    val results = (vm.examResultsState.collectAsStateWithLifecycle().value as? UiState.Success)?.data.orEmpty()
    val announcements = (vm.announcementsState.collectAsStateWithLifecycle().value as? UiState.Success)?.data.orEmpty()
    val logs = (vm.auditLogsState.collectAsStateWithLifecycle().value as? UiState.Success)?.data.orEmpty()
    val metrics by vm.metricsState.collectAsStateWithLifecycle()
    val toastMsg by vm.toastMessage.collectAsStateWithLifecycle()
    val isBootstrapping by vm.isBootstrapping.collectAsStateWithLifecycle()

    val role = profile?.parsedRole ?: UserRole.SCHOOL_ADMIN
    val actorName = profile?.displayName?.ifBlank { "Admin" } ?: "Admin"
    var currentRoute by remember { mutableStateOf("dashboard") }
    var focusedIdStudent by remember { mutableStateOf<Student?>(null) }
    val drawerState = rememberDrawerState(DrawerValue.Closed)
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(toastMsg) {
        toastMsg?.let {
            snackbarHostState.showSnackbar(it)
            vm.clearToast()
        }
    }

    if (currentRoute != "dashboard") {
        BackHandler { currentRoute = "dashboard" }
    }

    val exportExcel: () -> Unit = {
        try {
            val file = ExcelXlsxExporter.generateWorkbookFile(context, students, teachers)
            ExcelXlsxExporter.shareWorkbook(context, file)
            vm.showToast("Exported ${ExcelXlsxExporter.WORKBOOK_FILE_NAME}")
        } catch (e: Exception) {
            vm.showToast("Excel export failed: ${e.localizedMessage}")
        }
    }

    val title = ALL_NAV.firstOrNull { it.route == currentRoute }?.label ?: BarkhadleSeedData.SCHOOL_NAME

    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            ModalDrawerSheet {
                Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    SchoolLogoBadge(size = 42.dp)
                    Spacer(Modifier.width(12.dp))
                    Text(BarkhadleSeedData.SCHOOL_NAME, style = MaterialTheme.typography.titleMedium)
                }
                HorizontalDivider()
                ALL_NAV.forEach { entry ->
                    NavigationDrawerItem(
                        label = { Text(entry.label) },
                        icon = { Icon(entry.icon, contentDescription = null) },
                        selected = currentRoute == entry.route,
                        onClick = {
                            currentRoute = entry.route
                            scope.launch { drawerState.close() }
                        },
                    )
                }
            }
        },
    ) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val isWide = maxWidth >= 600.dp
            Row(modifier = Modifier.fillMaxSize()) {
                if (isWide) {
                    NavigationRail {
                        Spacer(Modifier.size(12.dp))
                        SchoolLogoBadge(size = 38.dp)
                        Spacer(Modifier.size(16.dp))
                        PRIMARY_NAV.forEach { item ->
                            NavigationRailItem(
                                selected = currentRoute == item.route,
                                onClick = { currentRoute = item.route },
                                icon = { Icon(item.icon, contentDescription = item.label) },
                                label = { Text(item.label) },
                            )
                        }
                    }
                }
                Scaffold(
                    contentWindowInsets = WindowInsets.safeDrawing,
                    snackbarHost = { SnackbarHost(snackbarHostState) },
                    topBar = {
                        TopAppBar(
                            colors = TopAppBarDefaults.topAppBarColors(
                                containerColor = ForestEmerald,
                                titleContentColor = Color.White,
                                navigationIconContentColor = Color.White,
                                actionIconContentColor = Color.White,
                            ),
                            navigationIcon = {
                                if (currentRoute != "dashboard") {
                                    IconButton(onClick = { currentRoute = "dashboard" }) {
                                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                                    }
                                } else {
                                    IconButton(onClick = { scope.launch { drawerState.open() } }) {
                                        Icon(Icons.Default.Menu, contentDescription = "Menu")
                                    }
                                }
                            },
                            title = { Text(title, style = MaterialTheme.typography.titleLarge) },
                            actions = {
                                IconButton(onClick = exportExcel) {
                                    Icon(Icons.Default.TableChart, contentDescription = "Export Excel")
                                }
                            },
                        )
                    },
                    bottomBar = {
                        if (!isWide) {
                            NavigationBar {
                                PRIMARY_NAV.forEach { item ->
                                    NavigationBarItem(
                                        selected = currentRoute == item.route,
                                        onClick = { currentRoute = item.route },
                                        icon = { Icon(item.icon, contentDescription = item.label) },
                                        label = { Text(item.label) },
                                    )
                                }
                            }
                        }
                    },
                ) { padding ->
                    Box(modifier = Modifier.fillMaxSize().padding(padding)) {
                        if (isBootstrapping && students.isEmpty()) {
                            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                CircularProgressIndicator()
                            }
                        } else {
                            when (currentRoute) {
                                "dashboard" -> DashboardScreen(profile, metrics, payments, logs, { currentRoute = it }, exportExcel)
                                "students" -> StudentsScreen(
                                    students, attendance, fees, payments, results,
                                    role.canManageStudents, vm::saveStudent, vm::deleteStudent, vm::importStudents,
                                    { st -> focusedIdStudent = st; currentRoute = "id_cards" }, vm::showToast
                                )
                                "teachers" -> TeachersScreen(teachers, role.canManageTeachers, vm::saveTeacher)
                                "classes" -> ClassesScreen(classes, students, teachers, role.canManageClasses, vm::saveClass)
                                "attendance" -> AttendanceScreen(students, attendance, actorName, role.canRecordAttendance, vm::saveBulkAttendance)
                                "finance" -> FinanceScreen(students, fees, payments, actorName, role.canManageFinance, vm::assignFee, vm::recordPayment)
                                "expenses" -> ExpensesScreen(expenses, actorName, role.canManageFinance, vm::saveExpense, vm::deleteExpense)
                                "exams" -> ExamsScreen(exams, results, students, actorName, role.canManageExams, vm::saveExam, vm::saveExamResult)
                                "id_cards" -> IdCardsScreen(students, focusedIdStudent, profile?.academicYear ?: BarkhadleSeedData.DEFAULT_ACADEMIC_YEAR)
                                "portals" -> PortalsScreen(students, attendance, fees, payments, results, announcements, profile)
                                "announcements" -> AnnouncementsScreen(announcements, actorName, role.canPostAnnouncements, vm::postAnnouncement, vm::deleteAnnouncement)
                                "reports" -> ReportsAndSettingsScreen(
                                    profile, metrics, students, teachers, attendance, payments, expenses,
                                    vm::updateRoleAndSettings, { signOutUser(credentialManager, scope) }, vm::showToast
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
