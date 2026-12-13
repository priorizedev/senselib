package com.example.ui.screens

import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.HelpOutline
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.border
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.Collaborator
import com.example.data.Company
import com.example.data.Occurrence
import com.example.data.Training
import com.example.data.CollaboratorTraining
import com.example.data.Sector
import com.example.data.Role
import com.example.data.SstNorm
import androidx.compose.foundation.horizontalScroll
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import com.example.ui.theme.*
import com.example.ui.viewmodel.SstViewModel
import com.example.data.supabase.SyncStatus
import com.example.util.PdfReportExporter
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

// Navigation tabs
enum class SstTab {
    DASHBOARD,
    COLLABORATORS,
    OCCURRENCES,
    TRAININGS,
    COMPANIES,
    PROFILE,
    AUXILIARY,
    EPI,
    ASO,
    INSPECTIONS,
    TIMELINE,
    ACTION_PLANS,
    ACTION_CENTER,
    ANALYTICS,
    INSTRUCTORS
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainSstApp(viewModel: SstViewModel) {
    val context = LocalContext.current
    val isDarkThemeState = LocalIsDarkTheme.current
    val isDark = isDarkThemeState
    val companies by viewModel.companies.collectAsStateWithLifecycle()
    val selectedCompanyId by viewModel.selectedCompanyId.collectAsStateWithLifecycle()
    val selectedCompany by viewModel.selectedCompany.collectAsStateWithLifecycle()
    val collaborators by viewModel.collaborators.collectAsStateWithLifecycle()
    val occurrences by viewModel.occurrences.collectAsStateWithLifecycle()
    val trainings by viewModel.trainings.collectAsStateWithLifecycle()
    val collaboratorTrainings by viewModel.collaboratorTrainings.collectAsStateWithLifecycle()
    val sectors by viewModel.sectors.collectAsStateWithLifecycle()
    val roles by viewModel.roles.collectAsStateWithLifecycle()
    val norms by viewModel.norms.collectAsStateWithLifecycle()
    val inspections by viewModel.inspections.collectAsStateWithLifecycle()
    val asos by viewModel.asos.collectAsStateWithLifecycle()
    val epiDeliveries by viewModel.epiDeliveries.collectAsStateWithLifecycle()
    val epis by viewModel.epis.collectAsStateWithLifecycle()
    val actionPlans by viewModel.actionPlans.collectAsStateWithLifecycle()
    val instructors by viewModel.instructors.collectAsStateWithLifecycle()
    val session by viewModel.session.collectAsStateWithLifecycle()
    val syncStatus by viewModel.syncStatus.collectAsStateWithLifecycle()
    val syncLogs by viewModel.syncLogs.collectAsStateWithLifecycle()

    var showSyncResultDialog by remember { mutableStateOf(false) }
    var syncResultMessage by remember { mutableStateOf("") }
    var syncResultIsError by remember { mutableStateOf(false) }

    // Sync status updates silently in the background and is saved to logs in Profile Screen.
    // No full-screen popup dialogs are shown to the user on success or error.

    var showSqlScriptDialog by remember { mutableStateOf(false) }

    if (!session.isLoggedIn) {
        AuthScreen(
            authPreferences = viewModel.authPreferences,
            authManager = viewModel.authManager,
            onAuthSuccess = {
                viewModel.syncCompaniesOnly("Login efetuado")
                viewModel.triggerSupabaseSync("Login efetuado")
            }
        )
        return
    }

    var activeTab by remember { mutableStateOf(SstTab.COMPANIES) }

    // Dialog state controllers
    var showAddCompanyDialog by remember { mutableStateOf(false) }
    var companyToEdit by remember { mutableStateOf<Company?>(null) }
    
    var showAddCollaboratorDialog by remember { mutableStateOf(false) }
    var collaboratorToEdit by remember { mutableStateOf<Collaborator?>(null) }
    var collaboratorDetailsToShow by remember { mutableStateOf<Collaborator?>(null) }
    var collaboratorForTimeline by remember { mutableStateOf<Collaborator?>(null) }

    var showAddOccurrenceDialog by remember { mutableStateOf(false) }
    var occurrenceToEdit by remember { mutableStateOf<Occurrence?>(null) }
    var occurrenceDetailsToShow by remember { mutableStateOf<Occurrence?>(null) }

    // Automatically navigate on selection
    LaunchedEffect(selectedCompanyId) {
        if (selectedCompanyId != null) {
            activeTab = SstTab.DASHBOARD
        } else {
            activeTab = SstTab.COMPANIES
        }
    }

    // Se tiver somente 1 empresa cadastrada, sempre abrir o painel da empresa direto ao abrir o app.
    LaunchedEffect(companies) {
        if (companies.size == 1 && selectedCompanyId == null) {
            viewModel.selectCompany(companies.first().companyId)
            activeTab = SstTab.DASHBOARD
        }
    }

    var showSuccessNotification by remember { mutableStateOf(false) }
    var notificationMessage by remember { mutableStateOf("") }

    val systemInDark = androidx.compose.foundation.isSystemInDarkTheme()
    var isDarkTheme by remember { mutableStateOf(systemInDark) }
    var showProfilePage by remember { mutableStateOf(false) }
    var initialAuxiliarySubTab by remember { mutableStateOf(0) }
    var trainingsFormActive by remember { mutableStateOf(false) }
    var isInspectionFormActive by remember { mutableStateOf(false) }
    var selectedActionPlanIdFromCenter by remember { mutableStateOf<Long?>(null) }
    var createPlanFromInspectionTrigger by remember { mutableStateOf(false) }
    var pendingPlanTitleFromInspection by remember { mutableStateOf<String?>(null) }
    var pendingPlanActionFromInspection by remember { mutableStateOf<String?>(null) }
    var pendingPlanOriginFromInspection by remember { mutableStateOf<String?>(null) }

    val isFormActive = showProfilePage || trainingsFormActive || occurrenceDetailsToShow != null || (activeTab == SstTab.COLLABORATORS && (showAddCollaboratorDialog || collaboratorToEdit != null || collaboratorDetailsToShow != null))

    LaunchedEffect(showSuccessNotification) {
        if (showSuccessNotification) {
            kotlinx.coroutines.delay(3000)
            showSuccessNotification = false
        }
    }

    MyApplicationTheme(darkTheme = isDarkTheme) {
        val isDark = isDarkTheme
        val topBarBg = if (isDark) Color(0xFF1E293B) else Color(0xFFFFFFFF)
        val topBarText = if (isDark) Color(0xFFF1F5F9) else Color(0xFF1E293B)
        val topBarSubtext = if (isDark) Color(0xFF94A3B8) else Color(0xFF64748B)
        val circularBg = if (isDark) Color(0xFF334155) else Color(0xFFF1F5F9)
        val circularIconTint = if (isDark) Color(0xFF2DD4BF) else Color(0xFF49454F)
        val dividerColor = if (isDark) Color(0xFF475569) else Color(0xFFE2E8F0)
        val navBarContainerColor = if (isDark) Color(0xFF0F172A) else Color(0xFFFFFFFF)
        val navBarBorderColor = if (isDark) Color(0xFF475569) else Color(0xFFE2E8F0)
        val navBarItemSelectedIconColor = if (isDark) Color(0xFF2DD4BF) else Color(0xFF129E91)
        val navBarItemUnselectedIconColor = if (isDark) Color(0xFF94A3B8) else Color(0xFF49454F)
        val navBarItemSelectedTextColor = if (isDark) Color(0xFF2DD4BF) else Color(0xFF129E91)
        val navBarItemUnselectedTextColor = if (isDark) Color(0xFF94A3B8) else Color(0xFF49454F)
        val navBarIndicatorColor = if (isDark) Color(0xFF334155) else Color(0xFFE5F4F1)

        Box(modifier = Modifier.fillMaxSize()) {
            Scaffold(
                contentWindowInsets = WindowInsets(0.dp),
                topBar = {
            if (showProfilePage || activeTab == SstTab.COLLABORATORS || activeTab == SstTab.OCCURRENCES || activeTab == SstTab.TRAININGS || activeTab == SstTab.INSTRUCTORS || showAddCompanyDialog || companyToEdit != null || activeTab == SstTab.AUXILIARY || activeTab == SstTab.EPI || activeTab == SstTab.ASO || activeTab == SstTab.INSPECTIONS || activeTab == SstTab.TIMELINE || activeTab == SstTab.ACTION_PLANS || activeTab == SstTab.ACTION_CENTER || activeTab == SstTab.ANALYTICS) {
                // Do not render scaffold top bar on profile, auxiliary, collaborators, occurrences, or company form screen
            } else {
                Surface(
                    color = topBarBg,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column {
                        Column(
                            modifier = Modifier
                                .statusBarsPadding()
                                .padding(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 12.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Column(
                                        verticalArrangement = Arrangement.spacedBy((-3).dp)
                                    ) {
                                        Text(
                                            text = "Sense Pro",
                                            fontSize = 17.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = topBarText
                                        )
                                        Text(
                                            text = "Sistema de Gestão Integrada",
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Medium,
                                            color = topBarSubtext
                                        )
                                    }
                                }
                                
                                Box(
                                    modifier = Modifier
                                        .size(38.dp)
                                        .clip(CircleShape)
                                        .background(circularBg, CircleShape)
                                        .clickable { showProfilePage = true },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        Icons.Default.AccountCircle,
                                        contentDescription = "User Account",
                                        tint = circularIconTint,
                                        modifier = Modifier.size(26.dp)
                                    )
                                }
                            }
                            
                            if (selectedCompany != null && activeTab != SstTab.COMPANIES) {
                                Spacer(modifier = Modifier.height(10.dp))
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(circularBg, RoundedCornerShape(12.dp))
                                        .clickable { activeTab = SstTab.COMPANIES }
                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Icon(
                                            Icons.Default.Business,
                                            contentDescription = "Empresa Selecionada",
                                            tint = if (isDark) Color(0xFF38BDF8) else Color(0xFF6750A4),
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Text(
                                            text = selectedCompany?.name ?: "",
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = topBarText
                                        )
                                    }
                                    Icon(
                                        Icons.Default.ExpandMore,
                                        contentDescription = "Expandir",
                                        tint = circularIconTint,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                        }
                        HorizontalDivider(color = dividerColor, thickness = 1.dp)
                    }
                }
            }
        },
        bottomBar = {
            if (selectedCompanyId != null && !isFormActive && !isInspectionFormActive && !showAddCompanyDialog && companyToEdit == null && activeTab != SstTab.COMPANIES && activeTab != SstTab.ACTION_PLANS && activeTab != SstTab.ACTION_CENTER && activeTab != SstTab.ANALYTICS) {
                NavigationBar(
                    containerColor = navBarContainerColor,
                    tonalElevation = 0.dp,
                    windowInsets = NavigationBarDefaults.windowInsets,
                    modifier = Modifier
                        .border(BorderStroke(width = 1.dp, color = navBarBorderColor))
                ) {
                    NavigationBarItem(
                        selected = activeTab == SstTab.DASHBOARD && !showProfilePage,
                        onClick = {
                            activeTab = SstTab.DASHBOARD
                            showProfilePage = false
                        },
                        label = { Text("Início", fontSize = 11.sp, fontWeight = FontWeight.Bold) },
                        icon = { Icon(Icons.Default.Home, contentDescription = "Dashboard") },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = navBarItemSelectedIconColor,
                            unselectedIconColor = navBarItemUnselectedIconColor,
                            selectedTextColor = navBarItemSelectedTextColor,
                            unselectedTextColor = navBarItemUnselectedTextColor,
                            indicatorColor = navBarIndicatorColor
                        )
                    )
                    NavigationBarItem(
                        selected = activeTab == SstTab.COLLABORATORS && !showProfilePage,
                        onClick = {
                            activeTab = SstTab.COLLABORATORS
                            showProfilePage = false
                        },
                        label = { Text("Colaboradores", fontSize = 11.sp, fontWeight = FontWeight.Bold) },
                        icon = { Icon(Icons.Default.People, contentDescription = "Colaboradores") },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = navBarItemSelectedIconColor,
                            unselectedIconColor = navBarItemUnselectedIconColor,
                            selectedTextColor = navBarItemSelectedTextColor,
                            unselectedTextColor = navBarItemUnselectedTextColor,
                            indicatorColor = navBarIndicatorColor
                        )
                    )
                    NavigationBarItem(
                        selected = activeTab == SstTab.PROFILE || showProfilePage,
                        onClick = {
                            activeTab = SstTab.PROFILE
                            showProfilePage = true
                        },
                        label = { Text("Perfil", fontSize = 11.sp, fontWeight = FontWeight.Bold) },
                        icon = { Icon(Icons.Default.Person, contentDescription = "Perfil") },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = navBarItemSelectedIconColor,
                            unselectedIconColor = navBarItemUnselectedIconColor,
                            selectedTextColor = navBarItemSelectedTextColor,
                            unselectedTextColor = navBarItemUnselectedTextColor,
                            indicatorColor = navBarIndicatorColor
                        )
                    )
                }
            }
        }
    ) { innerPadding ->
        Surface(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            color = MaterialTheme.colorScheme.background
        ) {
            when {
                occurrenceDetailsToShow != null -> {
                    val selectedOcc = occurrenceDetailsToShow!!
                    val victim = collaborators.find { it.collaboratorId == selectedOcc.collaboratorId }
                    OccurrenceDetailsPage(
                        occurrence = selectedOcc,
                        collaboratorName = victim?.name ?: "Membro Externo/Desconhecido",
                        onDismiss = { occurrenceDetailsToShow = null },
                        onEditClick = {
                            occurrenceToEdit = it
                            occurrenceDetailsToShow = null
                        },
                        onDeleteClick = {
                            viewModel.deleteOccurrence(it.occurrenceId)
                            occurrenceDetailsToShow = null
                        },
                        onExportPdf = {
                            selectedCompany?.let { comp ->
                                PdfReportExporter.initYCoord(320f)
                                PdfReportExporter.exportOccurrenceReport(
                                    context = context,
                                    company = comp,
                                    collaborator = victim ?: Collaborator(collaboratorId = "0", companyId = selectedCompanyId ?: "", name = "Membro Externo/Desconhecido", role = "Externo", cpf = "", phone = "", admissionDate = "", status = "Ativo", gender = "Masculino", birthDate = "", registration = "", sector = "Geral"),
                                    occurrence = selectedOcc
                                )
                            }
                        }
                    )
                }

                showAddCompanyDialog || companyToEdit != null -> {
                    CompanyFormPage(
                        company = companyToEdit,
                        onDismiss = {
                            showAddCompanyDialog = false
                            companyToEdit = null
                        },
                        onSave = { name, cnpj, address, sector, contact, corporateReason, cnaePrimary, cnaeSecondary, riskLevel, contractStatus ->
                            if (companyToEdit != null) {
                                val updated = companyToEdit!!.copy(
                                    companyId = companyToEdit!!.companyId,
                                    name = name,
                                    cnpj = cnpj,
                                    address = address,
                                    sector = sector,
                                    contact = contact,
                                    corporateReason = corporateReason,
                                    cnaePrimary = cnaePrimary,
                                    cnaeSecondary = cnaeSecondary,
                                    riskLevel = riskLevel,
                                    contractStatus = contractStatus
                                )
                                viewModel.updateCompany(updated)
                            } else {
                                viewModel.insertCompany(
                                    name = name,
                                    cnpj = cnpj,
                                    address = address,
                                    sector = sector,
                                    contact = contact,
                                    corporateReason = corporateReason,
                                    cnaePrimary = cnaePrimary,
                                    cnaeSecondary = cnaeSecondary,
                                    riskLevel = riskLevel,
                                    contractStatus = contractStatus
                                )
                            }
                            showAddCompanyDialog = false
                            companyToEdit = null
                        }
                    )
                }

                activeTab == SstTab.AUXILIARY -> {
                    AuxiliaryRegistriesPage(
                        viewModel = viewModel,
                        initialTab = initialAuxiliarySubTab,
                        onBack = {
                            activeTab = SstTab.DASHBOARD
                        },
                        onEditCompany = {
                            val currComp = companies.find { it.companyId == selectedCompanyId } ?: companies.firstOrNull()
                            if (currComp != null) {
                                companyToEdit = currComp
                            }
                        }
                    )
                }

                showProfilePage || activeTab == SstTab.PROFILE -> {
                    ProfileScreen(
                        userName = session.userName.ifBlank { "Usuário Priorize" },
                        userEmail = session.userEmail.ifBlank { "usuario@priorizesst.com" },
                        isOfflineMode = session.isOfflineMode,
                        isDarkTheme = isDarkTheme,
                        syncStatus = syncStatus,
                        syncLogs = syncLogs,
                        onDarkThemeToggle = { isDarkTheme = it },
                        onShowSqlScript = { showSqlScriptDialog = true },
                        onSyncSupabase = {
                            viewModel.triggerSupabaseSync()
                        },
                        onDismiss = {
                            showProfilePage = false
                            if (activeTab == SstTab.PROFILE) activeTab = SstTab.DASHBOARD
                            viewModel.triggerSyncForHomeReturn()
                        },
                        onLogout = {
                            showProfilePage = false
                            if (activeTab == SstTab.PROFILE) activeTab = SstTab.DASHBOARD
                            viewModel.logout()
                        }
                    )
                }
                
                // If company id is null or activeTab forced to select company
                selectedCompanyId == null || activeTab == SstTab.COMPANIES -> {
                    CompaniesScreen(
                        companies = companies,
                        selectedId = selectedCompanyId,
                        isSyncing = syncStatus is com.example.data.supabase.SyncStatus.Syncing,
                        onSelect = {
                            viewModel.selectCompany(it)
                            activeTab = SstTab.DASHBOARD
                        },
                        onAddClick = { showAddCompanyDialog = true },
                        onEditClick = { companyToEdit = it },
                        onDeleteClick = { viewModel.deleteCompany(it.companyId) },
                        onFavoriteToggle = { viewModel.toggleCompanyFavorite(it) }
                    )
                }
                
                activeTab == SstTab.DASHBOARD -> {
                    LegacyDashboardScreen(
                        company = selectedCompany ?: Company(name = "Empresa Selecionada", cnpj = "", address = "", sector = ""),
                        collaboratorsCount = collaborators.size,
                        occurrencesCount = occurrences.size,
                        activeOccurrencesCount = occurrences.count { it.status == "Em análise" },
                        daysOffCount = occurrences.sumOf { it.daysOff },
                        onQuickAction = { tab ->
                            activeTab = tab
                        },
                        onReportClick = {
                            activeTab = SstTab.COLLABORATORS
                            Toast.makeText(context, "Selecione o funcionário para exportar o relatório", Toast.LENGTH_LONG).show()
                        },
                        onProfileClick = {
                            showProfilePage = true
                        }
                    )
                }

                activeTab == SstTab.ANALYTICS -> {
                    DashboardScreen(
                        company = selectedCompany ?: Company(name = "Empresa Selecionada", cnpj = "", address = "", sector = ""),
                        collaborators = collaborators,
                        occurrences = occurrences,
                        trainings = trainings,
                        collaboratorTrainings = collaboratorTrainings,
                        asos = asos,
                        epis = epis,
                        epiDeliveries = epiDeliveries,
                        inspections = inspections,
                        actionPlans = actionPlans,
                        sectors = sectors,
                        onQuickAction = { tab ->
                            activeTab = tab
                        },
                        onReportClick = {
                            activeTab = SstTab.COLLABORATORS
                            Toast.makeText(context, "Selecione o funcionário para exportar o relatório", Toast.LENGTH_LONG).show()
                        },
                        onProfileClick = {
                            showProfilePage = true
                        },
                        onBackClick = {
                            activeTab = SstTab.DASHBOARD
                        }
                    )
                }
                
                activeTab == SstTab.COLLABORATORS -> {
                    if (showAddCollaboratorDialog || collaboratorToEdit != null) {
                        CollaboratorFormPage(
                            collaborator = collaboratorToEdit,
                            allCollaborators = collaborators,
                            sectors = sectors,
                            roles = roles,
                            onAddNewSector = { viewModel.insertSector(it) },
                            onAddNewRole = { viewModel.insertRole(it) },
                            onNavigateToAuxiliary = { subTab ->
                                initialAuxiliarySubTab = subTab
                                activeTab = SstTab.AUXILIARY
                                showAddCollaboratorDialog = false
                                collaboratorToEdit = null
                            },
                            onDismiss = {
                                showAddCollaboratorDialog = false
                                collaboratorToEdit = null
                            },
                            onSave = { name, role, cpf, phone, admissionDate, status, gender, birthDate, registration, sector ->
                                if (collaboratorToEdit != null) {
                                    val updated = collaboratorToEdit!!.copy(
                                        collaboratorId = collaboratorToEdit!!.collaboratorId,
                                        name = name,
                                        role = role,
                                        cpf = cpf,
                                        phone = phone,
                                        admissionDate = admissionDate,
                                        status = status,
                                        gender = gender,
                                        birthDate = birthDate,
                                        registration = registration,
                                        sector = sector
                                    )
                                    viewModel.updateCollaborator(updated)
                                    notificationMessage = "Colaborador atualizado com sucesso!"
                                } else {
                                    viewModel.insertCollaborator(
                                        name = name,
                                        role = role,
                                        cpf = cpf,
                                        phone = phone,
                                        admissionDate = admissionDate,
                                        status = status,
                                        gender = gender,
                                        birthDate = birthDate,
                                        registration = registration,
                                        sector = sector
                                    )
                                    notificationMessage = "Colaborador cadastrado com sucesso!"
                                }
                                showSuccessNotification = true
                                showAddCollaboratorDialog = false
                                collaboratorToEdit = null
                            }
                        )
                    } else if (collaboratorDetailsToShow != null) {
                        val selectedCollab = collaboratorDetailsToShow!!
                        val collabOccurrences = occurrences.filter { it.collaboratorId == selectedCollab.collaboratorId }
                        CollaboratorDetailsPage(
                            collaborator = selectedCollab,
                            occurrences = collabOccurrences,
                            trainings = trainings,
                            collaboratorTrainings = collaboratorTrainings,
                            onDismiss = { collaboratorDetailsToShow = null },
                            onExportPdf = {
                                selectedCompany?.let { comp ->
                                    PdfReportExporter.initYCoord(320f)
                                    PdfReportExporter.exportCollaboratorReport(
                                        context = context,
                                        company = comp,
                                        collaborator = selectedCollab,
                                        occurrences = collabOccurrences
                                    )
                                }
                            },
                            onEditClick = {
                                collaboratorToEdit = it
                                collaboratorDetailsToShow = null
                            },
                            onDeleteClick = {
                                viewModel.deleteCollaborator(it.collaboratorId)
                                collaboratorDetailsToShow = null
                            },
                            onOccurrenceClick = { occ ->
                                occurrenceDetailsToShow = occ
                            },
                            onOpenTimeline = { collab ->
                                collaboratorForTimeline = collab
                                collaboratorDetailsToShow = null
                                activeTab = SstTab.TIMELINE
                            }
                        )
                    } else {
                        CollaboratorsScreen(
                            collaborators = collaborators,
                            syncStatus = syncStatus,
                            onAddClick = { showAddCollaboratorDialog = true },
                            onEditClick = { collaboratorToEdit = it },
                            onDeleteClick = { viewModel.deleteCollaborator(it.collaboratorId) },
                            onDetailsClick = { collaboratorDetailsToShow = it },
                            onBackClick = { activeTab = SstTab.DASHBOARD }
                        )
                    }
                }
                
                activeTab == SstTab.OCCURRENCES -> {
                    if (showAddOccurrenceDialog || occurrenceToEdit != null) {
                        OccurrenceFormPage(
                            occurrence = occurrenceToEdit,
                            collaborators = collaborators,
                            onDismiss = {
                                showAddOccurrenceDialog = false
                                occurrenceToEdit = null
                            },
                            onSave = { collabId, type, desc, date, time, local, severity, medical, daysOff, action, status ->
                                if (occurrenceToEdit != null) {
                                    val updated = occurrenceToEdit!!.copy(
                                        occurrenceId = occurrenceToEdit!!.occurrenceId,
                                        collaboratorId = collabId,
                                        type = type,
                                        description = desc,
                                        date = date,
                                        time = time,
                                        local = local,
                                        severity = severity,
                                        medicalAttention = medical,
                                        daysOff = daysOff,
                                        actionTaken = action,
                                        status = status
                                    )
                                    viewModel.updateOccurrence(updated)
                                } else {
                                    viewModel.insertOccurrence(
                                        collabId, type, desc, date, time, local, severity, medical, daysOff, action, status
                                    )
                                }
                                showAddOccurrenceDialog = false
                                occurrenceToEdit = null
                            }
                        )
                    } else {
                        OccurrencesScreen(
                            occurrences = occurrences,
                            collaborators = collaborators,
                            onAddClick = {
                                if (collaborators.isEmpty()) {
                                    Toast.makeText(context, "Cadastre primeiro um colaborador antes de abrir uma ocorrência!", Toast.LENGTH_LONG).show()
                                } else {
                                    showAddOccurrenceDialog = true
                                }
                            },
                            onEditClick = { occurrenceToEdit = it },
                            onDeleteClick = { viewModel.deleteOccurrence(it.occurrenceId) },
                            onDetailsClick = { occurrenceDetailsToShow = it },
                            getCollabName = { id -> collaborators.find { it.collaboratorId == id }?.name ?: "Desconhecido" },
                            onBackClick = { activeTab = SstTab.DASHBOARD }
                        )
                    }
                }

                activeTab == SstTab.TRAININGS -> {
                    TrainingsScreen(
                        collaborators = collaborators,
                        trainings = trainings,
                        collaboratorTrainings = collaboratorTrainings,
                        instructors = instructors,
                        norms = norms,
                        onAddTraining = { name, nr, validityMonths, workloadHours, isActive ->
                            viewModel.insertTraining(name, nr, validityMonths, workloadHours, isActive)
                        },
                        onUpdateTraining = { updated ->
                            viewModel.updateTraining(updated)
                        },
                        onDeleteTraining = { id ->
                            viewModel.deleteTraining(id)
                        },
                        onAddCollaboratorTraining = { cid, tid, comp, exp, inst, hrs, scr, obs, start ->
                            viewModel.insertCollaboratorTraining(cid, tid, comp, exp, inst, hrs, scr, obs, start)
                        },
                        onUpdateCollaboratorTraining = { updated ->
                            viewModel.updateCollaboratorTraining(updated)
                        },
                        onDeleteCollaboratorTraining = { id ->
                            viewModel.deleteCollaboratorTraining(id)
                        },
                        onAddInstructor = { name, doc, reg, qual, phone, email, sig, active ->
                            viewModel.insertInstructor(name, doc, reg, qual, phone, email, sig, active)
                        },
                        onUpdateInstructor = { updated ->
                            viewModel.updateInstructor(updated)
                        },
                        onDeleteInstructor = { id ->
                            viewModel.deleteInstructor(id)
                        },
                        onNavigateToAuxiliary = { subTab ->
                            initialAuxiliarySubTab = subTab
                            activeTab = SstTab.AUXILIARY
                        },
                        onFormVisibilityChanged = { trainingsFormActive = it },
                        onBackClick = { activeTab = SstTab.DASHBOARD },
                        onViewCollaborator = { collab ->
                            collaboratorDetailsToShow = collab
                            activeTab = SstTab.COLLABORATORS
                        }
                    )
                }

                activeTab == SstTab.INSTRUCTORS -> {
                    InstructorsScreen(
                        instructors = instructors,
                        onAddInstructor = { name, doc, reg, qual, phone, email, sig, active ->
                            viewModel.insertInstructor(name, doc, reg, qual, phone, email, sig, active)
                        },
                        onUpdateInstructor = { inst ->
                            viewModel.updateInstructor(inst)
                        },
                        onDeleteInstructor = { id ->
                            viewModel.deleteInstructor(id)
                        },
                        onBackClick = { activeTab = SstTab.DASHBOARD }
                    )
                }

                activeTab == SstTab.EPI -> {
                    EpiManagementScreen(
                        viewModel = viewModel,
                        company = selectedCompany ?: Company(name = "Empresa Selecionada", cnpj = "", address = "", sector = ""),
                        onBackClick = { activeTab = SstTab.DASHBOARD }
                    )
                }

                activeTab == SstTab.ASO -> {
                    AsoManagementScreen(
                        viewModel = viewModel,
                        company = selectedCompany ?: Company(name = "Empresa Selecionada", cnpj = "", address = "", sector = ""),
                        onBackClick = { activeTab = SstTab.DASHBOARD }
                    )
                }

                activeTab == SstTab.INSPECTIONS -> {
                    InspectionsScreen(
                        inspections = inspections,
                        company = selectedCompany,
                        brandPrimary = if (isDark) Color(0xFF2DD4BF) else Color(0xFF129E91),
                        cardBg = if (isDark) Color(0xFF1E293B) else Color.White,
                        textPrimary = if (isDark) Color.White else Color(0xFF1E293B),
                        textSecondary = if (isDark) Color(0xFF94A3B8) else Color(0xFF64748B),
                        borderCol = if (isDark) Color(0xFF334155) else Color(0xFFE2E8F0),
                        isDark = isDark,
                        onFormVisibilityChanged = { isInspectionFormActive = it },
                        onBack = { activeTab = SstTab.DASHBOARD },
                        onAddInspection = { title, inspector, sector, date, type, status, result, findings, actionPlan ->
                            viewModel.insertInspection(
                                title = title,
                                inspectorName = inspector,
                                sector = sector,
                                date = date,
                                type = type,
                                status = status,
                                result = result,
                                findings = findings,
                                actionPlan = actionPlan
                            )
                        },
                        onUpdateInspection = { viewModel.updateInspection(it) },
                        onDeleteInspection = { viewModel.deleteInspection(it) },
                        onCreateActionPlan = { title, action, origin ->
                            pendingPlanTitleFromInspection = title
                            pendingPlanActionFromInspection = action
                            pendingPlanOriginFromInspection = origin
                            createPlanFromInspectionTrigger = true
                            activeTab = SstTab.ACTION_PLANS
                        }
                    )
                }

                activeTab == SstTab.ACTION_PLANS -> {
                    ActionPlanScreen(
                        company = selectedCompany ?: Company(name = "Empresa Selecionada", cnpj = "", address = "", sector = ""),
                        actionPlans = actionPlans,
                        collaborators = collaborators,
                        sectors = sectors,
                        viewModel = viewModel,
                        initialSelectedPlanId = selectedActionPlanIdFromCenter,
                        initialCreateNewPlan = createPlanFromInspectionTrigger,
                        initialNewPlanTitle = pendingPlanTitleFromInspection,
                        initialNewPlanAction = pendingPlanActionFromInspection,
                        initialNewPlanOrigin = pendingPlanOriginFromInspection,
                        onBackClick = {
                            selectedActionPlanIdFromCenter = null
                            createPlanFromInspectionTrigger = false
                            pendingPlanTitleFromInspection = null
                            pendingPlanActionFromInspection = null
                            pendingPlanOriginFromInspection = null
                            activeTab = SstTab.DASHBOARD
                        }
                    )
                }

                activeTab == SstTab.ACTION_CENTER -> {
                    ActionCenterScreen(
                        company = selectedCompany ?: Company(name = "Empresa Selecionada", cnpj = "", address = "", sector = ""),
                        actionPlans = actionPlans,
                        asos = asos,
                        epiDeliveries = epiDeliveries,
                        epis = epis,
                        collaboratorTrainings = collaboratorTrainings,
                        trainings = trainings,
                        inspections = inspections,
                        occurrences = occurrences,
                        collaborators = collaborators,
                        onNavigateToModule = { targetTab, itemId ->
                            if (targetTab == SstTab.ACTION_PLANS && itemId != null && itemId.startsWith("plan_")) {
                                selectedActionPlanIdFromCenter = itemId.removePrefix("plan_").toLongOrNull()
                            } else {
                                selectedActionPlanIdFromCenter = null
                            }
                            activeTab = targetTab
                        },
                        onBackClick = { activeTab = SstTab.DASHBOARD }
                    )
                }

                activeTab == SstTab.TIMELINE && collaboratorForTimeline != null -> {
                    val selectedCollab = collaboratorForTimeline!!
                    CollaboratorTimelineScreen(
                        collaborator = selectedCollab,
                        occurrences = occurrences,
                        trainings = trainings,
                        collaboratorTrainings = collaboratorTrainings,
                        asos = asos,
                        epiDeliveries = epiDeliveries,
                        epis = epis,
                        onBack = {
                            collaboratorForTimeline = null
                            activeTab = SstTab.COLLABORATORS
                        },
                        onExportPdf = {
                            selectedCompany?.let { comp ->
                                val events = mutableListOf<Triple<String, String, String>>()
                                if (selectedCollab.admissionDate.isNotBlank()) {
                                    events.add(Triple("Admissão", selectedCollab.admissionDate, "Cargo: ${selectedCollab.role} • Setor: ${selectedCollab.sector}"))
                                }
                                asos.filter { it.collaboratorId == selectedCollab.collaboratorId }.forEach {
                                    events.add(Triple("ASO (${it.asoType})", it.examDate, "Médico: ${it.doctorName} • Resultado: ${it.result}"))
                                }
                                collaboratorTrainings.filter { it.collaboratorId == selectedCollab.collaboratorId }.forEach { ct ->
                                    val tName = trainings.find { t -> t.trainingId == ct.trainingId }?.name ?: "Treinamento"
                                    events.add(Triple("Treinamento: $tName", ct.completionDate, "Carga Horária: ${ct.workloadHours}h"))
                                }
                                epiDeliveries.filter { it.collaboratorId == selectedCollab.collaboratorId }.forEach { ep ->
                                    val epiName = epis.find { e -> e.epiId == ep.epiId }?.name ?: "EPI"
                                    events.add(Triple("EPI: $epiName", ep.deliveryDate, "Qtd: ${ep.quantity} • Status: ${ep.status}"))
                                }
                                occurrences.filter { it.collaboratorId == selectedCollab.collaboratorId }.forEach { occ ->
                                    events.add(Triple("Ocorrência: ${occ.type}", occ.date, "Local: ${occ.local} • Gravidade: ${occ.severity}"))
                                }
                                events.sortByDescending { it.second }
                                PdfReportExporter.exportTimelineReport(context, comp, selectedCollab, events)
                            }
                        }
                    )
                }
            }
        }
    }

    // --- DIALOGS ---



    // Success notification overlay
    AnimatedVisibility(
        visible = showSuccessNotification,
        enter = fadeIn(),
        exit = fadeOut(),
        modifier = Modifier
            .align(Alignment.BottomCenter)
            .padding(bottom = 90.dp, start = 16.dp, end = 16.dp)
    ) {
        Card(
            colors = CardDefaults.cardColors(containerColor = Color(0xFF2E7D32)),
            shape = RoundedCornerShape(12.dp),
            elevation = CardDefaults.cardElevation(defaultElevation = 6.dp)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    Icons.Default.CheckCircle,
                    contentDescription = "Sucesso",
                    tint = Color.White,
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    text = notificationMessage,
                    color = Color.White,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 14.sp
                )
            }
        }
    }

    if (com.example.BuildConfig.DEBUG && showSqlScriptDialog) {
        SupabaseSqlDialog(onDismiss = { showSqlScriptDialog = false })
    }

    if (showSyncResultDialog) {
        AlertDialog(
            onDismissRequest = { showSyncResultDialog = false },
            icon = {
                Icon(
                    imageVector = if (syncResultIsError) Icons.Default.ErrorOutline else Icons.Default.CheckCircleOutline,
                    contentDescription = null,
                    tint = if (syncResultIsError) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
                )
            },
            title = {
                Text(
                    text = if (syncResultIsError) "Erro na Sincronização Supabase" else "Sincronização Supabase",
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 350.dp)
                        .verticalScroll(rememberScrollState())
                ) {
                    Text(
                        text = syncResultMessage,
                        style = TextStyle(fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurface)
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = { showSyncResultDialog = false }
                ) {
                    Text("Fechar")
                }
            },
            dismissButton = {
                if (syncResultIsError) {
                    OutlinedButton(
                        onClick = {
                            showSyncResultDialog = false
                            syncResultMessage = "Sincronizando com o Supabase..."
                            viewModel.triggerSupabaseSync()
                        }
                    ) {
                        Text("Tentar Novamente")
                    }
                }
            }
        )
    }
}
}
}

// ------------------- COMPOSABLE SCREENS -------------------

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CompaniesScreen(
    companies: List<Company>,
    selectedId: String?,
    isSyncing: Boolean = false,
    onSelect: (String) -> Unit,
    onAddClick: () -> Unit,
    onEditClick: (Company) -> Unit,
    onDeleteClick: (Company) -> Unit,
    onFavoriteToggle: (Company) -> Unit
) {
    val isDark = LocalIsDarkTheme.current
    var searchQuery by remember { mutableStateOf("") }
    
    val filteredCompanies = remember(companies, searchQuery) {
        companies.filter {
            it.name.contains(searchQuery, ignoreCase = true) ||
            it.cnpj.contains(searchQuery, ignoreCase = true) ||
            it.sector.contains(searchQuery, ignoreCase = true)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        // Welcoming header row with Register button on the right
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .background(if (isDark) Color(0xFF1E293B) else Color(0xFFE5F4F1), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    Icons.Default.Business,
                    contentDescription = "Hub",
                    tint = if (isDark) Color(0xFF2DD4BF) else Color(0xFF129E91),
                    modifier = Modifier.size(20.dp)
                )
            }
            Spacer(modifier = Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Hub de Empresas",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (isDark) Color.White else Color(0xFF0F172A)
                )
                Text(
                    text = "Gestão de Segurança Ocupacional",
                    fontSize = 11.sp,
                    color = if (isDark) Color(0xFF94A3B8) else Color(0xFF64748B)
                )
            }
            
            IconButton(
                onClick = onAddClick,
                modifier = Modifier
                    .size(40.dp)
                    .testTag("add_company_button")
            ) {
                Icon(
                    imageVector = Icons.Default.Add,
                    contentDescription = "Cadastrar",
                    tint = if (isDark) Color(0xFF2DD4BF) else Color(0xFF129E91),
                    modifier = Modifier.size(32.dp)
                )
            }
        }

        // Search field
        OutlinedTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 8.dp),
            placeholder = { Text("Pesquisar empresa...", fontSize = 12.sp) },
            leadingIcon = {
                Icon(
                    imageVector = Icons.Default.Search,
                    contentDescription = "Pesquisar",
                    modifier = Modifier.size(18.dp),
                    tint = if (isDark) Color(0xFF2DD4BF) else Color(0xFF129E91)
                )
            },
            trailingIcon = {
                if (searchQuery.isNotEmpty()) {
                    IconButton(onClick = { searchQuery = "" }) {
                        Icon(
                            imageVector = Icons.Default.Clear,
                            contentDescription = "Limpar",
                            modifier = Modifier.size(16.dp),
                            tint = Color.Gray
                        )
                    }
                }
            },
            singleLine = true,
            shape = RoundedCornerShape(12.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = if (isDark) Color(0xFF2DD4BF) else Color(0xFF129E91),
                unfocusedBorderColor = if (isDark) Color(0xFF334155) else Color(0xFFE2E8F0),
                focusedContainerColor = if (isDark) Color(0xFF1E293B) else Color(0xFFF8F9FA),
                unfocusedContainerColor = if (isDark) Color(0xFF1E293B) else Color(0xFFF8F9FA)
            ),
            textStyle = TextStyle(fontSize = 12.sp)
        )

        Spacer(modifier = Modifier.height(8.dp))

        // Actions Row: Count only + Sync Indicator
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Card(
                colors = CardDefaults.cardColors(
                    containerColor = if (isDark) Color(0xFF1E293B) else Color(0xFFE5F4F1)
                ),
                shape = RoundedCornerShape(10.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        Icons.Default.Business,
                        contentDescription = null,
                        tint = if (isDark) Color(0xFF2DD4BF) else Color(0xFF129E91),
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = if (filteredCompanies.size == 1) "1 cadastrada" else "${filteredCompanies.size} cadastradas",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (isDark) Color(0xFF2DD4BF) else Color(0xFF129E91)
                    )
                }
            }

            if (isSyncing) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (isDark) Color(0xFF0F2925) else Color(0xFFE5F4F1))
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                ) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(14.dp),
                        color = if (isDark) Color(0xFF2DD4BF) else Color(0xFF129E91),
                        strokeWidth = 2.dp
                    )
                    Text(
                        text = "Sincronizando...",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (isDark) Color(0xFF2DD4BF) else Color(0xFF129E91)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Scrollable container for the list of companies (closer card spacing)
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (filteredCompanies.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 48.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        if (isSyncing) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(44.dp),
                                color = if (isDark) Color(0xFF2DD4BF) else Color(0xFF129E91),
                                strokeWidth = 3.dp
                            )
                            Spacer(modifier = Modifier.height(16.dp))
                            Text(
                                text = "Sincronizando empresas com a nuvem...",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                textAlign = TextAlign.Center,
                                color = if (isDark) Color.White else Color(0xFF052E2B)
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Aguarde enquanto os dados estão sendo atualizados.",
                                fontSize = 11.sp,
                                color = if (isDark) Color(0xFF94A3B8) else Color(0xFF64748B),
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(horizontal = 24.dp)
                            )
                        } else {
                            Icon(
                                Icons.Outlined.BusinessCenter,
                                contentDescription = "Vazio",
                                modifier = Modifier.size(48.dp),
                                tint = if (isDark) Color(0xFF2DD4BF).copy(alpha = 0.4f) else Color(0xFF129E91).copy(alpha = 0.4f)
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                text = if (searchQuery.isEmpty()) "Nenhuma empresa cadastrada" else "Nenhum resultado encontrado",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                textAlign = TextAlign.Center,
                                color = if (isDark) Color.White else Color(0xFF052E2B)
                            )
                            Text(
                                text = if (searchQuery.isEmpty()) "Cadastre a sua primeira empresa para começar." else "Tente buscar com outro termo.",
                                fontSize = 11.sp,
                                color = if (isDark) Color(0xFF94A3B8) else Color(0xFF64748B),
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(horizontal = 24.dp)
                            )
                        }
                    }
                }
            } else {
                filteredCompanies.forEach { company ->
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onSelect(company.companyId) }
                            .testTag("company_card_${company.companyId}"),
                        colors = CardDefaults.cardColors(
                            containerColor = if (isDark) Color(0xFF151C2C) else Color.White
                        ),
                        border = BorderStroke(
                            width = 1.dp,
                            color = if (isDark) Color(0xFF334155) else Color(0xFFE2E8F0)
                        ),
                        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = company.name,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    color = if (isDark) Color.White else Color(0xFF052E2B),
                                    modifier = Modifier.weight(1f)
                                )
                                
                                Spacer(modifier = Modifier.width(6.dp))
                                val isCompanyActive = company.contractStatus == "Ativo"
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(
                                            if (isCompanyActive) {
                                                if (isDark) Color(0xFF115E59) else Color(0xFFD1EBE5)
                                            } else {
                                                if (isDark) Color(0xFF334155) else Color(0xFFF1F5F9)
                                            }
                                        )
                                        .padding(horizontal = 6.dp, vertical = 2.dp)
                                ) {
                                    Text(
                                        text = if (isCompanyActive) "Ativo" else "Inativo",
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isCompanyActive) {
                                            if (isDark) Color(0xFF2DD4BF) else Color(0xFF129E91)
                                        } else {
                                            if (isDark) Color(0xFF94A3B8) else Color(0xFF64748B)
                                        }
                                    )
                                }
                            }
                            
                            Spacer(modifier = Modifier.height(4.dp))
                            
                            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                if (company.sector.isNotBlank()) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(
                                            Icons.Default.Category,
                                            contentDescription = null,
                                            tint = if (isDark) Color(0xFF2DD4BF) else Color(0xFF129E91),
                                            modifier = Modifier.size(13.dp)
                                        )
                                        Text(
                                            text = "Ramo: ${company.sector}",
                                            fontSize = 11.sp,
                                            color = if (isDark) Color(0xFF94A3B8) else Color(0xFF475569)
                                        )
                                    }
                                }
                                
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(
                                            Icons.Default.Badge,
                                            contentDescription = null,
                                            tint = if (isDark) Color(0xFF2DD4BF) else Color(0xFF129E91),
                                            modifier = Modifier.size(13.dp)
                                        )
                                        Text(
                                            text = "CNPJ: ${company.cnpj}",
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = if (isDark) Color(0xFFE2E8F0) else Color(0xFF1E293B)
                                        )
                                    }

                                    IconButton(
                                        onClick = { onFavoriteToggle(company) },
                                        modifier = Modifier.size(24.dp)
                                    ) {
                                        Icon(
                                            imageVector = if (company.isFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                                            contentDescription = "Favoritar",
                                            tint = if (company.isFavorite) Color(0xFFEF4444) else Color(0xFF94A3B8),
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }

                                if (company.contact.isNotBlank()) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(
                                            Icons.Default.Phone,
                                            contentDescription = null,
                                            tint = if (isDark) Color(0xFF2DD4BF) else Color(0xFF129E91),
                                            modifier = Modifier.size(13.dp)
                                        )
                                        Text(
                                            text = "Contato: ${company.contact}",
                                            fontSize = 11.sp,
                                            color = if (isDark) Color(0xFF94A3B8) else Color(0xFF475569)
                                        )
                                    }
                                }
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                }
            }
        }
    }
}

// 2. DASHBOARD SCREEN is now in com.example.ui.screens.DashboardScreen.kt
@Composable
fun LegacyDashboardScreen(
    company: Company,
    collaboratorsCount: Int,
    occurrencesCount: Int,
    activeOccurrencesCount: Int,
    daysOffCount: Int,
    onQuickAction: (SstTab) -> Unit,
    onReportClick: () -> Unit,
    onProfileClick: () -> Unit
) {
    val isDark = com.example.ui.theme.LocalIsDarkTheme.current
    val textPrimary = if (isDark) Color.White else Color(0xFF1D1B1E)
    val textSecondary = if (isDark) Color(0xFF94A3B8) else Color(0xFF49454F)

    // Dynamic metrics card styling
    val colCardBg = if (isDark) Color(0xFF132D2E) else Color(0xFFE5F4F1)
    val colCardBorder = if (isDark) Color(0xFF225E59) else Color(0xFFCCECE7)
    val colCardText = if (isDark) Color(0xFF2DD4BF) else Color(0xFF129E91)
    val colCardTextDark = if (isDark) Color(0xFF2DD4BF) else Color(0xFF052E2B)
    val colCardSubtext = if (isDark) Color(0xFF94A3B8) else Color(0xFF475569)

    val occCardBg = if (isDark) Color(0xFF451A1A) else Color(0xFFFFEBE8)
    val occCardBorder = if (isDark) Color(0xFF7F1D1D) else Color(0xFFE9E0E3)
    val occCardText = if (isDark) Color(0xFFFCA5A5) else Color(0xFFB3261E)

    val daysOffCardBg = if (isDark) Color(0xFF452B1A) else Color(0xFFFEF3C7)
    val daysOffCardBorder = if (isDark) Color(0xFF78350F) else Color(0xFFFDE68A)
    val daysOffCardText = if (isDark) Color(0xFFFDE68A) else Color(0xFF92400E)

    val totalRecordsCardBg = if (isDark) Color(0xFF1E293B) else Color.White
    val totalRecordsCardBorder = if (isDark) Color(0xFF334155) else Color(0xFFE2E8F0)
    val totalRecordsCardIcon = if (isDark) Color(0xFF2DD4BF) else Color(0xFF129E91)
    val totalRecordsCardText = if (isDark) Color.White else Color(0xFF052E2B)
    val totalRecordsCardSubtext = if (isDark) Color(0xFF94A3B8) else Color(0xFF475569)

    val trainingCardBg = if (isDark) Color(0xFF132D2E) else Color(0xFFE5F4F1)
    val trainingCardBorder = if (isDark) Color(0xFF225E59) else Color(0xFFCCECE7)
    val trainingCardIconBg = if (isDark) Color(0xFF225E59) else Color(0xFFD1EBE5)
    val trainingCardIcon = if (isDark) Color(0xFF2DD4BF) else Color(0xFF129E91)
    val trainingCardText = if (isDark) Color.White else Color(0xFF052E2B)
    val trainingCardSubtext = if (isDark) Color(0xFF2DD4BF) else Color(0xFF129E91)

    val auxCardBg = if (isDark) Color(0xFF1E293B) else Color(0xFFF1F5F9)
    val auxCardBorder = if (isDark) Color(0xFF334155) else Color(0xFFE2E8F0)
    val auxCardIconBg = if (isDark) Color(0xFF334155) else Color(0xFFE2E8F0)
    val auxCardIcon = if (isDark) Color(0xFF94A3B8) else Color(0xFF475569)
    val auxCardText = if (isDark) Color.White else Color(0xFF1E293B)
    val auxCardSubtext = if (isDark) Color(0xFF94A3B8) else Color(0xFF475569)

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 4.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Central de Ações Top Start-of-Day Banner
        item {
            Card(
                onClick = { onQuickAction(SstTab.ACTION_CENTER) },
                colors = CardDefaults.cardColors(
                    containerColor = if (isDark) Color(0xFF1E293B) else Color(0xFFFFFFFF)
                ),
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, if (isDark) Color(0xFF334155) else Color(0xFFE2E8F0)),
                elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("banner_action_center")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(Color(0xFFDC2626).copy(alpha = 0.15f))
                                    .padding(horizontal = 8.dp, vertical = 2.dp)
                            ) {
                                Text(
                                    text = "INÍCIO DO DIA",
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = Color(0xFFDC2626)
                                )
                            }
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Central de Ações",
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                                color = textPrimary
                            )
                        }

                        Spacer(modifier = Modifier.height(4.dp))

                        Text(
                            text = "Reúne automaticamente todas as pendências, ASOs, EPIs e prazos em uma única tela.",
                            fontSize = 11.5.sp,
                            color = textSecondary
                        )

                        Spacer(modifier = Modifier.height(8.dp))

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = "Resolver pendências agora",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF129E91)
                            )
                            Icon(
                                imageVector = Icons.Default.ArrowForward,
                                contentDescription = null,
                                tint = Color(0xFF129E91),
                                modifier = Modifier
                                    .padding(start = 4.dp)
                                    .size(14.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.width(12.dp))

                    Box(
                        modifier = Modifier
                            .size(52.dp)
                            .clip(CircleShape)
                            .background(Color(0xFF129E91).copy(alpha = 0.15f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Thunderstorm,
                            contentDescription = null,
                            tint = Color(0xFF129E91),
                            modifier = Modifier.size(28.dp)
                        )
                    }
                }
            }
        }

        // Helmet/Purple Brand Highlight Banner (High Density gradient matching layout)
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(140.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(
                                Color(0xFF129E91),
                                Color(0xFF09443E)
                            )
                        )
                    )
                    .padding(16.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxSize(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(
                        modifier = Modifier.weight(1.3f),
                        verticalArrangement = Arrangement.Center
                    ) {
                        Text(
                            text = "Segurança hoje,\ntranquilidade sempre.",
                            style = MaterialTheme.typography.titleMedium.copy(
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                                lineHeight = 22.sp
                            )
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                Icons.Default.Shield,
                                contentDescription = "Shield",
                                tint = Color(0xFFCCECE7),
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                "Ambiente de Trabalho Seguro",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White.copy(alpha = 0.85f)
                            )
                        }
                    }
                    
                    Box(
                        modifier = Modifier
                            .weight(0.7f)
                            .fillMaxHeight(),
                        contentAlignment = Alignment.CenterEnd
                    ) {
                        Box(
                            modifier = Modifier
                                .size(72.dp)
                                .clip(CircleShape)
                                .background(Color.White.copy(alpha = 0.15f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                "👷‍♂️",
                                fontSize = 38.sp
                            )
                        }
                    }
                }
            }
        }

        // "Acesso rápido" - 3 por linha
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Acesso rápido",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = textSecondary,
                    modifier = Modifier.padding(bottom = 2.dp)
                )

                val itemColor = if (isDark) Color(0xFF2DD4BF) else Color(0xFF129E91)

                // Row 1
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    QuickAccessItem(
                        title = "Colaboradores",
                        subtitle = "Gerenciar",
                        icon = Icons.Default.People,
                        color = itemColor,
                        modifier = Modifier.weight(1f),
                        onClick = { onQuickAction(SstTab.COLLABORATORS) }
                    )
                    QuickAccessItem(
                        title = "Ocorrências",
                        subtitle = "Registrar",
                        icon = Icons.Default.Warning,
                        color = itemColor,
                        modifier = Modifier.weight(1f),
                        onClick = { onQuickAction(SstTab.OCCURRENCES) }
                    )
                    QuickAccessItem(
                        title = "Treinamentos",
                        subtitle = "Acessar",
                        icon = Icons.Default.School,
                        color = itemColor,
                        modifier = Modifier.weight(1f),
                        onClick = { onQuickAction(SstTab.TRAININGS) }
                    )
                }

                // Row 2
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    QuickAccessItem(
                        title = "Gestão EPIs",
                        subtitle = "Controle",
                        icon = Icons.Default.Shield,
                        color = itemColor,
                        modifier = Modifier.weight(1f).testTag("quick_action_epi"),
                        onClick = { onQuickAction(SstTab.EPI) }
                    )
                    QuickAccessItem(
                        title = "Gestão ASOs",
                        subtitle = "Controle",
                        icon = Icons.Default.Assignment,
                        color = itemColor,
                        modifier = Modifier.weight(1f).testTag("quick_action_aso"),
                        onClick = { onQuickAction(SstTab.ASO) }
                    )
                    QuickAccessItem(
                        title = "Inspeções",
                        subtitle = "Vistorias",
                        icon = Icons.Default.FactCheck,
                        color = itemColor,
                        modifier = Modifier.weight(1f).testTag("quick_action_inspections"),
                        onClick = { onQuickAction(SstTab.INSPECTIONS) }
                    )
                }

                // Row 3
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    QuickAccessItem(
                        title = "Plano de Ação",
                        subtitle = "Controle",
                        icon = Icons.Default.TaskAlt,
                        color = itemColor,
                        modifier = Modifier.weight(1f).testTag("quick_action_action_plan"),
                        onClick = { onQuickAction(SstTab.ACTION_PLANS) }
                    )
                    QuickAccessItem(
                        title = "Empresas",
                        subtitle = "Gerenciar",
                        icon = Icons.Default.Business,
                        color = itemColor,
                        modifier = Modifier.weight(1f),
                        onClick = { onQuickAction(SstTab.COMPANIES) }
                    )
                    QuickAccessItem(
                        title = "Central Ações",
                        subtitle = "Pendências",
                        icon = Icons.Default.Thunderstorm,
                        color = Color(0xFFDC2626),
                        modifier = Modifier.weight(1f).testTag("quick_action_action_center"),
                        onClick = { onQuickAction(SstTab.ACTION_CENTER) }
                    )
                }

                // Row 4
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    QuickAccessItem(
                        title = "Dashboard",
                        subtitle = "Indicadores",
                        icon = Icons.Default.BarChart,
                        color = itemColor,
                        modifier = Modifier.weight(1f).testTag("quick_action_analytics"),
                        onClick = { onQuickAction(SstTab.ANALYTICS) }
                    )
                    QuickAccessItem(
                        title = "Parâmetros",
                        subtitle = "Empresa",
                        icon = Icons.Default.Tune,
                        color = itemColor,
                        modifier = Modifier.weight(1f),
                        onClick = { onQuickAction(SstTab.AUXILIARY) }
                    )
                    QuickAccessItem(
                        title = "Responsáveis",
                        subtitle = "Instrutores",
                        icon = Icons.Default.Badge,
                        color = itemColor,
                        modifier = Modifier.weight(1f).testTag("quick_action_instructors"),
                        onClick = { onQuickAction(SstTab.INSTRUCTORS) }
                    )
                }
            }
        }

        // "Resumo de hoje" with WorkSafe Pro 2x2 grid representing metrics
        item {
            Column {
                Text(
                    text = "Resumo do painel",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = textSecondary,
                    modifier = Modifier.padding(bottom = 8.dp)
                )

                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        // Card Collaborators
                        Card(
                            modifier = Modifier
                                .weight(1f)
                                .clickable { onQuickAction(SstTab.COLLABORATORS) },
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = colCardBg),
                            border = BorderStroke(1.dp, colCardBorder),
                            elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    Icons.Default.Badge,
                                    contentDescription = "Membros",
                                    tint = colCardText,
                                    modifier = Modifier.size(22.dp)
                                )
                                Text(
                                    text = "$collaboratorsCount",
                                    fontSize = 22.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = colCardTextDark
                                )
                                Text(
                                    text = "Colaboradores",
                                    fontSize = 11.sp,
                                    color = colCardSubtext,
                                    fontWeight = FontWeight.Medium
                                )
                            }
                        }

                        // Card Active Occurrences
                        Card(
                            modifier = Modifier
                                .weight(1f)
                                .clickable { onQuickAction(SstTab.OCCURRENCES) },
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = occCardBg),
                            border = BorderStroke(1.dp, occCardBorder),
                            elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    Icons.Default.Warning,
                                    contentDescription = "Alerta",
                                    tint = occCardText,
                                    modifier = Modifier.size(22.dp)
                                )
                                Text(
                                    text = String.format(Locale.getDefault(), "%02d", activeOccurrencesCount),
                                    fontSize = 22.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = occCardText
                                )
                                Text(
                                    text = "Acidentes em análise",
                                    fontSize = 11.sp,
                                    color = occCardText,
                                    fontWeight = FontWeight.Medium
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        // Card Days Off
                        Card(
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = daysOffCardBg),
                            border = BorderStroke(1.dp, daysOffCardBorder),
                            elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    Icons.Default.EventBusy,
                                    contentDescription = "Afastamentos",
                                    tint = daysOffCardText,
                                    modifier = Modifier.size(22.dp)
                                )
                                Text(
                                    text = "$daysOffCount d",
                                    fontSize = 22.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = daysOffCardText
                                )
                                Text(
                                    text = "Dias de Afastamento",
                                    fontSize = 11.sp,
                                    color = daysOffCardText,
                                    fontWeight = FontWeight.Medium
                                )
                            }
                        }

                        // Card Total Records
                        Card(
                            modifier = Modifier
                                .weight(1f)
                                .clickable { onQuickAction(SstTab.OCCURRENCES) },
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = totalRecordsCardBg),
                            border = BorderStroke(1.dp, totalRecordsCardBorder),
                            elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    Icons.Default.FolderZip,
                                    contentDescription = "Registros",
                                    tint = totalRecordsCardIcon,
                                    modifier = Modifier.size(22.dp)
                                )
                                Text(
                                    text = "$occurrencesCount",
                                    fontSize = 22.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = totalRecordsCardText
                                )
                                Text(
                                    text = "Registros Totais",
                                    fontSize = 11.sp,
                                    color = totalRecordsCardSubtext,
                                    fontWeight = FontWeight.Medium
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun QuickAccessItem(
    title: String,
    subtitle: String,
    icon: ImageVector,
    color: Color,
    modifier: Modifier,
    onClick: () -> Unit
) {
    val isDark = com.example.ui.theme.LocalIsDarkTheme.current
    val cardBg = if (isDark) Color(0xFF1E293B) else Color.White
    val cardBorder = if (isDark) Color(0xFF334155) else Color(0xFFE2E8F0)
    val textPrimary = if (isDark) Color.White else Color(0xFF1D1B1E)
    val textSecondary = if (isDark) Color(0xFF94A3B8) else Color(0xFF49454F)

    Card(
        modifier = modifier
            .height(96.dp)
            .clickable { onClick() },
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = cardBg),
        border = BorderStroke(1.dp, cardBorder),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 8.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .background(color.copy(alpha = if (isDark) 0.2f else 0.12f), RoundedCornerShape(10.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    icon,
                    contentDescription = title,
                    tint = color,
                    modifier = Modifier.size(18.dp)
                )
            }
            Column {
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelSmall,
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = textPrimary,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    fontSize = 9.sp,
                    color = textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
fun SummaryMetricItem(
    count: String,
    label: String,
    icon: ImageVector,
    tint: Color
) {
    val isDark = com.example.ui.theme.LocalIsDarkTheme.current
    val textPrimary = if (isDark) Color.White else Color(0xFF1D1B1E)
    val textSecondary = if (isDark) Color(0xFF94A3B8) else Color(0xFF49454F)

    Row(
        modifier = Modifier
            .width(150.dp)
            .padding(4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .background(tint.copy(alpha = if (isDark) 0.2f else 0.1f), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = null, tint = tint)
        }
        Spacer(modifier = Modifier.width(10.dp))
        Column {
            Text(
                count,
                fontSize = 18.sp,
                fontWeight = FontWeight.ExtraBold,
                color = textPrimary
            )
            Text(
                label,
                fontSize = 11.sp,
                color = textSecondary,
                lineHeight = 13.sp
            )
        }
    }
}

@Composable
fun ActivityGuidelineRow(
    title: String,
    subtitle: String,
    schedule: String,
    statusText: String,
    statusColor: Color
) {
    val isDark = com.example.ui.theme.LocalIsDarkTheme.current
    val cardBg = if (isDark) Color(0xFF1E293B) else Color.White
    val cardBorder = if (isDark) Color(0xFF334155) else Color(0xFFE9E0E3)
    val textPrimary = if (isDark) Color.White else Color(0xFF1D1B1E)
    val textSecondary = if (isDark) Color(0xFF94A3B8) else Color(0xFF49454F)

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = cardBg),
        border = BorderStroke(1.dp, cardBorder),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(10.dp)
                    .background(statusColor, CircleShape)
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    title,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp,
                    color = textPrimary
                )
                Text(
                    subtitle,
                    fontSize = 11.sp,
                    color = textSecondary
                )
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    schedule,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 12.sp,
                    color = textSecondary
                )
                Box(
                    modifier = Modifier
                        .padding(top = 4.dp)
                        .background(statusColor.copy(alpha = if (isDark) 0.2f else 0.1f), RoundedCornerShape(4.dp))
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                ) {
                    Text(
                        statusText,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        color = statusColor
                    )
                }
            }
        }
    }
}

// 3. COLLABORATORS SCREEN
@Composable
fun CollaboratorsScreen(
    collaborators: List<Collaborator>,
    syncStatus: SyncStatus = SyncStatus.Idle,
    onSyncClick: (() -> Unit)? = null,
    onAddClick: () -> Unit,
    onEditClick: (Collaborator) -> Unit,
    onDeleteClick: (Collaborator) -> Unit,
    onDetailsClick: (Collaborator) -> Unit,
    onBackClick: () -> Unit
) {
    val isDark = LocalIsDarkTheme.current
    val bgCol = if (isDark) Color(0xFF0F172A) else Color(0xFFF8F9FA)
    val surfaceCol = if (isDark) Color(0xFF1E293B) else Color.White
    val surfaceVariantCol = if (isDark) Color(0xFF334155) else Color(0xFFF1F5F9)
    val dividerCol = if (isDark) Color(0xFF475569) else Color(0xFFE2E8F0)
    val textPrimary = if (isDark) Color.White else Color(0xFF1E293B)
    val textSecondary = if (isDark) Color(0xFF94A3B8) else Color(0xFF475569)
    val textTertiary = if (isDark) Color(0xFF94A3B8) else Color(0xFF64748B)
    val primaryCol = if (isDark) Color(0xFF2DD4BF) else Color(0xFF129E91)
    val borderCol = if (isDark) Color(0xFF475569) else Color(0xFFCBD5E1)

    var searchQuery by remember { mutableStateOf("") }
    var showFilterPanel by remember { mutableStateOf(false) }
    var filterStatus by remember { mutableStateOf("Todos") } // "Todos", "Ativo", "Inativo"
    var sortOrder by remember { mutableStateOf("A-Z") } // "A-Z", "Z-A"

    val isFilterActive = filterStatus != "Todos" || sortOrder != "A-Z"

    val filtered = collaborators.filter {
        val matchesSearch = it.name.contains(searchQuery, ignoreCase = true) || 
                            it.role.contains(searchQuery, ignoreCase = true)
        val matchesStatus = when (filterStatus) {
            "Ativo" -> it.status == "Ativo"
            "Inativo" -> it.status == "Inativo"
            else -> true
        }
        matchesSearch && matchesStatus
    }.sortedWith { a, b ->
        when (sortOrder) {
            "A-Z" -> a.name.lowercase().compareTo(b.name.lowercase())
            "Z-A" -> b.name.lowercase().compareTo(a.name.lowercase())
            else -> 0
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(bgCol)
    ) {
        // Modern top bar styled perfectly to match the details top bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .background(surfaceCol)
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Left back button - light rounded corner container with deep teal icon
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(surfaceVariantCol)
                    .clickable { onBackClick() },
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

            // Left-aligned title matching the requested case and styling
            Text(
                text = "Lista de colaboradores",
                color = textPrimary,
                fontSize = 16.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.weight(1f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )



            // Right Add button matching topbar visual elegance
            IconButton(
                onClick = onAddClick,
                modifier = Modifier
                    .size(32.dp)
                    .testTag("add_collaborator_button")
            ) {
                Icon(
                    imageVector = Icons.Default.PersonAdd,
                    contentDescription = "Adicionar Colaborador",
                    tint = primaryCol,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
        HorizontalDivider(color = dividerCol, thickness = 1.dp)

        // Rest of screen content
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp)
        ) {
            // Searching view + Filter Button Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("Buscar colaborador", color = textSecondary, fontSize = 13.sp) },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = "Pesquisar", tint = textTertiary) },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { searchQuery = "" }) {
                                Icon(Icons.Default.Clear, contentDescription = "Limpar", tint = textTertiary)
                            }
                        }
                    },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = primaryCol,
                        unfocusedBorderColor = borderCol,
                        focusedContainerColor = surfaceCol,
                        unfocusedContainerColor = surfaceCol,
                        focusedTextColor = textPrimary,
                        unfocusedTextColor = textPrimary
                    ),
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(12.dp)
                )

                // Elegant filter toggle button
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(
                            if (showFilterPanel) primaryCol 
                            else if (isFilterActive) primaryCol.copy(alpha = 0.15f) 
                            else surfaceCol
                        )
                        .border(
                            1.dp, 
                            if (showFilterPanel) primaryCol else if (isFilterActive) primaryCol else borderCol, 
                            RoundedCornerShape(8.dp)
                        )
                        .clickable { showFilterPanel = !showFilterPanel },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.FilterList,
                        contentDescription = "Filtros",
                        tint = if (showFilterPanel) Color.White else primaryCol,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            // Beautiful expandable filter panel
            AnimatedVisibility(
                visible = showFilterPanel,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut()
            ) {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 10.dp, bottom = 6.dp),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = if (isDark) Color(0xFF1E293B) else Color(0xFFE5F4F1)
                    ),
                    border = BorderStroke(1.dp, if (isDark) borderCol else primaryCol.copy(alpha = 0.3f))
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Filtros & Ordenação",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (isDark) Color.White else Color(0xFF0F766E)
                            )
                            if (isFilterActive) {
                                Text(
                                    text = "Limpar tudo",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFFDC2626),
                                    modifier = Modifier.clickable {
                                        filterStatus = "Todos"
                                        sortOrder = "A-Z"
                                    }
                                )
                            }
                        }

                        // Filter Status
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = "SITUAÇÃO OPERACIONAL",
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold,
                                color = textSecondary
                            )
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                listOf("Todos", "Ativo", "Inativo").forEach { statusOption ->
                                    val isSelected = filterStatus == statusOption
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(
                                                if (isSelected) primaryCol 
                                                else if (isDark) Color(0xFF334155) 
                                                else Color.White
                                            )
                                            .border(
                                                1.dp,
                                                if (isSelected) primaryCol else borderCol,
                                                RoundedCornerShape(8.dp)
                                            )
                                            .clickable { filterStatus = statusOption }
                                            .padding(horizontal = 12.dp, vertical = 6.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = statusOption,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = if (isSelected) Color.White else textPrimary
                                        )
                                    }
                                }
                            }
                        }

                        // Sort Order
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = "ORDENAR POR NOME",
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold,
                                color = textSecondary
                            )
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                listOf("A-Z", "Z-A").forEach { orderOption ->
                                    val isSelected = sortOrder == orderOption
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(
                                                if (isSelected) primaryCol 
                                                else if (isDark) Color(0xFF334155) 
                                                else Color.White
                                            )
                                            .border(
                                                1.dp,
                                                if (isSelected) primaryCol else borderCol,
                                                RoundedCornerShape(8.dp)
                                            )
                                            .clickable { sortOrder = orderOption }
                                            .padding(horizontal = 12.dp, vertical = 6.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = if (orderOption == "A-Z") "Nome (A-Z)" else "Nome (Z-A)",
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = if (isSelected) Color.White else textPrimary
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            if (collaborators.isEmpty()) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            Icons.Outlined.People,
                            contentDescription = "Sem colaboradores",
                            modifier = Modifier.size(64.dp),
                            tint = primaryCol.copy(alpha = 0.4f)
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            "Sem Colaboradores Cadastrados",
                            fontWeight = FontWeight.Bold,
                            style = MaterialTheme.typography.titleMedium,
                            color = textPrimary
                        )
                        Text(
                            "Clique no botão '+' acima para registrar os membros da equipe desta empresa.",
                            textAlign = TextAlign.Center,
                            color = textSecondary,
                            modifier = Modifier.padding(horizontal = 24.dp)
                        )
                    }
                }
            } else if (filtered.isEmpty()) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    Text("Nenhum colaborador encontrado para a busca.", color = textSecondary)
                }
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    items(filtered) { collab ->
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onDetailsClick(collab) }
                                .testTag("collaborator_card_${collab.collaboratorId}"),
                            colors = CardDefaults.cardColors(containerColor = surfaceCol),
                            border = BorderStroke(1.dp, dividerCol),
                            elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(0.dp)
                                ) {
                                    Text(
                                        text = collab.name,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 15.sp,
                                        color = textPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = collab.role,
                                        fontSize = 12.sp,
                                        color = textSecondary,
                                        fontWeight = FontWeight.Medium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    if (collab.registration.isNotEmpty()) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                                            modifier = Modifier.padding(top = 1.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Outlined.AssignmentInd,
                                                contentDescription = "Matrícula",
                                                modifier = Modifier.size(13.dp),
                                                tint = textTertiary
                                            )
                                            Text(
                                                text = "Matrícula: ${collab.registration}",
                                                fontSize = 11.sp,
                                                color = textTertiary,
                                                fontWeight = FontWeight.Medium
                                            )
                                        }
                                    }
                                }

                                Spacer(modifier = Modifier.width(12.dp))

                                val activeColor = if (collab.status == "Ativo") {
                                    if (isDark) Color(0xFF4ADE80) else Color(0xFF16A34A)
                                } else {
                                    if (isDark) Color(0xFFFCA5A5) else Color(0xFFDC2626)
                                }
                                val activeBg = if (collab.status == "Ativo") {
                                    if (isDark) Color(0xFF14532D) else Color(0xFFF0FDF4)
                                } else {
                                    if (isDark) Color(0xFF7F1D1D) else Color(0xFFFEF2F2)
                                }
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(activeBg)
                                        .border(1.dp, activeColor.copy(alpha = 0.3f), RoundedCornerShape(6.dp))
                                        .padding(horizontal = 8.dp, vertical = 3.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = collab.status,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = activeColor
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

// 4. OCCURRENCES SCREEN
@Composable
fun OccurrencesScreen(
    occurrences: List<Occurrence>,
    collaborators: List<Collaborator>,
    onAddClick: () -> Unit,
    onEditClick: (Occurrence) -> Unit,
    onDeleteClick: (Occurrence) -> Unit,
    onDetailsClick: (Occurrence) -> Unit,
    getCollabName: (String) -> String,
    onBackClick: () -> Unit
) {
    val isDark = LocalIsDarkTheme.current
    val bgCol = if (isDark) Color(0xFF0F172A) else Color(0xFFF8F9FA)
    val surfaceCol = if (isDark) Color(0xFF1E293B) else Color.White
    val surfaceVariantCol = if (isDark) Color(0xFF334155) else Color(0xFFF1F5F9)
    val dividerCol = if (isDark) Color(0xFF475569) else Color(0xFFE2E8F0)
    val textPrimary = if (isDark) Color.White else Color(0xFF1E293B)
    val textSecondary = if (isDark) Color(0xFF94A3B8) else Color(0xFF64748B)
    val primaryCol = if (isDark) Color(0xFF2DD4BF) else Color(0xFF129E91)
    val textHighlightCol = if (isDark) Color(0xFFE2E8F0) else Color(0xFF334155)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(bgCol)
    ) {
        // Modern top bar styled perfectly to match the list and details top bars
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .background(surfaceCol)
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Left back button - light rounded corner container with deep teal icon
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(surfaceVariantCol)
                    .clickable { onBackClick() },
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

            // Left-aligned title matching the requested case and styling
            Text(
                text = "Controle de ocorrências",
                color = textPrimary,
                fontSize = 16.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.weight(1f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            // Right Add button matching topbar visual elegance with Add icon
            IconButton(
                onClick = onAddClick,
                modifier = Modifier
                    .size(32.dp)
                    .testTag("add_occurrence_button")
            ) {
                Icon(
                    imageVector = Icons.Default.Add,
                    contentDescription = "Registrar Ocorrência",
                    tint = primaryCol,
                    modifier = Modifier.size(24.dp)
                )
            }
        }
        HorizontalDivider(color = dividerCol, thickness = 1.dp)

        // Rest of screen content
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp)
        ) {
            if (occurrences.isEmpty()) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            Icons.Outlined.Report,
                            contentDescription = "Sem acidentes",
                            modifier = Modifier.size(64.dp),
                            tint = primaryCol.copy(alpha = 0.4f)
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            "Sem Ocorrências Registradas",
                            fontWeight = FontWeight.Bold,
                            style = MaterialTheme.typography.titleMedium,
                            color = textPrimary
                        )
                        Text(
                            "Tudo limpo! Nenhum acidente ou incidente registrado para esta empresa no momento.",
                            textAlign = TextAlign.Center,
                            color = textSecondary,
                            modifier = Modifier.padding(horizontal = 24.dp)
                        )
                    }
                }
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    items(occurrences) { occ ->
                        val name = getCollabName(occ.collaboratorId)
                        val severityColor = when (occ.severity) {
                            "Leve" -> Color(0xFF10B981)
                            "Moderado" -> Color(0xFFF59E0B)
                            "Grave" -> Color(0xFFEF4444)
                            else -> Color(0xFF7C3AED)
                        }

                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onDetailsClick(occ) }
                                .testTag("occurrence_card_${occ.occurrenceId}"),
                            colors = CardDefaults.cardColors(containerColor = surfaceCol),
                            border = BorderStroke(1.dp, dividerCol),
                            elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Box(
                                                modifier = Modifier
                                                    .size(8.dp)
                                                    .background(severityColor, CircleShape)
                                            )
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text(
                                                text = occ.type,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 15.sp,
                                                color = textPrimary
                                            )
                                        }
                                        
                                        val isConcluido = occ.status == "Concluído"
                                        val badgeBg = if (isConcluido) {
                                            if (isDark) Color(0xFF14532D) else Color(0xFFF0FDF4)
                                        } else {
                                            if (isDark) Color(0xFF7C2D12) else Color(0xFFFFF7ED)
                                        }
                                        val badgeColor = if (isConcluido) {
                                            if (isDark) Color(0xFF4ADE80) else Color(0xFF16A34A)
                                        } else {
                                            if (isDark) Color(0xFFFB923C) else Color(0xFFEA580C)
                                        }
                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(6.dp))
                                                .background(badgeBg)
                                                .border(1.dp, badgeColor.copy(alpha = 0.3f), RoundedCornerShape(6.dp))
                                                .padding(horizontal = 8.dp, vertical = 2.dp)
                                        ) {
                                            Text(
                                                text = occ.status,
                                                fontSize = 9.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = badgeColor
                                            )
                                        }
                                    }

                                    Spacer(modifier = Modifier.height(4.dp))
                                    
                                    // Just the name directly without "Colaborador:" label
                                    Text(
                                        text = name,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = textHighlightCol
                                    )
                                    Spacer(modifier = Modifier.height(2.dp))
                                    
                                    val formattedDate = try {
                                        val parts = occ.date.split("-")
                                        if (parts.size == 3) {
                                            if (parts[0].length == 4) {
                                                "${parts[2]}/${parts[1]}/${parts[0]}"
                                            } else {
                                                "${parts[0]}/${parts[1]}/${parts[2]}"
                                            }
                                        } else {
                                            occ.date
                                        }
                                    } catch (e: Exception) {
                                        occ.date
                                    }
                                    
                                    Text(
                                        text = "$formattedDate às ${occ.time} • Local: ${occ.local}",
                                        fontSize = 12.sp,
                                        color = textSecondary,
                                        fontWeight = FontWeight.Medium
                                    )

                                    if (occ.daysOff > 0) {
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Icon(
                                                Icons.Default.EventBusy, 
                                                contentDescription = "Afastamento", 
                                                modifier = Modifier.size(13.dp),
                                                tint = CautionOrange
                                            )
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text(
                                                text = "Afastamento: ${occ.daysOff} dias",
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                color = CautionOrange
                                            )
                                        }
                                    }

                                    Spacer(modifier = Modifier.height(8.dp))
                                    
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(4.dp))
                                            .background(severityColor.copy(alpha = 0.12f))
                                            .border(1.dp, severityColor.copy(alpha = 0.2f), RoundedCornerShape(4.dp))
                                            .padding(horizontal = 6.dp, vertical = 2.dp)
                                    ) {
                                        Text(
                                            text = "GRAVIDADE: ${occ.severity.uppercase()}",
                                            fontSize = 9.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = severityColor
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

class CnpjVisualTransformation : VisualTransformation {
    override fun filter(text: AnnotatedString): TransformedText {
        val digits = text.text.filter { it.isDigit() }.take(14)
        val formatted = buildString {
            for (i in digits.indices) {
                append(digits[i])
                if (i == 1 && digits.length > 2) append(".")
                else if (i == 4 && digits.length > 5) append(".")
                else if (i == 7 && digits.length > 8) append("/")
                else if (i == 11 && digits.length > 12) append("-")
            }
        }

        val offsetMapping = object : OffsetMapping {
            override fun originalToTransformed(offset: Int): Int {
                val clamped = offset.coerceIn(0, digits.length)
                return when {
                    clamped <= 2 -> clamped
                    clamped <= 5 -> clamped + 1
                    clamped <= 8 -> clamped + 2
                    clamped <= 12 -> clamped + 3
                    else -> (clamped + 4).coerceAtMost(formatted.length)
                }
            }

            override fun transformedToOriginal(offset: Int): Int {
                val clamped = offset.coerceIn(0, formatted.length)
                return when {
                    clamped <= 2 -> clamped
                    clamped <= 3 -> 2
                    clamped <= 6 -> clamped - 1
                    clamped <= 7 -> 5
                    clamped <= 10 -> clamped - 2
                    clamped <= 11 -> 8
                    clamped <= 15 -> clamped - 3
                    clamped <= 16 -> 12
                    else -> (clamped - 4).coerceAtMost(digits.length)
                }
            }
        }

        return TransformedText(AnnotatedString(formatted), offsetMapping)
    }
}

// ------------------- MODALS & DIALOGS// 1. COMPANY FORM PAGE
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CompanyFormPage(
    company: Company?,
    onDismiss: () -> Unit,
    onSave: (
        name: String,
        cnpj: String,
        address: String,
        sector: String,
        contact: String,
        corporateReason: String,
        cnaePrimary: String,
        cnaeSecondary: String,
        riskLevel: String,
        contractStatus: String
    ) -> Unit
) {
    val isDark = LocalIsDarkTheme.current
    val bgCol = if (isDark) Color(0xFF0F172A) else Color(0xFFF8F9FA)
    val surfaceCol = if (isDark) Color(0xFF1E293B) else Color.White
    val surfaceVariantCol = if (isDark) Color(0xFF334155) else Color(0xFFF1F5F9)
    val dividerCol = if (isDark) Color(0xFF475569) else Color(0xFFE2E8F0)
    val textPrimary = if (isDark) Color.White else Color(0xFF1E293B)
    val textSecondary = if (isDark) Color(0xFF94A3B8) else Color(0xFF64748B)
    val primaryCol = if (isDark) Color(0xFF2DD4BF) else Color(0xFF129E91)
    val borderCol = if (isDark) Color(0xFF475569) else Color(0xFFCBD5E1)

    var nameState by remember { mutableStateOf(company?.name ?: "") }
    var corporateReasonState by remember { mutableStateOf(company?.corporateReason ?: "") }
    var cnpjState by remember { mutableStateOf(company?.cnpj?.filter { it.isDigit() } ?: "") }
    var contactState by remember { mutableStateOf(company?.contact ?: "") }
    var addressState by remember { mutableStateOf(company?.address ?: "") }
    var sectorState by remember { mutableStateOf(company?.sector ?: "") }
    var cnaePrimaryState by remember { mutableStateOf(company?.cnaePrimary ?: "") }
    var cnaeSecondaryState by remember { mutableStateOf(company?.cnaeSecondary ?: "") }
    var riskLevelState by remember { mutableStateOf(company?.riskLevel ?: "") }
    var contractStatusState by remember { mutableStateOf(company?.contractStatus ?: "Ativo") }

    var errorText by remember { mutableStateOf("") }
    val focusManager = androidx.compose.ui.platform.LocalFocusManager.current

    // CNPJ Visual Formatter: XX.XXX.XXX/XXXX-XX
    fun formatAsCnpj(raw: String): String {
        val digits = raw.filter { it.isDigit() }.take(14)
        return buildString {
            for (i in digits.indices) {
                append(digits[i])
                if (i == 1 && digits.length > 2) {
                    append(".")
                } else if (i == 4 && digits.length > 5) {
                    append(".")
                } else if (i == 7 && digits.length > 8) {
                    append("/")
                } else if (i == 11 && digits.length > 12) {
                    append("-")
                }
            }
        }
    }

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = bgCol
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .navigationBarsPadding()
                .imePadding()
        ) {
            // Elegant top header matching Cadastrar Colaborador & bulk forms
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .background(surfaceCol)
                    .padding(horizontal = 16.dp, vertical = 16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(surfaceVariantCol)
                        .clickable { onDismiss() },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Voltar",
                        tint = primaryCol,
                        modifier = Modifier.size(22.dp)
                    )
                }

                Spacer(modifier = Modifier.width(16.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (company != null) "Editar Empresa" else "Nova Empresa",
                        color = textPrimary,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = if (company != null) "Atualize as informações cadastrais" else "Cadastre uma nova empresa",
                        color = textSecondary,
                        fontSize = 11.sp
                    )
                }

                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(surfaceVariantCol)
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Fechar",
                        tint = textSecondary,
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
                    .clickable(
                        interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() },
                        indication = null
                    ) { focusManager.clearFocus() }
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Section 1: Identificação (Identification Card)
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = surfaceCol),
                    border = BorderStroke(1.dp, dividerCol),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        // Header for visual group
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.padding(bottom = 4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Business,
                                contentDescription = null,
                                tint = primaryCol,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "Identificação da Empresa",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                color = textPrimary
                            )
                        }

                        HorizontalDivider(color = dividerCol)

                        // Nome Fantasia (Obrigatorio)
                        OutlinedTextField(
                            value = nameState,
                            onValueChange = { nameState = it },
                            label = { Text("Nome Fantasia *") },
                            placeholder = { Text("Ex: Nome da empresa") },
                            leadingIcon = {
                                Icon(
                                    Icons.Default.Business,
                                    contentDescription = null,
                                    tint = primaryCol,
                                    modifier = Modifier.size(20.dp)
                                )
                            },
                            singleLine = true,
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = primaryCol,
                                focusedLabelColor = primaryCol,
                                focusedContainerColor = surfaceCol,
                                unfocusedContainerColor = surfaceCol,
                                unfocusedBorderColor = borderCol,
                                focusedTextColor = textPrimary,
                                unfocusedTextColor = textPrimary,
                                focusedLeadingIconColor = primaryCol,
                                unfocusedLeadingIconColor = textSecondary,
                                unfocusedLabelColor = textSecondary
                            ),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth().testTag("company_name_input")
                        )

                        // Razão Social
                        OutlinedTextField(
                            value = corporateReasonState,
                            onValueChange = { corporateReasonState = it },
                            label = { Text("Razão Social") },
                            placeholder = { Text("Ex: Razão social") },
                            leadingIcon = {
                                Icon(
                                    Icons.Default.Assignment,
                                    contentDescription = null,
                                    tint = primaryCol,
                                    modifier = Modifier.size(20.dp)
                                )
                            },
                            singleLine = true,
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = primaryCol,
                                focusedLabelColor = primaryCol,
                                focusedContainerColor = surfaceCol,
                                unfocusedContainerColor = surfaceCol,
                                unfocusedBorderColor = borderCol,
                                focusedTextColor = textPrimary,
                                unfocusedTextColor = textPrimary,
                                focusedLeadingIconColor = primaryCol,
                                unfocusedLeadingIconColor = textSecondary,
                                unfocusedLabelColor = textSecondary
                            ),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        )

                        // CNPJ (Obrigatorio)
                        OutlinedTextField(
                            value = cnpjState,
                            onValueChange = { input -> cnpjState = input.filter { it.isDigit() }.take(14) },
                            label = { Text("CNPJ *") },
                            placeholder = { Text("00.000.000/0001-00") },
                            leadingIcon = {
                                Icon(
                                    Icons.Default.Badge,
                                    contentDescription = null,
                                    tint = primaryCol,
                                    modifier = Modifier.size(20.dp)
                                )
                            },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            visualTransformation = CnpjVisualTransformation(),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = primaryCol,
                                focusedLabelColor = primaryCol,
                                focusedContainerColor = surfaceCol,
                                unfocusedContainerColor = surfaceCol,
                                unfocusedBorderColor = borderCol,
                                focusedTextColor = textPrimary,
                                unfocusedTextColor = textPrimary,
                                focusedLeadingIconColor = primaryCol,
                                unfocusedLeadingIconColor = textSecondary,
                                unfocusedLabelColor = textSecondary
                            ),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth().testTag("company_cnpj_input")
                        )
                    }
                }

                // Section 2: Classificação e Atividade (Classification Card)
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = surfaceCol),
                    border = BorderStroke(1.dp, dividerCol),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        // Header for visual group
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.padding(bottom = 4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Category,
                                contentDescription = null,
                                tint = primaryCol,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "Atividades e Classificação",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                color = textPrimary
                            )
                        }

                        HorizontalDivider(color = dividerCol)

                        // Ramo de atividade
                        OutlinedTextField(
                            value = sectorState,
                            onValueChange = { sectorState = it },
                            label = { Text("Ramo de Atividade") },
                            placeholder = { Text("Ex: Construção Civil, Metalúrgica") },
                            leadingIcon = {
                                Icon(
                                    Icons.Default.Category,
                                    contentDescription = null,
                                    tint = primaryCol,
                                    modifier = Modifier.size(20.dp)
                                )
                            },
                            singleLine = true,
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = primaryCol,
                                focusedLabelColor = primaryCol,
                                focusedContainerColor = surfaceCol,
                                unfocusedContainerColor = surfaceCol,
                                unfocusedBorderColor = borderCol,
                                focusedTextColor = textPrimary,
                                unfocusedTextColor = textPrimary,
                                focusedLeadingIconColor = primaryCol,
                                unfocusedLeadingIconColor = textSecondary,
                                unfocusedLabelColor = textSecondary
                            ),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        )

                        // CNAE Primario
                        OutlinedTextField(
                            value = cnaePrimaryState,
                            onValueChange = { cnaePrimaryState = it },
                            label = { Text("CNAE Primário") },
                            placeholder = { Text("Ex: 41.20-4-00") },
                            leadingIcon = {
                                Icon(
                                    Icons.Default.Analytics,
                                    contentDescription = null,
                                    tint = primaryCol,
                                    modifier = Modifier.size(20.dp)
                                )
                            },
                            singleLine = true,
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = primaryCol,
                                focusedLabelColor = primaryCol,
                                focusedContainerColor = surfaceCol,
                                unfocusedContainerColor = surfaceCol,
                                unfocusedBorderColor = borderCol,
                                focusedTextColor = textPrimary,
                                unfocusedTextColor = textPrimary,
                                focusedLeadingIconColor = primaryCol,
                                unfocusedLeadingIconColor = textSecondary,
                                unfocusedLabelColor = textSecondary
                            ),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        )

                        // CNAEs Secundarios
                        OutlinedTextField(
                            value = cnaeSecondaryState,
                            onValueChange = { cnaeSecondaryState = it },
                            label = { Text("CNAEs Secundários") },
                            placeholder = { Text("Ex: 42.11-1-01, 43.99-1-01") },
                            leadingIcon = {
                                Icon(
                                    Icons.Default.ListAlt,
                                    contentDescription = null,
                                    tint = primaryCol,
                                    modifier = Modifier.size(20.dp)
                                )
                            },
                            singleLine = true,
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = primaryCol,
                                focusedLabelColor = primaryCol,
                                focusedContainerColor = surfaceCol,
                                unfocusedContainerColor = surfaceCol,
                                unfocusedBorderColor = borderCol,
                                focusedTextColor = textPrimary,
                                unfocusedTextColor = textPrimary,
                                focusedLeadingIconColor = primaryCol,
                                unfocusedLeadingIconColor = textSecondary,
                                unfocusedLabelColor = textSecondary
                            ),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        )

                        // Grau de Risco
                        OutlinedTextField(
                            value = riskLevelState,
                            onValueChange = { riskLevelState = it },
                            label = { Text("Grau de Risco") },
                            placeholder = { Text("Ex: 1, 2, 3, 4") },
                            leadingIcon = {
                                Icon(
                                    Icons.Default.Warning,
                                    contentDescription = null,
                                    tint = primaryCol,
                                    modifier = Modifier.size(20.dp)
                                )
                            },
                            singleLine = true,
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = primaryCol,
                                focusedLabelColor = primaryCol,
                                focusedContainerColor = surfaceCol,
                                unfocusedContainerColor = surfaceCol,
                                unfocusedBorderColor = borderCol,
                                focusedTextColor = textPrimary,
                                unfocusedTextColor = textPrimary,
                                focusedLeadingIconColor = primaryCol,
                                unfocusedLeadingIconColor = textSecondary,
                                unfocusedLabelColor = textSecondary
                            ),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }

                // Section 3: Localização e Contato (Contact & Location Card)
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = surfaceCol),
                    border = BorderStroke(1.dp, dividerCol),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        // Header for visual group
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.padding(bottom = 4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.LocationOn,
                                contentDescription = null,
                                tint = primaryCol,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "Contato e Localização",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                color = textPrimary
                            )
                        }

                        HorizontalDivider(color = dividerCol)

                        // Contato
                        OutlinedTextField(
                            value = contactState,
                            onValueChange = { contactState = it },
                            label = { Text("Telefone de Contato") },
                            placeholder = { Text("Ex: (11) 98888-8888") },
                            leadingIcon = {
                                Icon(
                                    Icons.Default.Phone,
                                    contentDescription = null,
                                    tint = primaryCol,
                                    modifier = Modifier.size(20.dp)
                                )
                            },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = primaryCol,
                                focusedLabelColor = primaryCol,
                                focusedContainerColor = surfaceCol,
                                unfocusedContainerColor = surfaceCol,
                                unfocusedBorderColor = borderCol,
                                focusedTextColor = textPrimary,
                                unfocusedTextColor = textPrimary,
                                focusedLeadingIconColor = primaryCol,
                                unfocusedLeadingIconColor = textSecondary,
                                unfocusedLabelColor = textSecondary
                            ),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        )

                        // Endereço
                        OutlinedTextField(
                            value = addressState,
                            onValueChange = { addressState = it },
                            label = { Text("Endereço") },
                            placeholder = { Text("Rua, Número, Bairro, Cidade - UF") },
                            leadingIcon = {
                                Icon(
                                    Icons.Default.LocationOn,
                                    contentDescription = null,
                                    tint = primaryCol,
                                    modifier = Modifier.size(20.dp)
                                )
                            },
                            singleLine = true,
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = primaryCol,
                                focusedLabelColor = primaryCol,
                                focusedContainerColor = surfaceCol,
                                unfocusedContainerColor = surfaceCol,
                                unfocusedBorderColor = borderCol,
                                focusedTextColor = textPrimary,
                                unfocusedTextColor = textPrimary,
                                focusedLeadingIconColor = primaryCol,
                                unfocusedLeadingIconColor = textSecondary,
                                unfocusedLabelColor = textSecondary
                            ),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        )

                        Spacer(modifier = Modifier.height(4.dp))
                        
                        Text(
                            text = "Status do Contrato",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = textSecondary
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            val isActive = contractStatusState == "Ativo"
                            val activeBtnBg = if (isActive) {
                                if (isDark) Color(0xFF115E59) else Color(0xFFE5F4F1)
                            } else surfaceCol
                            val inactiveBtnBg = if (!isActive) {
                                if (isDark) Color(0xFF991B1B) else Color(0xFFFEE2E2)
                            } else surfaceCol
                            
                            // Ativo Button
                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(44.dp)
                                    .clickable { contractStatusState = "Ativo" },
                                shape = RoundedCornerShape(10.dp),
                                color = activeBtnBg,
                                border = BorderStroke(1.dp, if (isActive) primaryCol else borderCol)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxSize(),
                                    horizontalArrangement = Arrangement.Center,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        Icons.Default.CheckCircle,
                                        contentDescription = null,
                                        tint = if (isActive) primaryCol else Color.Gray,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "Ativo",
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 13.sp,
                                        color = if (isActive) primaryCol else Color.Gray
                                    )
                                }
                            }

                            // Inativo Button
                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(44.dp)
                                    .clickable { contractStatusState = "Inativo" },
                                shape = RoundedCornerShape(10.dp),
                                color = inactiveBtnBg,
                                border = BorderStroke(1.dp, if (!isActive) Color(0xFFEF4444) else borderCol)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxSize(),
                                    horizontalArrangement = Arrangement.Center,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        Icons.Default.Cancel,
                                        contentDescription = null,
                                        tint = if (!isActive) Color(0xFFEF4444) else Color.Gray,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "Inativo",
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 13.sp,
                                        color = if (!isActive) Color(0xFFEF4444) else Color.Gray
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))
            }

            // Sticky Bottom Save button always visible above IME and Navigation Bars
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(surfaceCol)
                    .border(BorderStroke(1.dp, dividerCol))
                    .padding(horizontal = 16.dp, vertical = 12.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    if (errorText.isNotEmpty()) {
                        Text(
                            text = errorText,
                            color = Color(0xFFB3261E),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.fillMaxWidth().padding(bottom = 6.dp)
                        )
                    }
                    Button(
                        onClick = {
                            val digitsOnly = cnpjState.filter { it.isDigit() }
                            if (nameState.isBlank()) {
                                errorText = "O campo Nome Fantasia é obrigatório."
                            } else if (cnpjState.isBlank()) {
                                errorText = "O campo CNPJ é obrigatório."
                            } else if (digitsOnly.length != 14) {
                                errorText = "CNPJ inválido. Digite os 14 números do CNPJ."
                            } else {
                                onSave(
                                    nameState,
                                    formatAsCnpj(cnpjState),
                                    addressState,
                                    sectorState,
                                    contactState,
                                    corporateReasonState,
                                    cnaePrimaryState,
                                    cnaeSecondaryState,
                                    riskLevelState,
                                    contractStatusState
                                )
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = primaryCol),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("save_company_button")
                    ) {
                        Text("Salvar Empresa", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = Color.White)
                    }
                }
            }
        }
    }
}

// 2. COLLABORATOR FORM DIALOG
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DatePickerField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    leadingIcon: ImageVector? = Icons.Default.CalendarToday,
    focusColor: Color? = null
) {
    val isDark = LocalIsDarkTheme.current
    val surfaceCol = if (isDark) Color(0xFF1E293B) else Color.White
    val textPrimary = if (isDark) Color.White else Color(0xFF1E293B)
    val textSecondary = if (isDark) Color(0xFF94A3B8) else Color(0xFF64748B)
    val primaryCol = focusColor ?: (if (isDark) Color(0xFF2DD4BF) else Color(0xFF129E91))
    val borderCol = if (isDark) Color(0xFF475569) else Color(0xFFE2E8F0)

    var showDatePicker by remember { mutableStateOf(false) }

    // Helper to format as date string
    fun formatAsDateString(input: String): String {
        val digits = input.filter { it.isDigit() }
        val sb = java.lang.StringBuilder()
        for (i in digits.indices) {
            sb.append(digits[i])
            if ((i == 1 || i == 3) && i != digits.lastIndex) {
                sb.append("/")
            }
        }
        return sb.toString().take(10)
    }

    Box(
        modifier = modifier.fillMaxWidth()
    ) {
        OutlinedTextField(
            value = value,
            onValueChange = { input ->
                val formatted = formatAsDateString(input)
                onValueChange(formatted)
            },
            label = { Text(label, fontSize = 11.sp) },
            placeholder = { Text("DD/MM/AAAA", fontSize = 12.sp) },
            textStyle = androidx.compose.ui.text.TextStyle(fontSize = 13.sp),
            leadingIcon = leadingIcon?.let { icon ->
                {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp)
                    )
                }
            },
            trailingIcon = {
                IconButton(onClick = { showDatePicker = true }) {
                    Icon(
                        imageVector = Icons.Default.DateRange,
                        contentDescription = "Calendário",
                        tint = primaryCol,
                        modifier = Modifier.size(20.dp)
                    )
                }
            },
            keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(
                keyboardType = androidx.compose.ui.text.input.KeyboardType.Number,
                imeAction = androidx.compose.ui.text.input.ImeAction.Next
            ),
            singleLine = true,
            shape = RoundedCornerShape(16.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = primaryCol,
                unfocusedBorderColor = borderCol,
                focusedLabelColor = primaryCol,
                unfocusedLabelColor = textSecondary,
                focusedContainerColor = surfaceCol,
                unfocusedContainerColor = surfaceCol,
                focusedLeadingIconColor = primaryCol,
                unfocusedLeadingIconColor = textSecondary,
                focusedTrailingIconColor = primaryCol,
                unfocusedTrailingIconColor = textSecondary,
                focusedTextColor = textPrimary,
                unfocusedTextColor = textPrimary
            ),
            modifier = Modifier.fillMaxWidth()
        )
    }

    if (showDatePicker) {
        val datePickerState = rememberDatePickerState()
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            shape = RoundedCornerShape(24.dp),
            colors = DatePickerDefaults.colors(
                containerColor = surfaceCol
            ),
            confirmButton = {
                Button(
                    onClick = {
                        val selectedDateMillis = datePickerState.selectedDateMillis
                        if (selectedDateMillis != null) {
                            val sdf = SimpleDateFormat("dd/MM/yyyy", Locale.getDefault())
                            val calendar = java.util.Calendar.getInstance(java.util.TimeZone.getTimeZone("UTC"))
                            calendar.timeInMillis = selectedDateMillis
                            val localCalendar = java.util.Calendar.getInstance()
                            localCalendar.set(
                                calendar.get(java.util.Calendar.YEAR),
                                calendar.get(java.util.Calendar.MONTH),
                                calendar.get(java.util.Calendar.DAY_OF_MONTH)
                            )
                            onValueChange(sdf.format(localCalendar.time))
                        }
                        showDatePicker = false
                    },
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = primaryCol),
                    modifier = Modifier.padding(end = 8.dp, bottom = 8.dp)
                ) {
                    Text("Confirmar", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                }
            },
            dismissButton = {
                OutlinedButton(
                    onClick = { showDatePicker = false },
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, borderCol),
                    modifier = Modifier.padding(bottom = 8.dp)
                ) {
                    Text("Cancelar", color = textSecondary, fontSize = 13.sp)
                }
            }
        ) {
            DatePicker(
                state = datePickerState,
                colors = DatePickerDefaults.colors(
                    containerColor = surfaceCol,
                    titleContentColor = primaryCol,
                    headlineContentColor = textPrimary,
                    weekdayContentColor = primaryCol,
                    subheadContentColor = textSecondary,
                    yearContentColor = textPrimary,
                    currentYearContentColor = primaryCol,
                    selectedYearContentColor = Color.White,
                    selectedYearContainerColor = primaryCol,
                    dayContentColor = textPrimary,
                    selectedDayContainerColor = primaryCol,
                    selectedDayContentColor = Color.White,
                    todayDateBorderColor = primaryCol,
                    todayContentColor = primaryCol,
                    navigationContentColor = textPrimary,
                    dividerColor = borderCol
                )
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DropdownSelectionField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    existingItems: List<String>,
    emptyPromptText: String,
    placeholderText: String,
    leadingIcon: ImageVector,
    modifier: Modifier = Modifier
) {
    val isDark = LocalIsDarkTheme.current
    val surfaceCol = if (isDark) Color(0xFF1E293B) else Color.White
    val textPrimary = if (isDark) Color.White else Color(0xFF1E293B)
    val textSecondary = if (isDark) Color(0xFF94A3B8) else Color(0xFF64748B)
    val primaryCol = if (isDark) Color(0xFF2DD4BF) else Color(0xFF129E91)
    val borderCol = if (isDark) Color(0xFF475569) else Color(0xFFE2E8F0)

    var expanded by remember { mutableStateOf(false) }

    Column(modifier = modifier.fillMaxWidth()) {
        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            label = { Text(label, fontSize = 11.sp) },
            placeholder = { Text(placeholderText, fontSize = 12.sp) },
            textStyle = androidx.compose.ui.text.TextStyle(fontSize = 13.sp),
            leadingIcon = {
                Icon(leadingIcon, contentDescription = null, modifier = Modifier.size(20.dp))
            },
            trailingIcon = {
                if (existingItems.isNotEmpty()) {
                    IconButton(onClick = { expanded = !expanded }) {
                        Icon(
                            imageVector = if (expanded) Icons.Default.ArrowDropUp else Icons.Default.ArrowDropDown,
                            contentDescription = "Mostrar Opções"
                        )
                    }
                }
            },
            shape = RoundedCornerShape(16.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = primaryCol,
                unfocusedBorderColor = borderCol,
                focusedLabelColor = primaryCol,
                unfocusedLabelColor = textSecondary,
                focusedContainerColor = surfaceCol,
                unfocusedContainerColor = surfaceCol,
                focusedLeadingIconColor = primaryCol,
                unfocusedLeadingIconColor = textSecondary,
                focusedTrailingIconColor = primaryCol,
                unfocusedTrailingIconColor = textSecondary,
                focusedTextColor = textPrimary,
                unfocusedTextColor = textPrimary
            ),
            modifier = Modifier.fillMaxWidth().clickable(enabled = existingItems.isNotEmpty()) { expanded = !expanded }
        )

        if (existingItems.isEmpty() && emptyPromptText.isNotBlank()) {
            Text(
                text = emptyPromptText,
                fontSize = 12.sp,
                color = primaryCol,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(start = 12.dp, top = 4.dp)
            )
        } else {
            Box {
                DropdownMenu(
                    expanded = expanded,
                    onDismissRequest = { expanded = false },
                    modifier = Modifier
                        .fillMaxWidth(0.85f)
                        .background(surfaceCol, RoundedCornerShape(12.dp))
                ) {
                    existingItems.forEach { item ->
                        DropdownMenuItem(
                            text = {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)
                                ) {
                                    Icon(
                                        imageVector = leadingIcon,
                                        contentDescription = null,
                                        tint = primaryCol,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = item,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = textPrimary
                                    )
                                }
                            },
                            onClick = {
                                onValueChange(item)
                                expanded = false
                            },
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp)
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CollaboratorFormPage(
    collaborator: Collaborator?,
    allCollaborators: List<Collaborator>,
    sectors: List<Sector> = emptyList(),
    roles: List<Role> = emptyList(),
    onAddNewSector: (String) -> Unit = {},
    onAddNewRole: (String) -> Unit = {},
    onNavigateToAuxiliary: (Int) -> Unit = {},
    onDismiss: () -> Unit,
    onSave: (
        name: String,
        role: String,
        cpf: String,
        phone: String,
        admissionDate: String,
        status: String,
        gender: String,
        birthDate: String,
        registration: String,
        sector: String
    ) -> Unit
) {
    val isDark = LocalIsDarkTheme.current
    val bgCol = if (isDark) Color(0xFF0F172A) else Color(0xFFF8F9FA)
    val surfaceCol = if (isDark) Color(0xFF1E293B) else Color.White
    val textPrimary = if (isDark) Color.White else Color(0xFF1E293B)
    val textSecondary = if (isDark) Color(0xFF94A3B8) else Color(0xFF64748B)
    val primaryCol = if (isDark) Color(0xFF2DD4BF) else Color(0xFF129E91)
    val borderCol = if (isDark) Color(0xFF334155) else Color(0xFFE2E8F0)
    val dividerCol = if (isDark) Color(0xFF334155) else Color(0xFFE2E8F0)

    val personalHeaderBg = if (isDark) Color(0xFF2E1B4E) else Color(0xFFF3EDF7)
    val personalHeaderTint = if (isDark) Color(0xFFC084FC) else Color(0xFF6750A4)

    val professionalHeaderBg = if (isDark) Color(0xFF132D2E) else Color(0xFFE5F4F1)
    val professionalHeaderTint = if (isDark) Color(0xFF2DD4BF) else Color(0xFF129E91)

    var name by remember { mutableStateOf(collaborator?.name ?: "") }
    var role by remember { mutableStateOf(collaborator?.role ?: "") }
    var cpf by remember { mutableStateOf(collaborator?.cpf?.replace("000.000.000-00", "") ?: "") }
    var phone by remember { mutableStateOf(collaborator?.phone ?: "") }
    var admissionDate by remember { mutableStateOf(collaborator?.admissionDate ?: "") }
    var status by remember { mutableStateOf(collaborator?.status ?: "Ativo") }
    var gender by remember { mutableStateOf(collaborator?.gender ?: "") }
    var birthDate by remember { mutableStateOf(collaborator?.birthDate ?: "") }
    var registration by remember { mutableStateOf(collaborator?.registration ?: "") }
    var sector by remember { mutableStateOf(collaborator?.sector ?: "") }

    var errorText by remember { mutableStateOf("") }
    val statuses = listOf("Ativo", "Inativo")

    var showAddCargoDialog by remember { mutableStateOf(false) }
    var newCargoText by remember { mutableStateOf("") }

    var showAddSetorDialog by remember { mutableStateOf(false) }
    var newSetorText by remember { mutableStateOf("") }

    val existingRoles = remember(allCollaborators, roles) {
        val fromCollabs = allCollaborators.map { it.role }.filter { it.isNotBlank() }
        val fromDb = roles.map { it.name }
        (fromCollabs + fromDb).filter { it.isNotBlank() }.distinct().sorted()
    }
    val existingSectors = remember(allCollaborators, sectors) {
        val fromCollabs = allCollaborators.map { it.sector }.filter { it.isNotBlank() }
        val fromDb = sectors.map { it.name }
        (fromCollabs + fromDb).filter { it.isNotBlank() }.distinct().sorted()
    }

    val focusManager = androidx.compose.ui.platform.LocalFocusManager.current
    val scrollState = rememberScrollState()
    if (scrollState.isScrollInProgress) {
        focusManager.clearFocus()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(bgCol)
            .pointerInput(Unit) {
                detectTapGestures(onTap = {
                    focusManager.clearFocus()
                })
            }
    ) {
        // Modern top bar styled perfectly to match the details top bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .background(surfaceCol)
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Left back button - light rounded corner container with deep teal icon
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

            // Left-aligned title matching the requested case and styling
            Text(
                text = if (collaborator != null) "Editar colaborador" else "Cadastrar colaborador",
                color = textPrimary,
                fontSize = 16.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.weight(1f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            // Right Check button matching topbar visual elegance, same style as back button
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(if (isDark) Color(0xFF334155) else Color(0xFFF1F5F9))
                    .clickable {
                        if (name.isBlank()) {
                            errorText = "Aviso: O nome completo é obrigatório!"
                        } else if (role.isBlank()) {
                            errorText = "Preencha todos os campos obrigatórios (*)"
                        } else {
                            val cleanCpf = if (cpf.trim() == "000.000.000-00") "" else cpf.trim()
                            onSave(name, role, cleanCpf, phone, admissionDate, status, gender, birthDate, registration, sector)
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

        // Scrollable container for Form fields
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(scrollState)
                .padding(horizontal = 20.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                // Custom pill divider for PERSONAL INFO
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .background(personalHeaderBg)
                        .padding(horizontal = 10.dp, vertical = 6.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.AccountBox,
                            contentDescription = null,
                            tint = personalHeaderTint,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "DADOS PESSOAIS",
                            color = personalHeaderTint,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.testTag("personal_info_section")
                        )
                    }
                }

                // Nome Completo
                OutlinedTextField(
                    value = name,
                    onValueChange = {
                        name = it
                        if (it.isNotBlank()) errorText = ""
                    },
                    label = { Text("Nome Completo*", fontSize = 11.sp) },
                    placeholder = { Text("Ex: João Silva Costa", fontSize = 12.sp) },
                    leadingIcon = {
                        Icon(Icons.Default.Person, contentDescription = null, modifier = Modifier.size(20.dp))
                    },
                    singleLine = true,
                    isError = name.isBlank() && errorText.isNotEmpty(),
                    textStyle = androidx.compose.ui.text.TextStyle(fontSize = 13.sp),
                    shape = RoundedCornerShape(16.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = personalHeaderTint,
                        unfocusedBorderColor = borderCol,
                        focusedLabelColor = personalHeaderTint,
                        unfocusedLabelColor = textSecondary,
                        focusedContainerColor = surfaceCol,
                        unfocusedContainerColor = surfaceCol,
                        focusedLeadingIconColor = personalHeaderTint,
                        unfocusedLeadingIconColor = textSecondary,
                        focusedTextColor = textPrimary,
                        unfocusedTextColor = textPrimary
                    ),
                    modifier = Modifier.fillMaxWidth().testTag("collaborator_name_input")
                )
            }

            // Gênero
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "Gênero",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = textSecondary
                )
                val genderOptions = listOf("Masculino", "Feminino", "Outro")
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    genderOptions.forEach { option ->
                        val isSelected = gender == option
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (isSelected) (if (isDark) Color(0xFF4C1D95) else Color(0xFFEADDFF)) else surfaceCol)
                                .border(
                                    width = 1.dp,
                                    color = if (isSelected) personalHeaderTint else borderCol,
                                    shape = RoundedCornerShape(12.dp)
                                )
                                .clickable { gender = option }
                                .padding(vertical = 6.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = option,
                                fontSize = 11.sp,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                color = if (isSelected) (if (isDark) Color(0xFFF3E8FF) else Color(0xFF21005D)) else textPrimary
                            )
                        }
                    }
                }
            }

            // Data de Nascimento
            DatePickerField(
                label = "Data de Nascimento",
                value = birthDate,
                onValueChange = { birthDate = it },
                leadingIcon = Icons.Default.Cake,
                focusColor = personalHeaderTint
            )

            // CPF
            OutlinedTextField(
                value = cpf,
                onValueChange = { cpf = it },
                label = { Text("CPF", fontSize = 11.sp) },
                placeholder = { Text("123.456.789-00", fontSize = 12.sp) },
                leadingIcon = {
                    Icon(Icons.Default.Fingerprint, contentDescription = null, modifier = Modifier.size(20.dp))
                },
                singleLine = true,
                textStyle = androidx.compose.ui.text.TextStyle(fontSize = 13.sp),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                shape = RoundedCornerShape(16.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = personalHeaderTint,
                    unfocusedBorderColor = borderCol,
                    focusedLabelColor = personalHeaderTint,
                    unfocusedLabelColor = textSecondary,
                    focusedContainerColor = surfaceCol,
                    unfocusedContainerColor = surfaceCol,
                    focusedLeadingIconColor = personalHeaderTint,
                    unfocusedLeadingIconColor = textSecondary,
                    focusedTextColor = textPrimary,
                    unfocusedTextColor = textPrimary
                ),
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(8.dp)) // Extra spacing to separate personal info from professional info

            // Custom pill divider for PROFESSIONAL INFO
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(8.dp))
                    .background(professionalHeaderBg)
                    .padding(horizontal = 10.dp, vertical = 8.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.BusinessCenter,
                        contentDescription = null,
                        tint = professionalHeaderTint,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "DADOS PROFISSIONAIS",
                        color = professionalHeaderTint,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            // Matrícula
            OutlinedTextField(
                value = registration,
                onValueChange = { registration = it },
                label = { Text("Matrícula", fontSize = 11.sp) },
                placeholder = { Text("Ex: 4092-A", fontSize = 12.sp) },
                leadingIcon = {
                    Icon(Icons.Default.Tag, contentDescription = null, modifier = Modifier.size(20.dp))
                },
                singleLine = true,
                textStyle = androidx.compose.ui.text.TextStyle(fontSize = 13.sp),
                shape = RoundedCornerShape(16.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = professionalHeaderTint,
                    unfocusedBorderColor = borderCol,
                    focusedLabelColor = professionalHeaderTint,
                    unfocusedLabelColor = textSecondary,
                    focusedContainerColor = surfaceCol,
                    unfocusedContainerColor = surfaceCol,
                    focusedLeadingIconColor = professionalHeaderTint,
                    unfocusedLeadingIconColor = textSecondary,
                    focusedTextColor = textPrimary,
                    unfocusedTextColor = textPrimary
                ),
                modifier = Modifier.fillMaxWidth()
            )

            // Cargo / Função
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                DropdownSelectionField(
                    label = "Cargo / Função*",
                    value = role,
                    onValueChange = { role = it },
                    existingItems = existingRoles,
                    emptyPromptText = "",
                    placeholderText = "Ex: Técnico de Edificações",
                    leadingIcon = Icons.Default.Work
                )
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(
                        onClick = {
                            newCargoText = ""
                            showAddCargoDialog = true
                        },
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                        modifier = Modifier.height(30.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Add,
                            contentDescription = null,
                            modifier = Modifier.size(14.dp),
                            tint = if (isDark) Color(0xFFC084FC) else Color(0xFF6750A4)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "Adicionar novo cargo",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (isDark) Color(0xFFC084FC) else Color(0xFF6750A4)
                        )
                    }
                }
            }

            // Setor
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                DropdownSelectionField(
                    label = "Setor",
                    value = sector,
                    onValueChange = { sector = it },
                    existingItems = existingSectors,
                    emptyPromptText = "",
                    placeholderText = "Ex: Produção, Administrativo",
                    leadingIcon = Icons.Default.Business
                )
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(
                        onClick = {
                            newSetorText = ""
                            showAddSetorDialog = true
                        },
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                        modifier = Modifier.height(30.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Add,
                            contentDescription = null,
                            modifier = Modifier.size(14.dp),
                            tint = professionalHeaderTint
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "Adicionar novo setor",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = professionalHeaderTint
                        )
                    }
                }
            }

            // Data de Admissão
            DatePickerField(
                label = "Data de Admissão",
                value = admissionDate,
                onValueChange = { admissionDate = it },
                leadingIcon = Icons.Default.Event,
                focusColor = professionalHeaderTint
            )

            // Telefone / Contato
            OutlinedTextField(
                value = phone,
                onValueChange = { phone = it },
                label = { Text("Telefone / Contato", fontSize = 11.sp) },
                placeholder = { Text("(00) 00000-0000", fontSize = 12.sp) },
                leadingIcon = {
                    Icon(Icons.Default.Phone, contentDescription = null, modifier = Modifier.size(20.dp))
                },
                singleLine = true,
                textStyle = androidx.compose.ui.text.TextStyle(fontSize = 13.sp),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                shape = RoundedCornerShape(16.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = professionalHeaderTint,
                    unfocusedBorderColor = borderCol,
                    focusedLabelColor = professionalHeaderTint,
                    unfocusedLabelColor = textSecondary,
                    focusedContainerColor = surfaceCol,
                    unfocusedContainerColor = surfaceCol,
                    focusedLeadingIconColor = professionalHeaderTint,
                    unfocusedLeadingIconColor = textSecondary,
                    focusedTextColor = textPrimary,
                    unfocusedTextColor = textPrimary
                ),
                modifier = Modifier.fillMaxWidth()
            )

            // Improved Operational Status Design
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Situação Operacional",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = textSecondary
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    val statusOptions = listOf(
                        Pair("Ativo", Icons.Default.CheckCircle),
                        Pair("Inativo", Icons.Default.Cancel)
                    )
                    statusOptions.forEach { (term, icon) ->
                        val isSelected = status == term
                        val activeColor = if (term == "Ativo") Color(0xFF129E91) else Color(0xFFDC2626)
                        val activeBg = if (term == "Ativo") (if (isDark) Color(0xFF134E4A) else Color(0xFFE5F4F1)) else (if (isDark) Color(0xFF451A1A) else Color(0xFFFEF2F2))
                        val itemBg = if (isSelected) activeBg else surfaceCol
                        val itemBorderCol = if (isSelected) activeColor else borderCol

                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { status = term }
                                .border(1.5.dp, itemBorderCol, RoundedCornerShape(12.dp)),
                            color = itemBg
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(horizontal = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                Icon(
                                    imageVector = icon,
                                    contentDescription = null,
                                    tint = if (isSelected) activeColor else textSecondary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = term,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isSelected) activeColor else textPrimary
                                )
                            }
                        }
                    }
                }
            }

            if (errorText.isNotEmpty()) {
                Text(
                    text = errorText,
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(top = 4.dp)
                )
            }

            Spacer(modifier = Modifier.height(40.dp))
        }
    }

    // Modal Dialog para Cadastrar Novo Cargo
    if (showAddCargoDialog) {
        val modalBg = if (isDark) Color(0xFF1E293B) else Color.White
        val modalBorder = if (isDark) Color(0xFF334155) else Color(0xFFE2E8F0)
        val primaryAccent = if (isDark) Color(0xFF3B82F6) else Color(0xFF2563EB)
        val iconCircleBg = if (isDark) Color(0xFF334155) else Color(0xFFF1F5F9)
        val iconTint = if (isDark) Color(0xFF94A3B8) else Color(0xFF64748B)

        Dialog(onDismissRequest = { showAddCargoDialog = false }) {
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = modalBg,
                border = BorderStroke(1.dp, modalBorder),
                tonalElevation = 6.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp)
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(iconCircleBg),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Work,
                                contentDescription = null,
                                tint = iconTint,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Text(
                            text = "Novo Cargo / Função",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = textPrimary
                        )
                    }

                    OutlinedTextField(
                        value = newCargoText,
                        onValueChange = { newCargoText = it },
                        label = { Text("Nome do Cargo", fontSize = 11.sp) },
                        placeholder = { Text("Ex: Soldador...", fontSize = 12.sp) },
                        singleLine = true,
                        textStyle = androidx.compose.ui.text.TextStyle(fontSize = 13.sp),
                        shape = RoundedCornerShape(14.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = primaryAccent,
                            unfocusedBorderColor = modalBorder,
                            focusedLabelColor = primaryAccent,
                            unfocusedLabelColor = textSecondary,
                            focusedContainerColor = modalBg,
                            unfocusedContainerColor = modalBg,
                            focusedTextColor = textPrimary,
                            unfocusedTextColor = textPrimary
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TextButton(
                            onClick = { showAddCargoDialog = false }
                        ) {
                            Text("Cancelar", color = textSecondary, fontSize = 13.sp)
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Button(
                            onClick = {
                                if (newCargoText.isNotBlank()) {
                                    val trimmed = newCargoText.trim()
                                    onAddNewRole(trimmed)
                                    role = trimmed
                                    newCargoText = ""
                                    showAddCargoDialog = false
                                }
                            },
                            enabled = newCargoText.isNotBlank(),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = primaryAccent
                            )
                        ) {
                            Icon(
                                imageVector = Icons.Default.Add,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Salvar Cargo", fontSize = 13.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }

    // Modal Dialog para Cadastrar Novo Setor
    if (showAddSetorDialog) {
        val modalBg = if (isDark) Color(0xFF1E293B) else Color.White
        val modalBorder = if (isDark) Color(0xFF334155) else Color(0xFFE2E8F0)
        val primaryAccent = if (isDark) Color(0xFF3B82F6) else Color(0xFF2563EB)
        val iconCircleBg = if (isDark) Color(0xFF334155) else Color(0xFFF1F5F9)
        val iconTint = if (isDark) Color(0xFF94A3B8) else Color(0xFF64748B)

        Dialog(onDismissRequest = { showAddSetorDialog = false }) {
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = modalBg,
                border = BorderStroke(1.dp, modalBorder),
                tonalElevation = 6.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp)
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(iconCircleBg),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Business,
                                contentDescription = null,
                                tint = iconTint,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Text(
                            text = "Novo Setor",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = textPrimary
                        )
                    }

                    OutlinedTextField(
                        value = newSetorText,
                        onValueChange = { newSetorText = it },
                        label = { Text("Nome do Setor", fontSize = 11.sp) },
                        placeholder = { Text("Ex: Produção...", fontSize = 12.sp) },
                        singleLine = true,
                        textStyle = androidx.compose.ui.text.TextStyle(fontSize = 13.sp),
                        shape = RoundedCornerShape(14.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = primaryAccent,
                            unfocusedBorderColor = modalBorder,
                            focusedLabelColor = primaryAccent,
                            unfocusedLabelColor = textSecondary,
                            focusedContainerColor = modalBg,
                            unfocusedContainerColor = modalBg,
                            focusedTextColor = textPrimary,
                            unfocusedTextColor = textPrimary
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TextButton(
                            onClick = { showAddSetorDialog = false }
                        ) {
                            Text("Cancelar", color = textSecondary, fontSize = 13.sp)
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Button(
                            onClick = {
                                if (newSetorText.isNotBlank()) {
                                    val trimmed = newSetorText.trim()
                                    onAddNewSector(trimmed)
                                    sector = trimmed
                                    newSetorText = ""
                                    showAddSetorDialog = false
                                }
                            },
                            enabled = newSetorText.isNotBlank(),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = primaryAccent
                            )
                        ) {
                            Icon(
                                imageVector = Icons.Default.Add,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Salvar Setor", fontSize = 13.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}

// 3. COLLABORATOR DETAILS & PDF EXPORT DOSSIER
@Composable
fun CollaboratorDetailsPage(
    collaborator: Collaborator,
    occurrences: List<Occurrence>,
    trainings: List<Training>,
    collaboratorTrainings: List<CollaboratorTraining>,
    onDismiss: () -> Unit,
    onExportPdf: () -> Unit,
    onEditClick: (Collaborator) -> Unit,
    onDeleteClick: (Collaborator) -> Unit,
    onOccurrenceClick: (Occurrence) -> Unit,
    onOpenTimeline: (Collaborator) -> Unit = {}
) {
    val isDark = LocalIsDarkTheme.current
    val bgCol = if (isDark) Color(0xFF0F172A) else Color(0xFFF8F9FA)
    val surfaceCol = if (isDark) Color(0xFF1E293B) else Color.White
    val textPrimary = if (isDark) Color.White else Color(0xFF1E293B)
    val textSecondary = if (isDark) Color(0xFF94A3B8) else Color(0xFF64748B)
    val primaryCol = if (isDark) Color(0xFF2DD4BF) else Color(0xFF129E91)
    val borderCol = if (isDark) Color(0xFF334155) else Color(0xFFE2E8F0)
    val dividerCol = if (isDark) Color(0xFF334155) else Color(0xFFE2E8F0)

    val personalHeaderBg = if (isDark) Color(0xFF2E1B4E) else Color(0xFFF3EDF7)
    val personalHeaderTint = if (isDark) Color(0xFFC084FC) else Color(0xFF6750A4)

    var selectedRecordDetails by remember { mutableStateOf<CollaboratorTraining?>(null) }
    var occurrencesExpanded by remember { mutableStateOf(true) }
    var trainingsExpanded by remember { mutableStateOf(true) }

    val collabRecords = remember(collaboratorTrainings, collaborator.collaboratorId) {
        collaboratorTrainings.filter { it.collaboratorId == collaborator.collaboratorId }
    }
    val todayDbString = remember { SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(java.util.Date()) }
    val in30DaysDbString = remember {
        val cal = java.util.Calendar.getInstance()
        cal.add(java.util.Calendar.DAY_OF_YEAR, 30)
        SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(cal.time)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(bgCol)
    ) {
        // Modern white top app bar matching the exact layout in the image
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .background(surfaceCol)
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Left back button - light rounded corner container with deep teal icon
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

            // Left-aligned title matching the requested case and styling
            Text(
                text = "Detalhes do colaborador",
                color = textPrimary,
                fontSize = 16.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.weight(1f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            // Actions Menu button (trailing dots icon in dark teal)
            var menuExpanded by remember { mutableStateOf(false) }
            Box(
                contentAlignment = Alignment.Center
            ) {
                IconButton(
                    onClick = { menuExpanded = true },
                    modifier = Modifier.size(32.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.MoreVert,
                        contentDescription = "Menu de Ações",
                        tint = primaryCol,
                        modifier = Modifier.size(20.dp)
                    )
                }

                DropdownMenu(
                    expanded = menuExpanded,
                    onDismissRequest = { menuExpanded = false },
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(surfaceCol)
                        .border(1.dp, borderCol, RoundedCornerShape(12.dp))
                ) {
                    DropdownMenuItem(
                        text = { Text("Linha do Tempo", color = textPrimary, fontWeight = FontWeight.SemiBold) },
                        onClick = {
                            menuExpanded = false
                            onOpenTimeline(collaborator)
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Default.Timeline,
                                contentDescription = null,
                                tint = primaryCol,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    )

                    DropdownMenuItem(
                        text = { Text("Gerar PDF", color = textPrimary, fontWeight = FontWeight.Medium) },
                        onClick = {
                            menuExpanded = false
                            onExportPdf()
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Default.PictureAsPdf,
                                contentDescription = null,
                                tint = if (isDark) Color(0xFFC084FC) else Color(0xFF129E91),
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    )

                    DropdownMenuItem(
                        text = { Text("Editar", color = textPrimary, fontWeight = FontWeight.Medium) },
                        onClick = {
                            menuExpanded = false
                            onEditClick(collaborator)
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Default.Edit,
                                contentDescription = null,
                                tint = if (isDark) Color(0xFF2DD4BF) else Color(0xFF129E91),
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    )

                    HorizontalDivider(color = dividerCol.copy(alpha = 0.5f), thickness = 1.dp)

                    DropdownMenuItem(
                        text = { Text("Excluir", color = Color(0xFFDC2626), fontWeight = FontWeight.Bold) },
                        onClick = {
                            menuExpanded = false
                            onDeleteClick(collaborator)
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Default.Delete,
                                contentDescription = null,
                                tint = Color(0xFFDC2626),
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    )
                }
            }
        }
        HorizontalDivider(color = dividerCol, thickness = 1.dp)

        // Scrollable content of the details page
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Card 1: Main profile card with beautiful styling
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = surfaceCol),
                border = BorderStroke(1.dp, borderCol)
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = collaborator.name,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                                color = textPrimary
                            )
                        }

                        val activeColor = if (collaborator.status == "Ativo") (if (isDark) Color(0xFF4ADE80) else Color(0xFF129E91)) else (if (isDark) Color(0xFFF87171) else Color(0xFFDC2626))
                        val activeBg = if (collaborator.status == "Ativo") (if (isDark) Color(0xFF132D2E) else Color(0xFFE5F4F1)) else (if (isDark) Color(0xFF4A1A1A) else Color(0xFFFEF2F2))
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(activeBg)
                                .border(1.dp, activeColor.copy(alpha = 0.4f), RoundedCornerShape(8.dp))
                                .padding(horizontal = 10.dp, vertical = 4.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(6.dp)
                                        .background(activeColor, CircleShape)
                                )
                                Text(
                                    text = collaborator.status,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = activeColor
                                )
                            }
                        }
                    }

                    HorizontalDivider(color = dividerCol.copy(alpha = 0.5f), thickness = 1.dp)

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Icon(Icons.Default.Work, contentDescription = null, tint = primaryCol, modifier = Modifier.size(14.dp))
                                Text(
                                    text = "CARGO",
                                    fontSize = 10.sp,
                                    color = textSecondary,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = collaborator.role,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                color = textPrimary
                            )
                        }
                        if (collaborator.sector.isNotEmpty()) {
                            Column(modifier = Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Icon(Icons.Default.Business, contentDescription = null, tint = primaryCol, modifier = Modifier.size(14.dp))
                                    Text(
                                        text = "SETOR",
                                        fontSize = 10.sp,
                                        color = textSecondary,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = collaborator.sector,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = textPrimary
                                )
                            }
                        }
                    }

                    HorizontalDivider(color = dividerCol.copy(alpha = 0.5f), thickness = 1.dp)

                    Button(
                        onClick = { onOpenTimeline(collaborator) },
                        modifier = Modifier.fillMaxWidth().height(42.dp).testTag("collab_timeline_btn"),
                        colors = ButtonDefaults.buttonColors(containerColor = primaryCol),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Icon(Icons.Default.Timeline, contentDescription = null, modifier = Modifier.size(18.dp), tint = Color.White)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Acessar linha do tempo", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = Color.White)
                    }
                }
            }

            // Card 2: Technical/Personal Details Table
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = surfaceCol),
                border = BorderStroke(1.dp, borderCol)
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Text(
                        text = "Dados Cadastrais",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = textPrimary
                    )

                    HorizontalDivider(color = dividerCol.copy(alpha = 0.5f), thickness = 1.dp)

                    // Grid-like list of details (2-column layout)
                    val detailsList = listOfNotNull(
                        Triple(Icons.Default.Fingerprint, "CPF*", collaborator.cpf),
                        if (collaborator.registration.isNotEmpty()) Triple(Icons.Default.Tag, "Matrícula", collaborator.registration) else null,
                        Triple(Icons.Default.DateRange, "Data de Admissão*", collaborator.admissionDate),
                        if (collaborator.birthDate.isNotEmpty()) Triple(Icons.Default.DateRange, "Data de Nascimento", collaborator.birthDate) else null,
                        if (collaborator.gender.isNotEmpty()) Triple(Icons.Default.People, "Gênero", collaborator.gender) else null,
                        if (collaborator.phone.isNotEmpty()) Triple(Icons.Default.Phone, "Telefone / Contato", collaborator.phone) else null
                    )

                    val chunks = detailsList.chunked(2)
                    chunks.forEach { rowItems ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            rowItems.forEach { (icon, label, value) ->
                                Row(
                                    modifier = Modifier.weight(1f),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(32.dp)
                                            .background(if (isDark) Color(0xFF132D2E) else Color(0xFFE5F4F1), CircleShape),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = icon,
                                            contentDescription = null,
                                            tint = primaryCol,
                                            modifier = Modifier.size(15.dp)
                                        )
                                    }
                                    Column {
                                        Text(
                                            text = label,
                                            fontSize = 9.sp,
                                            color = textSecondary,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = value,
                                            fontSize = 12.sp,
                                            color = textPrimary,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                            if (rowItems.size < 2) {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }
            }

            // Card 4: Capacitações / Treinamentos Realizados
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = surfaceCol),
                border = BorderStroke(1.dp, borderCol)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { trainingsExpanded = !trainingsExpanded },
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(26.dp)
                                    .background(if (isDark) Color(0xFF064E3B) else Color(0xFFE5F4F1), CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.School,
                                    contentDescription = null,
                                    tint = primaryCol,
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                            Text(
                                text = "Treinamentos Realizados",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                color = textPrimary
                            )
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(if (collabRecords.isEmpty()) (if (isDark) Color(0xFF334155) else Color(0xFFF1F5F9)) else (if (isDark) Color(0xFF064E3B) else Color(0xFFE5F4F1)))
                                    .padding(horizontal = 6.dp, vertical = 2.dp)
                            ) {
                                Text(
                                    text = "${collabRecords.size} ${if (collabRecords.size == 1) "reg." else "regs."}",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (collabRecords.isEmpty()) textSecondary else primaryCol
                                )
                            }
                            Icon(
                                imageVector = if (trainingsExpanded) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                                contentDescription = if (trainingsExpanded) "Contrair" else "Expandir",
                                tint = textSecondary,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                    }

                    if (trainingsExpanded) {
                        HorizontalDivider(color = dividerCol, thickness = 1.dp)

                        if (collabRecords.isEmpty()) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 16.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "Nenhum treinamento vinculado.",
                                    color = textSecondary,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Medium
                                )
                            }
                        } else {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                collabRecords.forEach { record ->
                                    val trainingCourse = trainings.find { it.trainingId == record.trainingId }
                                    if (trainingCourse != null) {
                                        val isExpired = com.example.ui.screens.isDateExpired(record.expirationDate)
                                        val isExpiring = com.example.ui.screens.isDateExpiringSoon(record.expirationDate, 30)

                                        val statusLabel = when {
                                            isExpired -> "Vencido"
                                            isExpiring -> "Vencendo"
                                            else -> "Válido"
                                        }
                                        val statusBg = when {
                                            isExpired -> (if (isDark) Color(0xFF7F1D1D) else Color(0xFFFEF2F2))
                                            isExpiring -> (if (isDark) Color(0xFF78350F) else Color(0xFFFFF7ED))
                                            else -> (if (isDark) Color(0xFF064E3B) else Color(0xFFECFDF5))
                                        }
                                        val statusColor = when {
                                            isExpired -> Color(0xFFEF4444)
                                            isExpiring -> (if (isDark) Color(0xFFFBBF24) else Color(0xFFC2410C))
                                            else -> (if (isDark) Color(0xFF34D399) else Color(0xFF10B981))
                                        }

                                        Column(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(12.dp))
                                                .background(if (isDark) Color(0xFF1E293B) else Color(0xFFF8F9FA))
                                                .border(1.dp, borderCol, RoundedCornerShape(12.dp))
                                                .clickable { selectedRecordDetails = record }
                                                .padding(12.dp),
                                            verticalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Text(
                                                    text = trainingCourse.name,
                                                    fontSize = 13.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = textPrimary
                                                )
                                                Box(
                                                    modifier = Modifier
                                                        .clip(RoundedCornerShape(4.dp))
                                                        .background(statusBg)
                                                        .padding(horizontal = 6.dp, vertical = 2.dp)
                                                ) {
                                                    Text(
                                                        text = statusLabel,
                                                        fontSize = 8.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        color = statusColor
                                                    )
                                                }
                                            }

                                            HorizontalDivider(color = dividerCol, thickness = 0.5.dp)

                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween
                                            ) {
                                                Text(
                                                    text = "Norma: ${trainingCourse.nr}",
                                                    fontSize = 11.sp,
                                                    color = textSecondary,
                                                    fontWeight = FontWeight.Medium
                                                )
                                                Text(
                                                    text = "Vencimento: ${com.example.ui.screens.formatDbToBrDate(record.expirationDate)}",
                                                    fontSize = 11.sp,
                                                    color = statusColor,
                                                    fontWeight = FontWeight.Bold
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

            // Card 3: Accident history right at the bottom
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = surfaceCol),
                border = BorderStroke(1.dp, borderCol)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { occurrencesExpanded = !occurrencesExpanded },
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(26.dp)
                                    .background(if (isDark) Color(0xFF7F1D1D) else Color(0xFFFEF2F2), CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Warning,
                                    contentDescription = null,
                                    tint = Color(0xFFEF4444),
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                            Text(
                                text = "Histórico de Ocorrências",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                color = textPrimary
                            )
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            // Badge of occurrence count
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(if (occurrences.isEmpty()) (if (isDark) Color(0xFF334155) else Color(0xFFF1F5F9)) else (if (isDark) Color(0xFF7F1D1D) else Color(0xFFFEF2F2)))
                                    .padding(horizontal = 6.dp, vertical = 2.dp)
                            ) {
                                Text(
                                    text = "${occurrences.size} ${if (occurrences.size == 1) "reg." else "regs."}",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (occurrences.isEmpty()) textSecondary else Color(0xFFEF4444)
                                )
                            }
                            Icon(
                                imageVector = if (occurrencesExpanded) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                                contentDescription = if (occurrencesExpanded) "Contrair" else "Expandir",
                                tint = textSecondary,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                    }

                    if (occurrencesExpanded) {
                        HorizontalDivider(color = dividerCol, thickness = 1.dp)

                        if (occurrences.isEmpty()) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 16.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text(
                                        text = "Nenhum acidente ou registro vinculado.",
                                        color = textSecondary,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Medium
                                    )
                                    Text(
                                        text = "Sem ocorrências registradas.",
                                        color = textSecondary.copy(alpha = 0.8f),
                                        fontSize = 10.sp,
                                        textAlign = TextAlign.Center
                                    )
                                }
                            }
                        } else {
                            Column(
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                occurrences.forEach { occ ->
                                    val isGrave = occ.severity == "Grave" || occ.severity == "Fatal"
                                    val statusColor = if (occ.status == "Resolvido" || occ.status == "Concluído") (if (isDark) Color(0xFF4ADE80) else Color(0xFF16A34A)) else (if (isDark) Color(0xFFFBBF24) else Color(0xFFD97706))
                                    val statusBg = if (occ.status == "Resolvido" || occ.status == "Concluído") (if (isDark) Color(0xFF064E3B) else Color(0xFFF0FDF4)) else (if (isDark) Color(0xFF78350F) else Color(0xFFFEF3C7))

                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(if (isDark) Color(0xFF1E293B) else Color(0xFFF8F9FA))
                                            .border(1.dp, borderCol, RoundedCornerShape(12.dp))
                                            .clickable { onOccurrenceClick(occ) }
                                            .padding(12.dp)
                                    ) {
                                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Text(
                                                    text = occ.type,
                                                    fontWeight = FontWeight.Bold,
                                                    fontSize = 13.sp,
                                                    color = textPrimary,
                                                    modifier = Modifier.weight(1f),
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Row(
                                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    // Severity badge
                                                    Box(
                                                        modifier = Modifier
                                                            .clip(RoundedCornerShape(6.dp))
                                                            .background(if (isGrave) (if (isDark) Color(0xFF7F1D1D) else Color(0xFFFEF2F2)) else (if (isDark) Color(0xFF064E3B) else Color(0xFFF0FDF4)))
                                                            .padding(horizontal = 4.dp, vertical = 2.dp)
                                                    ) {
                                                        Text(
                                                            text = occ.severity,
                                                            fontSize = 9.sp,
                                                            fontWeight = FontWeight.Bold,
                                                            color = if (isGrave) Color(0xFFEF4444) else (if (isDark) Color(0xFF4ADE80) else Color(0xFF16A34A))
                                                        )
                                                    }
                                                    // Status badge
                                                    Box(
                                                        modifier = Modifier
                                                            .clip(RoundedCornerShape(6.dp))
                                                            .background(statusBg)
                                                            .padding(horizontal = 4.dp, vertical = 2.dp)
                                                    ) {
                                                        Text(
                                                            text = occ.status,
                                                            fontSize = 9.sp,
                                                            fontWeight = FontWeight.Bold,
                                                            color = statusColor
                                                        )
                                                    }
                                                }
                                            }

                                            HorizontalDivider(color = dividerCol, thickness = 0.5.dp)

                                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                                Row(
                                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Text(
                                                        text = "📅 ${occ.date}",
                                                        fontSize = 11.sp,
                                                        color = textSecondary,
                                                        fontWeight = FontWeight.SemiBold
                                                    )
                                                    Text(
                                                        text = "⏰ ${occ.time}",
                                                        fontSize = 11.sp,
                                                        color = textSecondary,
                                                        fontWeight = FontWeight.SemiBold
                                                    )
                                                }
                                                Text(
                                                    text = "📍 ${occ.local}",
                                                    fontSize = 11.sp,
                                                    color = textSecondary,
                                                    fontWeight = FontWeight.SemiBold,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }

                                            Text(
                                                text = "Descrição: ${occ.description}",
                                                fontSize = 11.sp,
                                                color = textPrimary,
                                                lineHeight = 15.sp,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis
                                            )

                                            if (occ.actionTaken.isNotEmpty()) {
                                                Text(
                                                    text = "Ação Tomada: ${occ.actionTaken}",
                                                    fontSize = 11.sp,
                                                    color = if (isDark) Color(0xFF2DD4BF) else Color(0xFF0F766E),
                                                    fontWeight = FontWeight.Medium,
                                                    lineHeight = 15.sp,
                                                    maxLines = 2,
                                                    overflow = TextOverflow.Ellipsis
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

            Spacer(modifier = Modifier.height(40.dp))
        }
    }

    // Record Detail popup Inside CollaboratorDetailsPage
    if (selectedRecordDetails != null) {
        val record = selectedRecordDetails!!
        val trainingCourse = trainings.find { it.trainingId == record.trainingId }
        Dialog(onDismissRequest = { selectedRecordDetails = null }) {
            Card(
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = surfaceCol),
                border = BorderStroke(1.dp, borderCol),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .padding(24.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Detalhes do Treinamento",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = textPrimary
                        )
                        IconButton(onClick = { selectedRecordDetails = null }, modifier = Modifier.size(28.dp)) {
                            Icon(Icons.Default.Close, contentDescription = null, tint = textSecondary)
                        }
                    }

                    HorizontalDivider(color = dividerCol)

                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("TREINAMENTO", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = textSecondary)
                        Text(
                            text = trainingCourse?.name ?: "Desconhecido",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            color = textPrimary
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Box(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(personalHeaderBg)
                                    .padding(horizontal = 8.dp, vertical = 2.dp)
                            ) {
                                Text(
                                    text = trainingCourse?.nr ?: "",
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = personalHeaderTint
                                )
                            }
                        }
                    }

                    HorizontalDivider(color = dividerCol)

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (isDark) Color(0xFF1E293B) else Color(0xFFF8F9FA))
                            .border(1.dp, borderCol, RoundedCornerShape(12.dp))
                            .padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text("Realizado em", fontSize = 10.sp, color = textSecondary, fontWeight = FontWeight.Medium)
                            Text(com.example.ui.screens.formatDbToBrDate(record.completionDate), fontSize = 13.sp, fontWeight = FontWeight.Bold, color = textPrimary)
                        }

                        Column(horizontalAlignment = Alignment.End) {
                            Text("Expira em", fontSize = 10.sp, color = textSecondary, fontWeight = FontWeight.Medium)
                            Text(com.example.ui.screens.formatDbToBrDate(record.expirationDate), fontSize = 13.sp, fontWeight = FontWeight.Bold, color = if (isDark) Color(0xFF4ADE80) else Color(0xFF047857))
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Carga Horária", fontSize = 10.sp, color = textSecondary, fontWeight = FontWeight.Medium)
                            val displayHours = if (record.workloadHours > 0) record.workloadHours else 8
                            Text("$displayHours horas", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = textPrimary)
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Aproveitamento", fontSize = 10.sp, color = textSecondary, fontWeight = FontWeight.Medium)
                            Text(record.score.ifEmpty { "Aprovado" }, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = textPrimary)
                        }
                    }

                    val displayInstructor = record.instructor.ifEmpty { "Mário de Andrade (Técnico de Segurança)" }
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text("Instrutor Responsável", fontSize = 10.sp, color = textSecondary, fontWeight = FontWeight.Medium)
                        Text(displayInstructor, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = textPrimary)
                    }

                    if (record.observations.isNotEmpty()) {
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text("Notas do Instrutor / Observações", fontSize = 10.sp, color = textSecondary, fontWeight = FontWeight.Medium)
                            Text(
                                text = record.observations,
                                fontSize = 12.sp,
                                color = textPrimary,
                                lineHeight = 16.sp,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(if (isDark) Color(0xFF334155) else Color(0xFFF1F5F9))
                                    .padding(10.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(4.dp))

                    Button(
                        onClick = { selectedRecordDetails = null },
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(containerColor = if (isDark) Color(0xFF334155) else Color(0xFFF1F5F9), contentColor = textPrimary),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text("Voltar")
                    }
                }
            }
        }
    }
}

         // 4. OCCURRENCE FORM PAGE
@OptIn(ExperimentalComposeUiApi::class, ExperimentalMaterial3Api::class)
@Composable
fun OccurrenceFormPage(
    occurrence: Occurrence?,
    collaborators: List<Collaborator>,
    onDismiss: () -> Unit,
    onSave: (
        collabId: String,
        type: String,
        desc: String,
        date: String,
        time: String,
        local: String,
        severity: String,
        medicalAttention: Boolean,
        daysOff: Int,
        actionTaken: String,
        status: String
    ) -> Unit
) {
    val isDark = LocalIsDarkTheme.current
    val bgCol = if (isDark) Color(0xFF0F172A) else Color(0xFFF8F9FA)
    val surfaceCol = if (isDark) Color(0xFF1E293B) else Color.White
    val textPrimary = if (isDark) Color.White else Color(0xFF1E293B)
    val textSecondary = if (isDark) Color(0xFF94A3B8) else Color(0xFF64748B)
    val primaryCol = if (isDark) Color(0xFF2DD4BF) else Color(0xFF129E91)
    val borderCol = if (isDark) Color(0xFF334155) else Color(0xFFE2E8F0)
    val dividerCol = if (isDark) Color(0xFF334155) else Color(0xFFE2E8F0)

    val categoryBg = if (isDark) Color(0xFF132D2E) else Color(0xFFE5F4F1)
    val categoryBorder = if (isDark) Color(0xFF225E59) else Color(0xFFB2DFD6)
    val categoryTextTint = if (isDark) Color(0xFF2DD4BF) else Color(0xFF129E91)

    // Selection state
    var selectedCollabIndex by remember { 
        mutableStateOf(
            if (occurrence != null) collaborators.indexOfFirst { it.collaboratorId == occurrence.collaboratorId }.coerceAtLeast(0) 
            else 0
        ) 
    }
    
    var type by remember { mutableStateOf(occurrence?.type ?: "Acidente Típico") }
    var description by remember { mutableStateOf(occurrence?.description ?: "") }
    
    // Convert database date (yyyy-MM-dd) to Brazilian format (dd/MM/yyyy) for editing
    var dateString by remember { 
        mutableStateOf(
            if (occurrence != null) {
                try {
                    val parts = occurrence.date.split("-")
                    if (parts.size == 3) {
                        if (parts[0].length == 4) {
                            "${parts[2]}/${parts[1]}/${parts[0]}"
                        } else {
                            "${parts[0]}/${parts[1]}/${parts[2]}"
                        }
                    } else {
                        occurrence.date
                    }
                } catch (e: Exception) {
                    occurrence.date
                }
            } else {
                SimpleDateFormat("dd/MM/yyyy", Locale.getDefault()).format(Date())
            }
        ) 
    }
    
    var time by remember { mutableStateOf(occurrence?.time ?: SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date())) }
    var local by remember { mutableStateOf(occurrence?.local ?: "") }
    var severity by remember { mutableStateOf(occurrence?.severity ?: "Leve") }
    var medicalAttention by remember { mutableStateOf(occurrence?.medicalAttention ?: false) }
    var daysOffString by remember { mutableStateOf(occurrence?.daysOff?.toString() ?: "0") }
    var actionTaken by remember { mutableStateOf(occurrence?.actionTaken ?: "") }
    var status by remember { mutableStateOf(occurrence?.status ?: "Em análise") }

    val incidentTypes = listOf("Acidente Típico", "Incidente", "Trajeto", "Doença Ocupacional")
    val severities = listOf("Leve", "Moderado", "Grave", "Fatal")
    val statusChoices = listOf("Em análise", "Concluído")
    var errorText by remember { mutableStateOf("") }

    var showDatePickerDialog by remember { mutableStateOf(false) }

    // Intercept back actions inline and safely check for BackDispatcher context presence
    val backDispatcher = androidx.activity.compose.LocalOnBackPressedDispatcherOwner.current
    if (backDispatcher != null) {
        androidx.activity.compose.BackHandler {
            onDismiss()
        }
    }

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = bgCol
    ) {
        Column(
            modifier = Modifier.fillMaxSize()
        ) {
            // Top header bar fully aligned with the application design language
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .background(surfaceCol)
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Left Back Button styled with deep teal action color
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
                    text = if (occurrence != null) "Editar ocorrência" else "Registrar ocorrência",
                    color = textPrimary,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.weight(1f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                // Right Close Icon button
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.size(32.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Fechar",
                        tint = primaryCol,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
            HorizontalDivider(color = dividerCol, thickness = 1.dp)

            // Main Form Content Scroll
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 20.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Category Tag: "DADOS DA OCORRÊNCIA"
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .background(categoryBg)
                        .border(1.dp, categoryBorder, RoundedCornerShape(8.dp))
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Assignment,
                        contentDescription = null,
                        tint = categoryTextTint,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "DADOS DA OCORRÊNCIA",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = categoryTextTint,
                        letterSpacing = 0.5.sp
                    )
                }

                // Collaborator Selector Dropdown
                if (collaborators.isNotEmpty()) {
                    OccurrenceCollabDropdownField(
                        label = "Colaborador envolvido*",
                        value = collaborators.getOrNull(selectedCollabIndex)?.name ?: "",
                        collaborators = collaborators,
                        onSelectIndex = { selectedCollabIndex = it },
                        leadingIcon = Icons.Default.Person
                    )
                } else {
                    OutlinedTextField(
                        value = "",
                        onValueChange = {},
                        readOnly = true,
                        enabled = false,
                        label = { Text("Colaborador envolvido*", fontSize = 11.sp) },
                        placeholder = { Text("Sem colaboradores disponíveis", fontSize = 13.sp) },
                        textStyle = TextStyle(fontSize = 13.sp, color = textPrimary),
                        leadingIcon = { Icon(Icons.Default.Person, contentDescription = null, tint = textSecondary) },
                        shape = RoundedCornerShape(16.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = primaryCol,
                            unfocusedBorderColor = borderCol,
                            focusedContainerColor = surfaceCol,
                            unfocusedContainerColor = surfaceCol,
                            disabledContainerColor = surfaceCol,
                            disabledBorderColor = borderCol
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                // Incident Type selection representation
                OccurrenceDropdownField(
                    label = "Tipo de Ocorrência*",
                    value = type,
                    options = incidentTypes,
                    onValueChange = { type = it },
                    leadingIcon = Icons.Default.ReportProblem
                )

                // Case Severity dropdown representation
                OccurrenceDropdownField(
                    label = "Gravidade do Caso*",
                    value = severity,
                    options = severities,
                    onValueChange = { severity = it },
                    leadingIcon = Icons.Default.Warning
                )

                // Custom double-input Date field allowing manual typing OR selecting via Calendar action
                OutlinedTextField(
                    value = dateString,
                    onValueChange = { dateString = it },
                    label = { Text("Data (DD/MM/AAAA)*", fontSize = 11.sp) },
                    placeholder = { Text("Ex: 27/05/2026", fontSize = 13.sp) },
                    textStyle = TextStyle(fontSize = 13.sp, color = textPrimary),
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Default.DateRange,
                            contentDescription = null,
                            tint = primaryCol
                        )
                    },
                    trailingIcon = {
                        IconButton(onClick = { showDatePickerDialog = true }) {
                            Icon(
                                imageVector = Icons.Default.CalendarMonth,
                                contentDescription = "Abrir calendário",
                                tint = primaryCol,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    },
                    shape = RoundedCornerShape(16.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = primaryCol,
                        unfocusedBorderColor = borderCol,
                        focusedLabelColor = primaryCol,
                        unfocusedLabelColor = textSecondary,
                        focusedContainerColor = surfaceCol,
                        unfocusedContainerColor = surfaceCol,
                        focusedTextColor = textPrimary,
                        unfocusedTextColor = textPrimary
                    ),
                    modifier = Modifier.fillMaxWidth()
                )

                // Time Input representation
                OutlinedTextField(
                    value = time,
                    onValueChange = { time = it },
                    label = { Text("Horário (HH:MM)*", fontSize = 11.sp) },
                    placeholder = { Text("Ex: 14:30", fontSize = 13.sp) },
                    textStyle = TextStyle(fontSize = 13.sp, color = textPrimary),
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Default.Timer,
                            contentDescription = null,
                            tint = primaryCol
                        )
                    },
                    shape = RoundedCornerShape(16.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = primaryCol,
                        unfocusedBorderColor = borderCol,
                        focusedLabelColor = primaryCol,
                        unfocusedLabelColor = textSecondary,
                        focusedContainerColor = surfaceCol,
                        unfocusedContainerColor = surfaceCol,
                        focusedTextColor = textPrimary,
                        unfocusedTextColor = textPrimary
                    ),
                    modifier = Modifier.fillMaxWidth()
                )

                // Sector / Accurate Location
                OutlinedTextField(
                    value = local,
                    onValueChange = { local = it },
                    label = { Text("Setor / Localização Exata*", fontSize = 11.sp) },
                    placeholder = { Text("Ex: Almoxarifado, Linha de Corte", fontSize = 13.sp) },
                    textStyle = TextStyle(fontSize = 13.sp, color = textPrimary),
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Default.LocationOn,
                            contentDescription = null,
                            tint = primaryCol
                        )
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = primaryCol,
                        unfocusedBorderColor = borderCol,
                        focusedLabelColor = primaryCol,
                        unfocusedLabelColor = textSecondary,
                        focusedContainerColor = surfaceCol,
                        unfocusedContainerColor = surfaceCol,
                        focusedTextColor = textPrimary,
                        unfocusedTextColor = textPrimary
                    ),
                    modifier = Modifier.fillMaxWidth()
                )

                // Category Tag: "DETALHES DO IMPACTO E CONTROLE"
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .background(categoryBg)
                        .border(1.dp, categoryBorder, RoundedCornerShape(8.dp))
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.MedicalServices,
                        contentDescription = null,
                        tint = categoryTextTint,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "DETALHES DO IMPACTO E CONTROLE",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = categoryTextTint,
                        letterSpacing = 0.5.sp
                    )
                }

                // Impact Row: Days Off + Medical Checkbox
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    OutlinedTextField(
                        value = daysOffString,
                        onValueChange = { daysOffString = it },
                        label = { Text("Dias de Afastamento", fontSize = 11.sp) },
                        textStyle = TextStyle(fontSize = 13.sp, color = textPrimary),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Default.EventBusy,
                                contentDescription = null,
                                tint = primaryCol
                            )
                        },
                        shape = RoundedCornerShape(16.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = primaryCol,
                            unfocusedBorderColor = borderCol,
                            focusedLabelColor = primaryCol,
                            unfocusedLabelColor = textSecondary,
                            focusedContainerColor = surfaceCol,
                            unfocusedContainerColor = surfaceCol,
                            focusedTextColor = textPrimary,
                            unfocusedTextColor = textPrimary
                        ),
                        modifier = Modifier.weight(1f)
                    )

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { medicalAttention = !medicalAttention }
                            .padding(vertical = 4.dp)
                    ) {
                        Checkbox(
                            checked = medicalAttention,
                            onCheckedChange = { medicalAttention = it },
                            colors = CheckboxDefaults.colors(checkedColor = primaryCol)
                        )
                        Text(
                            text = "Necessitou Pronto Atend.",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            color = textPrimary
                        )
                    }
                }

                // Detailed Case Description textarea
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("Descrição detalhada do ocorrido*", fontSize = 11.sp) },
                    placeholder = { Text("Descreva passo a passo o acidente, o que causou o ferimento...", fontSize = 13.sp) },
                    textStyle = TextStyle(fontSize = 13.sp, color = textPrimary),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(110.dp),
                    shape = RoundedCornerShape(16.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = primaryCol,
                        unfocusedBorderColor = borderCol,
                        focusedLabelColor = primaryCol,
                        unfocusedLabelColor = textSecondary,
                        focusedContainerColor = surfaceCol,
                        unfocusedContainerColor = surfaceCol,
                        focusedTextColor = textPrimary,
                        unfocusedTextColor = textPrimary
                    )
                )

                // Preventive Action details
                OutlinedTextField(
                    value = actionActionTakenForm(actionTaken),
                    onValueChange = { actionTaken = it },
                    label = { Text("Medidas Corretivas Adotadas", fontSize = 11.sp) },
                    placeholder = { Text("O que foi feito para mitigar o risco e evitar novas ocorrências?", fontSize = 13.sp) },
                    textStyle = TextStyle(fontSize = 13.sp, color = textPrimary),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(100.dp),
                    shape = RoundedCornerShape(16.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = primaryCol,
                        unfocusedBorderColor = borderCol,
                        focusedLabelColor = primaryCol,
                        unfocusedLabelColor = textSecondary,
                        focusedContainerColor = surfaceCol,
                        unfocusedContainerColor = surfaceCol,
                        focusedTextColor = textPrimary,
                        unfocusedTextColor = textPrimary
                    )
                )

                // Case status dropdown
                OccurrenceDropdownField(
                    label = "Situação do Processo*",
                    value = status,
                    options = statusChoices,
                    onValueChange = { status = it },
                    leadingIcon = Icons.Default.CheckCircle
                )

                if (errorText.isNotEmpty()) {
                    Text(
                        text = errorText,
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(start = 4.dp)
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))

                // Dynamic Save Button matching high-fidelity action guidelines
                Button(
                    onClick = {
                        val selectedCollab = collaborators.getOrNull(selectedCollabIndex)
                        if (collaborators.isEmpty() || selectedCollab == null) {
                            errorText = "Nenhum colaborador ativo selecionado."
                        } else if (description.isBlank() || local.isBlank() || dateString.isBlank() || time.isBlank()) {
                            errorText = "Preencha todos os campos obrigatórios (*)"
                        } else {
                            val finalDays = daysOffString.toIntOrNull() ?: 0
                            val collabId = selectedCollab.collaboratorId
                            
                            // Before saving, convert dd/MM/yyyy back to yyyy-MM-dd if appropriate
                            val savedDate = try {
                                val parts = dateString.split("/")
                                if (parts.size == 3) {
                                    "${parts[2]}-${parts[1]}-${parts[0]}"
                                } else {
                                    dateString
                                }
                            } catch (e: Exception) {
                                dateString
                            }
                            onSave(collabId, type, description, savedDate, time, local, severity, medicalAttention, finalDays, actionTaken, status)
                        }
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = primaryCol,
                        contentColor = if (isDark) Color(0xFF0F172A) else Color.White
                    ),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("save_occurrence_button")
                ) {
                    Text(
                        text = if (occurrence != null) "Salvar Alterações" else "Registrar Ocorrência",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                Spacer(modifier = Modifier.height(24.dp))
            }
        }
    }

    if (showDatePickerDialog) {
        val datePickerState = rememberDatePickerState()
        DatePickerDialog(
            onDismissRequest = { showDatePickerDialog = false },
            confirmButton = {
                TextButton(onClick = {
                    val selectedDateMillis = datePickerState.selectedDateMillis
                    if (selectedDateMillis != null) {
                        val sdf = SimpleDateFormat("dd/MM/yyyy", Locale.getDefault())
                        dateString = sdf.format(Date(selectedDateMillis))
                    }
                    showDatePickerDialog = false
                }) {
                    Text("Confirmar", color = primaryCol, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDatePickerDialog = false }) {
                    Text("Cancelar", color = textSecondary)
                }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OccurrenceDropdownField(
    label: String,
    value: String,
    options: List<String>,
    onValueChange: (String) -> Unit,
    leadingIcon: ImageVector,
    modifier: Modifier = Modifier
) {
    val isDark = LocalIsDarkTheme.current
    val surfaceCol = if (isDark) Color(0xFF1E293B) else Color.White
    val textPrimary = if (isDark) Color.White else Color(0xFF1E293B)
    val textSecondary = if (isDark) Color(0xFF94A3B8) else Color(0xFF64748B)
    val primaryCol = if (isDark) Color(0xFF2DD4BF) else Color(0xFF129E91)
    val borderCol = if (isDark) Color(0xFF334155) else Color(0xFFE2E8F0)

    var expanded by remember { mutableStateOf(false) }

    Box(modifier = modifier.fillMaxWidth()) {
        OutlinedTextField(
            value = value,
            onValueChange = {},
            readOnly = true,
            label = { Text(label, fontSize = 11.sp) },
            textStyle = TextStyle(fontSize = 13.sp, color = textPrimary),
            leadingIcon = {
                Icon(
                    imageVector = leadingIcon,
                    contentDescription = null,
                    tint = primaryCol
                )
            },
            trailingIcon = {
                IconButton(onClick = { expanded = !expanded }) {
                    Icon(
                        imageVector = if (expanded) Icons.Default.ArrowDropUp else Icons.Default.ArrowDropDown,
                        contentDescription = "Mostrar Opções",
                        tint = primaryCol
                    )
                }
            },
            shape = RoundedCornerShape(16.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = primaryCol,
                unfocusedBorderColor = borderCol,
                focusedLabelColor = primaryCol,
                unfocusedLabelColor = textSecondary,
                focusedContainerColor = surfaceCol,
                unfocusedContainerColor = surfaceCol
            ),
            modifier = Modifier
                .fillMaxWidth()
                .clickable { expanded = !expanded }
        )

        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            modifier = Modifier
                .fillMaxWidth(0.85f)
                .background(surfaceCol, RoundedCornerShape(12.dp))
        ) {
            options.forEach { item ->
                DropdownMenuItem(
                    text = { Text(item, fontSize = 13.sp, color = textPrimary) },
                    onClick = {
                        onValueChange(item)
                        expanded = false
                    }
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OccurrenceCollabDropdownField(
    label: String,
    value: String,
    collaborators: List<Collaborator>,
    onSelectIndex: (Int) -> Unit,
    leadingIcon: ImageVector,
    modifier: Modifier = Modifier
) {
    val isDark = LocalIsDarkTheme.current
    val surfaceCol = if (isDark) Color(0xFF1E293B) else Color.White
    val textPrimary = if (isDark) Color.White else Color(0xFF1E293B)
    val textSecondary = if (isDark) Color(0xFF94A3B8) else Color(0xFF64748B)
    val primaryCol = if (isDark) Color(0xFF2DD4BF) else Color(0xFF129E91)
    val borderCol = if (isDark) Color(0xFF334155) else Color(0xFFE2E8F0)

    var expanded by remember { mutableStateOf(false) }

    Box(modifier = modifier.fillMaxWidth()) {
        OutlinedTextField(
            value = value,
            onValueChange = {},
            readOnly = true,
            label = { Text(label, fontSize = 11.sp) },
            textStyle = TextStyle(fontSize = 13.sp, color = textPrimary),
            leadingIcon = {
                Icon(
                    imageVector = leadingIcon,
                    contentDescription = null,
                    tint = primaryCol
                )
            },
            trailingIcon = {
                IconButton(onClick = { expanded = !expanded }) {
                    Icon(
                        imageVector = if (expanded) Icons.Default.ArrowDropUp else Icons.Default.ArrowDropDown,
                        contentDescription = "Mostrar Opções",
                        tint = primaryCol
                    )
                }
            },
            shape = RoundedCornerShape(16.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = primaryCol,
                unfocusedBorderColor = borderCol,
                focusedLabelColor = primaryCol,
                unfocusedLabelColor = textSecondary,
                focusedContainerColor = surfaceCol,
                unfocusedContainerColor = surfaceCol
            ),
            modifier = Modifier
                .fillMaxWidth()
                .clickable { expanded = !expanded }
        )

        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            modifier = Modifier
                .fillMaxWidth(0.85f)
                .background(surfaceCol, RoundedCornerShape(12.dp))
        ) {
            collaborators.forEachIndexed { idx, col ->
                DropdownMenuItem(
                    text = { Text("${col.name} (${col.role})", fontSize = 13.sp, color = textPrimary) },
                    onClick = {
                        onSelectIndex(idx)
                        expanded = false
                    }
                )
            }
        }
    }
}

// Inline helper to resolve smart casting compiler issues
private fun actionActionTakenForm(action: String): String = action

// 5. OCCURRENCE DETAILS PAGE (FULL SCREEN)
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OccurrenceDetailsPage(
    occurrence: Occurrence,
    collaboratorName: String,
    onDismiss: () -> Unit,
    onEditClick: (Occurrence) -> Unit,
    onDeleteClick: (Occurrence) -> Unit,
    onExportPdf: () -> Unit
) {
    val isDark = com.example.ui.theme.LocalIsDarkTheme.current
    var menuExpanded by remember { mutableStateOf(false) }

    val bgCol = if (isDark) Color(0xFF0F172A) else Color(0xFFF8F9FA)
    val surfaceCol = if (isDark) Color(0xFF1E293B) else Color.White
    val borderCol = if (isDark) Color(0xFF334155) else Color(0xFFE2E8F0)
    val textPrimary = if (isDark) Color.White else Color(0xFF1E293B)
    val textSecondary = if (isDark) Color(0xFF94A3B8) else Color(0xFF64748B)
    val primaryCol = if (isDark) Color(0xFF2DD4BF) else Color(0xFF129E91)
    val buttonBgCol = if (isDark) Color(0xFF334155) else Color(0xFFF1F5F9)

    val severityColor = when (occurrence.severity) {
        "Leve" -> Color(0xFF10B981)
        "Moderado" -> Color(0xFFF59E0B)
        "Grave" -> Color(0xFFEF4444)
        else -> Color(0xFF7C3AED)
    }

    val severityBgColor = when (occurrence.severity) {
        "Leve" -> if (isDark) Color(0xFF064E3B) else Color(0xFFD1FAE5)
        "Moderado" -> if (isDark) Color(0xFF78350F) else Color(0xFFFEF3C7)
        "Grave" -> if (isDark) Color(0xFF7F1D1D) else Color(0xFFFEE2E2)
        else -> if (isDark) Color(0xFF4C1D95) else Color(0xFFEDE9FE)
    }

    val context = androidx.compose.ui.platform.LocalContext.current

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "Detalhes da Ocorrência",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = textPrimary
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onDismiss) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Voltar",
                            tint = primaryCol
                        )
                    }
                },
                actions = {
                    Box {
                        IconButton(onClick = { menuExpanded = true }) {
                            Icon(
                                imageVector = Icons.Default.MoreVert,
                                contentDescription = "Mais opções",
                                tint = primaryCol
                            )
                        }
                        DropdownMenu(
                            expanded = menuExpanded,
                            onDismissRequest = { menuExpanded = false },
                            modifier = Modifier.background(surfaceCol)
                        ) {
                            DropdownMenuItem(
                                text = { Text("Gerar PDF", color = textPrimary) },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Default.Print,
                                        contentDescription = null,
                                        tint = primaryCol,
                                        modifier = Modifier.size(18.dp)
                                    )
                                },
                                onClick = {
                                    menuExpanded = false
                                    onExportPdf()
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("Editar", color = textPrimary) },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Default.Edit,
                                        contentDescription = null,
                                        tint = primaryCol,
                                        modifier = Modifier.size(18.dp)
                                    )
                                },
                                onClick = {
                                    menuExpanded = false
                                    onEditClick(occurrence)
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("Excluir", color = Color(0xFFEF4444)) },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Default.Delete,
                                        contentDescription = null,
                                        tint = Color(0xFFEF4444),
                                        modifier = Modifier.size(18.dp)
                                    )
                                },
                                onClick = {
                                    menuExpanded = false
                                    onDeleteClick(occurrence)
                                }
                            )
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = surfaceCol,
                    titleContentColor = textPrimary,
                    navigationIconContentColor = primaryCol,
                    actionIconContentColor = primaryCol
                )
            )
        },
        containerColor = bgCol
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Header / Hero Section
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = surfaceCol),
                border = BorderStroke(1.dp, borderCol)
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
                        // Severity badge
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(severityBgColor)
                                .border(1.dp, severityColor.copy(alpha = 0.3f), RoundedCornerShape(8.dp))
                                .padding(horizontal = 10.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = occurrence.severity.uppercase(),
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = severityColor
                            )
                        }

                        // Process Status Badge
                        val isConcluido = occurrence.status == "Concluído"
                        val badgeBg = if (isConcluido) {
                            if (isDark) Color(0xFF14532D) else Color(0xFFF0FDF4)
                        } else {
                            if (isDark) Color(0xFF7C2D12) else Color(0xFFFFF7ED)
                        }
                        val badgeColor = if (isConcluido) {
                            if (isDark) Color(0xFF4ADE80) else Color(0xFF16A34A)
                        } else {
                            if (isDark) Color(0xFFFB923C) else Color(0xFFEA580C)
                        }
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(badgeBg)
                                .border(1.dp, badgeColor.copy(alpha = 0.3f), RoundedCornerShape(8.dp))
                                .padding(horizontal = 10.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = occurrence.status,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = badgeColor
                            )
                        }
                    }

                    Text(
                        text = occurrence.type,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        color = textPrimary
                    )

                    HorizontalDivider(color = borderCol)

                    // Quick metadata row
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("DATA", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = textSecondary)
                            val formattedDate = try {
                                val parts = occurrence.date.split("-")
                                if (parts.size == 3) {
                                    if (parts[0].length == 4) "${parts[2]}/${parts[1]}/${parts[0]}" else "${parts[0]}/${parts[1]}/${parts[2]}"
                                } else occurrence.date
                            } catch (e: Exception) {
                                occurrence.date
                            }
                            Text(formattedDate, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = textPrimary)
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text("HORÁRIO", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = textSecondary)
                            Text(occurrence.time, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = textPrimary)
                        }
                    }
                }
            }

            // General Info Card
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = surfaceCol),
                border = BorderStroke(1.dp, borderCol)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Text(
                        text = "DADOS GERAIS",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = primaryCol,
                        letterSpacing = 0.5.sp
                    )

                    DetailFieldRow(
                        title = "COLABORADOR ENVOLVIDO",
                        value = collaboratorName,
                        icon = Icons.Default.Person
                    )

                    DetailFieldRow(
                        title = "SETOR / LOCALIZAÇÃO",
                        value = occurrence.local,
                        icon = Icons.Default.LocationOn
                    )

                    DetailFieldRow(
                        title = "ATENDIMENTO MÉDICO",
                        value = if (occurrence.medicalAttention) "Sim, necessitou de pronto atendimento" else "Não necessitou de atendimento",
                        icon = Icons.Default.MedicalServices
                    )

                    DetailFieldRow(
                        title = "AFASTAMENTO",
                        value = if (occurrence.daysOff > 0) "${occurrence.daysOff} dias" else "Não houve afastamento",
                        icon = Icons.Default.EventBusy
                    )
                }
            }

            // Detailed Description Card
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = surfaceCol),
                border = BorderStroke(1.dp, borderCol)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "DESCRIÇÃO DA OCORRÊNCIA",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = primaryCol,
                        letterSpacing = 0.5.sp
                    )

                    Text(
                        text = occurrence.description,
                        fontSize = 13.sp,
                        color = textPrimary,
                        lineHeight = 20.sp
                    )
                }
            }

            // Actions Adopted Card
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = surfaceCol),
                border = BorderStroke(1.dp, borderCol)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "MEDIDAS ADOTADAS",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = primaryCol,
                        letterSpacing = 0.5.sp
                    )

                    Text(
                        text = occurrence.actionTaken.ifEmpty { "Nenhuma medida corretiva ou de contingência foi registrada até o momento." },
                        fontSize = 13.sp,
                        color = if (occurrence.actionTaken.isEmpty()) textSecondary else textPrimary,
                        lineHeight = 20.sp
                    )
                }
            }
        }
    }
}

@Composable
fun DetailField(label: String, value: String) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = label,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary
        )
        Text(
            text = value,
            fontSize = 13.sp,
            color = DarkText,
            lineHeight = 16.sp
        )
        Spacer(modifier = Modifier.height(2.dp))
    }
}

@Composable
fun DetailFieldRow(
    title: String,
    value: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    highlightColor: Color? = null
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Box(
            modifier = Modifier
                .size(28.dp)
                .background(Color(0xFFE2E8F0).copy(alpha = 0.4f), RoundedCornerShape(6.dp)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = Color(0xFF129E91),
                modifier = Modifier.size(15.dp)
            )
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                title,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                color = Color(0xFF64748B),
                letterSpacing = 0.5.sp
            )
            Text(
                value,
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium,
                color = highlightColor ?: Color(0xFF1E293B)
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AuxiliaryRegistriesPage(
    viewModel: SstViewModel,
    initialTab: Int = 0,
    onBack: () -> Unit,
    onEditCompany: (() -> Unit)? = null
) {
    val isDark = com.example.ui.theme.LocalIsDarkTheme.current
    val bgCol = if (isDark) Color(0xFF0F172A) else Color(0xFFF8F9FA)
    val surfaceCol = if (isDark) Color(0xFF1E293B) else Color.White
    val textPrimary = if (isDark) Color.White else Color(0xFF1E293B)
    val textSecondary = if (isDark) Color(0xFF94A3B8) else Color(0xFF64748B)
    val primaryCol = if (isDark) Color(0xFF2DD4BF) else Color(0xFF129E91)
    val borderCol = if (isDark) Color(0xFF334155) else Color(0xFFE2E8F0)
    val dividerCol = if (isDark) Color(0xFF334155) else Color(0xFFE2E8F0)
    val buttonBgCol = if (isDark) Color(0xFF334155) else Color(0xFFF1F5F9)

    val badgeBg = if (isDark) Color(0xFF0C4A6E) else Color(0xFFE0F2FE)
    val badgeText = if (isDark) Color(0xFF38BDF8) else Color(0xFF0369A1)

    val sectors by viewModel.sectors.collectAsStateWithLifecycle()
    val roles by viewModel.roles.collectAsStateWithLifecycle()
    val norms by viewModel.norms.collectAsStateWithLifecycle()

    var activeSubTab by remember(initialTab) { mutableStateOf(initialTab) }
    var showCompanyMenu by remember { mutableStateOf(false) }

    // Input fields state
    var sectorInput by remember { mutableStateOf("") }
    var roleInput by remember { mutableStateOf("") }
    var normCodeInput by remember { mutableStateOf("") }

    var errorText by remember { mutableStateOf("") }

    Scaffold(
        contentWindowInsets = WindowInsets(0.dp),
        topBar = {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .background(surfaceCol)
                    .padding(horizontal = 16.dp, vertical = 16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(buttonBgCol)
                        .clickable { onBack() },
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

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Parâmetros Auxiliares",
                        color = textPrimary,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Setores, cargos e normas",
                        color = textSecondary,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium
                    )
                }

                if (onEditCompany != null) {
                    Box {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(buttonBgCol)
                                .clickable { showCompanyMenu = true },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.MoreVert,
                                contentDescription = "Mais opções",
                                tint = primaryCol,
                                modifier = Modifier.size(20.dp)
                            )
                        }

                        DropdownMenu(
                            expanded = showCompanyMenu,
                            onDismissRequest = { showCompanyMenu = false },
                            modifier = Modifier.background(surfaceCol)
                        ) {
                            DropdownMenuItem(
                                text = {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                            imageVector = Icons.Default.Edit,
                                            contentDescription = null,
                                            tint = primaryCol,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = "Editar empresa",
                                            color = textPrimary,
                                            fontSize = 14.sp,
                                            fontWeight = FontWeight.Medium
                                        )
                                    }
                                },
                                onClick = {
                                    showCompanyMenu = false
                                    onEditCompany()
                                }
                            )
                        }
                    }
                }
            }
        },
        containerColor = bgCol
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            // Tab Header Segmented
            TabRow(
                selectedTabIndex = activeSubTab,
                containerColor = surfaceCol,
                contentColor = primaryCol,
                indicator = { tabPositions ->
                    TabRowDefaults.SecondaryIndicator(
                        Modifier.tabIndicatorOffset(tabPositions[activeSubTab]),
                        color = primaryCol
                    )
                }
            ) {
                Tab(
                    selected = activeSubTab == 0,
                    onClick = { activeSubTab = 0; errorText = "" },
                    text = {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(Icons.Default.Business, contentDescription = null, modifier = Modifier.size(16.dp), tint = if (activeSubTab == 0) primaryCol else textSecondary)
                            Text("Setores", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = if (activeSubTab == 0) primaryCol else textSecondary)
                        }
                    }
                )
                Tab(
                    selected = activeSubTab == 1,
                    onClick = { activeSubTab = 1; errorText = "" },
                    text = {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(Icons.Default.Work, contentDescription = null, modifier = Modifier.size(16.dp), tint = if (activeSubTab == 1) primaryCol else textSecondary)
                            Text("Cargos", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = if (activeSubTab == 1) primaryCol else textSecondary)
                        }
                    }
                )
                Tab(
                    selected = activeSubTab == 2,
                    onClick = { activeSubTab = 2; errorText = "" },
                    text = {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(Icons.Default.Assignment, contentDescription = null, modifier = Modifier.size(16.dp), tint = if (activeSubTab == 2) primaryCol else textSecondary)
                            Text("Normas", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = if (activeSubTab == 2) primaryCol else textSecondary)
                        }
                    }
                )
            }

            // Central Area with unified scrolling flow for the entire page
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 20.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                if (errorText.isNotEmpty()) {
                    Text(
                        text = errorText,
                        color = Color.Red,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(bottom = 4.dp)
                    )
                }

                when (activeSubTab) {
                    0 -> {
                        // Setores Panel
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = "Adicionar Novo Setor",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                color = textPrimary
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                OutlinedTextField(
                                    value = sectorInput,
                                    onValueChange = { sectorInput = it; errorText = "" },
                                    placeholder = { Text("Nome do setor", color = textSecondary) },
                                    singleLine = true,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.weight(1f),
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedBorderColor = primaryCol,
                                        unfocusedBorderColor = borderCol,
                                        focusedContainerColor = surfaceCol,
                                        unfocusedContainerColor = surfaceCol,
                                        focusedTextColor = textPrimary,
                                        unfocusedTextColor = textPrimary
                                    )
                                )
                                Button(
                                    onClick = {
                                        if (sectorInput.isNotBlank()) {
                                            viewModel.insertSector(sectorInput.trim()) {
                                                sectorInput = ""
                                            }
                                        } else {
                                            errorText = "O nome do setor não pode estar em branco."
                                        }
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = primaryCol),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.height(52.dp)
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Text("Add")
                                    }
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(4.dp))

                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = "Setores Cadastrados (${sectors.size})",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                color = textPrimary
                            )

                            if (sectors.isEmpty()) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 32.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "Nenhum setor cadastrado ainda.",
                                        color = textSecondary,
                                        fontSize = 13.sp
                                    )
                                }
                            } else {
                                Column(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    sectors.forEach { sectorItem ->
                                        Card(
                                            modifier = Modifier.fillMaxWidth(),
                                            shape = RoundedCornerShape(12.dp),
                                            colors = CardDefaults.cardColors(containerColor = surfaceCol),
                                            border = BorderStroke(1.dp, borderCol)
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(14.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Icon(
                                                    Icons.Default.Business,
                                                    contentDescription = null,
                                                    tint = textSecondary,
                                                    modifier = Modifier.size(20.dp)
                                                )
                                                Spacer(modifier = Modifier.width(12.dp))
                                                Text(
                                                    text = sectorItem.name,
                                                    fontSize = 14.sp,
                                                    fontWeight = FontWeight.Medium,
                                                    color = textPrimary,
                                                    modifier = Modifier.weight(1f)
                                                )
                                                IconButton(
                                                    onClick = { viewModel.deleteSector(sectorItem.sectorId) },
                                                    modifier = Modifier.size(32.dp)
                                                ) {
                                                    Icon(
                                                        Icons.Default.Delete,
                                                        contentDescription = "Excluir setor",
                                                        tint = Color(0xFFEF4444),
                                                        modifier = Modifier.size(18.dp)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    1 -> {
                        // Cargos Panel
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = "Adicionar Novo Cargo",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                color = textPrimary
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                OutlinedTextField(
                                    value = roleInput,
                                    onValueChange = { roleInput = it; errorText = "" },
                                    placeholder = { Text("Nome do cargo", color = textSecondary) },
                                    singleLine = true,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.weight(1f),
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedBorderColor = primaryCol,
                                        unfocusedBorderColor = borderCol,
                                        focusedContainerColor = surfaceCol,
                                        unfocusedContainerColor = surfaceCol,
                                        focusedTextColor = textPrimary,
                                        unfocusedTextColor = textPrimary
                                    )
                                )
                                Button(
                                    onClick = {
                                        if (roleInput.isNotBlank()) {
                                            viewModel.insertRole(roleInput.trim()) {
                                                roleInput = ""
                                            }
                                        } else {
                                            errorText = "O nome do cargo não pode estar em branco."
                                        }
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = primaryCol),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.height(52.dp)
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Text("Add")
                                    }
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(4.dp))

                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = "Cargos Cadastrados (${roles.size})",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                color = textPrimary
                            )

                            if (roles.isEmpty()) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 32.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "Nenhum cargo cadastrado ainda.",
                                        color = textSecondary,
                                        fontSize = 13.sp
                                    )
                                }
                            } else {
                                Column(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    roles.forEach { roleItem ->
                                        Card(
                                            modifier = Modifier.fillMaxWidth(),
                                            shape = RoundedCornerShape(12.dp),
                                            colors = CardDefaults.cardColors(containerColor = surfaceCol),
                                            border = BorderStroke(1.dp, borderCol)
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(14.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Icon(
                                                    Icons.Default.Work,
                                                    contentDescription = null,
                                                    tint = textSecondary,
                                                    modifier = Modifier.size(20.dp)
                                                )
                                                Spacer(modifier = Modifier.width(12.dp))
                                                Text(
                                                    text = roleItem.name,
                                                    fontSize = 14.sp,
                                                    fontWeight = FontWeight.Medium,
                                                    color = textPrimary,
                                                    modifier = Modifier.weight(1f)
                                                )
                                                IconButton(
                                                    onClick = { viewModel.deleteRole(roleItem.roleId) },
                                                    modifier = Modifier.size(32.dp)
                                                ) {
                                                    Icon(
                                                        Icons.Default.Delete,
                                                        contentDescription = "Excluir cargo",
                                                        tint = Color(0xFFEF4444),
                                                        modifier = Modifier.size(18.dp)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    2 -> {
                        // Normas Panel (streamlined view with just 1 dynamic input field)
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = "Cadastrar Norma",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                color = textPrimary
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                OutlinedTextField(
                                    value = normCodeInput,
                                    onValueChange = { normCodeInput = it; errorText = "" },
                                    placeholder = { Text("Norma (ex: NR-06)", color = textSecondary) },
                                    singleLine = true,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.weight(1f),
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedBorderColor = primaryCol,
                                        unfocusedBorderColor = borderCol,
                                        focusedContainerColor = surfaceCol,
                                        unfocusedContainerColor = surfaceCol,
                                        focusedTextColor = textPrimary,
                                        unfocusedTextColor = textPrimary
                                    )
                                )
                                Button(
                                    onClick = {
                                        if (normCodeInput.isNotBlank()) {
                                            viewModel.insertNorm(normCodeInput.trim(), "") {
                                                normCodeInput = ""
                                            }
                                        } else {
                                            errorText = "O nome da norma não pode estar em branco."
                                        }
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = primaryCol),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.height(52.dp)
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Text("Add")
                                    }
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(4.dp))

                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = "Normas Cadastradas (${norms.size})",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                color = textPrimary
                            )

                            if (norms.isEmpty()) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 32.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "Nenhuma norma cadastrada ainda.",
                                        color = textSecondary,
                                        fontSize = 13.sp
                                    )
                                }
                            } else {
                                Column(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    norms.forEach { normItem ->
                                        Card(
                                            modifier = Modifier.fillMaxWidth(),
                                            shape = RoundedCornerShape(12.dp),
                                            colors = CardDefaults.cardColors(containerColor = surfaceCol),
                                            border = BorderStroke(1.dp, borderCol)
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(14.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Box(
                                                    modifier = Modifier
                                                        .clip(RoundedCornerShape(8.dp))
                                                        .background(badgeBg)
                                                        .padding(horizontal = 8.dp, vertical = 6.dp)
                                                ) {
                                                    Text(
                                                        text = normItem.code,
                                                        fontSize = 12.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        color = badgeText
                                                    )
                                                }
                                                Spacer(modifier = Modifier.width(12.dp))
                                                Text(
                                                    text = if (normItem.description.isNotBlank()) normItem.description else normItem.code,
                                                    fontSize = 13.sp,
                                                    fontWeight = FontWeight.Medium,
                                                    color = textPrimary,
                                                    modifier = Modifier.weight(1f)
                                                )
                                                IconButton(
                                                    onClick = { viewModel.deleteNorm(normItem.normId) },
                                                    modifier = Modifier.size(32.dp)
                                                ) {
                                                    Icon(
                                                        Icons.Default.Delete,
                                                        contentDescription = "Excluir norma",
                                                        tint = Color(0xFFEF4444),
                                                        modifier = Modifier.size(18.dp)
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
        }
    }
}

