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
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.ReceiptLong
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
import com.example.data.ExpenseRecord
import com.example.data.PaymentRecord
import com.example.data.Student
import com.example.data.StudentFee
import com.example.export.PdfExportHelper
import com.example.ui.components.KpiCard
import com.example.ui.components.StatusPill
import com.example.ui.theme.ForestEmerald
import com.example.ui.theme.SchoolGoldSoft
import com.example.ui.theme.StatusError
import com.example.ui.theme.StatusSuccess
import com.example.ui.theme.StatusWarning
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun FinanceScreen(
    students: List<Student>,
    fees: List<StudentFee>,
    payments: List<PaymentRecord>,
    receivedBy: String,
    canEdit: Boolean,
    onAssignFee: (List<Student>, String, String, Double, String, String, String, (Boolean) -> Unit) -> Unit,
    onRecordPayment: (PaymentRecord, (PaymentRecord?) -> Unit) -> Unit,
) {
    val context = LocalContext.current
    var showAssignDialog by remember { mutableStateOf(false) }
    var showPayDialog by remember { mutableStateOf(false) }

    val totalDue = fees.sumOf { it.amountDue }
    val totalPaid = payments.sumOf { it.amount }
    val outstanding = (totalDue - totalPaid).coerceAtLeast(0.0)

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Text("Fees & Payments", style = MaterialTheme.typography.headlineMedium)
            Text("Immutable append-only payment ledger & PDF receipts", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                KpiCard("Collected", "$${String.format("%.2f", totalPaid)}", icon = Icons.Default.ReceiptLong, accentColor = StatusSuccess, modifier = Modifier.weight(1f))
                KpiCard("Outstanding", "$${String.format("%.2f", outstanding)}", icon = Icons.Default.ReceiptLong, accentColor = StatusWarning, modifier = Modifier.weight(1f))
            }
        }
        if (canEdit) {
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(onClick = { showAssignDialog = true }, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Assign Fee")
                    }
                    Button(onClick = { showPayDialog = true }, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Record Payment")
                    }
                }
            }
        }
        item {
            Text("Payment History (${payments.size})", style = MaterialTheme.typography.titleLarge)
        }
        if (payments.isEmpty()) {
            item {
                Card(colors = CardDefaults.cardColors(containerColor = SchoolGoldSoft), modifier = Modifier.fillMaxWidth()) {
                    Text("No payments recorded yet. Assign a fee and record the first payment.", modifier = Modifier.padding(16.dp), style = MaterialTheme.typography.bodyMedium)
                }
            }
        } else {
            items(payments, key = { it.id.ifBlank { it.receiptNumber } }) { pay ->
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp).fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(pay.studentName, style = MaterialTheme.typography.titleMedium)
                            Text("${pay.receiptNumber} • ${pay.studentId} • ${pay.className}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                            Text("${pay.paymentDate} • ${pay.paymentMethod} • ${pay.description}", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text("$${String.format("%.2f", pay.amount)}", style = MaterialTheme.typography.titleLarge, color = StatusSuccess, fontWeight = FontWeight.Bold)
                            IconButton(onClick = {
                                val file = PdfExportHelper.exportPaymentReceiptPdf(context, pay)
                                PdfExportHelper.printPdfFile(context, file, "Receipt ${pay.receiptNumber}")
                            }) {
                                Icon(Icons.Default.Print, contentDescription = "Print Receipt", tint = ForestEmerald)
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAssignDialog) {
        var title by remember { mutableStateOf("Term 1 Tuition Fee") }
        var feeType by remember { mutableStateOf("TERM") }
        var selectedGrade by remember { mutableStateOf("All Grades") }
        var amountText by remember { mutableStateOf("50") }
        var dueDate by remember { mutableStateOf(SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())) }
        AlertDialog(
            onDismissRequest = { showAssignDialog = false },
            title = { Text("Assign School Fee") },
            text = {
                Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Fee Title") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = amountText, onValueChange = { amountText = it }, label = { Text("Amount Due ($)") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = dueDate, onValueChange = { dueDate = it }, label = { Text("Due Date (YYYY-MM-DD)") }, modifier = Modifier.fillMaxWidth())
                    Text("Fee Type", style = MaterialTheme.typography.labelMedium)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(listOf("TERM", "MONTHLY", "REGISTRATION", "OTHER")) { t ->
                            FilterChip(selected = feeType == t, onClick = { feeType = t }, label = { Text(t) })
                        }
                    }
                    Text("Target Class", style = MaterialTheme.typography.labelMedium)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(listOf("All Grades") + BarkhadleSeedData.GRADES) { g ->
                            FilterChip(selected = selectedGrade == g, onClick = { selectedGrade = g }, label = { Text(g) })
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val targets = if (selectedGrade == "All Grades") students.filter { it.status == "ACTIVE" }
                        else students.filter { it.status == "ACTIVE" && it.className == selectedGrade }
                        val amt = amountText.toDoubleOrNull() ?: 0.0
                        if (amt > 0 && targets.isNotEmpty()) {
                            onAssignFee(targets, title, feeType, amt, BarkhadleSeedData.DEFAULT_TERM, BarkhadleSeedData.DEFAULT_ACADEMIC_YEAR, dueDate) { ok ->
                                if (ok) showAssignDialog = false
                            }
                        }
                    },
                ) { Text("Assign") }
            },
            dismissButton = { TextButton(onClick = { showAssignDialog = false }) { Text("Cancel") } },
        )
    }

    if (showPayDialog) {
        var studentQuery by remember { mutableStateOf("") }
        var selectedStudent by remember { mutableStateOf(students.firstOrNull()) }
        var amountText by remember { mutableStateOf("25") }
        var method by remember { mutableStateOf("MOBILE_MONEY") }
        var desc by remember { mutableStateOf("Tuition Fee Payment") }
        val today = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
        val receiptNo = remember { "RCP-${today.replace("-", "")}-${(1000..9999).random()}" }

        val matches = students.filter {
            studentQuery.isBlank() || it.fullName.contains(studentQuery, true) || it.studentId.contains(studentQuery, true)
        }.take(6)

        AlertDialog(
            onDismissRequest = { showPayDialog = false },
            title = { Text("Record Payment") },
            text = {
                Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Receipt: $receiptNo", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                    OutlinedTextField(value = studentQuery, onValueChange = { studentQuery = it }, label = { Text("Find Student (Name / ID)") }, modifier = Modifier.fillMaxWidth())
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(matches) { s ->
                            FilterChip(
                                selected = selectedStudent?.studentId == s.studentId,
                                onClick = { selectedStudent = s },
                                label = { Text("${s.studentId}: ${s.fullName.split(" ").firstOrNull().orEmpty()}") },
                            )
                        }
                    }
                    OutlinedTextField(value = amountText, onValueChange = { amountText = it }, label = { Text("Amount Paid ($)") }, modifier = Modifier.fillMaxWidth())
                    Text("Method", style = MaterialTheme.typography.labelMedium)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(listOf("CASH", "MOBILE_MONEY", "BANK_TRANSFER", "CARD", "OTHER")) { m ->
                            FilterChip(selected = method == m, onClick = { method = m }, label = { Text(m.replace("_", " ")) })
                        }
                    }
                    OutlinedTextField(value = desc, onValueChange = { desc = it }, label = { Text("Description") }, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val st = selectedStudent
                        val amt = amountText.toDoubleOrNull() ?: 0.0
                        if (st != null && amt > 0) {
                            onRecordPayment(
                                PaymentRecord(
                                    receiptNumber = receiptNo,
                                    studentId = st.studentId,
                                    studentName = st.fullName,
                                    className = st.className,
                                    amount = amt,
                                    paymentDate = today,
                                    paymentMethod = method,
                                    receivedBy = receivedBy,
                                    description = desc,
                                )
                            ) { saved -> if (saved != null) showPayDialog = false }
                        }
                    },
                    enabled = selectedStudent != null && (amountText.toDoubleOrNull() ?: 0.0) > 0,
                ) { Text("Save Receipt") }
            },
            dismissButton = { TextButton(onClick = { showPayDialog = false }) { Text("Cancel") } },
        )
    }
}

@Composable
fun ExpensesScreen(
    expenses: List<ExpenseRecord>,
    authorizedBy: String,
    canEdit: Boolean,
    onSaveExpense: (ExpenseRecord, (Boolean) -> Unit) -> Unit,
    onDeleteExpense: (String) -> Unit,
) {
    var showAdd by remember { mutableStateOf(false) }
    val total = expenses.sumOf { it.amount }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column {
                    Text("School Expenses", style = MaterialTheme.typography.headlineMedium)
                    Text("Total recorded: $${String.format("%.2f", total)}", style = MaterialTheme.typography.bodyMedium, color = StatusError, fontWeight = FontWeight.SemiBold)
                }
                if (canEdit) {
                    Button(onClick = { showAdd = true }) {
                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Add")
                    }
                }
            }
        }
        items(expenses, key = { it.id.ifBlank { it.title + it.expenseDate } }) { exp ->
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            ) {
                Row(modifier = Modifier.padding(14.dp).fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(exp.title, style = MaterialTheme.typography.titleMedium)
                        Spacer(Modifier.height(4.dp))
                        StatusPill(exp.category, SchoolGoldSoft, ForestEmerald)
                        Spacer(Modifier.height(4.dp))
                        Text("${exp.expenseDate} • ${exp.description.ifBlank { exp.authorizedBy }}", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text("$${String.format("%.2f", exp.amount)}", style = MaterialTheme.typography.titleLarge, color = StatusError, fontWeight = FontWeight.Bold)
                        if (canEdit) {
                            IconButton(onClick = { onDeleteExpense(exp.id) }) {
                                Icon(Icons.Default.Delete, contentDescription = "Delete Expense", tint = StatusError)
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAdd) {
        var title by remember { mutableStateOf("") }
        var category by remember { mutableStateOf("SUPPLIES") }
        var amount by remember { mutableStateOf("") }
        var desc by remember { mutableStateOf("") }
        val today = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
        AlertDialog(
            onDismissRequest = { showAdd = false },
            title = { Text("Record Expense") },
            text = {
                Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Expense Title") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = amount, onValueChange = { amount = it }, label = { Text("Amount ($)") }, modifier = Modifier.fillMaxWidth())
                    Text("Category", style = MaterialTheme.typography.labelMedium)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(listOf("SALARIES", "ELECTRICITY", "WATER", "SUPPLIES", "MAINTENANCE", "OTHER")) { c ->
                            FilterChip(selected = category == c, onClick = { category = c }, label = { Text(c) })
                        }
                    }
                    OutlinedTextField(value = desc, onValueChange = { desc = it }, label = { Text("Description") }, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val amt = amount.toDoubleOrNull() ?: 0.0
                        if (title.isNotBlank() && amt > 0) {
                            onSaveExpense(
                                ExpenseRecord(
                                    title = title,
                                    category = category,
                                    amount = amt,
                                    expenseDate = today,
                                    description = desc,
                                    authorizedBy = authorizedBy,
                                )
                            ) { ok -> if (ok) showAdd = false }
                        }
                    },
                ) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { showAdd = false }) { Text("Cancel") } },
        )
    }
}
