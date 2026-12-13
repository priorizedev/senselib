package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.ui.layout.layout
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import android.app.Activity
import com.example.data.Collaborator
import com.example.data.CollaboratorTraining
import com.example.data.Training
import com.example.data.SstNorm
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

// Simple utilities for dates
fun parseDateSafely(dateStr: String): Date? {
    val clean = dateStr.trim()
    if (clean.isEmpty()) return null

    // Check yyyy-MM-dd format (e.g. 2026-08-15)
    if (clean.matches(Regex("""^\d{4}-\d{2}-\d{2}$"""))) {
        return try {
            val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).apply { isLenient = false }
            sdf.parse(clean)
        } catch (e: Exception) {
            null
        }
    }

    // Check dd/MM/yyyy format (e.g. 15/08/2026)
    if (clean.matches(Regex("""^\d{1,2}/\d{1,2}/\d{4}$"""))) {
        return try {
            val sdf = SimpleDateFormat("dd/MM/yyyy", Locale.getDefault()).apply { isLenient = false }
            sdf.parse(clean)
        } catch (e: Exception) {
            null
        }
    }

    // Check dd-MM-yyyy format
    if (clean.matches(Regex("""^\d{1,2}-\d{1,2}-\d{4}$"""))) {
        return try {
            val sdf = SimpleDateFormat("dd-MM-yyyy", Locale.getDefault()).apply { isLenient = false }
            sdf.parse(clean)
        } catch (e: Exception) {
            null
        }
    }

    // Fallback attempts with non-lenient parsing
    val formats = listOf("yyyy-MM-dd", "dd/MM/yyyy", "dd-MM-yyyy", "yyyy/MM/dd")
    for (fmt in formats) {
        try {
            val sdf = SimpleDateFormat(fmt, Locale.getDefault()).apply { isLenient = false }
            val d = sdf.parse(clean)
            if (d != null) return d
        } catch (_: Exception) {}
    }
    return null
}

fun normalizeToDbDate(dateStr: String): String {
    val clean = dateStr.trim()
    if (clean.isEmpty()) return ""
    if (clean.matches(Regex("""^\d{4}-\d{2}-\d{2}$"""))) {
        val year = clean.substring(0, 4).toIntOrNull() ?: 0
        if (year >= 1900) return clean
    }
    val date = parseDateSafely(clean) ?: return clean
    return SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(date)
}

fun formatDbToBrDate(dateStr: String): String {
    val clean = dateStr.trim()
    if (clean.isEmpty()) return ""
    if (clean.matches(Regex("""^\d{2}/\d{2}/\d{4}$"""))) {
        val year = clean.substring(6, 10).toIntOrNull() ?: 0
        if (year >= 1900) return clean
    }
    val date = parseDateSafely(clean) ?: return clean
    return SimpleDateFormat("dd/MM/yyyy", Locale.getDefault()).format(date)
}

fun formatBrToDbDate(dateStr: String): String {
    return normalizeToDbDate(dateStr)
}

fun isDateExpired(dateStr: String): Boolean {
    val parsed = parseDateSafely(dateStr) ?: return false
    val calExp = Calendar.getInstance().apply {
        time = parsed
        set(Calendar.HOUR_OF_DAY, 23)
        set(Calendar.MINUTE, 59)
        set(Calendar.SECOND, 59)
        set(Calendar.MILLISECOND, 999)
    }
    val now = Calendar.getInstance().apply {
        set(Calendar.HOUR_OF_DAY, 0)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }
    return calExp.before(now)
}

fun isDateExpiringSoon(dateStr: String, days: Int = 30): Boolean {
    val parsed = parseDateSafely(dateStr) ?: return false
    val calExp = Calendar.getInstance().apply {
        time = parsed
        set(Calendar.HOUR_OF_DAY, 23)
        set(Calendar.MINUTE, 59)
        set(Calendar.SECOND, 59)
        set(Calendar.MILLISECOND, 999)
    }
    val now = Calendar.getInstance().apply {
        set(Calendar.HOUR_OF_DAY, 0)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }
    if (calExp.before(now)) return false // already expired

    val threshold = Calendar.getInstance().apply {
        add(Calendar.DAY_OF_YEAR, days)
        set(Calendar.HOUR_OF_DAY, 23)
        set(Calendar.MINUTE, 59)
        set(Calendar.SECOND, 59)
        set(Calendar.MILLISECOND, 999)
    }
    return !calExp.after(threshold)
}

fun addMonths(dateDbStr: String, months: Int): String {
    val date = parseDateSafely(dateDbStr) ?: return dateDbStr
    val cal = Calendar.getInstance().apply {
        time = date
        add(Calendar.MONTH, months)
    }
    return SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(cal.time)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TrainingsScreen(
    collaborators: List<Collaborator>,
    trainings: List<Training>,
    collaboratorTrainings: List<CollaboratorTraining>,
    instructors: List<com.example.data.Instructor> = emptyList(),
    norms: List<SstNorm> = emptyList(),
    onAddTraining: (name: String, nr: String, validityMonths: Int, workloadHours: Int, isActive: Boolean) -> Unit,
    onUpdateTraining: (Training) -> Unit,
    onDeleteTraining: (String) -> Unit,
    onAddCollaboratorTraining: (
        collaboratorId: String,
        trainingId: String,
        completionDate: String,
        expirationDate: String,
        instructor: String,
        workloadHours: Int,
        score: String,
        observations: String,
        startDate: String
    ) -> Unit,
    onUpdateCollaboratorTraining: (CollaboratorTraining) -> Unit,
    onDeleteCollaboratorTraining: (String) -> Unit,
    onAddInstructor: (
        name: String,
        document: String,
        registration: String,
        qualification: String,
        phone: String,
        email: String,
        signatureUrl: String,
        isActive: Boolean
    ) -> Unit = { _, _, _, _, _, _, _, _ -> },
    onUpdateInstructor: (com.example.data.Instructor) -> Unit = {},
    onDeleteInstructor: (String) -> Unit = {},
    onNavigateToAuxiliary: (Int) -> Unit = {},
    onFormVisibilityChanged: (Boolean) -> Unit = {},
    onBackClick: () -> Unit,
    onViewCollaborator: (Collaborator) -> Unit
) {
    val isDark = com.example.ui.theme.LocalIsDarkTheme.current
    val surfaceCol = if (isDark) Color(0xFF1E293B) else Color.White
    val bgCol = if (isDark) Color(0xFF0F172A) else Color(0xFFF8FAFC)
    val dividerCol = if (isDark) Color(0xFF475569) else Color(0xFFE2E8F0)
    val textPrimaryColor = if (isDark) Color.White else Color(0xFF0F172A)
    val textSecondaryColor = if (isDark) Color(0xFF94A3B8) else Color(0xFF475569)
    val primaryColor = if (isDark) Color(0xFF2DD4BF) else Color(0xFF129E91)

    var selectedSubTab by remember { mutableStateOf(0) } // 0 = Painel, 1 = Treinamentos, 2 = Presença
    val todayDb = remember { SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date()) }

    // Dialog state controllers
    var showAddTrainingDialog by remember { mutableStateOf(false) }
    var trainingToEdit by remember { mutableStateOf<Training?>(null) }
    var trainingDetailsToShow by remember { mutableStateOf<Training?>(null) }

    var showAddPresenceDialog by remember { mutableStateOf(false) }
    var showAddBulkPresencePage by remember { mutableStateOf(false) }
    var presenceToEdit by remember { mutableStateOf<CollaboratorTraining?>(null) }
    var presenceDetailsToShow by remember { mutableStateOf<CollaboratorTraining?>(null) }

    val isFormCurrentlyVisible = showAddPresenceDialog || showAddBulkPresencePage || presenceToEdit != null
    LaunchedEffect(isFormCurrentlyVisible) {
        onFormVisibilityChanged(isFormCurrentlyVisible)
    }

    // Date computation for expiring limit (in 30 days)
    val in30DaysDb = remember {
        val cal = Calendar.getInstance()
        cal.add(Calendar.DAY_OF_YEAR, 30)
        SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(cal.time)
    }

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(surfaceCol)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Left back button matching collaborator list top bar design
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (isDark) Color(0xFF334155) else Color(0xFFF1F5F9))
                                .clickable { onBackClick() },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Voltar",
                                tint = primaryColor,
                                modifier = Modifier.size(20.dp)
                            )
                        }

                        Spacer(modifier = Modifier.width(12.dp))

                        Text(
                            text = "Treinamentos",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = textPrimaryColor
                        )
                    }

                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(if (isDark) Color(0xFF334155) else Color(0xFFF3EDF7)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.School,
                            contentDescription = null,
                            tint = if (isDark) Color(0xFF2DD4BF) else Color(0xFF129E91),
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                // Sub-tabs segment Row
                TabRow(
                    selectedTabIndex = selectedSubTab,
                    containerColor = surfaceCol,
                    contentColor = primaryColor,
                    indicator = { tabPositions ->
                        TabRowDefaults.SecondaryIndicator(
                            Modifier.tabIndicatorOffset(tabPositions[selectedSubTab]),
                            color = primaryColor
                        )
                    }
                ) {
                    Tab(
                        selected = selectedSubTab == 0,
                        onClick = { selectedSubTab = 0 },
                        text = { Text("Painel", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = if (selectedSubTab == 0) primaryColor else textSecondaryColor) }
                    )
                    Tab(
                        selected = selectedSubTab == 1,
                        onClick = { selectedSubTab = 1 },
                        text = { Text("Treinamentos", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = if (selectedSubTab == 1) primaryColor else textSecondaryColor) }
                    )
                    Tab(
                        selected = selectedSubTab == 2,
                        onClick = { selectedSubTab = 2 },
                        text = { Text("Presença", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = if (selectedSubTab == 2) primaryColor else textSecondaryColor) }
                    )
                }
            }
        },
        floatingActionButton = {
            when (selectedSubTab) {
                1 -> {
                    FloatingActionButton(
                        onClick = { showAddTrainingDialog = true },
                        containerColor = primaryColor,
                        contentColor = if (isDark) Color(0xFF052E2B) else Color.White
                    ) {
                        Icon(Icons.Default.Add, contentDescription = "Cadastrar Treinamento")
                    }
                }
                2 -> {
                    var fabMenuExpanded by remember { mutableStateOf(false) }
                    Column(
                        horizontalAlignment = Alignment.End,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        // Sub-actions visible when expanded
                        androidx.compose.animation.AnimatedVisibility(
                            visible = fabMenuExpanded,
                            enter = androidx.compose.animation.fadeIn() + androidx.compose.animation.slideInVertically(initialOffsetY = { it / 2 }),
                            exit = androidx.compose.animation.fadeOut() + androidx.compose.animation.slideOutVertically(targetOffsetY = { it / 2 })
                        ) {
                            Column(
                                horizontalAlignment = Alignment.End,
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                // Option 1: Individual
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.clickable {
                                        fabMenuExpanded = false
                                        showAddPresenceDialog = true
                                    }
                                ) {
                                    Card(
                                        shape = RoundedCornerShape(8.dp),
                                        colors = CardDefaults.cardColors(containerColor = if (isDark) Color(0xFF1E293B) else Color.White),
                                        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                                    ) {
                                        Text(
                                            text = "Registrar Individual",
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = if (isDark) Color.White else Color(0xFF0F172A)
                                        )
                                    }
                                    SmallFloatingActionButton(
                                        onClick = {
                                            fabMenuExpanded = false
                                            showAddPresenceDialog = true
                                        },
                                        containerColor = if (isDark) Color(0xFF1E293B) else Color.White,
                                        contentColor = primaryColor
                                    ) {
                                        Icon(Icons.Default.Person, contentDescription = "Individual", modifier = Modifier.size(18.dp))
                                    }
                                }

                                // Option 2: Bulk
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.clickable {
                                        fabMenuExpanded = false
                                        showAddBulkPresencePage = true
                                    }
                                ) {
                                    Card(
                                        shape = RoundedCornerShape(8.dp),
                                        colors = CardDefaults.cardColors(containerColor = if (isDark) Color(0xFF1E293B) else Color.White),
                                        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                                    ) {
                                        Text(
                                            text = "Registrar em Massa",
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = if (isDark) Color.White else Color(0xFF0F172A)
                                        )
                                    }
                                    SmallFloatingActionButton(
                                        onClick = {
                                            fabMenuExpanded = false
                                            showAddBulkPresencePage = true
                                        },
                                        containerColor = if (isDark) Color(0xFF1E293B) else Color.White,
                                        contentColor = primaryColor
                                    ) {
                                        Icon(Icons.Default.Group, contentDescription = "Em Massa", modifier = Modifier.size(18.dp))
                                    }
                                }
                            }
                        }

                        // Main FAB
                        FloatingActionButton(
                            onClick = { fabMenuExpanded = !fabMenuExpanded },
                            containerColor = primaryColor,
                            contentColor = if (isDark) Color(0xFF052E2B) else Color.White
                        ) {
                            Icon(
                                imageVector = if (fabMenuExpanded) Icons.Default.Close else Icons.Default.PostAdd,
                                contentDescription = "Registrar Presença"
                            )
                        }
                    }
                }
            }
        }
    ) { innerPadding ->
        Surface(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            color = bgCol
        ) {
            when (selectedSubTab) {
                0 -> TrainingDashboardSection(
                    collaborators = collaborators,
                    trainings = trainings,
                    collaboratorTrainings = collaboratorTrainings,
                    todayDb = todayDb,
                    in30DaysDb = in30DaysDb,
                    onViewPresencesClick = { selectedSubTab = 2 }
                )
                1 -> TrainingListSection(
                    trainings = trainings,
                    onEditClick = { trainingToEdit = it },
                    onDetailsClick = { trainingDetailsToShow = it },
                    onDuplicateClick = { training ->
                        onAddTraining(
                            training.name + " (Cópia)",
                            training.nr,
                            training.validityMonths,
                            training.workloadHours,
                            training.isActive
                        )
                    },
                    onToggleActive = { training ->
                        onUpdateTraining(training.copy(isActive = !training.isActive))
                    },
                    onDeleteClick = { training ->
                        onDeleteTraining(training.trainingId)
                    }
                )
                2 -> PresenceListSection(
                    collaborators = collaborators,
                    trainings = trainings,
                    collaboratorTrainings = collaboratorTrainings,
                    todayDb = todayDb,
                    in30DaysDb = in30DaysDb,
                    onDisplayClick = { presenceDetailsToShow = it }
                )
            }
        }
    }

    // Modal forms
    if (showAddTrainingDialog) {
        TrainingFormDialog(
            training = null,
            onDismiss = { showAddTrainingDialog = false },
            norms = norms,
            onNavigateToAuxiliary = onNavigateToAuxiliary,
            onSave = { name, nr, validity, workload ->
                onAddTraining(name, nr, validity, workload, true)
                showAddTrainingDialog = false
            }
        )
    }

    if (trainingToEdit != null) {
        TrainingFormDialog(
            training = trainingToEdit,
            onDismiss = { trainingToEdit = null },
            norms = norms,
            onNavigateToAuxiliary = onNavigateToAuxiliary,
            onSave = { name, nr, validity, workload ->
                onUpdateTraining(trainingToEdit!!.copy(name = name, nr = nr, validityMonths = validity, workloadHours = workload))
                trainingToEdit = null
            }
        )
    }

    if (showAddPresenceDialog) {
        PresenceFormPage(
            collaborators = collaborators.filter { it.status == "Ativo" },
            trainings = trainings.filter { it.isActive },
            instructors = instructors,
            onDismiss = { showAddPresenceDialog = false },
            onSave = { collabId, trainingId, compDate, expDate, inst, hrs, scr, obs, start ->
                onAddCollaboratorTraining(collabId, trainingId, compDate, expDate, inst, hrs, scr, obs, start)
                showAddPresenceDialog = false
            }
        )
    }

    if (showAddBulkPresencePage) {
        BulkPresenceFormPage(
            collaborators = collaborators.filter { it.status == "Ativo" },
            trainings = trainings.filter { it.isActive },
            instructors = instructors,
            onDismiss = { showAddBulkPresencePage = false },
            onSaveBulk = { collabIds, trainingId, compDate, expDate, inst, hrs, scr, obs, start ->
                collabIds.forEach { collabId ->
                    onAddCollaboratorTraining(collabId, trainingId, compDate, expDate, inst, hrs, scr, obs, start)
                }
                showAddBulkPresencePage = false
            }
        )
    }

    if (presenceToEdit != null) {
        PresenceFormPage(
            collaborators = collaborators,
            trainings = trainings,
            instructors = instructors,
            initialRecord = presenceToEdit,
            onDismiss = { presenceToEdit = null },
            onSave = { collabId, trainingId, compDate, expDate, inst, hrs, scr, obs, start ->
                onUpdateCollaboratorTraining(
                    presenceToEdit!!.copy(
                        collaboratorId = collabId,
                        trainingId = trainingId,
                        completionDate = compDate,
                        expirationDate = expDate,
                        instructor = inst,
                        workloadHours = hrs,
                        score = scr,
                        observations = obs,
                        startDate = start
                    )
                )
                presenceToEdit = null
            }
        )
    }

    if (presenceDetailsToShow != null) {
        val record = presenceDetailsToShow!!
        val collab = collaborators.find { it.collaboratorId == record.collaboratorId }
        val course = trainings.find { it.trainingId == record.trainingId }

        PresenceDetailsDialog(
            record = record,
            collaborator = collab,
            training = course,
            onDismiss = { presenceDetailsToShow = null },
            onEdit = {
                presenceDetailsToShow = null
                presenceToEdit = record
            },
            onDelete = {
                val idToDelete = record.id
                presenceDetailsToShow = null
                onDeleteCollaboratorTraining(idToDelete)
            },
            onViewCollaborator = { c ->
                presenceDetailsToShow = null
                onViewCollaborator(c)
            },
            onViewTraining = { t ->
                presenceDetailsToShow = null
                trainingDetailsToShow = t
                selectedSubTab = 1
            }
        )
    }

    if (trainingDetailsToShow != null) {
        TrainingDetailsDialog(
            training = trainingDetailsToShow!!,
            collaborators = collaborators,
            collaboratorTrainings = collaboratorTrainings,
            onDismiss = { trainingDetailsToShow = null },
            onViewCollaborator = { c ->
                trainingDetailsToShow = null
                onViewCollaborator(c)
            }
        )
    }
}

// ------------------- SUB-TABS VIEWS -------------------

@Composable
fun TrainingDashboardSection(
    collaborators: List<Collaborator>,
    trainings: List<Training>,
    collaboratorTrainings: List<CollaboratorTraining>,
    todayDb: String,
    in30DaysDb: String,
    onViewPresencesClick: () -> Unit
) {
    val isDark = com.example.ui.theme.LocalIsDarkTheme.current
    val textPrimaryColor = if (isDark) Color.White else Color(0xFF0F172A)
    val textSecondaryColor = if (isDark) Color(0xFF94A3B8) else Color(0xFF475569)
    val primaryColor = if (isDark) Color(0xFF2DD4BF) else Color(0xFF129E91)
    val scrollState = rememberScrollState()

    // Calculate core statistics
    val validCount = collaboratorTrainings.count { !isDateExpired(it.expirationDate) }
    val expiredCount = collaboratorTrainings.count { isDateExpired(it.expirationDate) }
    val warningCount = collaboratorTrainings.count { isDateExpiringSoon(it.expirationDate, 30) }

    val activeCollabs = collaborators.filter { it.status == "Ativo" }
    val conformActiveCount = activeCollabs.count { collab ->
        collaboratorTrainings.any { ct ->
            ct.collaboratorId == collab.collaboratorId && !isDateExpired(ct.expirationDate)
        }
    }
    val compliancePct = if (activeCollabs.isNotEmpty()) (conformActiveCount * 100) / activeCollabs.size else 100

    var filterStatus by remember { mutableStateOf("Todos") }
    var orderByDateAsc by remember { mutableStateOf(false) }

    val filteredTrainings = remember(collaboratorTrainings, filterStatus, orderByDateAsc) {
        var list = collaboratorTrainings
        
        // Filter
        if (filterStatus == "Válidos") {
            list = list.filter { !isDateExpired(it.expirationDate) }
        } else if (filterStatus == "Vencidos") {
            list = list.filter { isDateExpired(it.expirationDate) }
        }
        
        // Sort by completionDate (Realizado)
        if (orderByDateAsc) {
            list.sortedBy { normalizeToDbDate(it.completionDate) }
        } else {
            list.sortedByDescending { normalizeToDbDate(it.completionDate) }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(scrollState)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // High density Grid layout of cards
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                // Metric 1: Valid
                StatCard(
                    title = "Válidos",
                    value = validCount.toString(),
                    subtitle = "Capacitações ativas",
                    icon = Icons.Default.CheckCircle,
                    containerColor = if (isDark) Color(0xFF064E3B) else Color(0xFFECFDF5),
                    contentColor = if (isDark) Color(0xFF34D399) else Color(0xFF047857)
                )

                // Metric 2: Alert/Warning
                StatCard(
                    title = "Vencendo 30d",
                    value = warningCount.toString(),
                    subtitle = "Atenção necessária",
                    icon = Icons.Default.Schedule,
                    containerColor = if (isDark) Color(0xFF7C2D12) else Color(0xFFFFF7ED),
                    contentColor = if (isDark) Color(0xFFFB923C) else Color(0xFFC2410C)
                )
            }

            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                // Metric 3: Expired
                StatCard(
                    title = "Vencidos",
                    value = expiredCount.toString(),
                    subtitle = "Ação urgente!",
                    icon = Icons.Default.Cancel,
                    containerColor = if (isDark) Color(0xFF7F1D1D) else Color(0xFFFEF2F2),
                    contentColor = if (isDark) Color(0xFFF87171) else Color(0xFFB91C1C)
                )

                // Metric 4: Compliance rate
                StatCard(
                    title = "Conformidade",
                    value = "$compliancePct%",
                    subtitle = "Membros válidos",
                    icon = Icons.Default.LocalPolice,
                    containerColor = if (isDark) Color(0xFF1E1B4B) else Color(0xFFEEF2FF),
                    contentColor = if (isDark) Color(0xFF818CF8) else Color(0xFF4338CA)
                )
            }
        }

        // Section Title: Next Expirations / Action List
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = if (isDark) Color(0xFF1E293B) else Color.White),
            border = BorderStroke(1.dp, if (isDark) Color(0xFF334155) else Color(0xFFE2E8F0))
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Treinamentos",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = textPrimaryColor
                    )
                    Text(
                        text = "Ver todos",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = primaryColor,
                        modifier = Modifier.clickable { onViewPresencesClick() }
                    )
                }

                HorizontalDivider(color = if (isDark) Color(0xFF334155) else Color(0xFFF1F5F9))

                // Filters and Sorters Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    listOf("Todos", "Válidos", "Vencidos").forEach { status ->
                        val isSelected = filterStatus == status
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (isSelected) primaryColor else (if (isDark) Color(0xFF334155) else Color(0xFFF1F5F9)))
                                .clickable { filterStatus = status }
                                .padding(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Text(
                                text = status,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (isSelected) (if (isDark) Color(0xFF052E2B) else Color.White) else textSecondaryColor
                            )
                        }
                    }

                    Spacer(modifier = Modifier.weight(1f))

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (isDark) Color(0xFF334155) else Color(0xFFF1F5F9))
                            .clickable { orderByDateAsc = !orderByDateAsc }
                            .padding(horizontal = 8.dp, vertical = 6.dp)
                    ) {
                        Icon(
                            imageVector = if (orderByDateAsc) Icons.Default.ArrowUpward else Icons.Default.ArrowDownward,
                            contentDescription = "Ordenar",
                            tint = primaryColor,
                            modifier = Modifier.size(12.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = if (orderByDateAsc) "Antigos" else "Recentes",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = primaryColor
                        )
                    }
                }

                HorizontalDivider(color = if (isDark) Color(0xFF334155) else Color(0xFFF1F5F9))

                if (filteredTrainings.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "Nenhum treinamento registrado sob o filtro.",
                            fontSize = 12.sp,
                            color = textSecondaryColor,
                            fontWeight = FontWeight.Medium
                        )
                    }
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        filteredTrainings.forEach { record ->
                            val collabName = collaborators.find { it.collaboratorId == record.collaboratorId }?.name ?: "Membro Externo"
                            val training = trainings.find { it.trainingId == record.trainingId } ?: return@forEach

                            val isExpired = isDateExpired(record.expirationDate)
                            val isExpiring = isDateExpiringSoon(record.expirationDate, 30)
                            val badgeBg = when {
                                isExpired -> if (isDark) Color(0xFF7F1D1D) else Color(0xFFFEF2F2)
                                isExpiring -> if (isDark) Color(0xFF78350F) else Color(0xFFFFF7ED)
                                else -> if (isDark) Color(0xFF064E3B) else Color(0xFFECFDF5)
                            }
                            val badgeText = when {
                                isExpired -> if (isDark) Color(0xFFF87171) else Color(0xFFB91C1C)
                                isExpiring -> if (isDark) Color(0xFFFDBA74) else Color(0xFFC2410C)
                                else -> if (isDark) Color(0xFF34D399) else Color(0xFF047857)
                            }
                            val statusLabel = when {
                                isExpired -> "Vencido"
                                isExpiring -> "Vencendo"
                                else -> "Ativo"
                            }

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(if (isDark) Color(0xFF334155) else Color(0xFFF8F9FA))
                                    .padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = collabName,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = textPrimaryColor,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = "${training.name} • ${training.nr}",
                                        fontSize = 11.sp,
                                        color = textSecondaryColor,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = "Realizado: ${formatDbToBrDate(record.completionDate)} • Vence: ${formatDbToBrDate(record.expirationDate)}",
                                        fontSize = 10.sp,
                                        color = textSecondaryColor
                                    )
                                }
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(badgeBg)
                                        .padding(horizontal = 8.dp, vertical = 4.dp)
                                ) {
                                    Text(
                                        text = statusLabel,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = badgeText
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun StatCard(
    title: String,
    value: String,
    subtitle: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    containerColor: Color,
    contentColor: Color
) {
    val isDark = com.example.ui.theme.LocalIsDarkTheme.current
    val borderColor = if (isDark) Color(0xFF334155) else Color(0xFFCBD5E1)
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, borderColor),
        colors = CardDefaults.cardColors(containerColor = containerColor)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = title,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = contentColor.copy(alpha = 0.8f)
                )
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = contentColor.copy(alpha = 0.6f),
                    modifier = Modifier.size(16.dp)
                )
            }
            Text(
                text = value,
                fontSize = 24.sp,
                fontWeight = FontWeight.Black,
                color = contentColor
            )
            Text(
                text = subtitle,
                fontSize = 10.sp,
                color = contentColor.copy(alpha = 0.7f)
            )
        }
    }
}

@Composable
fun TrainingListSection(
    trainings: List<Training>,
    onEditClick: (Training) -> Unit,
    onDetailsClick: (Training) -> Unit,
    onDuplicateClick: (Training) -> Unit,
    onToggleActive: (Training) -> Unit,
    onDeleteClick: (Training) -> Unit
) {
    val isDark = com.example.ui.theme.LocalIsDarkTheme.current
    val primaryColor = if (isDark) Color(0xFF2DD4BF) else Color(0xFF129E91)
    val surfaceColor = if (isDark) Color(0xFF1E293B) else Color.White
    val borderCol = if (isDark) Color(0xFF334155) else Color(0xFFE2E8F0)
    val textPrimaryColor = if (isDark) Color.White else Color(0xFF0F172A)
    val textSecondaryColor = if (isDark) Color(0xFF94A3B8) else Color(0xFF475569)
    var searchQuery by remember { mutableStateOf("") }
    var showFilterPanel by remember { mutableStateOf(false) }
    var sortBy by remember { mutableStateOf("NameAZ") } // "NameAZ", "NameZA", "ValidityMax", "WorkloadMax"
    var selectedNrFilter by remember { mutableStateOf("Todos") }

    // Collect all available NRs for chips
    val nrFilters = remember(trainings) {
        val list = mutableListOf("Todos")
        val nrs = trainings.map { it.nr }.distinct().filter { it.isNotEmpty() }
        list.addAll(nrs)
        list
    }

    // Filtered lists with sorting
    val filteredTrainings = trainings.filter { training ->
        val matchesSearch = training.name.contains(searchQuery, ignoreCase = true) ||
                training.nr.contains(searchQuery, ignoreCase = true)
        val matchesNr = selectedNrFilter == "Todos" || training.nr == selectedNrFilter
        matchesSearch && matchesNr
    }.sortedWith { a, b ->
        when (sortBy) {
            "NameZA" -> b.name.compareTo(a.name, ignoreCase = true)
            "ValidityMax" -> b.validityMonths.compareTo(a.validityMonths)
            "WorkloadMax" -> b.workloadHours.compareTo(a.workloadHours)
            else -> a.name.compareTo(b.name, ignoreCase = true) // "NameAZ"
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Search Row with Filter icon
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                modifier = Modifier.weight(1f),
                placeholder = { Text("Buscar treinamento", fontSize = 12.sp) },
                textStyle = androidx.compose.ui.text.TextStyle(fontSize = 12.sp),
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = if (searchQuery.isNotEmpty()) primaryColor else textSecondaryColor) },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { searchQuery = "" }) {
                            Icon(Icons.Default.Clear, contentDescription = "Limpar", tint = textSecondaryColor)
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedTextColor = textPrimaryColor,
                    unfocusedTextColor = textPrimaryColor,
                    focusedPlaceholderColor = textSecondaryColor,
                    unfocusedPlaceholderColor = textSecondaryColor,
                    focusedBorderColor = primaryColor,
                    unfocusedBorderColor = borderCol,
                    focusedContainerColor = surfaceColor,
                    unfocusedContainerColor = surfaceColor
                )
            )

            // Modern, elegant toggle filter button
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(
                        if (showFilterPanel || selectedNrFilter != "Todos" || sortBy != "NameAZ") 
                            primaryColor.copy(alpha = 0.15f) 
                        else surfaceColor
                    )
                    .border(
                        1.dp, 
                        if (showFilterPanel || selectedNrFilter != "Todos" || sortBy != "NameAZ") primaryColor else borderCol, 
                        RoundedCornerShape(8.dp)
                    )
                    .clickable { showFilterPanel = !showFilterPanel },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.FilterList,
                    contentDescription = "Filtros",
                    tint = if (showFilterPanel || selectedNrFilter != "Todos" || sortBy != "NameAZ") primaryColor else textSecondaryColor,
                    modifier = Modifier.size(20.dp)
                )
            }
        }

        // Collapsible Filters Panel
        if (showFilterPanel) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = surfaceColor),
                border = BorderStroke(1.dp, borderCol.copy(alpha = 0.5f))
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "Filtros e Ordenação",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = primaryColor
                    )

                    // Sort order (Ordem)
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "Ordenar por:",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium,
                            color = textSecondaryColor
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            listOf(
                                "NameAZ" to "Nome (A-Z)",
                                "NameZA" to "Nome (Z-A)",
                                "ValidityMax" to "Maior Validade",
                                "WorkloadMax" to "Maior Carga"
                            ).forEach { (value, label) ->
                                val selected = sortBy == value
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(if (selected) primaryColor.copy(alpha = 0.15f) else Color.Transparent)
                                        .border(
                                            1.dp,
                                            if (selected) primaryColor else borderCol.copy(alpha = 0.5f),
                                            RoundedCornerShape(12.dp)
                                        )
                                        .clickable { sortBy = value }
                                        .padding(horizontal = 12.dp, vertical = 6.dp)
                                ) {
                                    Text(
                                        text = label,
                                        fontSize = 11.sp,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                                        color = if (selected) primaryColor else textSecondaryColor
                                    )
                                }
                            }
                        }
                    }

                    // NR filter
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "Filtrar por Norma Regulamentadora (NR):",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium,
                            color = textSecondaryColor
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            nrFilters.forEach { nr ->
                                val selected = selectedNrFilter == nr
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(if (selected) primaryColor.copy(alpha = 0.15f) else Color.Transparent)
                                        .border(
                                            1.dp,
                                            if (selected) primaryColor else borderCol.copy(alpha = 0.5f),
                                            RoundedCornerShape(12.dp)
                                        )
                                        .clickable { selectedNrFilter = nr }
                                        .padding(horizontal = 12.dp, vertical = 6.dp)
                                ) {
                                    Text(
                                        text = if (nr == "Todos") "Todos" else "NR-$nr",
                                        fontSize = 11.sp,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                                        color = if (selected) primaryColor else textSecondaryColor
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // List of Course Cards
        if (filteredTrainings.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 40.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "Nenhum curso ou treinamento cadastrado.",
                    color = textSecondaryColor,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium
                )
            }
        } else {
            filteredTrainings.forEach { training ->
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onDetailsClick(training) },
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = surfaceColor),
                    border = BorderStroke(1.dp, borderCol)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = training.name,
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (training.isActive) textPrimaryColor else textSecondaryColor
                                    )
                                }
                                
                                Spacer(modifier = Modifier.height(8.dp))
                                
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .clip(CircleShape)
                                            .background(if (isDark) Color(0xFF312E81) else Color(0xFFF3EDF7))
                                            .padding(horizontal = 8.dp, vertical = 2.dp)
                                    ) {
                                        Text(
                                            text = training.nr,
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = if (isDark) Color(0xFF818CF8) else Color(0xFF6750A4)
                                        )
                                    }

                                    Box(
                                        modifier = Modifier
                                            .clip(CircleShape)
                                            .background(if (isDark) Color(0xFF334155) else Color(0xFFF1F5F9))
                                            .padding(horizontal = 8.dp, vertical = 2.dp)
                                    ) {
                                        Text(
                                            text = "${training.validityMonths} meses",
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = textSecondaryColor
                                        )
                                    }

                                    Box(
                                        modifier = Modifier
                                            .clip(CircleShape)
                                            .background(
                                                if (training.isActive) {
                                                    if (isDark) Color(0xFF064E3B) else Color(0xFFECFDF5)
                                                } else {
                                                    if (isDark) Color(0xFF7F1D1D) else Color(0xFFFEF2F2)
                                                }
                                            )
                                            .padding(horizontal = 8.dp, vertical = 2.dp)
                                    ) {
                                        Text(
                                            text = if (training.isActive) "Ativo" else "Desativado",
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = if (training.isActive) {
                                                if (isDark) Color(0xFF34D399) else Color(0xFF047857)
                                            } else {
                                                if (isDark) Color(0xFFF87171) else Color(0xFFB91C1C)
                                            }
                                        )
                                    }
                                }
                            }

                            var showMenu by remember { mutableStateOf(false) }
                            Box {
                                IconButton(onClick = { showMenu = true }) {
                                    Icon(
                                        imageVector = Icons.Default.MoreVert,
                                        contentDescription = "Mais opções",
                                        tint = textSecondaryColor
                                    )
                                }
                                DropdownMenu(
                                    expanded = showMenu,
                                    onDismissRequest = { showMenu = false },
                                    shape = RoundedCornerShape(12.dp),
                                    containerColor = if (isDark) Color(0xFF1E293B) else Color.White,
                                    modifier = Modifier.border(1.dp, if (isDark) Color(0xFF475569) else Color(0xFFE2E8F0), RoundedCornerShape(12.dp))
                                ) {
                                    DropdownMenuItem(
                                        text = { Text("Duplicar", fontSize = 13.sp, fontWeight = FontWeight.Medium) },
                                        onClick = {
                                            showMenu = false
                                            onDuplicateClick(training)
                                        },
                                        leadingIcon = {
                                            Icon(
                                                imageVector = Icons.Default.ContentCopy,
                                                contentDescription = null,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        },
                                        colors = MenuDefaults.itemColors(
                                            textColor = if (isDark) Color.White else Color(0xFF1E293B),
                                            leadingIconColor = Color(0xFF129E91)
                                        )
                                    )
                                    DropdownMenuItem(
                                        text = { Text("Editar", fontSize = 13.sp, fontWeight = FontWeight.Medium) },
                                        onClick = {
                                            showMenu = false
                                            onEditClick(training)
                                        },
                                        leadingIcon = {
                                            Icon(
                                                imageVector = Icons.Default.Edit,
                                                contentDescription = null,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        },
                                        colors = MenuDefaults.itemColors(
                                            textColor = if (isDark) Color.White else Color(0xFF1E293B),
                                            leadingIconColor = Color(0xFF129E91)
                                        )
                                    )
                                    DropdownMenuItem(
                                        text = { Text(if (training.isActive) "Desativar" else "Ativar", fontSize = 13.sp, fontWeight = FontWeight.Medium) },
                                        onClick = {
                                            showMenu = false
                                            onToggleActive(training)
                                        },
                                        leadingIcon = {
                                            Icon(
                                                imageVector = if (training.isActive) Icons.Default.Block else Icons.Default.CheckCircle,
                                                contentDescription = null,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        },
                                        colors = MenuDefaults.itemColors(
                                            textColor = if (isDark) Color.White else Color(0xFF1E293B),
                                            leadingIconColor = Color(0xFF129E91)
                                        )
                                    )
                                    HorizontalDivider(color = if (isDark) Color(0xFF475569) else Color(0xFFE2E8F0), thickness = 1.dp, modifier = Modifier.padding(vertical = 4.dp))
                                    DropdownMenuItem(
                                        text = { Text("Excluir", fontSize = 13.sp, fontWeight = FontWeight.Bold) },
                                        onClick = {
                                            showMenu = false
                                            onDeleteClick(training)
                                        },
                                        leadingIcon = {
                                            Icon(
                                                imageVector = Icons.Default.Delete,
                                                contentDescription = null,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        },
                                        colors = MenuDefaults.itemColors(
                                            textColor = Color(0xFFDC2626),
                                            leadingIconColor = Color(0xFFDC2626)
                                        )
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

// Extension to scale modifier to help resize standard compose widgets
fun Modifier.scale(scale: Float): Modifier = this.then(
    layout { measurable, constraints ->
        val placeable = measurable.measure(constraints)
        layout((placeable.width * scale).toInt(), (placeable.height * scale).toInt()) {
            placeable.placeRelativeWithLayer(0, 0) {
                scaleX = scale
                scaleY = scale
            }
        }
    }
)

@Composable
fun PresenceListSection(
    collaborators: List<Collaborator>,
    trainings: List<Training>,
    collaboratorTrainings: List<CollaboratorTraining>,
    todayDb: String,
    in30DaysDb: String,
    onDisplayClick: (CollaboratorTraining) -> Unit
) {
    val isDark = com.example.ui.theme.LocalIsDarkTheme.current
    val surfaceCol = if (isDark) Color(0xFF1E293B) else Color.White
    val bgCol = if (isDark) Color(0xFF0F172A) else Color(0xFFF8FAFC)
    val cardBgCol = if (isDark) Color(0xFF1E293B) else Color.White
    val dividerCol = if (isDark) Color(0xFF475569) else Color(0xFFE2E8F0)
    val textPrimaryColor = if (isDark) Color.White else Color(0xFF0F172A)
    val textSecondaryColor = if (isDark) Color(0xFF94A3B8) else Color(0xFF475569)
    val primaryColor = if (isDark) Color(0xFF2DD4BF) else Color(0xFF129E91)

    var searchQuery by remember { mutableStateOf("") }
    var showFilterPanel by remember { mutableStateOf(false) }
    var sortBy by remember { mutableStateOf("Recent") } // "Recent", "Oldest", "NameAZ", "NameZA"
    var filterStatus by remember { mutableStateOf("Todos") } // "Todos", "Válido", "A vencer", "Vencido"

    // Filter lists
    val filteredPresences = collaboratorTrainings.filter { record ->
        val collab = collaborators.find { it.collaboratorId == record.collaboratorId }
        val training = trainings.find { it.trainingId == record.trainingId }
        val searchLower = searchQuery.lowercase()
        val matchesSearch = searchQuery.isEmpty() ||
                (collab?.name?.lowercase()?.contains(searchLower) == true) ||
                (training?.name?.lowercase()?.contains(searchLower) == true) ||
                (training?.nr?.lowercase()?.contains(searchLower) == true)

        val isExpired = isDateExpired(record.expirationDate)
        val isExpiring = isDateExpiringSoon(record.expirationDate, 30)

        val matchesStatus = when (filterStatus) {
            "Válido" -> !isExpired && !isExpiring
            "A vencer" -> isExpiring
            "Vencido" -> isExpired
            else -> true
        }

        matchesSearch && matchesStatus
    }.sortedWith { a, b ->
        val collabA = collaborators.find { it.collaboratorId == a.collaboratorId }?.name ?: ""
        val collabB = collaborators.find { it.collaboratorId == b.collaboratorId }?.name ?: ""
        when (sortBy) {
            "NameAZ" -> collabA.compareTo(collabB, ignoreCase = true)
            "NameZA" -> collabB.compareTo(collabA, ignoreCase = true)
            "Oldest" -> normalizeToDbDate(a.completionDate).compareTo(normalizeToDbDate(b.completionDate))
            else -> normalizeToDbDate(b.completionDate).compareTo(normalizeToDbDate(a.completionDate)) // "Recent"
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Search Row with Filter icon
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                modifier = Modifier.weight(1f),
                placeholder = { 
                    Text(
                        text = "Buscar treinamento", 
                        fontSize = 12.sp, 
                        color = textSecondaryColor
                    ) 
                },
                textStyle = androidx.compose.ui.text.TextStyle(fontSize = 12.sp),
                leadingIcon = { 
                    Icon(
                        imageVector = Icons.Default.Search, 
                        contentDescription = null, 
                        tint = if (searchQuery.isNotEmpty()) primaryColor else textSecondaryColor
                    ) 
                },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { searchQuery = "" }) {
                            Icon(
                                imageVector = Icons.Default.Clear, 
                                contentDescription = "Limpar pesquisa", 
                                tint = textSecondaryColor
                            )
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(24.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = primaryColor,
                    unfocusedBorderColor = dividerCol,
                    focusedContainerColor = surfaceCol,
                    unfocusedContainerColor = surfaceCol,
                    focusedTextColor = textPrimaryColor,
                    unfocusedTextColor = textPrimaryColor
                )
            )

            // Modern, elegant toggle filter button
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(androidx.compose.foundation.shape.CircleShape)
                    .background(
                        if (showFilterPanel || filterStatus != "Todos" || sortBy != "Recent") 
                            primaryColor.copy(alpha = 0.15f) 
                        else surfaceCol
                    )
                    .border(
                        1.dp, 
                        if (showFilterPanel || filterStatus != "Todos" || sortBy != "Recent") primaryColor else dividerCol, 
                        androidx.compose.foundation.shape.CircleShape
                    )
                    .clickable { showFilterPanel = !showFilterPanel },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.FilterList,
                    contentDescription = "Filtros",
                    tint = if (showFilterPanel || filterStatus != "Todos" || sortBy != "Recent") primaryColor else textSecondaryColor,
                    modifier = Modifier.size(20.dp)
                )
            }
        }

        // Collapsible Filters Panel
        if (showFilterPanel) {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = surfaceCol),
                border = BorderStroke(1.dp, dividerCol.copy(alpha = 0.5f))
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "Filtros e Ordenação",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = primaryColor
                    )

                    // Sort order (Ordem)
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "Ordenar por:",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium,
                            color = textSecondaryColor
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            listOf(
                                "Recent" to "Mais Recente",
                                "Oldest" to "Mais Antigo",
                                "NameAZ" to "Colaborador (A-Z)",
                                "NameZA" to "Colaborador (Z-A)"
                            ).forEach { (value, label) ->
                                val selected = sortBy == value
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(if (selected) primaryColor.copy(alpha = 0.15f) else Color.Transparent)
                                        .border(
                                            1.dp,
                                            if (selected) primaryColor else dividerCol.copy(alpha = 0.5f),
                                            RoundedCornerShape(12.dp)
                                        )
                                        .clickable { sortBy = value }
                                        .padding(horizontal = 12.dp, vertical = 6.dp)
                                ) {
                                    Text(
                                        text = label,
                                        fontSize = 11.sp,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                                        color = if (selected) primaryColor else textSecondaryColor
                                    )
                                }
                            }
                        }
                    }

                    // Status filter
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "Status da Presença:",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium,
                            color = textSecondaryColor
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            listOf(
                                "Todos" to "Todos",
                                "Válido" to "Válidos",
                                "A vencer" to "A Vencer",
                                "Vencido" to "Vencidos"
                            ).forEach { (value, label) ->
                                val selected = filterStatus == value
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(if (selected) primaryColor.copy(alpha = 0.15f) else Color.Transparent)
                                        .border(
                                            1.dp,
                                            if (selected) primaryColor else dividerCol.copy(alpha = 0.5f),
                                            RoundedCornerShape(12.dp)
                                        )
                                        .clickable { filterStatus = value }
                                        .padding(horizontal = 12.dp, vertical = 6.dp)
                                ) {
                                    Text(
                                        text = label,
                                        fontSize = 11.sp,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                                        color = if (selected) primaryColor else textSecondaryColor
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Presence card entries
        if (filteredPresences.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "Nenhum vínculo ou registro de presença lançado.",
                    color = textSecondaryColor,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium
                )
            }
        } else {
            Box(modifier = Modifier.weight(1f)) {
                val scrollState = rememberScrollState()
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(scrollState),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    filteredPresences.forEach { record ->
                        val collab = collaborators.find { it.collaboratorId == record.collaboratorId } ?: return@forEach
                        val training = trainings.find { it.trainingId == record.trainingId } ?: return@forEach

                        val isExpired = isDateExpired(record.expirationDate)
                        val isExpiring = isDateExpiringSoon(record.expirationDate, 30)

                        val statusBadgeBg = when {
                            isExpired -> if (isDark) Color(0xFF451A1A) else Color(0xFFFEF2F2)
                            isExpiring -> if (isDark) Color(0xFF432005) else Color(0xFFFFF7ED)
                            else -> if (isDark) Color(0xFF064E3B) else Color(0xFFECFDF5)
                        }
                        val statusBadgeText = when {
                            isExpired -> if (isDark) Color(0xFFFCA5A5) else Color(0xFFB91C1C)
                            isExpiring -> if (isDark) Color(0xFFFDBA74) else Color(0xFFC2410C)
                            else -> if (isDark) Color(0xFF6EE7B7) else Color(0xFF047857)
                        }
                        val statusLabel = when {
                            isExpired -> "Vencido"
                            isExpiring -> "Vencendo"
                            else -> "Válido"
                        }
                        val statusBadgeIcon = when {
                            isExpired -> Icons.Default.Cancel
                            isExpiring -> Icons.Default.Warning
                            else -> Icons.Default.CheckCircle
                        }

                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onDisplayClick(record) },
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = cardBgCol),
                            elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
                            border = BorderStroke(1.dp, dividerCol)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    // Collaborator Name on a full line
                                    Text(
                                        text = collab.name,
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = textPrimaryColor,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                    
                                    Spacer(modifier = Modifier.height(1.dp))

                                    // Role on the left, Status on the right aligned with the Role
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = "Cargo: ${collab.role}",
                                            fontSize = 12.sp,
                                            color = textSecondaryColor,
                                            fontWeight = FontWeight.Normal,
                                            modifier = Modifier.weight(1f)
                                        )

                                        Row(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(10.dp))
                                                .background(statusBadgeBg)
                                                .padding(horizontal = 6.dp, vertical = 2.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                                        ) {
                                            Icon(
                                                imageVector = statusBadgeIcon,
                                                contentDescription = null,
                                                tint = statusBadgeText,
                                                modifier = Modifier.size(11.dp)
                                            )
                                            Text(
                                                text = statusLabel,
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = statusBadgeText
                                            )
                                        }
                                    }

                                    Spacer(modifier = Modifier.height(6.dp))
                                    HorizontalDivider(color = dividerCol.copy(alpha = 0.5f), thickness = 1.dp)
                                    Spacer(modifier = Modifier.height(6.dp))

                                    // Training Course details Row
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.School,
                                            contentDescription = null,
                                            tint = primaryColor,
                                            modifier = Modifier.size(11.dp)
                                        )
                                        Text(
                                            text = training.name,
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = textPrimaryColor,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }

                                    Spacer(modifier = Modifier.height(1.dp))
                                    
                                    // Norm and Expiration info (Norma on left, Validade on right)
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = "Norma: ${training.nr}",
                                            fontSize = 11.sp,
                                            color = textSecondaryColor
                                        )
                                        Text(
                                            text = "Validade: ${formatDbToBrDate(record.expirationDate)}",
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = statusBadgeText
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

// ------------------- POP-UP DIALOGS (FORMS & DETAILS) -------------------

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TrainingFormDialog(
    training: Training?,
    onDismiss: () -> Unit,
    norms: List<SstNorm> = emptyList(),
    onNavigateToAuxiliary: (Int) -> Unit = {},
    onSave: (name: String, nr: String, validity: Int, workloadHours: Int) -> Unit
) {
    val isDark = com.example.ui.theme.LocalIsDarkTheme.current
    val bgCol = if (isDark) Color(0xFF0F172A) else Color(0xFFF8FAFC)
    val surfaceCol = if (isDark) Color(0xFF1E293B) else Color.White
    val surfaceVariantCol = if (isDark) Color(0xFF334155) else Color(0xFFF1F5F9)
    val textPrimary = if (isDark) Color.White else Color(0xFF1E293B)
    val textSecondary = if (isDark) Color(0xFF94A3B8) else Color(0xFF64748B)
    val primaryCol = if (isDark) Color(0xFF2DD4BF) else Color(0xFF129E91)
    val borderCol = if (isDark) Color(0xFF334155) else Color(0xFFE2E8F0)
    val dividerCol = if (isDark) Color(0xFF334155) else Color(0xFFE2E8F0)

    val personalHeaderBg = if (isDark) Color(0xFF132D2D) else Color(0xFFE5F4F1)
    val personalHeaderTint = primaryCol

    var name by remember { mutableStateOf(training?.name ?: "") }
    var nr by remember { mutableStateOf(training?.nr ?: "") }
    var validityMonths by remember { mutableStateOf(training?.validityMonths?.toString() ?: "24") }
    var workloadHours by remember { mutableStateOf(training?.workloadHours?.toString() ?: "8") }

    var nameError by remember { mutableStateOf(false) }
    var nrError by remember { mutableStateOf(false) }
    var valError by remember { mutableStateOf(false) }
    var wrkError by remember { mutableStateOf(false) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false
        )
    ) {
        val dialogWindow = (androidx.compose.ui.platform.LocalView.current.parent as? androidx.compose.ui.window.DialogWindowProvider)?.window
        DisposableEffect(dialogWindow, isDark) {
            dialogWindow?.let { w ->
                w.statusBarColor = android.graphics.Color.TRANSPARENT
                w.navigationBarColor = android.graphics.Color.TRANSPARENT
                w.clearFlags(android.view.WindowManager.LayoutParams.FLAG_DIM_BEHIND)
                val controller = androidx.core.view.WindowCompat.getInsetsController(w, w.decorView)
                controller.isAppearanceLightStatusBars = !isDark
                controller.isAppearanceLightNavigationBars = !isDark
            }
            onDispose {}
        }

        Surface(
            modifier = Modifier.fillMaxSize(),
            color = bgCol
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                // Beautiful top bar matching Cadastrar Colaborador & Registrar Presenca
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .background(bgCol)
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (isDark) Color(0xFF334155) else Color(0xFFF1F5F9))
                            .clickable { onDismiss() },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Voltar",
                            tint = primaryCol,
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    Spacer(modifier = Modifier.width(12.dp))

                    Text(
                        text = if (training == null) "Novo Curso / Treinamento" else "Editar Curso / Treinamento",
                        color = textPrimary,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.weight(1f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )

                    Spacer(modifier = Modifier.width(12.dp))

                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (isDark) Color(0xFF334155) else Color(0xFFF1F5F9))
                            .clickable {
                                if (name.isBlank()) nameError = true
                                if (nr.isBlank()) nrError = true
                                val validationM = validityMonths.toIntOrNull()
                                if (validationM == null || validationM <= 0) valError = true
                                val validationW = workloadHours.toIntOrNull()
                                if (validationW == null || validationW <= 0) wrkError = true

                                if (!nameError && !nrError && !valError && !wrkError) {
                                    onSave(name, nr, validityMonths.toInt(), workloadHours.toInt())
                                }
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Check,
                            contentDescription = "Salvar",
                            tint = primaryCol,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
                
                HorizontalDivider(color = dividerCol, thickness = 1.dp)

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    // Title section
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(personalHeaderBg)
                            .padding(10.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Default.School, contentDescription = null, tint = personalHeaderTint, modifier = Modifier.size(16.dp))
                            Text("DADOS DO CURSO / NORMA REQUISITADA", color = personalHeaderTint, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                    }

                    // Training Name
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it; nameError = false },
                        label = { Text("Nome do Treinamento*") },
                        placeholder = { Text("Trabalho em Altura, Brigada de Incêndio...") },
                        isError = nameError,
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        leadingIcon = { Icon(Icons.Default.School, contentDescription = null) },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = personalHeaderTint,
                            unfocusedBorderColor = borderCol,
                            focusedContainerColor = surfaceCol,
                            unfocusedContainerColor = surfaceCol,
                            focusedLabelColor = personalHeaderTint,
                            unfocusedLabelColor = textSecondary,
                            focusedLeadingIconColor = personalHeaderTint,
                            unfocusedLeadingIconColor = textSecondary,
                            focusedTextColor = textPrimary,
                            unfocusedTextColor = textPrimary
                        )
                    )

                    // Norma regulamentadora (NR)
                    var expandedNorms by remember { mutableStateOf(false) }

                    Box(modifier = Modifier.fillMaxWidth()) {
                        OutlinedTextField(
                            value = nr,
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("NR / Regulamento*") },
                            placeholder = { Text("Selecione uma norma regulamentadora...") },
                            isError = nrError,
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true,
                            shape = RoundedCornerShape(16.dp),
                            leadingIcon = { Icon(Icons.Default.Assignment, contentDescription = null) },
                            trailingIcon = {
                                IconButton(onClick = { expandedNorms = !expandedNorms }) {
                                    Icon(
                                        imageVector = if (expandedNorms) Icons.Default.ArrowDropUp else Icons.Default.ArrowDropDown,
                                        contentDescription = "Dropdown",
                                        tint = textSecondary
                                    )
                                }
                            },
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = personalHeaderTint,
                                unfocusedBorderColor = borderCol,
                                focusedContainerColor = surfaceCol,
                                unfocusedContainerColor = surfaceCol,
                                focusedLabelColor = personalHeaderTint,
                                unfocusedLabelColor = textSecondary,
                                focusedLeadingIconColor = personalHeaderTint,
                                unfocusedLeadingIconColor = textSecondary,
                                focusedTextColor = textPrimary,
                                unfocusedTextColor = textPrimary
                            )
                        )
                        // Invisible overlay to trigger dropdown on click anywhere on textfield
                        Box(
                            modifier = Modifier
                                .matchParentSize()
                                .clickable { expandedNorms = true }
                        )

                        DropdownMenu(
                            expanded = expandedNorms,
                            onDismissRequest = { expandedNorms = false },
                            modifier = Modifier.fillMaxWidth(0.9f).background(surfaceCol)
                        ) {
                            if (norms.isEmpty()) {
                                DropdownMenuItem(
                                    text = { Text("Nenhuma norma cadastrada. Cadastrar agora?", color = textPrimary) },
                                    onClick = {
                                        expandedNorms = false
                                        onNavigateToAuxiliary(2)
                                        onDismiss()
                                    }
                                )
                            } else {
                                norms.forEach { norm ->
                                    val displayText = if (norm.description.isNotBlank()) "${norm.code} • ${norm.description}" else norm.code
                                    DropdownMenuItem(
                                        text = { Text(displayText, color = textPrimary) },
                                        onClick = {
                                            nr = norm.code
                                            nrError = false
                                            expandedNorms = false
                                        }
                                    )
                                }
                            }
                        }
                    }

                    // Text "adicionar norma" under the dropdown directing to norms page
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 4.dp),
                        horizontalArrangement = Arrangement.End,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Adicionar nova norma",
                            color = primaryCol,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.clickable {
                                onNavigateToAuxiliary(2)
                                onDismiss()
                            }
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Icon(
                            imageVector = Icons.Default.Add,
                            contentDescription = "Adicionar norma",
                            tint = primaryCol,
                            modifier = Modifier
                                .size(14.dp)
                                .clickable {
                                    onNavigateToAuxiliary(2)
                                    onDismiss()
                                }
                        )
                    }

                    // Validade
                    OutlinedTextField(
                        value = validityMonths,
                        onValueChange = { validityMonths = it; valError = false },
                        label = { Text("Validade em Meses*") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        placeholder = { Text("12, 24, 36...") },
                        isError = valError,
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        leadingIcon = { Icon(Icons.Default.Schedule, contentDescription = null) },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = personalHeaderTint,
                            unfocusedBorderColor = borderCol,
                            focusedContainerColor = surfaceCol,
                            unfocusedContainerColor = surfaceCol,
                            focusedLabelColor = personalHeaderTint,
                            unfocusedLabelColor = textSecondary,
                            focusedLeadingIconColor = personalHeaderTint,
                            unfocusedLeadingIconColor = textSecondary,
                            focusedTextColor = textPrimary,
                            unfocusedTextColor = textPrimary
                        )
                    )

                    // Carga Horária
                    OutlinedTextField(
                        value = workloadHours,
                        onValueChange = { workloadHours = it; wrkError = false },
                        label = { Text("Carga Horária (Horas)*") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        placeholder = { Text("8, 16, 20, 40...") },
                        isError = wrkError,
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        leadingIcon = { Icon(Icons.Default.HourglassEmpty, contentDescription = null) },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = personalHeaderTint,
                            unfocusedBorderColor = borderCol,
                            focusedContainerColor = surfaceCol,
                            unfocusedContainerColor = surfaceCol,
                            focusedLabelColor = personalHeaderTint,
                            unfocusedLabelColor = textSecondary,
                            focusedLeadingIconColor = personalHeaderTint,
                            unfocusedLeadingIconColor = textSecondary,
                            focusedTextColor = textPrimary,
                            unfocusedTextColor = textPrimary
                        )
                    )

                    Spacer(modifier = Modifier.height(24.dp))

                    Button(
                        onClick = {
                            if (name.isBlank()) nameError = true
                            if (nr.isBlank()) nrError = true
                            val validationM = validityMonths.toIntOrNull()
                            if (validationM == null || validationM <= 0) valError = true
                            val validationW = workloadHours.toIntOrNull()
                            if (validationW == null || validationW <= 0) wrkError = true

                            if (!nameError && !nrError && !valError && !wrkError) {
                                onSave(name, nr, validityMonths.toInt(), workloadHours.toInt())
                            }
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = primaryCol,
                            contentColor = if (isDark) Color(0xFF0F172A) else Color.White
                        ),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                    ) {
                        Text("Salvar Treinamento", fontSize = 15.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PresenceFormPage(
    collaborators: List<Collaborator>,
    trainings: List<Training>,
    instructors: List<com.example.data.Instructor> = emptyList(),
    initialRecord: CollaboratorTraining? = null,
    onDismiss: () -> Unit,
    onSave: (
        collabId: String,
        trainingId: String,
        completionDate: String,
        expirationDate: String,
        instructor: String,
        workloadHours: Int,
        score: String,
        observations: String,
        startDate: String
    ) -> Unit
) {
    var selectedCollab by remember {
        mutableStateOf(collaborators.find { it.collaboratorId == initialRecord?.collaboratorId } ?: collaborators.firstOrNull())
    }
    var selectedTraining by remember {
        mutableStateOf(trainings.find { it.trainingId == initialRecord?.trainingId } ?: trainings.firstOrNull())
    }

    var startDate by remember {
        mutableStateOf(
            if (initialRecord != null) formatDbToBrDate(initialRecord.startDate)
            else SimpleDateFormat("dd/MM/yyyy", Locale.getDefault()).format(Date())
        )
    }

    var completionDate by remember {
        mutableStateOf(
            if (initialRecord != null) formatDbToBrDate(initialRecord.completionDate)
            else SimpleDateFormat("dd/MM/yyyy", Locale.getDefault()).format(Date())
        )
    }

    var instructor by remember { mutableStateOf(initialRecord?.instructor ?: "Mário de Andrade (Técnico de Segurança)") }
    var workloadHours by remember { mutableStateOf(initialRecord?.workloadHours?.toString() ?: "8") }

    LaunchedEffect(selectedTraining) {
        if (selectedTraining != null && initialRecord == null) {
            workloadHours = selectedTraining!!.workloadHours.toString()
        }
    }
    
    val initialScore = initialRecord?.score ?: ""
    val parsedStatus = when {
        initialScore.startsWith("Aprovado") -> "Aprovado"
        initialScore.startsWith("Reprovado") -> "Reprovado"
        initialScore.startsWith("Não avaliado") -> "Não avaliado"
        else -> "Aprovado"
    }
    val parsedPerformance = if (initialScore.contains(" - ")) {
        initialScore.substringAfter(" - ")
    } else if (initialScore in listOf("Aprovado", "Reprovado", "Não avaliado")) {
        ""
    } else {
        initialScore
    }

    var selectedStatus by remember { mutableStateOf(parsedStatus) }
    var performance by remember { mutableStateOf(parsedPerformance) }
    var observations by remember { mutableStateOf(initialRecord?.observations ?: "") }

    var colError by remember { mutableStateOf(false) }
    var trError by remember { mutableStateOf(false) }
    var startDateError by remember { mutableStateOf(false) }
    var dateError by remember { mutableStateOf(false) }
    var workloadError by remember { mutableStateOf(false) }

    // Dropdown state models
    var collabDropdownExpanded by remember { mutableStateOf(false) }
    var trainingDropdownExpanded by remember { mutableStateOf(false) }
    var instructorDropdownExpanded by remember { mutableStateOf(false) }
    var showCustomInstructorField by remember { mutableStateOf(false) }

    val activeInstructors = remember(instructors) {
        instructors.filter { it.isActive }.map { it.name }
    }
    val instructorOptions = remember(activeInstructors) {
        if (activeInstructors.isNotEmpty()) {
            activeInstructors + "+ Digitar outro instrutor..."
        } else {
            listOf(
                "Mário de Andrade",
                "Dr. Roberto Alencar",
                "Patrícia Lima",
                "Instrutor Credenciado",
                "+ Digitar outro instrutor..."
            )
        }
    }

    // Computes live target expiration preview
    val estimatedExpiration = remember(selectedTraining, completionDate) {
        val parsed = parseDateSafely(completionDate)
        if (selectedTraining != null && parsed != null) {
            val cal = Calendar.getInstance().apply {
                time = parsed
                add(Calendar.MONTH, selectedTraining!!.validityMonths)
            }
            SimpleDateFormat("dd/MM/yyyy", Locale.getDefault()).format(cal.time)
        } else {
            ""
        }
    }

    val isDark = com.example.ui.theme.LocalIsDarkTheme.current
    val surfaceBg = if (isDark) Color(0xFF0F172A) else Color(0xFFF8FAFC)
    val cardBg = if (isDark) Color(0xFF1E293B) else Color.White
    val previewBg = if (isDark) Color(0xFF1E293B) else Color(0xFFF1F5F9)
    val textPrimary = if (isDark) Color.White else Color(0xFF0F172A)
    val textSecondary = if (isDark) Color(0xFF94A3B8) else Color(0xFF475569)
    val borderCol = if (isDark) Color(0xFF334155) else Color(0xFFE2E8F0)
    val dividerCol = if (isDark) Color(0xFF334155) else Color(0xFFE2E8F0)
    val primaryColor = if (isDark) Color(0xFF2DD4BF) else Color(0xFF129E91)

    // Transparent status/navigation bars in Light/Dark Mode
    val view = LocalView.current
    DisposableEffect(view, isDark) {
        val window = (view.context as? android.app.Activity)?.window
        if (window != null) {
            window.statusBarColor = android.graphics.Color.TRANSPARENT
            window.navigationBarColor = android.graphics.Color.TRANSPARENT
            val insetsController = androidx.core.view.WindowCompat.getInsetsController(window, view)
            insetsController.isAppearanceLightStatusBars = !isDark
            insetsController.isAppearanceLightNavigationBars = !isDark
        }
        onDispose {}
    }

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = surfaceBg
    ) {
        Column(modifier = Modifier.fillMaxSize().imePadding()) {
            // Header standard matching Cadastrar Colaborador
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .background(cardBg)
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (isDark) Color(0xFF334155) else Color(0xFFF1F5F9))
                        .clickable { onDismiss() },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Voltar",
                        tint = primaryColor,
                        modifier = Modifier.size(20.dp)
                    )
                }

                Spacer(modifier = Modifier.width(12.dp))

                Text(
                    text = if (initialRecord == null) "Registrar presença" else "Editar presença",
                    color = textPrimary,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                Spacer(modifier = Modifier.width(12.dp))

                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (isDark) Color(0xFF334155) else Color(0xFFF1F5F9))
                        .clickable {
                            colError = (selectedCollab == null)
                            trError = (selectedTraining == null)

                            val compParsed = parseDateSafely(completionDate)
                            val startParsed = parseDateSafely(startDate)
                            
                            dateError = (compParsed == null) 
                            startDateError = (startParsed == null)

                            val hours = workloadHours.toIntOrNull() ?: 8

                            if (!colError && !trError && !dateError && !startDateError) {
                                val compDb = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(compParsed!!)
                                val startDb = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(startParsed!!)
                                val expDb = addMonths(compDb, selectedTraining!!.validityMonths)
                                val combinedScore = if (performance.trim().isNotEmpty()) "$selectedStatus - ${performance.trim()}" else selectedStatus
                                onSave(
                                    selectedCollab!!.collaboratorId,
                                    selectedTraining!!.trainingId,
                                    compDb,
                                    expDb,
                                    instructor,
                                    hours,
                                    combinedScore,
                                    observations,
                                    startDb
                                )
                            }
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Check,
                        contentDescription = "Salvar",
                        tint = primaryColor,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
            
            HorizontalDivider(color = dividerCol, thickness = 1.dp)

            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Card 1: VÍNCULO DE CADASTRO
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = cardBg),
                    border = BorderStroke(1.dp, borderCol)
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Default.Group, contentDescription = null, tint = primaryColor, modifier = Modifier.size(16.dp))
                            Text(
                                text = "VÍNCULO DE CADASTRO",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = primaryColor,
                                letterSpacing = 0.5.sp
                            )
                        }

                        // Collab Selection
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("Selecionar Colaborador*", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = textSecondary)
                            Box(modifier = Modifier.fillMaxWidth()) {
                                OutlinedButton(
                                    onClick = { if (collaborators.isNotEmpty()) collabDropdownExpanded = true },
                                    modifier = Modifier.fillMaxWidth().height(52.dp),
                                    shape = RoundedCornerShape(12.dp),
                                    border = BorderStroke(1.dp, if (colError) (if (isDark) Color(0xFFFCA5A5) else Color(0xFFB91C1C)) else borderCol),
                                    colors = ButtonDefaults.outlinedButtonColors(containerColor = if (isDark) Color(0xFF0F172A) else Color(0xFFF8FAFC)),
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Icon(Icons.Default.Person, contentDescription = null, tint = primaryColor, modifier = Modifier.size(16.dp))
                                            Text(
                                                text = selectedCollab?.name ?: "Nenhum colaborador cadastrado",
                                                color = if (selectedCollab != null) textPrimary else textSecondary,
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.Medium,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        Icon(Icons.Default.ArrowDropDown, contentDescription = null, tint = textSecondary, modifier = Modifier.size(18.dp))
                                    }
                                }

                                DropdownMenu(
                                    expanded = collabDropdownExpanded,
                                    onDismissRequest = { collabDropdownExpanded = false },
                                    modifier = Modifier.fillMaxWidth(0.9f).background(cardBg)
                                ) {
                                    collaborators.forEach { c ->
                                        DropdownMenuItem(
                                            leadingIcon = {
                                                Icon(
                                                    imageVector = Icons.Default.Person,
                                                    contentDescription = null,
                                                    tint = textSecondary,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            },
                                            text = { 
                                                Text(
                                                    text = c.name, 
                                                    fontSize = 13.sp,
                                                    fontWeight = FontWeight.Medium,
                                                    color = textPrimary
                                                ) 
                                            },
                                            onClick = {
                                                selectedCollab = c
                                                collabDropdownExpanded = false
                                                colError = false
                                            }
                                        )
                                    }
                                }
                            }

                            if (selectedCollab != null) {
                                Text(
                                    text = "Cargo: ${selectedCollab!!.role} ${if (selectedCollab!!.sector.isNotEmpty()) "• Setor: ${selectedCollab!!.sector}" else ""}",
                                    fontSize = 11.sp,
                                    color = textSecondary,
                                    modifier = Modifier.padding(start = 4.dp, top = 2.dp)
                                )
                            }
                        }

                        // Course Selection
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("Selecionar Treinamento*", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = textSecondary)
                            Box(modifier = Modifier.fillMaxWidth()) {
                                OutlinedButton(
                                    onClick = { if (trainings.isNotEmpty()) trainingDropdownExpanded = true },
                                    modifier = Modifier.fillMaxWidth().height(52.dp),
                                    shape = RoundedCornerShape(12.dp),
                                    border = BorderStroke(1.dp, if (trError) (if (isDark) Color(0xFFFCA5A5) else Color(0xFFB91C1C)) else borderCol),
                                    colors = ButtonDefaults.outlinedButtonColors(containerColor = if (isDark) Color(0xFF0F172A) else Color(0xFFF8FAFC)),
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Icon(Icons.Default.School, contentDescription = null, tint = primaryColor, modifier = Modifier.size(16.dp))
                                            Text(
                                                text = selectedTraining?.let { "${it.name} • ${it.nr}" } ?: "Nenhum treinamento cadastrado",
                                                color = if (selectedTraining != null) textPrimary else textSecondary,
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.Medium,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        Icon(Icons.Default.ArrowDropDown, contentDescription = null, tint = textSecondary, modifier = Modifier.size(18.dp))
                                    }
                                }

                                DropdownMenu(
                                    expanded = trainingDropdownExpanded,
                                    onDismissRequest = { trainingDropdownExpanded = false },
                                    modifier = Modifier.fillMaxWidth(0.9f).background(cardBg)
                                ) {
                                    trainings.forEachIndexed { index, t ->
                                        val code = String.format("T-%02d", index + 1)
                                        DropdownMenuItem(
                                            leadingIcon = {
                                                Icon(
                                                    imageVector = Icons.Default.School,
                                                    contentDescription = null,
                                                    tint = textSecondary,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            },
                                            text = { 
                                                Text(
                                                    text = "$code: ${t.name} (${t.nr})", 
                                                    fontSize = 13.sp,
                                                    fontWeight = FontWeight.Medium,
                                                    color = textPrimary
                                                ) 
                                            },
                                            onClick = {
                                                selectedTraining = t
                                                trainingDropdownExpanded = false
                                                trError = false
                                            }
                                        )
                                    }
                                }
                            }

                            if (selectedTraining != null) {
                                Column(
                                    modifier = Modifier.padding(start = 4.dp, top = 2.dp),
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Text(
                                        text = "Validade: ${selectedTraining!!.validityMonths} meses • Carga Horária: $workloadHours Horas",
                                        fontSize = 11.sp,
                                        color = textSecondary
                                    )
                                    if (estimatedExpiration.isNotEmpty()) {
                                        Text(
                                            text = "Vencimento calculado: $estimatedExpiration",
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = if (isDark) Color(0xFF2DD4BF) else Color(0xFF0F766E)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Card 3: PERÍODO E DURAÇÃO
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = cardBg),
                    border = BorderStroke(1.dp, borderCol)
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Default.CalendarToday, contentDescription = null, tint = primaryColor, modifier = Modifier.size(16.dp))
                            Text(
                                text = "DATA E DURAÇÃO",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = primaryColor,
                                letterSpacing = 0.5.sp
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text("Data Início*", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = textSecondary)
                                OutlinedTextField(
                                    value = startDate,
                                    onValueChange = { startDate = it; startDateError = false },
                                    placeholder = { Text("DD/MM/AAAA") },
                                    isError = startDateError,
                                    modifier = Modifier.fillMaxWidth(),
                                    singleLine = true,
                                    shape = RoundedCornerShape(12.dp),
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedTextColor = textPrimary,
                                        unfocusedTextColor = textPrimary,
                                        focusedPlaceholderColor = textSecondary,
                                        unfocusedPlaceholderColor = textSecondary,
                                        focusedBorderColor = primaryColor,
                                        unfocusedBorderColor = borderCol,
                                        focusedContainerColor = if (isDark) Color(0xFF0F172A) else Color(0xFFF8FAFC),
                                        unfocusedContainerColor = if (isDark) Color(0xFF0F172A) else Color(0xFFF8FAFC)
                                    )
                                )
                            }

                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text("Data Conclusão*", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = textSecondary)
                                OutlinedTextField(
                                    value = completionDate,
                                    onValueChange = { completionDate = it; dateError = false },
                                    placeholder = { Text("DD/MM/AAAA") },
                                    isError = dateError,
                                    modifier = Modifier.fillMaxWidth(),
                                    singleLine = true,
                                    shape = RoundedCornerShape(12.dp),
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedTextColor = textPrimary,
                                        unfocusedTextColor = textPrimary,
                                        focusedPlaceholderColor = textSecondary,
                                        unfocusedPlaceholderColor = textSecondary,
                                        focusedBorderColor = primaryColor,
                                        unfocusedBorderColor = borderCol,
                                        focusedContainerColor = if (isDark) Color(0xFF0F172A) else Color(0xFFF8FAFC),
                                        unfocusedContainerColor = if (isDark) Color(0xFF0F172A) else Color(0xFFF8FAFC)
                                    )
                                )
                            }
                        }

                        // Workload hours removed as requested by user
                    }
                }

                // Card 4: AVALIAÇÃO E INSTRUTOR
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = cardBg),
                    border = BorderStroke(1.dp, borderCol)
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Default.Badge, contentDescription = null, tint = primaryColor, modifier = Modifier.size(16.dp))
                            Text(
                                text = "INSTRUTOR E RESULTADO",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = primaryColor,
                                letterSpacing = 0.5.sp
                            )
                        }

                        // Selection dropdown for Instructor
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("Selecionar Instrutor*", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = textSecondary)
                            Box(modifier = Modifier.fillMaxWidth()) {
                                OutlinedButton(
                                    onClick = { instructorDropdownExpanded = true },
                                    modifier = Modifier.fillMaxWidth().height(52.dp),
                                    shape = RoundedCornerShape(12.dp),
                                    border = BorderStroke(1.dp, borderCol),
                                    colors = ButtonDefaults.outlinedButtonColors(containerColor = if (isDark) Color(0xFF0F172A) else Color(0xFFF8FAFC)),
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Icon(Icons.Default.Badge, contentDescription = null, tint = primaryColor, modifier = Modifier.size(16.dp))
                                            Text(
                                                text = instructor.ifEmpty { "Digitar outro instrutor..." },
                                                color = textPrimary,
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.Medium,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        Icon(Icons.Default.ArrowDropDown, contentDescription = null, tint = textSecondary, modifier = Modifier.size(18.dp))
                                    }
                                }

                                DropdownMenu(
                                    expanded = instructorDropdownExpanded,
                                    onDismissRequest = { instructorDropdownExpanded = false },
                                    modifier = Modifier.fillMaxWidth(0.9f).background(cardBg)
                                ) {
                                    instructorOptions.forEach { option ->
                                        DropdownMenuItem(
                                            leadingIcon = {
                                                Icon(
                                                    imageVector = Icons.Default.Badge,
                                                    contentDescription = null,
                                                    tint = textSecondary,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            },
                                            text = { Text(option, color = textPrimary, fontSize = 13.sp, fontWeight = FontWeight.Medium) },
                                            onClick = {
                                                if (option == "+ Digitar outro instrutor...") {
                                                    showCustomInstructorField = true
                                                    instructor = ""
                                                } else {
                                                    instructor = option
                                                    showCustomInstructorField = false
                                                }
                                                instructorDropdownExpanded = false
                                            }
                                        )
                                    }
                                }
                            }

                            if (showCustomInstructorField) {
                                Spacer(modifier = Modifier.height(4.dp))
                                OutlinedTextField(
                                    value = instructor,
                                    onValueChange = { instructor = it },
                                    placeholder = { Text("Nome do instrutor personalizado") },
                                    modifier = Modifier.fillMaxWidth(),
                                    singleLine = true,
                                    shape = RoundedCornerShape(12.dp),
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedTextColor = textPrimary,
                                        unfocusedTextColor = textPrimary,
                                        focusedPlaceholderColor = textSecondary,
                                        unfocusedPlaceholderColor = textSecondary,
                                        focusedBorderColor = primaryColor,
                                        unfocusedBorderColor = borderCol,
                                        focusedContainerColor = if (isDark) Color(0xFF0F172A) else Color(0xFFF8FAFC),
                                        unfocusedContainerColor = if (isDark) Color(0xFF0F172A) else Color(0xFFF8FAFC)
                                    )
                                )
                            }
                        }

                        // Avaliação / Situação Selection
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("Avaliação / Situação*", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = textSecondary)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                val options = listOf("Aprovado", "Reprovado", "Não avaliado")
                                options.forEach { option ->
                                    val isSelected = selectedStatus == option
                                    val chipBg = if (isSelected) {
                                        when (option) {
                                            "Aprovado" -> if (isDark) Color(0xFF0F5132) else Color(0xFFE6F4EA)
                                            "Reprovado" -> if (isDark) Color(0xFF842029) else Color(0xFFFCE8E6)
                                            else -> if (isDark) Color(0xFF2D3748) else Color(0xFFF1F3F4)
                                        }
                                    } else {
                                        if (isDark) Color(0xFF0F172A) else Color(0xFFF8FAFC)
                                    }
                                    val chipBorderCol = if (isSelected) {
                                        when (option) {
                                            "Aprovado" -> if (isDark) Color(0xFF34A853) else Color(0xFF137333)
                                            "Reprovado" -> if (isDark) Color(0xFFF87171) else Color(0xFFC5221F)
                                            else -> if (isDark) Color(0xFF94A3B8) else Color(0xFF5F6368)
                                        }
                                    } else {
                                        borderCol
                                    }
                                    val chipTextCol = if (isSelected) {
                                        when (option) {
                                            "Aprovado" -> if (isDark) Color(0xFF4ADE80) else Color(0xFF137333)
                                            "Reprovado" -> if (isDark) Color(0xFFF87171) else Color(0xFFC5221F)
                                            else -> if (isDark) Color(0xFFE2E8F0) else Color(0xFF374151)
                                        }
                                    } else {
                                        textSecondary
                                    }

                                    val icon = when (option) {
                                        "Aprovado" -> Icons.Default.CheckCircle
                                        "Reprovado" -> Icons.Default.Cancel
                                        else -> Icons.Default.Help
                                    }

                                    Surface(
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(44.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .clickable { selectedStatus = option }
                                            .border(1.dp, chipBorderCol, RoundedCornerShape(10.dp)),
                                        color = chipBg
                                    ) {
                                        Row(
                                            horizontalArrangement = Arrangement.Center,
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier.fillMaxSize().padding(horizontal = 4.dp)
                                        ) {
                                            Icon(
                                                imageVector = icon,
                                                contentDescription = null,
                                                tint = chipTextCol,
                                                modifier = Modifier.size(14.dp)
                                            )
                                            Text(
                                                text = option,
                                                color = chipTextCol,
                                                fontSize = 11.sp,
                                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        // Desempenho (formerly Score)
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("Desempenho / Nota", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = textSecondary)
                            OutlinedTextField(
                                value = performance,
                                onValueChange = { performance = it },
                                placeholder = { Text("Desempenho (opcional, ex: 90% ou Nota A)") },
                                modifier = Modifier.fillMaxWidth(),
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedTextColor = textPrimary,
                                    unfocusedTextColor = textPrimary,
                                    focusedPlaceholderColor = textSecondary,
                                    unfocusedPlaceholderColor = textSecondary,
                                    focusedBorderColor = primaryColor,
                                    unfocusedBorderColor = borderCol,
                                    focusedContainerColor = if (isDark) Color(0xFF0F172A) else Color(0xFFF8FAFC),
                                    unfocusedContainerColor = if (isDark) Color(0xFF0F172A) else Color(0xFFF8FAFC)
                                )
                            )
                        }
                    }
                }

                // Card 5: OBSERVAÇÕES
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = cardBg),
                    border = BorderStroke(1.dp, borderCol)
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Default.Notes, contentDescription = null, tint = primaryColor, modifier = Modifier.size(16.dp))
                            Text(
                                text = "NOTAS E OBSERVAÇÕES",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = primaryColor,
                                letterSpacing = 0.5.sp
                            )
                        }

                        OutlinedTextField(
                            value = observations,
                            onValueChange = { observations = it },
                            placeholder = { Text("Anotações gerais do curso, faltas, etc.") },
                            modifier = Modifier.fillMaxWidth(),
                            minLines = 3,
                            shape = RoundedCornerShape(12.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedTextColor = textPrimary,
                                unfocusedTextColor = textPrimary,
                                focusedPlaceholderColor = textSecondary,
                                unfocusedPlaceholderColor = textSecondary,
                                focusedBorderColor = primaryColor,
                                unfocusedBorderColor = borderCol,
                                focusedContainerColor = if (isDark) Color(0xFF0F172A) else Color(0xFFF8FAFC),
                                unfocusedContainerColor = if (isDark) Color(0xFF0F172A) else Color(0xFFF8FAFC)
                            )
                        )
                    }
                }

                Spacer(modifier = Modifier.height(24.dp))
                Spacer(modifier = Modifier.navigationBarsPadding())
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BulkPresenceFormPage(
    collaborators: List<Collaborator>,
    trainings: List<Training>,
    instructors: List<com.example.data.Instructor> = emptyList(),
    onDismiss: () -> Unit,
    onSaveBulk: (
        collabIds: List<String>,
        trainingId: String,
        completionDate: String,
        expirationDate: String,
        instructor: String,
        workloadHours: Int,
        score: String,
        observations: String,
        startDate: String
    ) -> Unit
) {
    var selectedTraining by remember {
        mutableStateOf(trainings.firstOrNull())
    }

    var startDate by remember {
        mutableStateOf(SimpleDateFormat("dd/MM/yyyy", Locale.getDefault()).format(Date()))
    }

    var completionDate by remember {
        mutableStateOf(SimpleDateFormat("dd/MM/yyyy", Locale.getDefault()).format(Date()))
    }

    var instructor by remember { mutableStateOf("Mário de Andrade (Técnico de Segurança)") }
    var selectedStatus by remember { mutableStateOf("Aprovado") }
    var performance by remember { mutableStateOf("") }
    var observations by remember { mutableStateOf("") }

    var selectedCollabIds by remember { mutableStateOf(setOf<String>()) }
    var searchQuery by remember { mutableStateOf("") }

    var trError by remember { mutableStateOf(false) }
    var startDateError by remember { mutableStateOf(false) }
    var dateError by remember { mutableStateOf(false) }
    var collabSelectionError by remember { mutableStateOf(false) }

    // Dropdown state models
    var trainingDropdownExpanded by remember { mutableStateOf(false) }
    var instructorDropdownExpanded by remember { mutableStateOf(false) }
    var showCustomInstructorField by remember { mutableStateOf(false) }

    val activeInstructors = remember(instructors) {
        instructors.filter { it.isActive }.map { it.name }
    }
    val instructorOptions = remember(activeInstructors) {
        if (activeInstructors.isNotEmpty()) {
            activeInstructors + "+ Digitar outro instrutor..."
        } else {
            listOf(
                "Mário de Andrade",
                "Dr. Roberto Alencar",
                "Patrícia Lima",
                "Instrutor Credenciado",
                "+ Digitar outro instrutor..."
            )
        }
    }

    // Computes live target expiration preview
    val estimatedExpiration = remember(selectedTraining, completionDate) {
        val dbDate = formatBrToDbDate(completionDate)
        if (selectedTraining != null && dbDate != completionDate) {
            val resDb = addMonths(dbDate, selectedTraining!!.validityMonths)
            formatDbToBrDate(resDb)
        } else {
            ""
        }
    }

    val filteredCollabs = remember(collaborators, searchQuery) {
        collaborators.filter {
            (it.name.contains(searchQuery, ignoreCase = true) || it.role.contains(searchQuery, ignoreCase = true)) &&
            it.status == "Ativo"
        }
    }

    val workloadHours = selectedTraining?.workloadHours?.toString() ?: "8"

    val isDark = com.example.ui.theme.LocalIsDarkTheme.current
    val surfaceBg = if (isDark) Color(0xFF0F172A) else Color(0xFFF8F9FA)
    val cardBg = if (isDark) Color(0xFF1E293B) else Color.White
    val previewBg = if (isDark) Color(0xFF1E293B) else Color(0xFFF1F5F9)
    val textPrimary = if (isDark) Color.White else Color(0xFF1E293B)
    val textSecondary = if (isDark) Color(0xFF94A3B8) else Color(0xFF475569)
    val borderCol = if (isDark) Color(0xFF334155) else Color(0xFFE2E8F0)
    val dividerCol = if (isDark) Color(0xFF334155) else Color(0xFFE2E8F0)
    val primaryColor = if (isDark) Color(0xFF2DD4BF) else Color(0xFF129E91)

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = surfaceBg
    ) {
        Column(modifier = Modifier.fillMaxSize().imePadding()) {
            // Header standard matching PresenceFormPage
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .background(cardBg)
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (isDark) Color(0xFF334155) else Color(0xFFF1F5F9))
                        .clickable { onDismiss() },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Voltar",
                        tint = if (isDark) Color(0xFF2DD4BF) else Color(0xFF129E91),
                        modifier = Modifier.size(20.dp)
                    )
                }

                Spacer(modifier = Modifier.width(12.dp))

                Text(
                    text = "Registrar presença em massa",
                    color = textPrimary,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.weight(1f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                Spacer(modifier = Modifier.width(12.dp))

                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (isDark) Color(0xFF334155) else Color(0xFFF1F5F9))
                        .clickable {
                            trError = (selectedTraining == null)
                            collabSelectionError = selectedCollabIds.isEmpty()

                            val compParsed = parseDateSafely(completionDate)
                            val startParsed = parseDateSafely(startDate)

                            dateError = (compParsed == null)
                            startDateError = (startParsed == null)

                            val hours = workloadHours.toIntOrNull() ?: selectedTraining?.workloadHours ?: 8
                            val effInstructor = instructor.ifBlank { "Mário de Andrade (Técnico de Segurança)" }

                            if (!trError && !collabSelectionError && !dateError && !startDateError) {
                                val compDb = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(compParsed!!)
                                val startDb = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(startParsed!!)
                                val expDb = addMonths(compDb, selectedTraining!!.validityMonths)
                                val combinedScore = if (performance.trim().isNotEmpty()) "$selectedStatus - ${performance.trim()}" else selectedStatus
                                onSaveBulk(
                                    selectedCollabIds.toList(),
                                    selectedTraining!!.trainingId,
                                    compDb,
                                    expDb,
                                    effInstructor,
                                    hours,
                                    combinedScore,
                                    observations,
                                    startDb
                                )
                            }
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Check,
                        contentDescription = "Salvar",
                        tint = if (isDark) Color(0xFF2DD4BF) else Color(0xFF129E91),
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            HorizontalDivider(color = dividerCol, thickness = 1.dp)

            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Card 1: SELECIONAR TREINAMENTO
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = cardBg),
                    border = BorderStroke(1.dp, borderCol)
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Default.School, contentDescription = null, tint = primaryColor, modifier = Modifier.size(16.dp))
                            Text(
                                text = "VÍNCULO DE CAPACITAÇÃO",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = primaryColor,
                                letterSpacing = 0.5.sp
                            )
                        }

                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("Selecionar Treinamento*", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = textSecondary)
                            Box(modifier = Modifier.fillMaxWidth()) {
                                OutlinedButton(
                                    onClick = { if (trainings.isNotEmpty()) trainingDropdownExpanded = true },
                                    modifier = Modifier.fillMaxWidth().height(52.dp),
                                    shape = RoundedCornerShape(12.dp),
                                    border = BorderStroke(1.dp, if (trError) (if (isDark) Color(0xFFFCA5A5) else Color(0xFFB91C1C)) else borderCol),
                                    colors = ButtonDefaults.outlinedButtonColors(containerColor = if (isDark) Color(0xFF0F172A) else Color(0xFFF8FAFC)),
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Icon(Icons.Default.School, contentDescription = null, tint = primaryColor, modifier = Modifier.size(16.dp))
                                            Text(
                                                text = selectedTraining?.let { "${it.name} • ${it.nr}" } ?: "Nenhum treinamento cadastrado",
                                                color = if (selectedTraining != null) textPrimary else textSecondary,
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.Medium,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        Icon(Icons.Default.ArrowDropDown, contentDescription = null, tint = textSecondary, modifier = Modifier.size(18.dp))
                                    }
                                }

                                DropdownMenu(
                                    expanded = trainingDropdownExpanded,
                                    onDismissRequest = { trainingDropdownExpanded = false },
                                    modifier = Modifier.fillMaxWidth(0.9f).background(cardBg)
                                ) {
                                    trainings.forEachIndexed { index, t ->
                                        val code = String.format("T-%02d", index + 1)
                                        DropdownMenuItem(
                                            leadingIcon = {
                                                Icon(
                                                    imageVector = Icons.Default.School,
                                                    contentDescription = null,
                                                    tint = textSecondary,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            },
                                            text = {
                                                Text(
                                                    text = "$code: ${t.name} (${t.nr})",
                                                    fontSize = 13.sp,
                                                    fontWeight = FontWeight.Medium,
                                                    color = textPrimary
                                                )
                                            },
                                            onClick = {
                                                selectedTraining = t
                                                trainingDropdownExpanded = false
                                                trError = false
                                            }
                                        )
                                    }
                                }
                            }

                            if (selectedTraining != null) {
                                Column(
                                    modifier = Modifier.padding(start = 4.dp, top = 2.dp),
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Text(
                                        text = "Validade: ${selectedTraining!!.validityMonths} meses • Carga Horária: $workloadHours Horas",
                                        fontSize = 11.sp,
                                        color = textSecondary
                                    )
                                    if (estimatedExpiration.isNotEmpty()) {
                                        Text(
                                            text = "Vencimento calculado: $estimatedExpiration",
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = if (isDark) Color(0xFF2DD4BF) else Color(0xFF0F766E)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Card 3: DATA E DURAÇÃO
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = cardBg),
                    border = BorderStroke(1.dp, borderCol)
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Default.CalendarToday, contentDescription = null, tint = primaryColor, modifier = Modifier.size(16.dp))
                            Text(
                                text = "DATA E DURAÇÃO",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = primaryColor,
                                letterSpacing = 0.5.sp
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text("Data Início*", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = textSecondary)
                                OutlinedTextField(
                                    value = startDate,
                                    onValueChange = { startDate = it; startDateError = false },
                                    placeholder = { Text("DD/MM/AAAA") },
                                    isError = startDateError,
                                    modifier = Modifier.fillMaxWidth(),
                                    singleLine = true,
                                    shape = RoundedCornerShape(12.dp),
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedTextColor = textPrimary,
                                        unfocusedTextColor = textPrimary,
                                        focusedPlaceholderColor = textSecondary,
                                        unfocusedPlaceholderColor = textSecondary,
                                        focusedBorderColor = primaryColor,
                                        unfocusedBorderColor = borderCol,
                                        focusedContainerColor = if (isDark) Color(0xFF0F172A) else Color(0xFFF8FAFC),
                                        unfocusedContainerColor = if (isDark) Color(0xFF0F172A) else Color(0xFFF8FAFC)
                                    )
                                )
                            }

                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text("Data Conclusão*", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = textSecondary)
                                OutlinedTextField(
                                    value = completionDate,
                                    onValueChange = { completionDate = it; dateError = false },
                                    placeholder = { Text("DD/MM/AAAA") },
                                    isError = dateError,
                                    modifier = Modifier.fillMaxWidth(),
                                    singleLine = true,
                                    shape = RoundedCornerShape(12.dp),
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedTextColor = textPrimary,
                                        unfocusedTextColor = textPrimary,
                                        focusedPlaceholderColor = textSecondary,
                                        unfocusedPlaceholderColor = textSecondary,
                                        focusedBorderColor = primaryColor,
                                        unfocusedBorderColor = borderCol,
                                        focusedContainerColor = if (isDark) Color(0xFF0F172A) else Color(0xFFF8FAFC),
                                        unfocusedContainerColor = if (isDark) Color(0xFF0F172A) else Color(0xFFF8FAFC)
                                    )
                                )
                            }
                        }
                    }
                }

                // Card 4: INSTRUTOR E RESULTADO
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = cardBg),
                    border = BorderStroke(1.dp, borderCol)
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Default.Badge, contentDescription = null, tint = primaryColor, modifier = Modifier.size(16.dp))
                            Text(
                                text = "INSTRUTOR E RESULTADO",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = primaryColor,
                                letterSpacing = 0.5.sp
                            )
                        }

                        // Selection dropdown for Instructor
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("Selecionar Instrutor*", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = textSecondary)
                            Box(modifier = Modifier.fillMaxWidth()) {
                                OutlinedButton(
                                    onClick = { instructorDropdownExpanded = true },
                                    modifier = Modifier.fillMaxWidth().height(52.dp),
                                    shape = RoundedCornerShape(12.dp),
                                    border = BorderStroke(1.dp, borderCol),
                                    colors = ButtonDefaults.outlinedButtonColors(containerColor = if (isDark) Color(0xFF0F172A) else Color(0xFFF8FAFC)),
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Icon(Icons.Default.Badge, contentDescription = null, tint = primaryColor, modifier = Modifier.size(16.dp))
                                            Text(
                                                text = instructor.ifEmpty { "Digitar outro instrutor..." },
                                                color = textPrimary,
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.Medium,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        Icon(Icons.Default.ArrowDropDown, contentDescription = null, tint = textSecondary, modifier = Modifier.size(18.dp))
                                    }
                                }

                                DropdownMenu(
                                    expanded = instructorDropdownExpanded,
                                    onDismissRequest = { instructorDropdownExpanded = false },
                                    modifier = Modifier.fillMaxWidth(0.9f).background(cardBg)
                                ) {
                                    instructorOptions.forEach { option ->
                                        DropdownMenuItem(
                                            leadingIcon = {
                                                Icon(
                                                    imageVector = Icons.Default.Badge,
                                                    contentDescription = null,
                                                    tint = textSecondary,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            },
                                            text = { Text(option, color = textPrimary, fontSize = 13.sp, fontWeight = FontWeight.Medium) },
                                            onClick = {
                                                if (option == "+ Digitar outro instrutor...") {
                                                    showCustomInstructorField = true
                                                    instructor = ""
                                                } else {
                                                    instructor = option
                                                    showCustomInstructorField = false
                                                }
                                                instructorDropdownExpanded = false
                                            }
                                        )
                                    }
                                }
                            }

                            if (showCustomInstructorField) {
                                Spacer(modifier = Modifier.height(4.dp))
                                OutlinedTextField(
                                    value = instructor,
                                    onValueChange = { instructor = it },
                                    placeholder = { Text("Nome do instrutor personalizado") },
                                    modifier = Modifier.fillMaxWidth(),
                                    singleLine = true,
                                    shape = RoundedCornerShape(12.dp),
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedTextColor = textPrimary,
                                        unfocusedTextColor = textPrimary,
                                        focusedPlaceholderColor = textSecondary,
                                        unfocusedPlaceholderColor = textSecondary,
                                        focusedBorderColor = primaryColor,
                                        unfocusedBorderColor = borderCol,
                                        focusedContainerColor = if (isDark) Color(0xFF0F172A) else Color(0xFFF8FAFC),
                                        unfocusedContainerColor = if (isDark) Color(0xFF0F172A) else Color(0xFFF8FAFC)
                                    )
                                )
                            }
                        }

                        // Avaliação / Situação Selection
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("Avaliação / Situação*", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = textSecondary)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                val options = listOf("Aprovado", "Reprovado", "Não avaliado")
                                options.forEach { option ->
                                    val isSelected = selectedStatus == option
                                    val chipBg = if (isSelected) {
                                        when (option) {
                                            "Aprovado" -> if (isDark) Color(0xFF0F5132) else Color(0xFFE6F4EA)
                                            "Reprovado" -> if (isDark) Color(0xFF842029) else Color(0xFFFCE8E6)
                                            else -> if (isDark) Color(0xFF2D3748) else Color(0xFFF1F3F4)
                                        }
                                    } else {
                                        if (isDark) Color(0xFF0F172A) else Color(0xFFF8FAFC)
                                    }
                                    val chipBorderCol = if (isSelected) {
                                        when (option) {
                                            "Aprovado" -> if (isDark) Color(0xFF34A853) else Color(0xFF137333)
                                            "Reprovado" -> if (isDark) Color(0xFFF87171) else Color(0xFFC5221F)
                                            else -> if (isDark) Color(0xFF94A3B8) else Color(0xFF5F6368)
                                        }
                                    } else {
                                        borderCol
                                    }
                                    val chipTextCol = if (isSelected) {
                                        when (option) {
                                            "Aprovado" -> if (isDark) Color(0xFF4ADE80) else Color(0xFF137333)
                                            "Reprovado" -> if (isDark) Color(0xFFF87171) else Color(0xFFC5221F)
                                            else -> if (isDark) Color(0xFFE2E8F0) else Color(0xFF374151)
                                        }
                                    } else {
                                        textSecondary
                                    }

                                    val icon = when (option) {
                                        "Aprovado" -> Icons.Default.CheckCircle
                                        "Reprovado" -> Icons.Default.Cancel
                                        else -> Icons.Default.Info
                                    }

                                    Surface(
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(44.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .clickable { selectedStatus = option }
                                            .border(1.dp, chipBorderCol, RoundedCornerShape(10.dp)),
                                        color = chipBg
                                    ) {
                                        Row(
                                            horizontalArrangement = Arrangement.Center,
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier.fillMaxSize().padding(horizontal = 4.dp)
                                        ) {
                                            Icon(
                                                imageVector = icon,
                                                contentDescription = null,
                                                tint = chipTextCol,
                                                modifier = Modifier.size(14.dp)
                                            )
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text(
                                                text = option,
                                                color = chipTextCol,
                                                fontSize = 11.sp,
                                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        // Desempenho (formerly Score)
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("Desempenho / Nota", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = textSecondary)
                            OutlinedTextField(
                                value = performance,
                                onValueChange = { performance = it },
                                placeholder = { Text("Desempenho (opcional, ex: 90% ou Nota A)") },
                                modifier = Modifier.fillMaxWidth(),
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedTextColor = textPrimary,
                                    unfocusedTextColor = textPrimary,
                                    focusedPlaceholderColor = textSecondary,
                                    unfocusedPlaceholderColor = textSecondary,
                                    focusedBorderColor = primaryColor,
                                    unfocusedBorderColor = borderCol,
                                    focusedContainerColor = if (isDark) Color(0xFF0F172A) else Color(0xFFF8FAFC),
                                    unfocusedContainerColor = if (isDark) Color(0xFF0F172A) else Color(0xFFF8FAFC)
                                )
                            )
                        }
                    }
                }

                // Card 5: OBSERVAÇÕES
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = cardBg),
                    border = BorderStroke(1.dp, borderCol)
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Default.Notes, contentDescription = null, tint = primaryColor, modifier = Modifier.size(16.dp))
                            Text(
                                text = "NOTAS E OBSERVAÇÕES",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = primaryColor,
                                letterSpacing = 0.5.sp
                            )
                        }

                        OutlinedTextField(
                            value = observations,
                            onValueChange = { observations = it },
                            placeholder = { Text("Anotações gerais do curso, faltas, etc.") },
                            modifier = Modifier.fillMaxWidth(),
                            minLines = 3,
                            shape = RoundedCornerShape(12.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedTextColor = textPrimary,
                                unfocusedTextColor = textPrimary,
                                focusedPlaceholderColor = textSecondary,
                                unfocusedPlaceholderColor = textSecondary,
                                focusedBorderColor = primaryColor,
                                unfocusedBorderColor = borderCol,
                                focusedContainerColor = if (isDark) Color(0xFF0F172A) else Color(0xFFF8FAFC),
                                unfocusedContainerColor = if (isDark) Color(0xFF0F172A) else Color(0xFFF8FAFC)
                            )
                        )
                    }
                }

                // Card 6: SELECIONAR COLABORADORES
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = cardBg),
                    border = BorderStroke(1.dp, if (collabSelectionError) (if (isDark) Color(0xFFFCA5A5) else Color(0xFFB91C1C)) else borderCol)
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically, 
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Default.Group, contentDescription = null, tint = primaryColor, modifier = Modifier.size(16.dp))
                                Text(
                                    text = "SELECIONAR COLABORADORES*",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (collabSelectionError) (if (isDark) Color(0xFFFCA5A5) else Color(0xFFB91C1C)) else primaryColor,
                                    letterSpacing = 0.5.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(primaryColor.copy(alpha = 0.15f))
                                    .padding(horizontal = 10.dp, vertical = 4.dp)
                            ) {
                                Text(
                                    text = "${selectedCollabIds.size} selec.",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isDark) Color(0xFF2DD4BF) else primaryColor,
                                    maxLines = 1
                                )
                            }
                        }

                        // Search field
                        OutlinedTextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            placeholder = { Text("Buscar colaborador", fontSize = 12.sp) },
                            textStyle = androidx.compose.ui.text.TextStyle(fontSize = 12.sp),
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true,
                            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = textSecondary) },
                            shape = RoundedCornerShape(12.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedTextColor = textPrimary,
                                unfocusedTextColor = textPrimary,
                                focusedPlaceholderColor = textSecondary,
                                unfocusedPlaceholderColor = textSecondary,
                                focusedBorderColor = primaryColor,
                                unfocusedBorderColor = borderCol,
                                focusedContainerColor = if (isDark) Color(0xFF0F172A) else Color(0xFFF8FAFC),
                                unfocusedContainerColor = if (isDark) Color(0xFF0F172A) else Color(0xFFF8FAFC)
                            )
                        )

                        // Selection list container
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(max = 280.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (isDark) Color(0xFF0F172A) else Color(0xFFF8FAFC))
                                .border(BorderStroke(1.dp, borderCol), RoundedCornerShape(12.dp))
                        ) {
                            if (filteredCollabs.isEmpty()) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(24.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text("Nenhum colaborador ativo encontrado.", color = textSecondary, fontSize = 12.sp)
                                }
                            } else {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .verticalScroll(rememberScrollState())
                                ) {
                                    filteredCollabs.forEach { collab ->
                                        val isSelected = selectedCollabIds.contains(collab.collaboratorId)
                                        
                                        // Item wrapper
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clickable {
                                                    collabSelectionError = false
                                                    selectedCollabIds = if (isSelected) {
                                                        selectedCollabIds - collab.collaboratorId
                                                    } else {
                                                        selectedCollabIds + collab.collaboratorId
                                                    }
                                                }
                                                .background(if (isSelected) primaryColor.copy(alpha = 0.08f) else Color.Transparent)
                                                .padding(horizontal = 12.dp, vertical = 10.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Checkbox(
                                                checked = isSelected,
                                                onCheckedChange = { isChecked ->
                                                    collabSelectionError = false
                                                    selectedCollabIds = if (isChecked == true) {
                                                        selectedCollabIds + collab.collaboratorId
                                                    } else {
                                                        selectedCollabIds - collab.collaboratorId
                                                    }
                                                },
                                                colors = CheckboxDefaults.colors(checkedColor = primaryColor)
                                            )

                                            Spacer(modifier = Modifier.width(4.dp))

                                            Column(
                                                modifier = Modifier.weight(1f),
                                                verticalArrangement = Arrangement.spacedBy(1.dp)
                                            ) {
                                                Text(
                                                    text = collab.name,
                                                    fontWeight = FontWeight.Bold,
                                                    fontSize = 13.sp,
                                                    color = textPrimary
                                                )
                                                Text(
                                                    text = "${collab.sector} • ${collab.role}",
                                                    fontSize = 11.sp,
                                                    color = textSecondary
                                                )
                                            }
                                        }
                                        HorizontalDivider(color = dividerCol, thickness = 0.5.dp)
                                    }
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(24.dp))
                Spacer(modifier = Modifier.navigationBarsPadding())
            }
        }
    }
}

@Composable
fun PresenceDetailsDialog(
    record: CollaboratorTraining,
    collaborator: Collaborator?,
    training: Training?,
    onDismiss: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onViewCollaborator: (Collaborator) -> Unit,
    onViewTraining: (Training) -> Unit
) {
    val isDark = com.example.ui.theme.LocalIsDarkTheme.current
    val surfaceCol = if (isDark) Color(0xFF1E293B) else Color.White
    val bgCol = if (isDark) Color(0xFF0F172A) else Color(0xFFF8FAFC)
    val cardBgCol = if (isDark) Color(0xFF1E293B) else Color.White
    val dividerCol = if (isDark) Color(0xFF475569) else Color(0xFFE2E8F0)
    val textPrimaryColor = if (isDark) Color.White else Color(0xFF0F172A)
    val textSecondaryColor = if (isDark) Color(0xFF94A3B8) else Color(0xFF475569)
    val primaryColor = if (isDark) Color(0xFF2DD4BF) else Color(0xFF129E91)

    var showOptionsMenu by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }

    val isExpired = isDateExpired(record.expirationDate)
    val isExpiring = isDateExpiringSoon(record.expirationDate, 30)

    val statusColor = when {
        isExpired -> if (isDark) Color(0xFFFCA5A5) else Color(0xFFB91C1C)
        isExpiring -> if (isDark) Color(0xFFFDBA74) else Color(0xFFC2410C)
        else -> if (isDark) Color(0xFF6EE7B7) else Color(0xFF047857)
    }

    val statusBg = when {
        isExpired -> if (isDark) Color(0xFF451A1A) else Color(0xFFFEF2F2)
        isExpiring -> if (isDark) Color(0xFF432005) else Color(0xFFFFF7ED)
        else -> if (isDark) Color(0xFF064E3B) else Color(0xFFECFDF5)
    }

    val statusText = when {
        isExpired -> "Capacitação Vencida"
        isExpiring -> "Capacitação Vencendo"
        else -> "Capacitação Válida"
    }

    val statusIcon = when {
        isExpired -> Icons.Default.Cancel
        isExpiring -> Icons.Default.Warning
        else -> Icons.Default.CheckCircle
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            containerColor = surfaceCol,
            shape = RoundedCornerShape(16.dp),
            title = {
                Text(
                    text = "Excluir Registro de Treinamento",
                    fontWeight = FontWeight.Bold,
                    color = textPrimaryColor,
                    fontSize = 16.sp
                )
            },
            text = {
                Text(
                    text = "Tem certeza que deseja excluir esta capacitação/presença? Esta ação não pode ser desfeita.",
                    color = textSecondaryColor,
                    fontSize = 14.sp
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showDeleteConfirm = false
                        onDelete()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFEF4444)),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text("Excluir", color = Color.White, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) {
                    Text("Cancelar", color = textSecondaryColor)
                }
            }
        )
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false
        )
    ) {
        val dialogWindow = (LocalView.current.parent as? androidx.compose.ui.window.DialogWindowProvider)?.window
        DisposableEffect(dialogWindow, isDark) {
            dialogWindow?.let { w ->
                w.statusBarColor = android.graphics.Color.TRANSPARENT
                w.navigationBarColor = android.graphics.Color.TRANSPARENT
                w.clearFlags(android.view.WindowManager.LayoutParams.FLAG_DIM_BEHIND)
                val controller = androidx.core.view.WindowCompat.getInsetsController(w, w.decorView)
                controller.isAppearanceLightStatusBars = !isDark
                controller.isAppearanceLightNavigationBars = !isDark
            }
            onDispose {}
        }

        Surface(
            modifier = Modifier.fillMaxSize(),
            color = bgCol
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                // Header perfect matching
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .background(bgCol)
                        .padding(horizontal = 16.dp, vertical = 16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (isDark) Color(0xFF334155) else Color(0xFFF1F5F9))
                            .clickable { onDismiss() },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Voltar",
                            tint = primaryColor,
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    Spacer(modifier = Modifier.width(12.dp))

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Detalhes do treinamento",
                            color = textPrimaryColor,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    // Three dots menu next to the X
                    Box {
                        IconButton(
                            onClick = { showOptionsMenu = true },
                            modifier = Modifier.size(32.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.MoreVert,
                                contentDescription = "Mais opções",
                                tint = primaryColor,
                                modifier = Modifier.size(22.dp)
                            )
                        }

                        DropdownMenu(
                            expanded = showOptionsMenu,
                            onDismissRequest = { showOptionsMenu = false },
                            shape = RoundedCornerShape(12.dp),
                            containerColor = if (isDark) Color(0xFF1E293B) else Color.White,
                            modifier = Modifier.border(
                                1.dp,
                                if (isDark) Color(0xFF475569) else Color(0xFFE2E8F0),
                                RoundedCornerShape(12.dp)
                            )
                        ) {
                            DropdownMenuItem(
                                text = { Text("Editar", fontSize = 13.sp, fontWeight = FontWeight.Medium) },
                                onClick = {
                                    showOptionsMenu = false
                                    onEdit()
                                },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Default.Edit,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                },
                                colors = MenuDefaults.itemColors(
                                    textColor = if (isDark) Color.White else Color(0xFF1E293B),
                                    leadingIconColor = primaryColor
                                )
                            )
                            HorizontalDivider(
                                color = if (isDark) Color(0xFF475569) else Color(0xFFE2E8F0),
                                thickness = 1.dp,
                                modifier = Modifier.padding(vertical = 4.dp)
                            )
                            DropdownMenuItem(
                                text = { Text("Excluir", fontSize = 13.sp, fontWeight = FontWeight.Bold) },
                                onClick = {
                                    showOptionsMenu = false
                                    showDeleteConfirm = true
                                },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Default.Delete,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                },
                                colors = MenuDefaults.itemColors(
                                    textColor = Color(0xFFEF4444),
                                    leadingIconColor = Color(0xFFEF4444)
                                )
                            )
                        }
                    }
                }

                HorizontalDivider(color = dividerCol, thickness = 1.dp)

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .verticalScroll(rememberScrollState())
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    // Course card section
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { if (training != null) onViewTraining(training) },
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = cardBgCol),
                        border = BorderStroke(1.dp, dividerCol)
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.School,
                                        contentDescription = null,
                                        tint = primaryColor,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Text(
                                        text = "CURSO / CAPACITAÇÃO", 
                                        fontSize = 11.sp, 
                                        fontWeight = FontWeight.Bold, 
                                        color = textSecondaryColor
                                    )
                                    
                                    val shortStatusText = when {
                                        isExpired -> "VENCIDO"
                                        isExpiring -> "VENCENDO"
                                        else -> "VÁLIDO"
                                    }
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(6.dp))
                                            .background(statusBg)
                                            .padding(horizontal = 6.dp, vertical = 2.dp)
                                    ) {
                                        Text(
                                            text = shortStatusText,
                                            color = statusColor,
                                            fontSize = 9.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                                
                                // Direct Training file launch icon
                                if (training != null) {
                                    IconButton(
                                        onClick = { onViewTraining(training) }
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.KeyboardArrowRight,
                                            contentDescription = "Acessar curso",
                                            tint = primaryColor,
                                            modifier = Modifier.size(24.dp)
                                        )
                                    }
                                }
                            }
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                text = training?.name ?: "Treinamento Desconhecido",
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                                color = textPrimaryColor
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Box(
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .background(primaryColor.copy(alpha = 0.15f))
                                        .padding(horizontal = 10.dp, vertical = 4.dp)
                                ) {
                                    Text(
                                        text = training?.nr ?: "NR Desconhecida",
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isDark) Color(0xFF2DD4BF) else primaryColor
                                    )
                                }
                                Box(
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .background(if (isDark) Color(0xFF334155) else Color(0xFFF1F5F9))
                                        .padding(horizontal = 10.dp, vertical = 4.dp)
                                ) {
                                    Text(
                                        text = "Validade: ${training?.validityMonths ?: 24} meses",
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = textSecondaryColor
                                    )
                                }
                            }
                        }
                    }

                    // Collaborator section with rearranged single-line properties
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { if (collaborator != null) onViewCollaborator(collaborator) },
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = cardBgCol),
                        border = BorderStroke(1.dp, dividerCol)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                modifier = Modifier.weight(1f),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(40.dp)
                                        .clip(CircleShape)
                                        .background(primaryColor.copy(alpha = 0.15f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Person,
                                        contentDescription = null,
                                        tint = primaryColor,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                                Column {
                                    Text(
                                        text = "COLABORADOR VINCULADO",
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = textSecondaryColor
                                    )
                                    Text(
                                        text = collaborator?.name ?: "Colaborador Desconhecido",
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = textPrimaryColor
                                    )
                                    Text(
                                        text = collaborator?.role ?: "Geral",
                                        fontSize = 12.sp,
                                        color = textSecondaryColor
                                    )
                                }
                            }
                            if (collaborator != null) {
                                Icon(
                                    imageVector = Icons.Default.KeyboardArrowRight,
                                    contentDescription = "Acessar ficha",
                                    tint = primaryColor,
                                    modifier = Modifier.size(24.dp)
                                )
                            }
                        }
                    }

                    // Dates and specifications cards
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(if (isDark) Color(0xFF334155).copy(alpha = 0.5f) else Color(0xFFF1F5F9))
                            .border(BorderStroke(1.dp, dividerCol), RoundedCornerShape(16.dp))
                            .padding(16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.CalendarToday,
                                    contentDescription = null,
                                    tint = textSecondaryColor,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text("Data Início", fontSize = 11.sp, color = textSecondaryColor, fontWeight = FontWeight.Medium)
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = formatDbToBrDate(record.startDate.ifEmpty { record.completionDate }), 
                                fontSize = 14.sp, 
                                fontWeight = FontWeight.Bold, 
                                color = textPrimaryColor
                            )
                        }

                        Column(horizontalAlignment = Alignment.End) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Event,
                                    contentDescription = null,
                                    tint = statusColor,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text("Vencimento", fontSize = 11.sp, color = statusColor, fontWeight = FontWeight.Bold)
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = formatDbToBrDate(record.expirationDate), 
                                fontSize = 14.sp, 
                                fontWeight = FontWeight.Bold, 
                                color = statusColor
                            )
                        }
                    }

                    // Details Specs
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        Card(
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp),
                            colors = CardDefaults.cardColors(containerColor = cardBgCol),
                            border = BorderStroke(1.dp, dividerCol)
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Text("Carga Horária", fontSize = 10.sp, color = textSecondaryColor, fontWeight = FontWeight.Medium)
                                Spacer(modifier = Modifier.height(4.dp))
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.HourglassEmpty,
                                        contentDescription = null,
                                        tint = primaryColor,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    val displayWorkload = if (record.workloadHours > 0) record.workloadHours else (training?.workloadHours ?: 8)
                                    Text("$displayWorkload horas", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = textPrimaryColor)
                                }
                            }
                        }

                        Card(
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp),
                            colors = CardDefaults.cardColors(containerColor = cardBgCol),
                            border = BorderStroke(1.dp, dividerCol)
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Text("Aproveitamento", fontSize = 10.sp, color = textSecondaryColor, fontWeight = FontWeight.Medium)
                                Spacer(modifier = Modifier.height(4.dp))
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Grade,
                                        contentDescription = null,
                                        tint = Color(0xFFD97706),
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Text(record.score.ifEmpty { "Aprovado" }, fontSize = 14.sp, fontWeight = FontWeight.Bold, color = textPrimaryColor)
                                }
                            }
                        }
                    }

                    val displayInstructor = record.instructor.ifEmpty { "Mário de Andrade (Técnico de Segurança)" }
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        colors = CardDefaults.cardColors(containerColor = cardBgCol),
                        border = BorderStroke(1.dp, dividerCol)
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Text("Instrutor Responsável", fontSize = 10.sp, color = textSecondaryColor, fontWeight = FontWeight.Medium)
                            Spacer(modifier = Modifier.height(6.dp))
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Badge,
                                    contentDescription = null,
                                    tint = primaryColor,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(displayInstructor, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = textPrimaryColor)
                            }
                        }
                    }

                    if (record.observations.isNotEmpty()) {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text("Notas / Observações", fontSize = 11.sp, color = textSecondaryColor, fontWeight = FontWeight.Bold)
                            Text(
                                text = record.observations,
                                fontSize = 13.sp,
                                color = textPrimaryColor,
                                lineHeight = 18.sp,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(if (isDark) Color(0xFF334155).copy(alpha = 0.3f) else Color(0xFFF1F5F9))
                                    .border(BorderStroke(1.dp, dividerCol), RoundedCornerShape(12.dp))
                                    .padding(14.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(24.dp))
                    Spacer(modifier = Modifier.navigationBarsPadding())
                }
            }
        }
    }
}

@Composable
fun TrainingDetailsDialog(
    training: Training,
    collaborators: List<Collaborator>,
    collaboratorTrainings: List<CollaboratorTraining>,
    onDismiss: () -> Unit,
    onViewCollaborator: (Collaborator) -> Unit
) {
    val isDark = com.example.ui.theme.LocalIsDarkTheme.current
    val surfaceCol = if (isDark) Color(0xFF1E293B) else Color.White
    val bgCol = if (isDark) Color(0xFF0F172A) else Color(0xFFF8FAFC)
    val cardBgCol = if (isDark) Color(0xFF1E293B) else Color.White
    val dividerCol = if (isDark) Color(0xFF475569) else Color(0xFFE2E8F0)
    val textPrimaryColor = if (isDark) Color.White else Color(0xFF0F172A)
    val textSecondaryColor = if (isDark) Color(0xFF94A3B8) else Color(0xFF475569)
    val primaryColor = if (isDark) Color(0xFF2DD4BF) else Color(0xFF129E91)

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false
        )
    ) {
        val dialogWindow = (LocalView.current.parent as? androidx.compose.ui.window.DialogWindowProvider)?.window
        DisposableEffect(dialogWindow, isDark) {
            dialogWindow?.let { w ->
                w.statusBarColor = android.graphics.Color.TRANSPARENT
                w.navigationBarColor = android.graphics.Color.TRANSPARENT
                w.clearFlags(android.view.WindowManager.LayoutParams.FLAG_DIM_BEHIND)
                val controller = androidx.core.view.WindowCompat.getInsetsController(w, w.decorView)
                controller.isAppearanceLightStatusBars = !isDark
                controller.isAppearanceLightNavigationBars = !isDark
            }
            onDispose {}
        }

        Surface(
            modifier = Modifier.fillMaxSize(),
            color = bgCol
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                // Top bar standard alignment
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .background(bgCol)
                        .padding(horizontal = 16.dp, vertical = 16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (isDark) Color(0xFF334155) else Color(0xFFF1F5F9))
                            .clickable { onDismiss() },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Voltar",
                            tint = primaryColor,
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    Spacer(modifier = Modifier.width(12.dp))

                    Text(
                        text = "Lista de Colaboradores Vinculados",
                        color = textPrimaryColor,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.weight(1f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )

                    IconButton(onClick = onDismiss, modifier = Modifier.size(32.dp)) {
                        Icon(Icons.Default.Close, contentDescription = "Fechar", tint = primaryColor, modifier = Modifier.size(22.dp))
                    }
                }
                
                HorizontalDivider(color = dividerCol, thickness = 1.dp)

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .verticalScroll(rememberScrollState())
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    // Training overview header
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = cardBgCol),
                        border = BorderStroke(1.dp, dividerCol)
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text(
                                text = training.name,
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Bold,
                                color = textPrimaryColor
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Box(
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .background(primaryColor.copy(alpha = 0.15f))
                                        .padding(horizontal = 10.dp, vertical = 4.dp)
                                ) {
                                    Text(
                                        text = training.nr,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isDark) Color(0xFF2DD4BF) else primaryColor
                                    )
                                }
                                Box(
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .background(if (isDark) Color(0xFF334155) else Color(0xFFF1F5F9))
                                        .padding(horizontal = 10.dp, vertical = 4.dp)
                                ) {
                                    Text(
                                        text = "Validade: ${training.validityMonths} meses",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = textSecondaryColor
                                    )
                                }
                                Box(
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .background(if (training.isActive) (if (isDark) Color(0xFF064E3B) else Color(0xFFECFDF5)) else (if (isDark) Color(0xFF451A1A) else Color(0xFFFEF2F2)))
                                        .padding(horizontal = 10.dp, vertical = 4.dp)
                                ) {
                                    Text(
                                        text = if (training.isActive) "Ativo" else "Inativo",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (training.isActive) (if (isDark) Color(0xFF6EE7B7) else Color(0xFF047857)) else (if (isDark) Color(0xFFFCA5A5) else Color(0xFFB91C1C))
                                    )
                                }
                            }
                        }
                    }

                    Text(
                        text = "Colaboradores Vinculados",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = textPrimaryColor
                    )

                    val activeLinks = collaboratorTrainings.filter { it.trainingId == training.trainingId }

                    if (activeLinks.isEmpty()) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 32.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "Nenhum colaborador vinculado a este treinamento ainda.",
                                fontSize = 12.sp,
                                color = textSecondaryColor,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            activeLinks.forEach { record ->
                                val collab = collaborators.find { it.collaboratorId == record.collaboratorId }
                                if (collab != null) {
                                    val isExpired = isDateExpired(record.expirationDate)
                                    Card(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable { onViewCollaborator(collab) },
                                        shape = RoundedCornerShape(16.dp),
                                        colors = CardDefaults.cardColors(containerColor = cardBgCol),
                                        border = BorderStroke(1.dp, dividerCol)
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(16.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = collab.name,
                                                    fontSize = 14.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = textPrimaryColor
                                                )
                                                Text(
                                                    text = collab.role,
                                                    fontSize = 12.sp,
                                                    color = textSecondaryColor
                                                )
                                                Text(
                                                    text = "Validade: ${formatDbToBrDate(record.expirationDate)}",
                                                    fontSize = 11.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = if (isExpired) (if (isDark) Color(0xFFFCA5A5) else Color(0xFFB91C1C)) else (if (isDark) Color(0xFF6EE7B7) else Color(0xFF047857))
                                                )
                                            }
                                            Icon(
                                                imageVector = Icons.Default.KeyboardArrowRight,
                                                contentDescription = "Ficha do Colaborador",
                                                tint = primaryColor,
                                                modifier = Modifier.size(24.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(24.dp))
                    Spacer(modifier = Modifier.navigationBarsPadding())
                }
            }
        }
    }
}
