package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Assignment
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.Class
import androidx.compose.material.icons.filled.FactCheck
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.MoneyOff
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.TableChart
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.AuditLog
import com.example.data.BarkhadleSeedData
import com.example.data.PaymentRecord
import com.example.data.UserProfile
import com.example.ui.DashboardMetrics
import com.example.ui.components.GenderDistributionCard
import com.example.ui.components.HorizontalBarChartCard
import com.example.ui.components.KpiCard
import com.example.ui.components.SchoolLogoBadge
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.theme.ForestEmerald
import com.example.ui.theme.ForestEmeraldDark
import com.example.ui.theme.SchoolGold
import com.example.ui.theme.SchoolGoldLight
import com.example.ui.theme.SchoolGoldSoft
import com.example.ui.theme.SchoolNavy
import com.example.ui.theme.StatusError
import com.example.ui.theme.StatusInfo
import com.example.ui.theme.StatusSuccess
import com.example.ui.theme.StatusWarning

private data class QuickModuleItem(
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
    val route: String,
    val color: Color,
)

@Composable
fun DashboardScreen(
    profile: UserProfile?,
    metrics: DashboardMetrics,
    recentPayments: List<PaymentRecord>,
    recentLogs: List<AuditLog>,
    onNavigate: (String) -> Unit,
    onExportExcel: () -> Unit,
) {
    val quickModules = listOf(
        QuickModuleItem("Students", "${metrics.totalStudents} active", Icons.Default.School, "students", ForestEmerald),
        QuickModuleItem("Teachers", "${metrics.totalTeachers} staff", Icons.Default.Groups, "teachers", SchoolNavy),
        QuickModuleItem("Classes", "${metrics.totalClasses} grades", Icons.Default.Class, "classes", StatusInfo),
        QuickModuleItem("Attendance", "Daily sheet", Icons.Default.FactCheck, "attendance", StatusSuccess),
        QuickModuleItem("Fees & Pay", "Receipts", Icons.Default.Payments, "finance", Color(0xFF0D9488)),
        QuickModuleItem("Expenses", "Spending", Icons.Default.MoneyOff, "expenses", StatusError),
        QuickModuleItem("Exams", "Report cards", Icons.Default.Assignment, "exams", Color(0xFF7C3AED)),
        QuickModuleItem("ID Cards", "QR + PDF", Icons.Default.Badge, "id_cards", Color(0xFFB78B1E)),
        QuickModuleItem("Portals", "Parent/Student", Icons.Default.Person, "portals", SchoolNavy),
        QuickModuleItem("Notices", "Alerts", Icons.Default.Campaign, "announcements", StatusWarning),
        QuickModuleItem("Reports", "Excel/PDF", Icons.Default.TableChart, "reports", ForestEmeraldDark),
    )

    LazyColumn(
        modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        // Hero Welcome Banner
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = SchoolNavy),
            ) {
                Box(modifier = Modifier.fillMaxWidth().height(166.dp)) {
                    Image(
                        painter = painterResource(R.drawable.img_school_hero),
                        contentDescription = "Barkhadle Primary School Campus",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.horizontalGradient(
                                    listOf(
                                        SchoolNavy.copy(alpha = 0.94f),
                                        ForestEmeraldDark.copy(alpha = 0.86f),
                                        ForestEmerald.copy(alpha = 0.55f),
                                    )
                                )
                            )
                    )
                    Column(
                        modifier = Modifier.fillMaxSize().padding(18.dp),
                        verticalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                SchoolLogoBadge(size = 44.dp)
                                Spacer(Modifier.width(12.dp))
                                Column {
                                    Text(
                                        text = BarkhadleSeedData.SCHOOL_NAME,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = Color.White,
                                        fontWeight = FontWeight.Bold,
                                    )
                                    Text(
                                        text = "${profile?.academicYear ?: BarkhadleSeedData.DEFAULT_ACADEMIC_YEAR}  •  ${profile?.currentTerm ?: BarkhadleSeedData.DEFAULT_TERM}",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = SchoolGoldLight,
                                    )
                                }
                            }
                            StatusPill(
                                text = profile?.parsedRole?.label ?: "Admin",
                                containerColor = SchoolGold.copy(alpha = 0.25f),
                                contentColor = SchoolGoldLight,
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.Bottom,
                        ) {
                            Column {
                                Text(
                                    text = "Live Database Active",
                                    style = MaterialTheme.typography.headlineMedium,
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold,
                                )
                                Text(
                                    text = "${metrics.totalStudents} Students • ${metrics.totalTeachers} Teachers • ${metrics.totalClasses} Grades",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = Color.White.copy(alpha = 0.9f),
                                )
                            }
                            Surface(
                                onClick = onExportExcel,
                                shape = RoundedCornerShape(12.dp),
                                color = SchoolGold,
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Icon(
                                        Icons.Default.TableChart,
                                        contentDescription = "Export Excel",
                                        tint = SchoolNavy,
                                        modifier = Modifier.size(16.dp),
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        ".xlsx",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = SchoolNavy,
                                        fontWeight = FontWeight.Bold,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Core KPI Grid (2x2 + attendance/finance row)
        item {
            SectionHeader("School Overview")
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                KpiCard(
                    title = "Total Students",
                    value = "${metrics.totalStudents}",
                    subtitle = "${metrics.maleStudents}M / ${metrics.femaleStudents}F",
                    icon = Icons.Default.School,
                    accentColor = ForestEmerald,
                    modifier = Modifier.weight(1f),
                    onClick = { onNavigate("students") },
                )
                KpiCard(
                    title = "Total Teachers",
                    value = "${metrics.totalTeachers}",
                    subtitle = "6 core subjects",
                    icon = Icons.Default.Groups,
                    accentColor = SchoolNavy,
                    modifier = Modifier.weight(1f),
                    onClick = { onNavigate("teachers") },
                )
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                KpiCard(
                    title = "Total Classes",
                    value = "${metrics.totalClasses}",
                    subtitle = "Grades 1–8",
                    icon = Icons.Default.Class,
                    accentColor = StatusInfo,
                    modifier = Modifier.weight(1f),
                    onClick = { onNavigate("classes") },
                )
                KpiCard(
                    title = "Today's Present",
                    value = "${metrics.todayPresent}",
                    subtitle = "Absent: ${metrics.todayAbsent} • Late: ${metrics.todayLate}",
                    icon = Icons.Default.FactCheck,
                    accentColor = StatusSuccess,
                    modifier = Modifier.weight(1f),
                    onClick = { onNavigate("attendance") },
                )
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                KpiCard(
                    title = "Fees Collected",
                    value = "$${String.format("%.0f", metrics.totalFeesCollected)}",
                    subtitle = "Month: $${String.format("%.0f", metrics.monthlyIncome)}",
                    icon = Icons.Default.TrendingUp,
                    accentColor = StatusSuccess,
                    modifier = Modifier.weight(1f),
                    onClick = { onNavigate("finance") },
                )
                KpiCard(
                    title = "Outstanding Fees",
                    value = "$${String.format("%.0f", metrics.outstandingFees)}",
                    subtitle = "Assigned: $${String.format("%.0f", metrics.totalFeesAssigned)}",
                    icon = Icons.Default.Warning,
                    accentColor = StatusWarning,
                    modifier = Modifier.weight(1f),
                    onClick = { onNavigate("finance") },
                )
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                KpiCard(
                    title = "Monthly Expenses",
                    value = "$${String.format("%.0f", metrics.monthlyExpenses)}",
                    subtitle = "Total: $${String.format("%.0f", metrics.totalExpenses)}",
                    icon = Icons.Default.MoneyOff,
                    accentColor = StatusError,
                    modifier = Modifier.weight(1f),
                    onClick = { onNavigate("expenses") },
                )
                KpiCard(
                    title = "Absent / Late Today",
                    value = "${metrics.todayAbsent} / ${metrics.todayLate}",
                    subtitle = "Tap to mark attendance",
                    icon = Icons.Default.Schedule,
                    accentColor = StatusWarning,
                    modifier = Modifier.weight(1f),
                    onClick = { onNavigate("attendance") },
                )
            }
        }

        // Quick Modules Carousel
        item {
            SectionHeader("Management Modules")
        }
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                items(quickModules) { mod ->
                    Card(
                        modifier = Modifier
                            .width(126.dp)
                            .clickable { onNavigate(mod.route) },
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .background(mod.color.copy(alpha = 0.12f), RoundedCornerShape(10.dp)),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(mod.icon, contentDescription = mod.title, tint = mod.color, modifier = Modifier.size(20.dp))
                            }
                            Spacer(Modifier.height(10.dp))
                            Text(mod.title, style = MaterialTheme.typography.labelLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(mod.subtitle, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                        }
                    }
                }
            }
        }

        // Analytics Charts
        item {
            SectionHeader("Live Analytics")
        }
        item {
            GenderDistributionCard(
                maleCount = metrics.maleStudents,
                femaleCount = metrics.femaleStudents,
            )
        }
        item {
            HorizontalBarChartCard(
                title = "Students by Grade (Ardayda)",
                items = metrics.studentsByGrade,
                barColor = ForestEmerald,
                accentColor = SchoolGold,
            )
        }
        item {
            HorizontalBarChartCard(
                title = "Teachers by Subject (Macallimiinta)",
                items = metrics.teachersBySubject,
                barColor = SchoolNavy,
                accentColor = ForestEmerald,
            )
        }

        // Recent Payments
        item {
            SectionHeader("Recent Payments", actionLabel = "View All", onActionClick = { onNavigate("finance") })
        }
        if (recentPayments.isEmpty()) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = SchoolGoldSoft),
                ) {
                    Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.AccountBalanceWallet, contentDescription = null, tint = ForestEmerald)
                        Spacer(Modifier.width(12.dp))
                        Text(
                            "No payments recorded yet. Open Fees & Payments to assign term fees and record receipts.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = ForestEmeraldDark,
                        )
                    }
                }
            }
        } else {
            items(recentPayments.take(4)) { pay ->
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp).fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(Icons.Default.ReceiptLong, contentDescription = null, tint = StatusSuccess)
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(pay.studentName, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text("${pay.receiptNumber} • ${pay.paymentDate} • ${pay.paymentMethod}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Text("$${String.format("%.2f", pay.amount)}", style = MaterialTheme.typography.titleMedium, color = StatusSuccess, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        // Recent Activity / Audit Logs
        item {
            SectionHeader("Recent Activity")
        }
        items(recentLogs.take(5)) { log ->
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            ) {
                Row(
                    modifier = Modifier.padding(12.dp).fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(Icons.Default.History, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(log.summary, style = MaterialTheme.typography.bodyMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
                        Text("${log.action} • ${log.entityType} • ${log.actorEmail}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
    }
}
