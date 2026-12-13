package com.example.ui.screens

import android.content.Context
import android.widget.Toast
import androidx.compose.animation.*
import androidx.compose.foundation.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.Aso
import com.example.data.Collaborator
import com.example.data.Company
import com.example.ui.viewmodel.SstViewModel
import com.example.util.PdfReportExporter
import java.text.SimpleDateFormat
import java.util.*

enum class AsoScreen {
    LIST,
    FORM,
    DETAILS
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AsoManagementScreen(
    viewModel: SstViewModel,
    company: Company,
    onBackClick: () -> Unit
) {
    val context = LocalContext.current
    val isDark = isSystemInDarkTheme()
    
    // Theme Colors
    val bgCol = if (isDark) Color(0xFF0F172A) else Color(0xFFF8FAFC)
    val cardBg = if (isDark) Color(0xFF1E293B) else Color(0xFFFFFFFF)
    val textPrimary = if (isDark) Color(0xFFF1F5F9) else Color(0xFF1E293B)
    val textSecondary = if (isDark) Color(0xFF94A3B8) else Color(0xFF64748B)
    val borderCol = if (isDark) Color(0xFF334155) else Color(0xFFE2E8F0)
    val brandPrimary = if (isDark) Color(0xFF2DD4BF) else Color(0xFF129E91)

    // Screen State Navigation
    var currentScreen by remember { mutableStateOf(AsoScreen.LIST) }
    var selectedAso by remember { mutableStateOf<Aso?>(null) }
    var asoToEdit by remember { mutableStateOf<Aso?>(null) }

    // VM Data
    val asos by viewModel.asos.collectAsStateWithLifecycle()
    val collaborators by viewModel.collaborators.collectAsStateWithLifecycle()

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(bgCol)
            .statusBarsPadding()
    ) {
        Crossfade(targetState = currentScreen, label = "aso_screen_crossfade") { screen ->
            when (screen) {
                AsoScreen.LIST -> {
                    AsoListScreen(
                        asos = asos,
                        collaborators = collaborators,
                        brandPrimary = brandPrimary,
                        cardBg = cardBg,
                        textPrimary = textPrimary,
                        textSecondary = textSecondary,
                        borderCol = borderCol,
                        isDark = isDark,
                        onBack = onBackClick,
                        onAddClick = {
                            asoToEdit = null
                            currentScreen = AsoScreen.FORM
                        },
                        onViewDetails = { aso ->
                            selectedAso = aso
                            currentScreen = AsoScreen.DETAILS
                        }
                    )
                }
                AsoScreen.FORM -> {
                    AsoFormScreen(
                        asoToEdit = asoToEdit,
                        collaborators = collaborators,
                        brandPrimary = brandPrimary,
                        cardBg = cardBg,
                        textPrimary = textPrimary,
                        textSecondary = textSecondary,
                        borderCol = borderCol,
                        isDark = isDark,
                        onBack = {
                            currentScreen = if (asoToEdit != null) AsoScreen.DETAILS else AsoScreen.LIST
                        },
                        onSave = { collabId, type, examDate, expDate, docName, crm, clinic, asoNum, result, restrictions, pdf, photo, obs ->
                            if (asoToEdit == null) {
                                viewModel.insertAso(
                                    collaboratorId = collabId,
                                    asoType = type,
                                    examDate = examDate,
                                    expirationDate = expDate,
                                    doctorName = docName,
                                    crm = crm,
                                    clinicName = clinic,
                                    asoNumber = asoNum,
                                    result = result,
                                    restrictions = restrictions,
                                    pdfPath = pdf,
                                    photoPath = photo,
                                    observations = obs,
                                    onComplete = {
                                        Toast.makeText(context, "ASO cadastrado com sucesso!", Toast.LENGTH_SHORT).show()
                                        currentScreen = AsoScreen.LIST
                                    }
                                )
                            } else {
                                val updated = asoToEdit!!.copy(
                                    collaboratorId = collabId,
                                    asoType = type,
                                    examDate = examDate,
                                    expirationDate = expDate,
                                    doctorName = docName,
                                    crm = crm,
                                    clinicName = clinic,
                                    asoNumber = asoNum,
                                    result = result,
                                    restrictions = restrictions,
                                    pdfPath = pdf,
                                    photoPath = photo,
                                    observations = obs
                                )
                                viewModel.updateAso(updated, onComplete = {
                                    Toast.makeText(context, "ASO atualizado com sucesso!", Toast.LENGTH_SHORT).show()
                                    selectedAso = updated
                                    currentScreen = AsoScreen.DETAILS
                                })
                            }
                        }
                    )
                }
                AsoScreen.DETAILS -> {
                    selectedAso?.let { aso ->
                        val collab = collaborators.find { it.collaboratorId == aso.collaboratorId }
                        AsoDetailsScreen(
                            aso = aso,
                            collaborator = collab ?: Collaborator(companyId = company.companyId, name = "Colaborador Desconhecido", role = "", cpf = "", phone = "", admissionDate = ""),
                            company = company,
                            brandPrimary = brandPrimary,
                            cardBg = cardBg,
                            textPrimary = textPrimary,
                            textSecondary = textSecondary,
                            borderCol = borderCol,
                            isDark = isDark,
                            onBack = { currentScreen = AsoScreen.LIST },
                            onEdit = {
                                asoToEdit = aso
                                currentScreen = AsoScreen.FORM
                            },
                            onDelete = {
                                viewModel.deleteAso(aso.asoId, onComplete = {
                                    Toast.makeText(context, "ASO removido com sucesso!", Toast.LENGTH_SHORT).show()
                                    currentScreen = AsoScreen.LIST
                                })
                            }
                        )
                    }
                }
            }
        }
    }
}

// --- SCREEN 1: ASO LIST SCREEN ---
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AsoListScreen(
    asos: List<Aso>,
    collaborators: List<Collaborator>,
    brandPrimary: Color,
    cardBg: Color,
    textPrimary: Color,
    textSecondary: Color,
    borderCol: Color,
    isDark: Boolean,
    onBack: () -> Unit,
    onAddClick: () -> Unit,
    onViewDetails: (Aso) -> Unit
) {
    var searchQuery by remember { mutableStateOf("") }
    var selectedTypeFilter by remember { mutableStateOf("Todos") }
    var selectedStatusFilter by remember { mutableStateOf("Todos") }
    var isFilterVisible by remember { mutableStateOf(false) }

    val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
    val today = Date()

    val filteredAsos = asos.filter { aso ->
        val collab = collaborators.find { it.collaboratorId == aso.collaboratorId }
        val collabName = collab?.name ?: ""
        
        val matchesSearch = collabName.contains(searchQuery, ignoreCase = true)
        val matchesType = selectedTypeFilter == "Todos" || aso.asoType == selectedTypeFilter
        
        val isExpired = try {
            val expDate = sdf.parse(aso.expirationDate)
            expDate != null && expDate.before(today)
        } catch (e: Exception) {
            false
        }
        val matchesStatus = when (selectedStatusFilter) {
            "Todos" -> true
            "Válido" -> !isExpired
            "Vencido" -> isExpired
            else -> true
        }

        matchesSearch && matchesType && matchesStatus
    }

    Column(modifier = Modifier.fillMaxSize()) {
        // TOP BAR
        TopAppBar(
            title = {
                Text(
                    "ASOs",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = textPrimary
                )
            },
            navigationIcon = {
                IconButton(onClick = onBack, modifier = Modifier.testTag("aso_back_btn")) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Voltar",
                        tint = brandPrimary
                    )
                }
            },
            actions = {
                IconButton(onClick = onAddClick, modifier = Modifier.testTag("add_aso_btn")) {
                    Icon(
                        imageVector = Icons.Default.Add,
                        contentDescription = "Novo ASO",
                        tint = brandPrimary
                    )
                }
            },
            colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent)
        )

        // SEARCH AND FILTER BUTTON (Always Visible)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Search text field
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("Buscar por colaborador...", fontSize = 12.sp, color = textSecondary) },
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(8.dp),
                singleLine = true,
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, modifier = Modifier.size(18.dp), tint = textSecondary) },
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = brandPrimary,
                    unfocusedBorderColor = borderCol,
                    focusedContainerColor = if (isDark) Color(0xFF0F172A) else Color(0xFFF1F5F9),
                    unfocusedContainerColor = if (isDark) Color(0xFF0F172A) else Color(0xFFF1F5F9)
                ),
                textStyle = androidx.compose.ui.text.TextStyle(fontSize = 12.sp)
            )

            IconButton(
                onClick = { isFilterVisible = !isFilterVisible },
                modifier = Modifier
                    .size(48.dp)
                    .background(
                        color = if (isFilterVisible) brandPrimary.copy(alpha = 0.15f) else cardBg,
                        shape = RoundedCornerShape(8.dp)
                    )
                    .border(
                        border = BorderStroke(1.dp, if (isFilterVisible) brandPrimary else borderCol),
                        shape = RoundedCornerShape(8.dp)
                    )
            ) {
                Icon(
                    imageVector = Icons.Default.FilterList,
                    contentDescription = "Filtrar",
                    tint = if (isFilterVisible) brandPrimary else textSecondary
                )
            }
        }

        // FILTER SECTION
        AnimatedVisibility(
            visible = isFilterVisible,
            enter = expandVertically() + fadeIn(),
            exit = shrinkVertically() + fadeOut()
        ) {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                colors = CardDefaults.cardColors(containerColor = cardBg),
                border = BorderStroke(1.dp, borderCol),
                shape = RoundedCornerShape(12.dp)
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Filtrar ASOs", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = textPrimary)

                    // Type Filter Horizontal scroll Row
                    Column {
                        Text("Tipo do ASO:", fontSize = 11.sp, color = textSecondary, modifier = Modifier.padding(bottom = 4.dp))
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            val types = listOf("Todos", "Admissional", "Periódico", "Retorno ao Trabalho", "Mudança de Risco", "Demissional")
                            types.forEach { t ->
                                val isSelected = selectedTypeFilter == t
                                FilterChip(
                                    selected = isSelected,
                                    onClick = { selectedTypeFilter = t },
                                    label = { Text(t, fontSize = 11.sp) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = brandPrimary,
                                        selectedLabelColor = Color.White
                                    )
                                )
                            }
                        }
                    }

                    // Status Filter
                    Column {
                        Text("Status da Validade:", fontSize = 11.sp, color = textSecondary, modifier = Modifier.padding(bottom = 4.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf("Todos", "Válido", "Vencido").forEach { s ->
                                val isSelected = selectedStatusFilter == s
                                FilterChip(
                                    selected = isSelected,
                                    onClick = { selectedStatusFilter = s },
                                    label = { Text(s, fontSize = 11.sp) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = brandPrimary,
                                        selectedLabelColor = Color.White
                                    )
                                )
                            }
                        }
                    }
                }
            }
        }

        // ASO CARDS LIST
        if (filteredAsos.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Icon(Icons.Default.Assignment, contentDescription = null, modifier = Modifier.size(48.dp), tint = textSecondary)
                    Text("Nenhum ASO cadastrado ou encontrado.", fontSize = 13.sp, color = textSecondary)
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(count = filteredAsos.size) { index ->
                    val aso = filteredAsos[index]
                    val collab = collaborators.find { it.collaboratorId == aso.collaboratorId }
                    val collabName = collab?.name ?: "Trabalhador Desconhecido"

                    val isExpired = try {
                        val expDate = sdf.parse(aso.expirationDate)
                        expDate != null && expDate.before(today)
                    } catch (e: Exception) {
                        false
                    }

                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onViewDetails(aso) }
                            .testTag("aso_item_card_${aso.asoId}"),
                        colors = CardDefaults.cardColors(containerColor = cardBg),
                        border = BorderStroke(1.dp, borderCol),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = collabName,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = textPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                // Status badge aligned right
                                Box(
                                    modifier = Modifier
                                        .background(
                                            color = if (isExpired) Color(0xFFFFECEF) else Color(0xFFE6F7ED),
                                            shape = RoundedCornerShape(6.dp)
                                        )
                                        .padding(horizontal = 8.dp, vertical = 3.dp)
                                ) {
                                    Text(
                                        text = if (isExpired) "VENCIDO" else "VÁLIDO",
                                        color = if (isExpired) Color(0xFFEF4444) else Color(0xFF10B981),
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                            
                            Spacer(modifier = Modifier.height(8.dp))
                            
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column {
                                    Text("Tipo de Exame", fontSize = 10.sp, color = textSecondary)
                                    Text(aso.asoType, fontSize = 12.sp, fontWeight = FontWeight.Medium, color = textPrimary)
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    Text("Data do Exame", fontSize = 10.sp, color = textSecondary)
                                    Text(formatDateString(aso.examDate), fontSize = 12.sp, fontWeight = FontWeight.Medium, color = textPrimary)
                                }
                            }

                            Spacer(modifier = Modifier.height(8.dp))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text("Validade / Próximo Exame", fontSize = 10.sp, color = textSecondary)
                                    Text(formatDateString(aso.expirationDate), fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = if (isExpired) Color(0xFFEF4444) else textPrimary)
                                }
                                Box(
                                    modifier = Modifier
                                        .background(
                                            color = when(aso.result) {
                                                "Apto" -> Color(0xFFE8F5E9)
                                                "Apto com restrições" -> Color(0xFFFFF3E0)
                                                else -> Color(0xFFFFEBEE)
                                            },
                                            shape = CircleShape
                                        )
                                        .padding(horizontal = 8.dp, vertical = 2.dp)
                                ) {
                                    Text(
                                        text = aso.result,
                                        color = when(aso.result) {
                                            "Apto" -> Color(0xFF2E7D32)
                                            "Apto com restrições" -> Color(0xFFE65100)
                                            else -> Color(0xFFC62828)
                                        },
                                        fontSize = 9.sp,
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

// --- SCREEN 2: ASO REGISTRATION / EDITING FORM ---
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AsoFormScreen(
    asoToEdit: Aso?,
    collaborators: List<Collaborator>,
    brandPrimary: Color,
    cardBg: Color,
    textPrimary: Color,
    textSecondary: Color,
    borderCol: Color,
    isDark: Boolean,
    onBack: () -> Unit,
    onSave: (
        collabId: String,
        type: String,
        examDate: String,
        expDate: String,
        docName: String,
        crm: String,
        clinicName: String,
        asoNum: String,
        result: String,
        restrictions: String,
        pdf: String,
        photo: String,
        obs: String
    ) -> Unit
) {
    val context = LocalContext.current

    // Fields State
    var selectedCollab by remember { mutableStateOf<Collaborator?>(null) }
    var showCollabDialog by remember { mutableStateOf(false) }
    var collabSearchQuery by remember { mutableStateOf("") }

    var asoType by remember { mutableStateOf("Periódico") }
    var showTypeMenu by remember { mutableStateOf(false) }

    var examDate by remember { mutableStateOf("") }
    var expDate by remember { mutableStateOf("") }

    var doctorName by remember { mutableStateOf("") }
    var crm by remember { mutableStateOf("") }
    var clinicName by remember { mutableStateOf("") }
    var asoNumber by remember { mutableStateOf("") }

    var resultState by remember { mutableStateOf("Apto") }
    var showResultMenu by remember { mutableStateOf(false) }

    var restrictions by remember { mutableStateOf("") }
    var observations by remember { mutableStateOf("") }

    // Mock Files Attachments State
    var mockPdfAttached by remember { mutableStateOf("") }
    var mockPhotoAttached by remember { mutableStateOf("") }

    // Pre-populate if editing
    LaunchedEffect(asoToEdit) {
        if (asoToEdit != null) {
            selectedCollab = collaborators.find { it.collaboratorId == asoToEdit.collaboratorId }
            asoType = asoToEdit.asoType
            examDate = asoToEdit.examDate
            expDate = asoToEdit.expirationDate
            doctorName = asoToEdit.doctorName
            crm = asoToEdit.crm
            clinicName = asoToEdit.clinicName
            asoNumber = asoToEdit.asoNumber
            resultState = asoToEdit.result
            restrictions = asoToEdit.restrictions
            observations = asoToEdit.observations
            mockPdfAttached = asoToEdit.pdfPath
            mockPhotoAttached = asoToEdit.photoPath
        } else {
            // Set default dates to today / next year
            val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
            examDate = sdf.format(Date())
            val cal = Calendar.getInstance()
            cal.add(Calendar.YEAR, 1)
            expDate = sdf.format(cal.time)
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        // TOP BAR
        TopAppBar(
            title = {
                Text(
                    if (asoToEdit == null) "Cadastrar ASO" else "Editar ASO",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = textPrimary
                )
            },
            navigationIcon = {
                IconButton(onClick = onBack) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Voltar",
                        tint = brandPrimary
                    )
                }
            },
            colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent)
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // 1. COLLABORATOR (Obrigatório)
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("Trabalhador*", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = textSecondary)
                Box(modifier = Modifier.fillMaxWidth()) {
                    OutlinedTextField(
                        value = selectedCollab?.name ?: "Selecione o profissional...",
                        onValueChange = {},
                        readOnly = true,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(10.dp),
                        leadingIcon = { Icon(Icons.Default.Person, contentDescription = null, tint = brandPrimary) },
                        trailingIcon = { IconButton(onClick = { showCollabDialog = true }) { Icon(Icons.Default.ArrowDropDown, contentDescription = null) } },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = brandPrimary,
                            unfocusedBorderColor = borderCol,
                            focusedContainerColor = cardBg,
                            unfocusedContainerColor = cardBg
                        ),
                        textStyle = androidx.compose.ui.text.TextStyle(fontSize = 13.sp, color = textPrimary)
                    )
                    Box(modifier = Modifier.matchParentSize().clickable { showCollabDialog = true })
                }
            }

            // 2. TIPO DE ASO (Dropdown)
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("Tipo de ASO*", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = textSecondary)
                Box {
                    OutlinedTextField(
                        value = asoType,
                        onValueChange = {},
                        readOnly = true,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(10.dp),
                        leadingIcon = { Icon(Icons.Default.Assignment, contentDescription = null, tint = brandPrimary) },
                        trailingIcon = { IconButton(onClick = { showTypeMenu = true }) { Icon(Icons.Default.ArrowDropDown, contentDescription = null) } },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = brandPrimary,
                            unfocusedBorderColor = borderCol,
                            focusedContainerColor = cardBg,
                            unfocusedContainerColor = cardBg
                        ),
                        textStyle = androidx.compose.ui.text.TextStyle(fontSize = 13.sp, color = textPrimary)
                    )
                    Box(modifier = Modifier.matchParentSize().clickable { showTypeMenu = true })
                    DropdownMenu(
                        expanded = showTypeMenu,
                        onDismissRequest = { showTypeMenu = false },
                        modifier = Modifier.background(cardBg)
                    ) {
                        val types = listOf("Admissional", "Periódico", "Retorno ao Trabalho", "Mudança de Risco", "Demissional")
                        types.forEach { t ->
                            DropdownMenuItem(
                                text = { Text(t, fontSize = 13.sp, color = textPrimary) },
                                onClick = {
                                    asoType = t
                                    showTypeMenu = false
                                }
                            )
                        }
                    }
                }
            }

            // 3. EXAM DATE & EXPIRY DATE (Row of DatePickers)
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                // Exam Date
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("Data do Exame*", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = textSecondary)
                    DatePickerField(
                        initialDate = examDate,
                        onDateSelected = { examDate = it },
                        brandPrimary = brandPrimary,
                        cardBg = cardBg,
                        borderCol = borderCol,
                        textPrimary = textPrimary
                    )
                }

                // Expiry Date
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("Data de Validade*", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = textSecondary)
                    DatePickerField(
                        initialDate = expDate,
                        onDateSelected = { expDate = it },
                        brandPrimary = brandPrimary,
                        cardBg = cardBg,
                        borderCol = borderCol,
                        textPrimary = textPrimary
                    )
                }
            }

            // 4. RESULTADO DO EXAME (Dropdown)
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("Resultado*", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = textSecondary)
                Box {
                    OutlinedTextField(
                        value = resultState,
                        onValueChange = {},
                        readOnly = true,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(10.dp),
                        leadingIcon = { Icon(Icons.Default.HealthAndSafety, contentDescription = null, tint = brandPrimary) },
                        trailingIcon = { IconButton(onClick = { showResultMenu = true }) { Icon(Icons.Default.ArrowDropDown, contentDescription = null) } },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = brandPrimary,
                            unfocusedBorderColor = borderCol,
                            focusedContainerColor = cardBg,
                            unfocusedContainerColor = cardBg
                        ),
                        textStyle = androidx.compose.ui.text.TextStyle(fontSize = 13.sp, color = textPrimary)
                    )
                    Box(modifier = Modifier.matchParentSize().clickable { showResultMenu = true })
                    DropdownMenu(
                        expanded = showResultMenu,
                        onDismissRequest = { showResultMenu = false },
                        modifier = Modifier.background(cardBg)
                    ) {
                        val results = listOf("Apto", "Apto com restrições", "Inapto")
                        results.forEach { r ->
                            DropdownMenuItem(
                                text = { Text(r, fontSize = 13.sp, color = textPrimary) },
                                onClick = {
                                    resultState = r
                                    showResultMenu = false
                                }
                            )
                        }
                    }
                }
            }

            // 5. RESTRICTIONS (Apenas visível se "Apto com restrições")
            AnimatedVisibility(visible = resultState == "Apto com restrições") {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("Restrições*", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = textSecondary)
                    OutlinedTextField(
                        value = restrictions,
                        onValueChange = { restrictions = it },
                        placeholder = { Text("Descreva as restrições e limites ocupacionais do trabalhador...", fontSize = 12.sp, color = textSecondary) },
                        modifier = Modifier.fillMaxWidth().height(80.dp),
                        shape = RoundedCornerShape(10.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = brandPrimary,
                            unfocusedBorderColor = borderCol,
                            focusedContainerColor = cardBg,
                            unfocusedContainerColor = cardBg
                        ),
                        textStyle = androidx.compose.ui.text.TextStyle(fontSize = 12.sp, color = textPrimary)
                    )
                }
            }

            // 6. MEDICAL & CRM & CLINIC & ASO NUMBER
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = cardBg),
                border = BorderStroke(1.dp, borderCol),
                shape = RoundedCornerShape(12.dp)
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Informações de Emissão / CRM", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = brandPrimary)

                    // Doctor Name
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text("Médico Examinador*", fontSize = 10.sp, color = textSecondary)
                        OutlinedTextField(
                            value = doctorName,
                            onValueChange = { doctorName = it },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(8.dp),
                            singleLine = true,
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = brandPrimary,
                                unfocusedBorderColor = borderCol
                            ),
                            textStyle = androidx.compose.ui.text.TextStyle(fontSize = 12.sp, color = textPrimary)
                        )
                    }

                    // CRM & ASO Number
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text("CRM*", fontSize = 10.sp, color = textSecondary)
                            OutlinedTextField(
                                value = crm,
                                onValueChange = { crm = it },
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(8.dp),
                                singleLine = true,
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = brandPrimary,
                                    unfocusedBorderColor = borderCol
                                ),
                                textStyle = androidx.compose.ui.text.TextStyle(fontSize = 12.sp, color = textPrimary)
                            )
                        }

                        Column(modifier = Modifier.weight(1.2f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text("Número do ASO", fontSize = 10.sp, color = textSecondary)
                            OutlinedTextField(
                                value = asoNumber,
                                onValueChange = { asoNumber = it },
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(8.dp),
                                singleLine = true,
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = brandPrimary,
                                    unfocusedBorderColor = borderCol
                                ),
                                textStyle = androidx.compose.ui.text.TextStyle(fontSize = 12.sp, color = textPrimary)
                            )
                        }
                    }

                    // Clinic Name
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text("Clínica*", fontSize = 10.sp, color = textSecondary)
                        OutlinedTextField(
                            value = clinicName,
                            onValueChange = { clinicName = it },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(8.dp),
                            singleLine = true,
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = brandPrimary,
                                unfocusedBorderColor = borderCol
                            ),
                            textStyle = androidx.compose.ui.text.TextStyle(fontSize = 12.sp, color = textPrimary)
                        )
                    }
                }
            }

            // 7. FILE ATTACHMENTS MOCK CARD
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = cardBg),
                border = BorderStroke(1.dp, borderCol),
                shape = RoundedCornerShape(12.dp)
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Anexar Documentos (Opcional)", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = brandPrimary)
                    
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        // PDF attach
                        Button(
                            onClick = {
                                mockPdfAttached = "ASO_Anexo_${System.currentTimeMillis() / 10000}.pdf"
                                Toast.makeText(context, "MOCK PDF Anexado!", Toast.LENGTH_SHORT).show()
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = if (isDark) Color(0xFF334155) else Color(0xFFE2E8F0)),
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Default.PictureAsPdf, contentDescription = null, tint = brandPrimary, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Anexar PDF", fontSize = 11.sp, color = textPrimary)
                        }

                        // Photo attach
                        Button(
                            onClick = {
                                mockPhotoAttached = "ASO_Assinado_Foto.jpg"
                                Toast.makeText(context, "MOCK Foto Anexada!", Toast.LENGTH_SHORT).show()
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = if (isDark) Color(0xFF334155) else Color(0xFFE2E8F0)),
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Default.PhotoCamera, contentDescription = null, tint = brandPrimary, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Tirar Foto", fontSize = 11.sp, color = textPrimary)
                        }
                    }

                    // Display attached files if any
                    if (mockPdfAttached.isNotEmpty() || mockPhotoAttached.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            if (mockPdfAttached.isNotEmpty()) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.Default.CheckCircle, contentDescription = null, tint = Color(0xFF10B981), modifier = Modifier.size(14.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(mockPdfAttached, fontSize = 11.sp, color = textSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    }
                                    IconButton(onClick = { mockPdfAttached = "" }, modifier = Modifier.size(24.dp)) {
                                        Icon(Icons.Default.Close, contentDescription = "Limpar", tint = Color.Red, modifier = Modifier.size(14.dp))
                                    }
                                }
                            }

                            if (mockPhotoAttached.isNotEmpty()) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.Default.CheckCircle, contentDescription = null, tint = Color(0xFF10B981), modifier = Modifier.size(14.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(mockPhotoAttached, fontSize = 11.sp, color = textSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    }
                                    IconButton(onClick = { mockPhotoAttached = "" }, modifier = Modifier.size(24.dp)) {
                                        Icon(Icons.Default.Close, contentDescription = "Limpar", tint = Color.Red, modifier = Modifier.size(14.dp))
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 8. OBSERVATIONS
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("Observações", fontSize = 11.sp, color = textSecondary)
                OutlinedTextField(
                    value = observations,
                    onValueChange = { observations = it },
                    placeholder = { Text("Alguma observação de saúde do trabalho relevante...", fontSize = 12.sp, color = textSecondary) },
                    modifier = Modifier.fillMaxWidth().height(90.dp),
                    shape = RoundedCornerShape(10.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = brandPrimary,
                        unfocusedBorderColor = borderCol,
                        focusedContainerColor = cardBg,
                        unfocusedContainerColor = cardBg
                    ),
                    textStyle = androidx.compose.ui.text.TextStyle(fontSize = 12.sp, color = textPrimary)
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            // SAVE BUTTON
            Button(
                onClick = {
                    if (selectedCollab == null) {
                        Toast.makeText(context, "Por favor, selecione um Colaborador!", Toast.LENGTH_LONG).show()
                        return@Button
                    }
                    if (doctorName.isBlank() || crm.isBlank() || clinicName.isBlank()) {
                        Toast.makeText(context, "Campos Médico, CRM e Clínica são obrigatórios!", Toast.LENGTH_LONG).show()
                        return@Button
                    }
                    onSave(
                        selectedCollab!!.collaboratorId,
                        asoType,
                        examDate,
                        expDate,
                        doctorName,
                        crm,
                        clinicName,
                        asoNumber,
                        resultState,
                        restrictions,
                        mockPdfAttached,
                        mockPhotoAttached,
                        observations
                    )
                },
                modifier = Modifier.fillMaxWidth().height(48.dp).testTag("save_aso_btn"),
                colors = ButtonDefaults.buttonColors(containerColor = brandPrimary),
                shape = RoundedCornerShape(10.dp)
            ) {
                Text(if (asoToEdit == null) "Salvar ASO" else "Atualizar ASO", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = Color.White)
            }

            Spacer(modifier = Modifier.height(20.dp))
        }
    }

    // --- COLLABORATOR SELECTION DIALOG (Perfect Search flow) ---
    if (showCollabDialog) {
        androidx.compose.ui.window.Dialog(onDismissRequest = { showCollabDialog = false }) {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(450.dp)
                    .padding(16.dp),
                colors = CardDefaults.cardColors(containerColor = cardBg),
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, borderCol)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("Escolha o Trabalhador", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = textPrimary)
                    Spacer(modifier = Modifier.height(8.dp))
                    
                    OutlinedTextField(
                        value = collabSearchQuery,
                        onValueChange = { collabSearchQuery = it },
                        placeholder = { Text("Pesquisar trabalhador...", fontSize = 12.sp) },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(8.dp),
                        singleLine = true,
                        leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, modifier = Modifier.size(16.dp)) },
                        colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = brandPrimary)
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    val filteredCollabs = collaborators.filter {
                        it.name.contains(collabSearchQuery, ignoreCase = true)
                    }

                    if (filteredCollabs.isEmpty()) {
                        Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) {
                            Text("Nenhum profissional cadastrado.", fontSize = 12.sp, color = textSecondary)
                        }
                    } else {
                        LazyColumn(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            items(count = filteredCollabs.size) { i ->
                                val c = filteredCollabs[i]
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            selectedCollab = c
                                            showCollabDialog = false
                                        }
                                        .padding(vertical = 10.dp, horizontal = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(Icons.Default.Person, contentDescription = null, tint = brandPrimary, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Column {
                                        Text(c.name, fontSize = 13.sp, fontWeight = FontWeight.Medium, color = textPrimary)
                                        Text(c.role, fontSize = 11.sp, color = textSecondary)
                                    }
                                }
                                HorizontalDivider(color = borderCol.copy(alpha = 0.5f))
                            }
                        }
                    }
                }
            }
        }
    }
}

// --- SCREEN 3: ASO DETAILS SCREEN ---
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AsoDetailsScreen(
    aso: Aso,
    collaborator: Collaborator,
    company: Company,
    brandPrimary: Color,
    cardBg: Color,
    textPrimary: Color,
    textSecondary: Color,
    borderCol: Color,
    isDark: Boolean,
    onBack: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val context = LocalContext.current
    var menuExpanded by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }

    val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
    val today = Date()
    val isExpired = try {
        val expDate = sdf.parse(aso.expirationDate)
        expDate != null && expDate.before(today)
    } catch (e: Exception) {
        false
    }

    Column(modifier = Modifier.fillMaxSize()) {
        // TOP BAR MATCHING OTHER MODULES EXACTLY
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
                    .clickable { onBack() },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Voltar",
                    tint = brandPrimary,
                    modifier = Modifier.size(20.dp)
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            Text(
                text = "Ficha do ASO",
                color = textPrimary,
                fontSize = 16.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.weight(1f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            Box(contentAlignment = Alignment.Center) {
                IconButton(
                    onClick = { menuExpanded = true },
                    modifier = Modifier.size(32.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.MoreVert,
                        contentDescription = "Menu de Ações",
                        tint = brandPrimary,
                        modifier = Modifier.size(20.dp)
                    )
                }

                DropdownMenu(
                    expanded = menuExpanded,
                    onDismissRequest = { menuExpanded = false },
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(cardBg)
                        .border(1.dp, borderCol, RoundedCornerShape(12.dp))
                ) {
                    DropdownMenuItem(
                        text = { Text("Gerar PDF", color = textPrimary, fontWeight = FontWeight.Medium) },
                        onClick = {
                            menuExpanded = false
                            PdfReportExporter.exportAsoReport(context, company, collaborator, aso)
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Default.PictureAsPdf,
                                contentDescription = null,
                                tint = brandPrimary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    )
                    DropdownMenuItem(
                        text = { Text("Editar", color = textPrimary, fontWeight = FontWeight.Medium) },
                        onClick = {
                            menuExpanded = false
                            onEdit()
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Default.Edit,
                                contentDescription = null,
                                tint = brandPrimary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    )
                    HorizontalDivider(color = borderCol.copy(alpha = 0.5f))
                    DropdownMenuItem(
                        text = { Text("Excluir", color = Color(0xFFDC2626), fontWeight = FontWeight.Bold) },
                        onClick = {
                            menuExpanded = false
                            showDeleteConfirm = true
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
        HorizontalDivider(color = borderCol, thickness = 1.dp)

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // STATUS BADGE CARD
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(
                    containerColor = if (isDark) Color(0xFF1E293B) else Color.White
                ),
                border = BorderStroke(1.dp, borderCol),
                shape = RoundedCornerShape(16.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(42.dp)
                                    .background(
                                        color = if (isExpired) Color(0xFFFEE2E2) else Color(0xFFD1FAE5),
                                        shape = CircleShape
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = if (isExpired) Icons.Default.Cancel else Icons.Default.CheckCircle,
                                    contentDescription = null,
                                    tint = if (isExpired) Color(0xFFDC2626) else Color(0xFF059669),
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text(
                                    text = if (isExpired) "ASO Vencido" else "ASO Válido / Regular",
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = textPrimary
                                )
                                Text(
                                    text = "Status de Validade Médica",
                                    fontSize = 11.sp,
                                    color = textSecondary
                                )
                            }
                        }

                        // BADGE COMPONENT
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(20.dp))
                                .background(if (isExpired) Color(0xFFFEE2E2) else Color(0xFFD1FAE5))
                                .padding(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .size(6.dp)
                                        .background(
                                            color = if (isExpired) Color(0xFFDC2626) else Color(0xFF10B981),
                                            shape = CircleShape
                                        )
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = if (isExpired) "VENCIDO" else "VÁLIDO",
                                    color = if (isExpired) Color(0xFF991B1B) else Color(0xFF065F46),
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }
                        }
                    }

                    HorizontalDivider(color = borderCol.copy(alpha = 0.5f))

                    // RESULT BADGE ROW
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Parecer da Aptidão:", fontSize = 12.sp, color = textSecondary)
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(
                                    when (aso.result) {
                                        "Apto" -> Color(0xFFDCFCE7)
                                        "Apto com restrições" -> Color(0xFFFEF3C7)
                                        else -> Color(0xFFFEE2E2)
                                    }
                                )
                                .padding(horizontal = 10.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = aso.result.uppercase(),
                                color = when (aso.result) {
                                    "Apto" -> Color(0xFF166534)
                                    "Apto com restrições" -> Color(0xFF92400E)
                                    else -> Color(0xFF991B1B)
                                },
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }

            // DEDICATED VALIDADE (DATA) HIGHLIGHT CARD
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(
                    containerColor = if (isExpired) Color(0xFFFEF2F2) else Color(0xFFF0FDF4)
                ),
                border = BorderStroke(1.dp, if (isExpired) Color(0xFFFCA5A5) else Color(0xFF86EFAC)),
                shape = RoundedCornerShape(14.dp)
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (isExpired) Color(0xFFFEE2E2) else Color(0xFFDCFCE7)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Event,
                            contentDescription = null,
                            tint = if (isExpired) Color(0xFFDC2626) else Color(0xFF15803D),
                            modifier = Modifier.size(22.dp)
                        )
                    }

                    Spacer(modifier = Modifier.width(12.dp))

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "VALIDADE DO ASO",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (isExpired) Color(0xFF991B1B) else Color(0xFF166534),
                            letterSpacing = 0.5.sp
                        )
                        Text(
                            text = formatDateString(aso.expirationDate),
                            fontSize = 16.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = if (isExpired) Color(0xFFDC2626) else Color(0xFF15803D)
                        )
                    }

                    Box(
                        modifier = Modifier
                            .background(
                                color = (if (isExpired) Color(0xFFDC2626) else Color(0xFF16A34A)).copy(alpha = 0.1f),
                                shape = RoundedCornerShape(8.dp)
                            )
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = if (isExpired) "Renovação urgente" else "Exame em dia",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium,
                            color = if (isExpired) Color(0xFFDC2626) else Color(0xFF16A34A)
                        )
                    }
                }
            }

            // SECTION 1: WORKER
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("DADOS DO TRABALHADOR", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = textSecondary)
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = cardBg),
                    border = BorderStroke(1.dp, borderCol),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .background(brandPrimary.copy(alpha = 0.12f), CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Default.Person, contentDescription = null, tint = brandPrimary, modifier = Modifier.size(20.dp))
                            }
                            Column {
                                Text(collaborator.name, fontSize = 14.sp, fontWeight = FontWeight.Bold, color = textPrimary)
                                Text(collaborator.role, fontSize = 12.sp, color = textSecondary)
                            }
                        }
                    }
                }
            }

            // SECTION 2: EXAM METADATA
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("DADOS DO EXAME CLÍNICO", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = textSecondary)
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = cardBg),
                    border = BorderStroke(1.dp, borderCol),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        // Type & Number
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Column {
                                Text("Tipo do Exame", fontSize = 10.sp, color = textSecondary)
                                Text(aso.asoType, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = textPrimary)
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text("Número do ASO", fontSize = 10.sp, color = textSecondary)
                                Text(aso.asoNumber.ifEmpty { "Não Informado" }, fontSize = 13.sp, fontWeight = FontWeight.Medium, color = textPrimary)
                            }
                        }
                        
                        HorizontalDivider(color = borderCol.copy(alpha = 0.5f))

                        // Dates
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Column {
                                Text("Data do Exame", fontSize = 10.sp, color = textSecondary)
                                Text(formatDateString(aso.examDate), fontSize = 13.sp, fontWeight = FontWeight.Medium, color = textPrimary)
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text("Data de Validade", fontSize = 10.sp, color = textSecondary)
                                Text(formatDateString(aso.expirationDate), fontSize = 13.sp, fontWeight = FontWeight.Bold, color = if (isExpired) Color(0xFFEF4444) else textPrimary)
                            }
                        }

                        HorizontalDivider(color = borderCol.copy(alpha = 0.5f))

                        // Medical examiner & CRM
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Column {
                                Text("Médico Examinador", fontSize = 10.sp, color = textSecondary)
                                Text(aso.doctorName, fontSize = 13.sp, fontWeight = FontWeight.Medium, color = textPrimary)
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text("CRM", fontSize = 10.sp, color = textSecondary)
                                Text(aso.crm, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = textPrimary)
                            }
                        }

                        HorizontalDivider(color = borderCol.copy(alpha = 0.5f))

                        // Clinic
                        Column {
                            Text("Clínica", fontSize = 10.sp, color = textSecondary)
                            Text(aso.clinicName, fontSize = 13.sp, fontWeight = FontWeight.Medium, color = textPrimary)
                        }

                        HorizontalDivider(color = borderCol.copy(alpha = 0.5f))

                        // Result
                        Column {
                            Text("Parecer / Resultado Médico", fontSize = 10.sp, color = textSecondary)
                            Spacer(modifier = Modifier.height(4.dp))
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .background(
                                            color = when(aso.result) {
                                                "Apto" -> Color(0xFFE8F5E9)
                                                "Apto com restrições" -> Color(0xFFFFF3E0)
                                                else -> Color(0xFFFFEBEE)
                                            },
                                            shape = RoundedCornerShape(6.dp)
                                        )
                                        .padding(horizontal = 10.dp, vertical = 4.dp)
                                ) {
                                    Text(
                                        text = aso.result.uppercase(),
                                        color = when(aso.result) {
                                            "Apto" -> Color(0xFF2E7D32)
                                            "Apto com restrições" -> Color(0xFFE65100)
                                            else -> Color(0xFFC62828)
                                        },
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }

                        // Restrictions if visible
                        if (aso.result == "Apto com restrições") {
                            Spacer(modifier = Modifier.height(4.dp))
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                colors = CardDefaults.cardColors(containerColor = if (isDark) Color(0xFF2C1D11) else Color(0xFFFFF9F2)),
                                border = BorderStroke(1.dp, Color(0xFFFFE0B2))
                            ) {
                                Column(modifier = Modifier.padding(10.dp)) {
                                    Text("RESTRIÇÕES REGISTRADAS", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = Color(0xFFE65100))
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(aso.restrictions.ifEmpty { "Sem restrições especificadas." }, fontSize = 12.sp, color = textPrimary)
                                }
                            }
                        }
                    }
                }
            }

            // SECTION 3: ATTACHMENTS IF ANY
            if (aso.pdfPath.isNotEmpty() || aso.photoPath.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("DOCUMENTOS DIGITALIZADOS", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = textSecondary)
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = cardBg),
                        border = BorderStroke(1.dp, borderCol),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            if (aso.pdfPath.isNotEmpty()) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { Toast.makeText(context, "Abrindo ${aso.pdfPath} (Simulado)", Toast.LENGTH_SHORT).show() }
                                        .padding(vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(Icons.Default.PictureAsPdf, contentDescription = null, tint = brandPrimary, modifier = Modifier.size(20.dp))
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Text(aso.pdfPath, fontSize = 12.sp, color = textPrimary, fontWeight = FontWeight.Medium)
                                }
                            }

                            if (aso.pdfPath.isNotEmpty() && aso.photoPath.isNotEmpty()) {
                                HorizontalDivider(color = borderCol.copy(alpha = 0.5f))
                            }

                            if (aso.photoPath.isNotEmpty()) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { Toast.makeText(context, "Abrindo ${aso.photoPath} (Simulado)", Toast.LENGTH_SHORT).show() }
                                        .padding(vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(Icons.Default.Image, contentDescription = null, tint = brandPrimary, modifier = Modifier.size(20.dp))
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Text(aso.photoPath, fontSize = 12.sp, color = textPrimary, fontWeight = FontWeight.Medium)
                                }
                            }
                        }
                    }
                }
            }

            // SECTION 4: OBSERVATIONS
            if (aso.observations.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("OBSERVAÇÕES ADICIONAIS", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = textSecondary)
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = cardBg),
                        border = BorderStroke(1.dp, borderCol),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text(aso.observations, fontSize = 12.sp, color = textPrimary)
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(20.dp))
        }
    }

    // DELETE CONFIRMATION DIALOG
    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text("Excluir ASO", fontWeight = FontWeight.Bold, fontSize = 16.sp) },
            text = { Text("Deseja realmente excluir este ASO? Essa ação é irreversível.", fontSize = 13.sp) },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDeleteConfirm = false
                        onDelete()
                    }
                ) {
                    Text("Excluir", color = Color.Red, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) {
                    Text("Cancelar", color = textSecondary)
                }
            },
            containerColor = cardBg
        )
    }
}

// --- HELPER COMPOSABLE: DATEPICKER FIELD ---
@Composable
fun DatePickerField(
    initialDate: String,
    onDateSelected: (String) -> Unit,
    brandPrimary: Color,
    cardBg: Color,
    borderCol: Color,
    textPrimary: Color
) {
    var showDialog by remember { mutableStateOf(false) }
    
    Box(modifier = Modifier.fillMaxWidth()) {
        OutlinedTextField(
            value = formatDateString(initialDate),
            onValueChange = {},
            readOnly = true,
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(10.dp),
            trailingIcon = { IconButton(onClick = { showDialog = true }) { Icon(Icons.Default.Event, contentDescription = null, tint = brandPrimary) } },
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = brandPrimary,
                unfocusedBorderColor = borderCol,
                focusedContainerColor = cardBg,
                unfocusedContainerColor = cardBg
            ),
            textStyle = androidx.compose.ui.text.TextStyle(fontSize = 13.sp, color = textPrimary)
        )
        Box(modifier = Modifier.matchParentSize().clickable { showDialog = true })
    }

    if (showDialog) {
        val context = LocalContext.current
        val calendar = Calendar.getInstance()
        
        // Parse initial date
        if (initialDate.isNotEmpty()) {
            try {
                val parts = initialDate.split("-")
                if (parts.size == 3) {
                    calendar.set(Calendar.YEAR, parts[0].toInt())
                    calendar.set(Calendar.MONTH, parts[1].toInt() - 1)
                    calendar.set(Calendar.DAY_OF_MONTH, parts[2].toInt())
                }
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }

        android.app.DatePickerDialog(
            context,
            { _, year, month, dayOfMonth ->
                val formattedMonth = String.format("%02d", month + 1)
                val formattedDay = String.format("%02d", dayOfMonth)
                onDateSelected("$year-$formattedMonth-$formattedDay")
                showDialog = false
            },
            calendar.get(Calendar.YEAR),
            calendar.get(Calendar.MONTH),
            calendar.get(Calendar.DAY_OF_MONTH)
        ).apply {
            setOnDismissListener { showDialog = false }
            show()
        }
    }
}

// --- GLOBAL HELPER FORMATTER ---
fun formatDateString(dateStr: String): String {
    if (dateStr.isBlank()) return ""
    return try {
        val parts = dateStr.split("-")
        if (parts.size == 3) {
            "${parts[2]}/${parts[1]}/${parts[0]}"
        } else {
            dateStr
        }
    } catch (e: Exception) {
        dateStr
    }
}
