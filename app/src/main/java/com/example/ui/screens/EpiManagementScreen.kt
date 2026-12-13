package com.example.ui.screens

import android.widget.Toast
import androidx.compose.animation.*
import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.Collaborator
import com.example.data.Company
import com.example.data.Epi
import com.example.data.EpiDelivery
import com.example.ui.viewmodel.SstViewModel
import com.example.util.PdfReportExporter
import java.text.SimpleDateFormat
import java.util.*

enum class EpiScreenState {
    LIST,
    ADD_EPI,
    EDIT_EPI,
    ADD_DELIVERY,
    EDIT_DELIVERY
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EpiManagementScreen(
    viewModel: SstViewModel,
    company: Company,
    onBackClick: () -> Unit
) {
    val context = LocalContext.current
    val epis by viewModel.epis.collectAsStateWithLifecycle()
    val epiDeliveries by viewModel.epiDeliveries.collectAsStateWithLifecycle()
    val collaborators by viewModel.collaborators.collectAsStateWithLifecycle()

    var activeTab by remember { mutableStateOf(0) } // 0 = Catálogo de EPIs, 1 = Entregas, 2 = Fichas de EPI
    var screenState by remember { mutableStateOf(EpiScreenState.LIST) }

    var epiToEdit by remember { mutableStateOf<Epi?>(null) }
    var deliveryToEdit by remember { mutableStateOf<EpiDelivery?>(null) }

    val isDark = com.example.ui.theme.LocalIsDarkTheme.current
    val bgCol = if (isDark) MaterialTheme.colorScheme.background else Color(0xFFF8F9FA)
    val surfaceCol = if (isDark) Color(0xFF1E293B) else Color.White
    val textPrimaryColor = if (isDark) MaterialTheme.colorScheme.onSurface else Color(0xFF1E293B)
    val textSecondaryColor = if (isDark) Color(0xFF94A3B8) else Color(0xFF64748B)
    val dividerCol = if (isDark) Color(0xFF475569) else Color(0xFFF1F5F9)
    val buttonBgCol = if (isDark) Color(0xFF334155) else Color(0xFFF1F5F9)

    // Navigation and workflow
    when (screenState) {
        EpiScreenState.ADD_EPI -> {
            EpiFormPage(
                epi = null,
                onDismiss = { screenState = EpiScreenState.LIST },
                onSave = { name, ca, manufacturer, description, category, validity, stock ->
                    viewModel.insertEpi(name, ca, manufacturer, description, category, validity, stock)
                    screenState = EpiScreenState.LIST
                    Toast.makeText(context, "EPI cadastrado com sucesso", Toast.LENGTH_SHORT).show()
                }
            )
        }
        EpiScreenState.EDIT_EPI -> {
            EpiFormPage(
                epi = epiToEdit,
                onDismiss = {
                    screenState = EpiScreenState.LIST
                    epiToEdit = null
                },
                onSave = { name, ca, manufacturer, description, category, validity, stock ->
                    if (epiToEdit != null) {
                        viewModel.updateEpi(
                            epiToEdit!!.copy(
                                name = name,
                                ca = ca,
                                manufacturer = manufacturer,
                                description = description,
                                category = category,
                                validityMonths = validity,
                                stockQuantity = stock
                            )
                        )
                    }
                    screenState = EpiScreenState.LIST
                    epiToEdit = null
                    Toast.makeText(context, "EPI atualizado com sucesso", Toast.LENGTH_SHORT).show()
                }
            )
        }
        EpiScreenState.ADD_DELIVERY -> {
            DeliveryFormPage(
                delivery = null,
                collaborators = collaborators,
                epis = epis,
                onDismiss = { screenState = EpiScreenState.LIST },
                onSave = { collaboratorId, epiId, date, qty, obs ->
                    val matchedEpi = epis.find { e -> e.epiId == epiId }
                    val validMonths = matchedEpi?.validityMonths ?: 12
                    val expireDate = calculateExpirationDate(date, validMonths)
                    
                    viewModel.insertDelivery(collaboratorId, epiId, date, expireDate, qty, obs)
                    
                    if (matchedEpi != null) {
                        val remainingStock = maxOf(0, matchedEpi.stockQuantity - qty)
                        viewModel.updateEpi(matchedEpi.copy(stockQuantity = remainingStock))
                    }
                    
                    screenState = EpiScreenState.LIST
                    Toast.makeText(context, "Entrega registrada com sucesso", Toast.LENGTH_SHORT).show()
                }
            )
        }
        EpiScreenState.EDIT_DELIVERY -> {
            DeliveryFormPage(
                delivery = deliveryToEdit,
                collaborators = collaborators,
                epis = epis,
                onDismiss = {
                    screenState = EpiScreenState.LIST
                    deliveryToEdit = null
                },
                onSave = { collaboratorId, epiId, date, qty, obs ->
                    val matchedEpi = epis.find { e -> e.epiId == epiId }
                    val validMonths = matchedEpi?.validityMonths ?: 12
                    val expireDate = calculateExpirationDate(date, validMonths)

                    if (deliveryToEdit != null) {
                        viewModel.updateDelivery(
                            deliveryToEdit!!.copy(
                                collaboratorId = collaboratorId,
                                epiId = epiId,
                                deliveryDate = date,
                                expirationDate = expireDate,
                                quantity = qty,
                                observations = obs
                            )
                        )
                    }
                    screenState = EpiScreenState.LIST
                    deliveryToEdit = null
                    Toast.makeText(context, "Entrega atualizada com sucesso", Toast.LENGTH_SHORT).show()
                }
            )
        }
        EpiScreenState.LIST -> {
            Scaffold(
                contentWindowInsets = WindowInsets(0.dp),
                topBar = {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(surfaceCol)
                            .statusBarsPadding()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 16.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(buttonBgCol)
                                    .clickable { onBackClick() },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                    contentDescription = "Voltar",
                                    tint = Color(0xFF129E91),
                                    modifier = Modifier.size(20.dp)
                                )
                            }

                            Spacer(modifier = Modifier.width(12.dp))

                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Gestão de EPIs",
                                    color = textPrimaryColor,
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "Controle de estoque, entrega e ficha",
                                    color = textSecondaryColor,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Medium
                                )
                            }
                        }

                        // Three separate tabs for awesome workflow: 0 = Catalogo, 1 = Entregas, 2 = Fichas
                        TabRow(
                            selectedTabIndex = activeTab,
                            containerColor = surfaceCol,
                            contentColor = Color(0xFF129E91),
                            indicator = { tabPositions ->
                                TabRowDefaults.SecondaryIndicator(
                                    Modifier.tabIndicatorOffset(tabPositions[activeTab]),
                                    color = Color(0xFF129E91)
                                )
                            }
                        ) {
                            Tab(
                                selected = activeTab == 0,
                                onClick = { activeTab = 0 },
                                text = {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Icon(Icons.Default.Construction, contentDescription = null, modifier = Modifier.size(15.dp))
                                        Text("Catálogo", fontWeight = FontWeight.Bold, fontSize = 12.sp, color = textPrimaryColor)
                                    }
                                }
                            )
                            Tab(
                                selected = activeTab == 1,
                                onClick = { activeTab = 1 },
                                text = {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Icon(Icons.Default.LocalShipping, contentDescription = null, modifier = Modifier.size(15.dp))
                                        Text("Entregas", fontWeight = FontWeight.Bold, fontSize = 12.sp, color = textPrimaryColor)
                                    }
                                }
                            )
                            Tab(
                                selected = activeTab == 2,
                                onClick = { activeTab = 2 },
                                text = {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Icon(Icons.Default.Assignment, contentDescription = null, modifier = Modifier.size(15.dp))
                                        Text("Fichas", fontWeight = FontWeight.Bold, fontSize = 12.sp, color = textPrimaryColor)
                                    }
                                }
                            )
                        }
                    }
                },
                floatingActionButton = {
                    if (activeTab == 0) {
                        FloatingActionButton(
                            onClick = { screenState = EpiScreenState.ADD_EPI },
                            containerColor = Color(0xFF129E91),
                            contentColor = Color.White,
                            modifier = Modifier.testTag("add_epi_fab")
                        ) {
                            Icon(Icons.Default.Add, contentDescription = "Novo EPI")
                        }
                    } else if (activeTab == 1) {
                        FloatingActionButton(
                            onClick = { screenState = EpiScreenState.ADD_DELIVERY },
                            containerColor = Color(0xFF129E91),
                            contentColor = Color.White,
                            modifier = Modifier.testTag("deliver_epi_fab")
                        ) {
                            Icon(Icons.Default.AssignmentTurnedIn, contentDescription = "Nova Entrega")
                        }
                    }
                },
                containerColor = bgCol
            ) { paddingValues ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(paddingValues)
                ) {
                    when (activeTab) {
                        0 -> {
                            // TAB 0: EPI Models (Collapsible view of EPIs)
                            if (epis.isEmpty()) {
                                Box(
                                    modifier = Modifier.fillMaxSize().padding(16.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Column(
                                        verticalArrangement = Arrangement.spacedBy(12.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally
                                    ) {
                                        Text("👷‍♂️", fontSize = 48.sp)
                                        Text(
                                            "Nenhum EPI cadastrado para esta empresa.",
                                            color = textSecondaryColor,
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Button(
                                            onClick = { screenState = EpiScreenState.ADD_EPI },
                                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF129E91))
                                        ) {
                                            Text("Cadastrar Primeiro EPI")
                                        }
                                    }
                                }
                            } else {
                                LazyColumn(
                                    modifier = Modifier.fillMaxSize(),
                                    contentPadding = PaddingValues(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    items(epis) { epi ->
                                        EpiCard(
                                            epi = epi,
                                            onEdit = {
                                                epiToEdit = it
                                                screenState = EpiScreenState.EDIT_EPI
                                            },
                                            onDelete = { viewModel.deleteEpi(it.epiId) }
                                        )
                                    }
                                }
                            }
                        }
                        1 -> {
                            // TAB 1: Deliveries & Signing Sheet (ENTREGAS)
                            Column(modifier = Modifier.fillMaxSize()) {
                                // Filters Row: Elegant, small, modern filters
                                var searchCollaboratorQuery by remember { mutableStateOf("") }
                                var selectedStatusFilter by remember { mutableStateOf("Todos") } // "Todos", "Válidos", "Vencidos"

                                Card(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(12.dp),
                                    colors = CardDefaults.cardColors(containerColor = surfaceCol),
                                    shape = RoundedCornerShape(12.dp),
                                    border = BorderStroke(1.dp, dividerCol)
                                ) {
                                    Column(
                                        modifier = Modifier.padding(10.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        // Quick Search Input
                                        OutlinedTextField(
                                            value = searchCollaboratorQuery,
                                            onValueChange = { searchCollaboratorQuery = it },
                                            placeholder = { Text("Filtrar por funcionário...", fontSize = 12.sp) },
                                            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, modifier = Modifier.size(16.dp)) },
                                            trailingIcon = {
                                                if (searchCollaboratorQuery.isNotEmpty()) {
                                                    IconButton(onClick = { searchCollaboratorQuery = "" }) {
                                                        Icon(Icons.Default.Clear, contentDescription = null, modifier = Modifier.size(16.dp))
                                                    }
                                                }
                                            },
                                            modifier = Modifier.fillMaxWidth().height(48.dp),
                                            shape = RoundedCornerShape(8.dp),
                                            singleLine = true,
                                            colors = OutlinedTextFieldDefaults.colors(
                                                focusedBorderColor = Color(0xFF129E91),
                                                unfocusedBorderColor = dividerCol
                                            )
                                        )

                                        // Status Filters Row
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .horizontalScroll(rememberScrollState()),
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                "Status:",
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = textSecondaryColor,
                                                modifier = Modifier.padding(end = 4.dp)
                                            )

                                            listOf("Todos", "Válidos", "Vencidos").forEach { statusName ->
                                                val isSelected = selectedStatusFilter == statusName
                                                val chipBg = if (isSelected) Color(0xFF129E91) else buttonBgCol
                                                val chipText = if (isSelected) Color.White else textSecondaryColor

                                                Box(
                                                    modifier = Modifier
                                                        .clip(RoundedCornerShape(20.dp))
                                                        .background(chipBg)
                                                        .clickable { selectedStatusFilter = statusName }
                                                        .padding(horizontal = 10.dp, vertical = 4.dp)
                                                ) {
                                                    Text(statusName, fontSize = 10.sp, fontWeight = FontWeight.Bold, color = chipText)
                                                }
                                            }
                                        }
                                    }
                                }

                                // Apply filters to list
                                val filteredDeliveries = epiDeliveries.filter { delivery ->
                                    val coworkerName = collaborators.find { c -> c.collaboratorId == delivery.collaboratorId }?.name ?: ""
                                    val matchesSearch = coworkerName.lowercase().contains(searchCollaboratorQuery.lowercase())

                                    val isExpired = isDeliveryExpired(delivery.expirationDate)
                                    val matchesStatus = when (selectedStatusFilter) {
                                        "Válidos" -> !isExpired
                                        "Vencidos" -> isExpired
                                        else -> true
                                    }

                                    matchesSearch && matchesStatus
                                }

                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp, vertical = 4.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                         text = "Histórico Geral (${filteredDeliveries.size})",
                                         fontWeight = FontWeight.Bold,
                                         color = Color(0xFF49454F),
                                         fontSize = 12.sp
                                    )
                                    Text(
                                        text = "+ Lançar Entrega",
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFF129E91),
                                        fontSize = 12.sp,
                                        modifier = Modifier.clickable { screenState = EpiScreenState.ADD_DELIVERY }
                                    )
                                }

                                if (filteredDeliveries.isEmpty()) {
                                    Box(
                                        modifier = Modifier.weight(1f).fillMaxWidth(),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                            Text("📝", fontSize = 38.sp)
                                            Text("Nenhuma entrega atende aos filtros.", color = Color(0xFF64748B), fontSize = 12.sp)
                                        }
                                    }
                                } else {
                                    LazyColumn(
                                        modifier = Modifier.weight(1f).fillMaxWidth(),
                                        contentPadding = PaddingValues(12.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        items(filteredDeliveries) { delivery ->
                                            val coworker = collaborators.find { c -> c.collaboratorId == delivery.collaboratorId }
                                            val epi = epis.find { e -> e.epiId == delivery.epiId }
                                            
                                            DeliveryCard(
                                                delivery = delivery,
                                                collaboratorName = coworker?.name ?: "Colaborador não encontrado",
                                                epiName = epi?.name ?: "EPI não encontrado",
                                                epiCa = epi?.ca ?: "N/A",
                                                onEdit = {
                                                    deliveryToEdit = it
                                                    screenState = EpiScreenState.EDIT_DELIVERY
                                                },
                                                onDelete = { viewModel.deleteDelivery(it.deliveryId) }
                                            )
                                        }
                                    }
                                }
                            }
                        }
                        2 -> {
                            // TAB 2: Signing sheet generation (FICHAS DE EPI)
                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .verticalScroll(rememberScrollState())
                                    .padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                Column(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalArrangement = Arrangement.spacedBy(16.dp)
                                ) {
                                        Text(
                                            "Emitir Ficha de Entrega do Funcionário",
                                            fontWeight = FontWeight.Bold,
                                            color = textPrimaryColor,
                                            fontSize = 14.sp
                                        )

                                        // Choose Employee
                                        var selectedCollabForSheet by remember { mutableStateOf<Collaborator?>(null) }
                                        var expandedCollabDropdown by remember { mutableStateOf(false) }
                                        var showCollabSelectionDialog by remember { mutableStateOf(false) }
                                        var collabSearchQuery by remember { mutableStateOf("") }

                                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                            Text("Selecione o Colaborador*", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = textSecondaryColor)
                                            Box(modifier = Modifier.fillMaxWidth()) {
                                                OutlinedTextField(
                                                    value = selectedCollabForSheet?.name ?: "Escolha o profissional...",
                                                    onValueChange = {},
                                                    readOnly = true,
                                                    textStyle = androidx.compose.ui.text.TextStyle(fontSize = 13.sp, color = textPrimaryColor),
                                                    modifier = Modifier.fillMaxWidth(),
                                                    shape = RoundedCornerShape(12.dp),
                                                    leadingIcon = { Icon(Icons.Default.Person, contentDescription = null, tint = Color(0xFF129E91)) },
                                                    trailingIcon = {
                                                        IconButton(onClick = { showCollabSelectionDialog = !showCollabSelectionDialog }) {
                                                            Icon(
                                                                imageVector = if (showCollabSelectionDialog) Icons.Default.ArrowDropUp else Icons.Default.ArrowDropDown,
                                                                contentDescription = "Dropdown"
                                                            )
                                                        }
                                                    },
                                                    colors = OutlinedTextFieldDefaults.colors(
                                                         focusedBorderColor = Color(0xFF129E91),
                                                         unfocusedBorderColor = dividerCol,
                                                         focusedContainerColor = if (isDark) Color(0xFF1E293B) else Color.White,
                                                         unfocusedContainerColor = if (isDark) Color(0xFF1E293B) else Color.White
                                                    )
                                                 )
                                                 Box(modifier = Modifier.matchParentSize().clickable { showCollabSelectionDialog = true })

                                                 if (showCollabSelectionDialog) {
                                                     androidx.compose.ui.window.Dialog(
                                                         onDismissRequest = { 
                                                             showCollabSelectionDialog = false
                                                             collabSearchQuery = ""
                                                         }
                                                     ) {
                                                         Card(
                                                             modifier = Modifier
                                                                 .fillMaxWidth()
                                                                 .fillMaxHeight(0.75f),
                                                             shape = RoundedCornerShape(16.dp),
                                                             colors = CardDefaults.cardColors(containerColor = surfaceCol),
                                                             border = BorderStroke(1.dp, dividerCol)
                                                         ) {
                                                             Column(
                                                                 modifier = Modifier
                                                                     .fillMaxSize()
                                                                     .padding(16.dp),
                                                                 verticalArrangement = Arrangement.spacedBy(12.dp)
                                                             ) {
                                                                 Row(
                                                                     modifier = Modifier.fillMaxWidth(),
                                                                     horizontalArrangement = Arrangement.SpaceBetween,
                                                                     verticalAlignment = Alignment.CenterVertically
                                                                 ) {
                                                                     Text(
                                                                         text = "Selecionar Colaborador",
                                                                         fontSize = 15.sp,
                                                                         fontWeight = FontWeight.Bold,
                                                                         color = textPrimaryColor
                                                                     )
                                                                     IconButton(
                                                                         onClick = { 
                                                                             showCollabSelectionDialog = false
                                                                             collabSearchQuery = ""
                                                                         },
                                                                         modifier = Modifier.size(32.dp)
                                                                     ) {
                                                                         Icon(
                                                                             imageVector = Icons.Default.Close,
                                                                             contentDescription = "Fechar",
                                                                             tint = Color(0xFF129E91),
                                                                             modifier = Modifier.size(20.dp)
                                                                         )
                                                                     }
                                                                 }

                                                                 HorizontalDivider(color = dividerCol)

                                                                 OutlinedTextField(
                                                                     value = collabSearchQuery,
                                                                     onValueChange = { collabSearchQuery = it },
                                                                     placeholder = { Text("Pesquisar pelo nome...", fontSize = 13.sp, color = textSecondaryColor) },
                                                                     modifier = Modifier.fillMaxWidth(),
                                                                     singleLine = true,
                                                                     shape = RoundedCornerShape(10.dp),
                                                                     leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = Color(0xFF129E91), modifier = Modifier.size(18.dp)) },
                                                                     colors = OutlinedTextFieldDefaults.colors(
                                                                         focusedBorderColor = Color(0xFF129E91),
                                                                         unfocusedBorderColor = dividerCol,
                                                                         focusedContainerColor = if (isDark) Color(0xFF1E293B) else Color(0xFFF1F5F9),
                                                                         unfocusedContainerColor = if (isDark) Color(0xFF1E293B) else Color(0xFFF1F5F9)
                                                                     )
                                                                 )

                                                                 val filteredCollabs = collaborators.filter {
                                                                     it.name.contains(collabSearchQuery, ignoreCase = true)
                                                                 }

                                                                 if (filteredCollabs.isEmpty()) {
                                                                     Box(
                                                                         modifier = Modifier
                                                                             .fillMaxWidth()
                                                                             .weight(1f),
                                                                         contentAlignment = Alignment.Center
                                                                     ) {
                                                                         Text(
                                                                             text = "Nenhum colaborador encontrado.",
                                                                             color = textSecondaryColor,
                                                                             fontSize = 12.sp,
                                                                             fontWeight = FontWeight.Medium
                                                                         )
                                                                     }
                                                                 } else {
                                                                     LazyColumn(
                                                                         modifier = Modifier
                                                                             .fillMaxWidth()
                                                                             .weight(1f),
                                                                         verticalArrangement = Arrangement.spacedBy(8.dp)
                                                                     ) {
                                                                         items(filteredCollabs) { colleague ->
                                                                             val initials = colleague.name.split(" ")
                                                                                 .filter { it.isNotEmpty() }
                                                                                 .take(2)
                                                                                 .map { it.first().uppercase() }
                                                                                 .joinToString("")

                                                                             Card(
                                                                                 modifier = Modifier
                                                                                     .fillMaxWidth()
                                                                                     .clickable {
                                                                                         selectedCollabForSheet = colleague
                                                                                         showCollabSelectionDialog = false
                                                                                         collabSearchQuery = ""
                                                                                     },
                                                                                 shape = RoundedCornerShape(12.dp),
                                                                                 colors = CardDefaults.cardColors(
                                                                                     containerColor = if (isDark) Color(0xFF1E293B) else Color(0xFFF8F9FA)
                                                                                 ),
                                                                                 border = BorderStroke(1.dp, dividerCol)
                                                                             ) {
                                                                                 Row(
                                                                                     modifier = Modifier
                                                                                         .fillMaxWidth()
                                                                                         .padding(10.dp),
                                                                                     verticalAlignment = Alignment.CenterVertically
                                                                                 ) {
                                                                                     Box(
                                                                                         modifier = Modifier
                                                                                             .size(32.dp)
                                                                                             .clip(CircleShape)
                                                                                             .background(Color(0xFF129E91).copy(alpha = 0.15f)),
                                                                                         contentAlignment = Alignment.Center
                                                                                     ) {
                                                                                         Text(
                                                                                             text = initials,
                                                                                             fontSize = 11.sp,
                                                                                             fontWeight = FontWeight.Bold,
                                                                                             color = if (isDark) Color(0xFF2DD4BF) else Color(0xFF129E91)
                                                                                         )
                                                                                     }

                                                                                     Spacer(modifier = Modifier.width(10.dp))

                                                                                     Column(modifier = Modifier.weight(1f)) {
                                                                                         Text(
                                                                                             text = colleague.name,
                                                                                             fontSize = 13.sp,
                                                                                             fontWeight = FontWeight.Bold,
                                                                                             color = textPrimaryColor
                                                                                         )
                                                                                         Text(
                                                                                             text = "${colleague.role} • ${colleague.sector}",
                                                                                             fontSize = 10.sp,
                                                                                             color = textSecondaryColor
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

                                        if (selectedCollabForSheet != null) {
                                            val colleague = selectedCollabForSheet!!
                                            val colleagueDeliveries = epiDeliveries.filter { d -> d.collaboratorId == colleague.collaboratorId }

                                            // Filter Period Choices
                                            var selectedPeriod by remember { mutableStateOf("Todo período") }
                                            val periodOptions = listOf("Todo período", "12 meses", "6 meses")

                                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                                Text("Selecione o Período*", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = textSecondaryColor)
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                                ) {
                                                    periodOptions.forEach { periodName ->
                                                        val isSelected = selectedPeriod == periodName
                                                        Card(
                                                            modifier = Modifier
                                                                .weight(1f)
                                                                .clickable { selectedPeriod = periodName },
                                                            shape = RoundedCornerShape(10.dp),
                                                            colors = CardDefaults.cardColors(
                                                                containerColor = if (isSelected) (if (isDark) Color(0xFF0F766E) else Color(0xFFE5F4F1)) else surfaceCol
                                                            ),
                                                            border = BorderStroke(
                                                                1.dp,
                                                                if (isSelected) Color(0xFF129E91) else dividerCol
                                                            )
                                                        ) {
                                                            Box(
                                                                modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp, horizontal = 2.dp),
                                                                contentAlignment = Alignment.Center
                                                            ) {
                                                                Text(
                                                                    text = periodName,
                                                                    fontSize = 10.sp,
                                                                    fontWeight = FontWeight.Bold,
                                                                    color = if (isSelected) (if (isDark) Color.White else Color(0xFF129E91)) else textSecondaryColor,
                                                                    textAlign = TextAlign.Center,
                                                                    maxLines = 1,
                                                                    softWrap = false
                                                                 )
                                                            }
                                                        }
                                                    }
                                                }
                                            }

                                            // Options for signing
                                            var collaboratorSignature by remember { mutableStateOf(false) }
                                            var responsibleSignature by remember { mutableStateOf(false) }
                                            val signaturePaths = remember { mutableStateListOf<List<Pair<Float, Float>>>() }
                                            val currentPath = remember { mutableStateOf<List<Pair<Float, Float>>>(emptyList()) }
                                            val responsibleSignaturePaths = remember { mutableStateListOf<List<Pair<Float, Float>>>() }
                                            val currentResponsiblePath = remember { mutableStateOf<List<Pair<Float, Float>>>(emptyList()) }

                                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                                Text("Campos de Assinatura", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color(0xFF475569))
                                                
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Checkbox(
                                                        checked = collaboratorSignature,
                                                        onCheckedChange = { collaboratorSignature = it },
                                                        colors = CheckboxDefaults.colors(checkedColor = Color(0xFF129E91))
                                                    )
                                                    Text("Incluir Assinatura do Colaborador", fontSize = 12.sp, color = textPrimaryColor)
                                                }

                                                if (collaboratorSignature) {
                                                    Spacer(modifier = Modifier.height(4.dp))
                                                    Column(
                                                        modifier = Modifier
                                                            .fillMaxWidth()
                                                            .background(surfaceCol)
                                                            .border(1.dp, dividerCol, RoundedCornerShape(12.dp))
                                                            .padding(12.dp),
                                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                                    ) {
                                                        Row(
                                                            modifier = Modifier.fillMaxWidth(),
                                                            horizontalArrangement = Arrangement.SpaceBetween,
                                                            verticalAlignment = Alignment.CenterVertically
                                                        ) {
                                                            Text("Assinatura Digital", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = if (isDark) Color(0xFF2DD4BF) else Color(0xFF0F766E))
                                                            TextButton(
                                                                onClick = { signaturePaths.clear() },
                                                                colors = ButtonDefaults.textButtonColors(contentColor = Color(0xFFB3261E))
                                                            ) {
                                                                Icon(Icons.Default.DeleteSweep, contentDescription = "Limpar", modifier = Modifier.size(15.dp))
                                                                Spacer(modifier = Modifier.width(3.dp))
                                                                Text("Limpar", fontSize = 10.sp)
                                                            }
                                                        }

                                                        Box(
                                                            modifier = Modifier
                                                                .fillMaxWidth()
                                                                .height(110.dp)
                                                                .clip(RoundedCornerShape(8.dp))
                                                                .background(if (isDark) Color(0xFF0F172A) else Color(0xFFF8F9FA))
                                                                .pointerInput(Unit) {
                                                                    detectDragGestures(
                                                                        onDragStart = { offset ->
                                                                            currentPath.value = listOf(Pair(offset.x, offset.y))
                                                                        },
                                                                        onDrag = { change, dragAmount ->
                                                                            change.consume()
                                                                            val pos = change.position
                                                                            currentPath.value = currentPath.value + Pair(pos.x, pos.y)
                                                                        },
                                                                        onDragEnd = {
                                                                            if (currentPath.value.isNotEmpty()) {
                                                                                signaturePaths.add(currentPath.value)
                                                                                currentPath.value = emptyList()
                                                                            }
                                                                        }
                                                                    )
                                                                }
                                                        ) {
                                                            Canvas(modifier = Modifier.fillMaxSize()) {
                                                                for (path in signaturePaths) {
                                                                    if (path.isEmpty()) continue
                                                                    val drawPath = androidx.compose.ui.graphics.Path().apply {
                                                                        moveTo(path[0].first, path[0].second)
                                                                        for (i in 1 until path.size) {
                                                                            lineTo(path[i].first, path[i].second)
                                                                        }
                                                                    }
                                                                    drawPath(
                                                                        path = drawPath,
                                                                        color = if (isDark) Color(0xFF38BDF8) else Color(0xFF1E3A8A), // Navy blue or light blue ink
                                                                        style = androidx.compose.ui.graphics.drawscope.Stroke(
                                                                            width = 4.5f,
                                                                            cap = androidx.compose.ui.graphics.StrokeCap.Round,
                                                                            join = androidx.compose.ui.graphics.StrokeJoin.Round
                                                                        )
                                                                    )
                                                                }

                                                                val active = currentPath.value
                                                                if (active.isNotEmpty()) {
                                                                    val drawPath = androidx.compose.ui.graphics.Path().apply {
                                                                        moveTo(active[0].first, active[0].second)
                                                                        for (i in 1 until active.size) {
                                                                            lineTo(active[i].first, active[i].second)
                                                                        }
                                                                    }
                                                                    drawPath(
                                                                        path = drawPath,
                                                                        color = if (isDark) Color(0xFF38BDF8) else Color(0xFF1E3A8A),
                                                                        style = androidx.compose.ui.graphics.drawscope.Stroke(
                                                                            width = 4.5f,
                                                                            cap = androidx.compose.ui.graphics.StrokeCap.Round,
                                                                            join = androidx.compose.ui.graphics.StrokeJoin.Round
                                                                        )
                                                                    )
                                                                }
                                                            }

                                                            if (signaturePaths.isEmpty() && currentPath.value.isEmpty()) {
                                                                Text(
                                                                    "Assine digitalmente aqui",
                                                                    fontSize = 11.sp,
                                                                    color = Color(0xFF94A3B8),
                                                                    modifier = Modifier.align(Alignment.Center)
                                                                )
                                                            }
                                                        }
                                                    }
                                                    Spacer(modifier = Modifier.height(6.dp))
                                                }

                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Checkbox(
                                                        checked = responsibleSignature,
                                                        onCheckedChange = { responsibleSignature = it },
                                                        colors = CheckboxDefaults.colors(checkedColor = Color(0xFF129E91))
                                                    )
                                                    Text("Incluir Assinatura do Responsável (SST)", fontSize = 12.sp, color = textPrimaryColor)
                                                }

                                                if (responsibleSignature) {
                                                    Spacer(modifier = Modifier.height(4.dp))
                                                    Column(
                                                        modifier = Modifier
                                                            .fillMaxWidth()
                                                            .background(surfaceCol)
                                                            .border(1.dp, dividerCol, RoundedCornerShape(12.dp))
                                                            .padding(12.dp),
                                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                                    ) {
                                                        Row(
                                                            modifier = Modifier.fillMaxWidth(),
                                                            horizontalArrangement = Arrangement.SpaceBetween,
                                                            verticalAlignment = Alignment.CenterVertically
                                                        ) {
                                                            Text("Assinatura do Responsável", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = if (isDark) Color(0xFF2DD4BF) else Color(0xFF0F766E))
                                                            TextButton(
                                                                onClick = { responsibleSignaturePaths.clear() },
                                                                colors = ButtonDefaults.textButtonColors(contentColor = Color(0xFFB3261E))
                                                            ) {
                                                                Icon(Icons.Default.DeleteSweep, contentDescription = "Limpar", modifier = Modifier.size(15.dp))
                                                                Spacer(modifier = Modifier.width(3.dp))
                                                                Text("Limpar", fontSize = 10.sp)
                                                            }
                                                        }

                                                        Box(
                                                            modifier = Modifier
                                                                .fillMaxWidth()
                                                                .height(110.dp)
                                                                .clip(RoundedCornerShape(8.dp))
                                                                .background(if (isDark) Color(0xFF0F172A) else Color(0xFFF8F9FA))
                                                                .pointerInput(Unit) {
                                                                    detectDragGestures(
                                                                        onDragStart = { offset ->
                                                                            currentResponsiblePath.value = listOf(Pair(offset.x, offset.y))
                                                                        },
                                                                        onDrag = { change, dragAmount ->
                                                                            change.consume()
                                                                            val pos = change.position
                                                                            currentResponsiblePath.value = currentResponsiblePath.value + Pair(pos.x, pos.y)
                                                                        },
                                                                        onDragEnd = {
                                                                            if (currentResponsiblePath.value.isNotEmpty()) {
                                                                                responsibleSignaturePaths.add(currentResponsiblePath.value)
                                                                                currentResponsiblePath.value = emptyList()
                                                                            }
                                                                        }
                                                                    )
                                                                }
                                                        ) {
                                                            Canvas(modifier = Modifier.fillMaxSize()) {
                                                                for (path in responsibleSignaturePaths) {
                                                                    if (path.isEmpty()) continue
                                                                    val drawPath = androidx.compose.ui.graphics.Path().apply {
                                                                        moveTo(path[0].first, path[0].second)
                                                                        for (i in 1 until path.size) {
                                                                            lineTo(path[i].first, path[i].second)
                                                                        }
                                                                    }
                                                                    drawPath(
                                                                        path = drawPath,
                                                                        color = if (isDark) Color(0xFF38BDF8) else Color(0xFF1E3A8A), // Navy blue or light blue ink
                                                                        style = androidx.compose.ui.graphics.drawscope.Stroke(
                                                                            width = 4.5f,
                                                                            cap = androidx.compose.ui.graphics.StrokeCap.Round,
                                                                            join = androidx.compose.ui.graphics.StrokeJoin.Round
                                                                        )
                                                                    )
                                                                }

                                                                val active = currentResponsiblePath.value
                                                                if (active.isNotEmpty()) {
                                                                    val drawPath = androidx.compose.ui.graphics.Path().apply {
                                                                        moveTo(active[0].first, active[0].second)
                                                                        for (i in 1 until active.size) {
                                                                            lineTo(active[i].first, active[i].second)
                                                                        }
                                                                    }
                                                                    drawPath(
                                                                        path = drawPath,
                                                                        color = if (isDark) Color(0xFF38BDF8) else Color(0xFF1E3A8A),
                                                                        style = androidx.compose.ui.graphics.drawscope.Stroke(
                                                                            width = 4.5f,
                                                                            cap = androidx.compose.ui.graphics.StrokeCap.Round,
                                                                            join = androidx.compose.ui.graphics.StrokeJoin.Round
                                                                        )
                                                                    )
                                                                }
                                                            }

                                                            if (responsibleSignaturePaths.isEmpty() && currentResponsiblePath.value.isEmpty()) {
                                                                Text(
                                                                    "Assine digitalmente aqui (SST)",
                                                                    fontSize = 11.sp,
                                                                    color = Color(0xFF94A3B8),
                                                                    modifier = Modifier.align(Alignment.Center)
                                                                )
                                                            }
                                                        }
                                                    }
                                                    Spacer(modifier = Modifier.height(6.dp))
                                                }
                                            }

                                            // Count eligible deliveries based on filter period
                                            val filteredPeriodDeliveries = filterDeliveriesByPeriod(colleagueDeliveries, selectedPeriod)

                                            Spacer(modifier = Modifier.height(4.dp))

                                            Box(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .background(Color(0xFFE5F4F1), RoundedCornerShape(8.dp))
                                                    .padding(12.dp)
                                            ) {
                                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                                    Text(
                                                        "Geração rápida da ficha de EPI:",
                                                        fontWeight = FontWeight.Bold,
                                                        fontSize = 11.sp,
                                                        color = Color(0xFF059669)
                                                    )
                                                    Text(
                                                        "Exibe as informações profissionais do colaborador e anexa as últimas entregas atendendo ao filtro do período.",
                                                        fontSize = 10.sp,
                                                        color = Color(0xFF059669)
                                                    )
                                                    Text(
                                                        "Total de entregas ativas para o período: ${filteredPeriodDeliveries.size}",
                                                        fontSize = 11.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        color = Color(0xFF0F766E)
                                                    )
                                                }
                                            }

                                            Spacer(modifier = Modifier.height(4.dp))

                                            // ACTION BUTTON - SHARE PDF
                                            Button(
                                                onClick = {
                                                    val deliveryPairs = filteredPeriodDeliveries.mapNotNull { delivery ->
                                                        val matchedEpi = epis.find { e -> e.epiId == delivery.epiId }
                                                        if (matchedEpi != null) Pair(delivery, matchedEpi) else null
                                                    }
                                                    PdfReportExporter.exportEpiDeliverySheet(
                                                        context = context,
                                                        company = company,
                                                        collaborator = colleague,
                                                        deliveries = deliveryPairs,
                                                        collaboratorSignature = collaboratorSignature,
                                                        responsibleSignature = responsibleSignature,
                                                        shareOnly = true, // FOR CARING SHARING (Intent ACTION_SEND via FileProvider)
                                                        collaboratorSignaturePaths = if (collaboratorSignature && signaturePaths.isNotEmpty()) signaturePaths.toList() else null,
                                                        responsibleSignaturePaths = if (responsibleSignature && responsibleSignaturePaths.isNotEmpty()) responsibleSignaturePaths.toList() else null
                                                    )
                                                    Toast.makeText(context, "Compartilhando ficha de EPI...", Toast.LENGTH_SHORT).show()
                                                },
                                                modifier = Modifier.fillMaxWidth().testTag("generate_epi_pdf_button"),
                                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF129E91)),
                                                shape = RoundedCornerShape(10.dp)
                                            ) {
                                                Icon(Icons.Default.Assignment, contentDescription = null, modifier = Modifier.size(16.dp))
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Text("Gerar Ficha de EPI", fontWeight = FontWeight.Bold)
                                            }
                                        } else {
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .height(140.dp)
                                                    .background(Color(0xFFF1F5F9), RoundedCornerShape(12.dp)),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Text(
                                                    "Selecione um funcionário acima para ver as opções e gerar a Ficha de EPI.",
                                                    fontSize = 11.sp,
                                                    color = Color(0xFF64748B),
                                                    textAlign = TextAlign.Center,
                                                    modifier = Modifier.padding(20.dp)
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

// ------------------- SUBCOMPOSABLES & MINI CARDS -------------------

@Composable
fun getBodyPartIcon(category: String): androidx.compose.ui.graphics.vector.ImageVector {
    return when (category) {
        "Cabeça" -> Icons.Default.Face
        "Olhos" -> Icons.Default.Visibility
        "Face" -> Icons.Default.Face
        "Audição" -> Icons.Default.Hearing
        "Vias Respiratórias" -> Icons.Default.Air
        "Mãos" -> Icons.Default.Accessibility
        "Braços e Antebraços" -> Icons.Default.Accessibility
        "Tronco" -> Icons.Default.AccessibilityNew
        "Corpo Inteiro" -> Icons.Default.Man
        "Pernas" -> Icons.Default.DirectionsWalk
        "Pés" -> Icons.Default.DirectionsWalk
        "Proteção Contra Quedas" -> Icons.Default.Security
        else -> Icons.Default.Shield
    }
}

@Composable
fun EpiCard(
    epi: Epi,
    onEdit: (Epi) -> Unit,
    onDelete: (Epi) -> Unit
) {
    val isDark = com.example.ui.theme.LocalIsDarkTheme.current
    val surfaceCol = if (isDark) Color(0xFF1E293B) else Color.White
    val dividerCol = if (isDark) Color(0xFF475569) else Color(0xFFE2E8F0)
    val textPrimaryColor = if (isDark) Color.White else Color(0xFF1E293B)
    val textSecondaryColor = if (isDark) Color(0xFF94A3B8) else Color(0xFF475569)

    var expanded by remember { mutableStateOf(false) }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { expanded = !expanded },
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = surfaceCol),
        border = BorderStroke(1.dp, dividerCol)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(Color(0xFF129E91).copy(alpha = 0.15f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = getBodyPartIcon(epi.category),
                            contentDescription = null,
                            tint = Color(0xFF129E91),
                            modifier = Modifier.size(16.dp)
                        )
                    }
                    Text(
                        text = epi.name,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = textPrimaryColor,
                        maxLines = if (expanded) Int.MAX_VALUE else 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                IconButton(onClick = { expanded = !expanded }, modifier = Modifier.size(32.dp)) {
                    Icon(
                        imageVector = if (expanded) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                        contentDescription = if (expanded) "Recolher" else "Expandir",
                        tint = Color(0xFF64748B)
                    )
                }
            }

            if (expanded) {
                HorizontalDivider(color = Color(0xFFF1F5F9))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text("Certificado de Aprovação", fontSize = 10.sp, color = Color(0xFF64748B))
                        Text("CA: ${epi.ca}", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = textPrimaryColor)
                    }

                    Column(horizontalAlignment = Alignment.End) {
                        Text("Qtd em Estoque", fontSize = 10.sp, color = Color(0xFF64748B))
                        val color = if (epi.stockQuantity <= 3) Color(0xFFB3261E) else Color(0xFF0369A1)
                        Text(
                            "${epi.stockQuantity} un",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = color
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text("Fabricante / Marca", fontSize = 10.sp, color = Color(0xFF64748B))
                        Text(epi.manufacturer.ifEmpty { "N/A" }, fontSize = 12.sp, fontWeight = FontWeight.Medium, color = textPrimaryColor)
                    }

                    Column(horizontalAlignment = Alignment.End) {
                        Text("Validade Recomendada", fontSize = 10.sp, color = Color(0xFF64748B))
                        Text("${epi.validityMonths} meses", fontSize = 12.sp, fontWeight = FontWeight.Medium, color = textPrimaryColor)
                    }
                }

                if (epi.description.isNotBlank()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(if (isDark) Color(0xFF1E293B) else Color(0xFFF8F9FA), RoundedCornerShape(8.dp))
                            .padding(8.dp)
                    ) {
                        Text(
                            text = epi.description,
                            fontSize = 11.sp,
                            color = Color(0xFF475569)
                        )
                    }
                }

                HorizontalDivider(color = dividerCol)

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Left-aligned badge with name of body part category
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(Color(0xFFE0F2FE))
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = epi.category.ifEmpty { "Cabeça" },
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF0369A1)
                        )
                    }

                    // Right-aligned action icons
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        IconButton(
                            onClick = { onEdit(epi) },
                            modifier = Modifier.size(36.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Edit,
                                contentDescription = "Editar",
                                tint = Color(0xFF129E91),
                                modifier = Modifier.size(18.dp)
                            )
                        }

                        var showDeleteConfirm by remember { mutableStateOf(false) }
                        IconButton(
                            onClick = { showDeleteConfirm = true },
                            modifier = Modifier.size(36.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Delete,
                                contentDescription = "Excluir",
                                tint = Color(0xFFB3261E),
                                modifier = Modifier.size(18.dp)
                            )
                        }

                        if (showDeleteConfirm) {
                            AlertDialog(
                                onDismissRequest = { showDeleteConfirm = false },
                                title = { Text("Confirmar Exclusão", fontWeight = FontWeight.Bold, fontSize = 16.sp) },
                                text = { Text("Deseja realmente excluir o EPI \"${epi.name}\"? Esta ação não poderá ser desfeita.") },
                                confirmButton = {
                                    Button(
                                        onClick = {
                                            showDeleteConfirm = false
                                            onDelete(epi)
                                        },
                                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFB3261E))
                                    ) {
                                        Text("Excluir", color = Color.White)
                                    }
                                },
                                dismissButton = {
                                    TextButton(onClick = { showDeleteConfirm = false }) {
                                        Text("Cancelar", color = Color(0xFF64748B))
                                    }
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun DeliveryCard(
    delivery: EpiDelivery,
    collaboratorName: String,
    epiName: String,
    epiCa: String,
    onEdit: (EpiDelivery) -> Unit,
    onDelete: (EpiDelivery) -> Unit
) {
    val isDark = com.example.ui.theme.LocalIsDarkTheme.current
    val surfaceCol = if (isDark) Color(0xFF1E293B) else Color.White
    val dividerCol = if (isDark) Color(0xFF475569) else Color(0xFFE2E8F0)
    val textPrimaryColor = if (isDark) Color.White else Color(0xFF1E293B)
    val textSecondaryColor = if (isDark) Color(0xFF94A3B8) else Color(0xFF475569)
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = surfaceCol),
        border = BorderStroke(1.dp, dividerCol)
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = collaboratorName,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = textPrimaryColor
                        )
                    Text(
                        text = "Entregue: $epiName (CA: $epiCa)",
                        fontSize = 11.sp,
                        color = Color(0xFF64748B),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Row {
                    IconButton(onClick = { onEdit(delivery) }, modifier = Modifier.size(28.dp)) {
                        Icon(Icons.Default.Edit, contentDescription = "Editar", tint = Color(0xFF64748B), modifier = Modifier.size(14.dp))
                    }
                    IconButton(onClick = { onDelete(delivery) }, modifier = Modifier.size(28.dp)) {
                        Icon(Icons.Default.Delete, contentDescription = "Excluir", tint = Color(0xFFB3261E), modifier = Modifier.size(14.dp))
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth().background(if (isDark) Color(0xFF1E293B) else Color(0xFFF8F9FA), RoundedCornerShape(6.dp)).padding(6.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text("Data de Entrega", fontSize = 9.sp, color = Color(0xFF64748B))
                    Text(delivery.deliveryDate, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = textPrimaryColor)
                }

                Column {
                    Text("Validade / Vencimento", fontSize = 9.sp, color = Color(0xFF64748B))
                    val isExpired = isDeliveryExpired(delivery.expirationDate)
                    Text(
                        delivery.expirationDate,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (isExpired) Color(0xFFB3261E) else Color(0xFF0F766E)
                    )
                }

                Column(horizontalAlignment = Alignment.End) {
                    Text("Qtd", fontSize = 9.sp, color = Color(0xFF64748B))
                    Text("${delivery.quantity} un", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color(0xFF129E91))
                }
            }
        }
    }
}

// ------------------- FULL SCREEN MODERN FORMS -------------------

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EpiFormPage(
    epi: Epi?,
    onDismiss: () -> Unit,
    onSave: (name: String, ca: String, manufacturer: String, description: String, category: String, validityMonths: Int, stockQuantity: Int) -> Unit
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

    val specHeaderBg = if (isDark) Color(0xFF2E1B4E) else Color(0xFFF3EDF7)
    val specHeaderTint = if (isDark) Color(0xFFC084FC) else Color(0xFF6750A4)

    var name by remember { mutableStateOf(epi?.name ?: "") }
    var ca by remember { mutableStateOf(epi?.ca ?: "") }
    var manufacturer by remember { mutableStateOf(epi?.manufacturer ?: "") }
    var description by remember { mutableStateOf(epi?.description ?: "") }
    var category by remember { mutableStateOf(epi?.category ?: "Cabeça") }
    var validityMonths by remember { mutableStateOf(epi?.validityMonths?.toString() ?: "12") }
    var stockQuantity by remember { mutableStateOf(epi?.stockQuantity?.toString() ?: "10") }

    val bodyPartOptions = listOf(
        "Cabeça", "Olhos", "Face", "Audição", "Vias Respiratórias", "Mãos",
        "Braços e Antebraços", "Tronco", "Corpo Inteiro", "Pernas", "Pés", "Proteção Contra Quedas"
    )
    var bodyPartExpanded by remember { mutableStateOf(false) }

    var nameError by remember { mutableStateOf(false) }
    var caError by remember { mutableStateOf(false) }
    var errorText by remember { mutableStateOf("") }

    val focusManager = LocalFocusManager.current
    val scrollState = rememberScrollState()

    // Dismiss focus on scroll
    if (scrollState.isScrollInProgress) {
        focusManager.clearFocus()
    }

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
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(Unit) {
                        detectTapGestures(onTap = {
                            focusManager.clearFocus()
                        })
                    }
            ) {
                // Form TopBar with statusBarsPadding and background surfaceCol
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .background(surfaceCol)
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(buttonBgCol)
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
                        text = if (epi == null) "Cadastrar Novo EPI" else "Editar EPI",
                        color = textPrimary,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.weight(1f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )

                    Spacer(modifier = Modifier.width(12.dp))

                    // Save V button in the topbar
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(buttonBgCol)
                            .clickable {
                                if (name.isBlank()) {
                                    nameError = true
                                    errorText = "O nome do EPI é obrigatório!"
                                } else if (ca.isBlank()) {
                                    caError = true
                                    errorText = "O Certificado de Aprovação (C.A) é obrigatório!"
                                } else {
                                    onSave(
                                        name,
                                        ca,
                                        manufacturer,
                                        description,
                                        category,
                                        validityMonths.toIntOrNull() ?: 12,
                                        stockQuantity.toIntOrNull() ?: 0
                                    )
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

                HorizontalDivider(color = dividerCol)

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .verticalScroll(scrollState)
                        .padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    // Replicated Section Header styled to match CollaboratorFormPage
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(specHeaderBg)
                            .padding(horizontal = 12.dp, vertical = 8.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Shield,
                                contentDescription = null,
                                tint = specHeaderTint,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "ESPECIFICAÇÕES DO EQUIPAMENTO",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = specHeaderTint
                            )
                        }
                    }

                    // Name Field with 16.dp corners and theme
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it; nameError = false; errorText = "" },
                        label = { Text("Nome do EPI*", fontSize = 12.sp) },
                        placeholder = { Text("E.g., Óculos de Proteção, Botina...", fontSize = 12.sp) },
                        isError = nameError,
                        textStyle = androidx.compose.ui.text.TextStyle(fontSize = 13.sp),
                        modifier = Modifier.fillMaxWidth().testTag("epi_name_field"),
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = specHeaderTint,
                            unfocusedBorderColor = borderCol,
                            focusedLabelColor = specHeaderTint,
                            unfocusedLabelColor = textSecondary,
                            focusedContainerColor = surfaceCol,
                            unfocusedContainerColor = surfaceCol,
                            focusedTextColor = textPrimary,
                            unfocusedTextColor = textPrimary
                        )
                    )

                    // Body Part Field with 16.dp corners and theme
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("Parte do Corpo*", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = textPrimary)
                        Box(modifier = Modifier.fillMaxWidth()) {
                            OutlinedTextField(
                                value = category,
                                onValueChange = {},
                                readOnly = true,
                                textStyle = androidx.compose.ui.text.TextStyle(fontSize = 13.sp),
                                modifier = Modifier.fillMaxWidth().testTag("epi_category_dropdown"),
                                shape = RoundedCornerShape(16.dp),
                                leadingIcon = { Icon(getBodyPartIcon(category), contentDescription = null, tint = specHeaderTint, modifier = Modifier.size(20.dp)) },
                                trailingIcon = {
                                    IconButton(onClick = { bodyPartExpanded = !bodyPartExpanded }) {
                                        Icon(
                                            imageVector = if (bodyPartExpanded) Icons.Default.ArrowDropUp else Icons.Default.ArrowDropDown,
                                            contentDescription = null,
                                            tint = specHeaderTint
                                        )
                                    }
                                },
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = specHeaderTint,
                                    unfocusedBorderColor = borderCol,
                                    focusedLabelColor = specHeaderTint,
                                    unfocusedLabelColor = textSecondary,
                                    focusedContainerColor = surfaceCol,
                                    unfocusedContainerColor = surfaceCol,
                                    focusedTextColor = textPrimary,
                                    unfocusedTextColor = textPrimary
                                )
                            )
                            Box(modifier = Modifier.matchParentSize().clickable { bodyPartExpanded = true })
                            
                            DropdownMenu(
                                expanded = bodyPartExpanded,
                                onDismissRequest = { bodyPartExpanded = false },
                                modifier = Modifier
                                    .fillMaxWidth(0.85f)
                                    .background(surfaceCol, RoundedCornerShape(12.dp))
                            ) {
                                bodyPartOptions.forEach { part ->
                                    DropdownMenuItem(
                                        text = {
                                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                                Icon(getBodyPartIcon(part), contentDescription = null, tint = textSecondary, modifier = Modifier.size(16.dp))
                                                Text(part, color = textPrimary)
                                            }
                                        },
                                        onClick = {
                                            category = part
                                            bodyPartExpanded = false
                                        }
                                    )
                                }
                            }
                        }
                    }

                    // CA Field with 16.dp corners and theme
                    OutlinedTextField(
                        value = ca,
                        onValueChange = { ca = it; caError = false; errorText = "" },
                        label = { Text("C.A (Certificado de Aprovação)*", fontSize = 12.sp) },
                        placeholder = { Text("E.g., 41235", fontSize = 12.sp) },
                        isError = caError,
                        textStyle = androidx.compose.ui.text.TextStyle(fontSize = 13.sp),
                        modifier = Modifier.fillMaxWidth().testTag("epi_ca_field"),
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = specHeaderTint,
                            unfocusedBorderColor = borderCol,
                            focusedLabelColor = specHeaderTint,
                            unfocusedLabelColor = textSecondary,
                            focusedContainerColor = surfaceCol,
                            unfocusedContainerColor = surfaceCol,
                            focusedTextColor = textPrimary,
                            unfocusedTextColor = textPrimary
                        )
                    )

                    // Manufacturer Field with 16.dp corners and theme
                    OutlinedTextField(
                        value = manufacturer,
                        onValueChange = { manufacturer = it },
                        label = { Text("Fabricante / Marca", fontSize = 12.sp) },
                        placeholder = { Text("E.g., 3M, Danny, Delta Plus", fontSize = 12.sp) },
                        textStyle = androidx.compose.ui.text.TextStyle(fontSize = 13.sp),
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = specHeaderTint,
                            unfocusedBorderColor = borderCol,
                            focusedLabelColor = specHeaderTint,
                            unfocusedLabelColor = textSecondary,
                            focusedContainerColor = surfaceCol,
                            unfocusedContainerColor = surfaceCol,
                            focusedTextColor = textPrimary,
                            unfocusedTextColor = textPrimary
                        )
                    )

                    // Validity and Stocks Row with 16.dp corners and theme
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        OutlinedTextField(
                            value = validityMonths,
                            onValueChange = { validityMonths = it },
                            label = { Text("Rec. Validade (Meses)", fontSize = 11.sp) },
                            textStyle = androidx.compose.ui.text.TextStyle(fontSize = 13.sp),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.weight(1f),
                            singleLine = true,
                            shape = RoundedCornerShape(16.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = specHeaderTint,
                                unfocusedBorderColor = borderCol,
                                focusedLabelColor = specHeaderTint,
                                unfocusedLabelColor = textSecondary,
                                focusedContainerColor = surfaceCol,
                                unfocusedContainerColor = surfaceCol,
                                focusedTextColor = textPrimary,
                                unfocusedTextColor = textPrimary
                            )
                        )

                        OutlinedTextField(
                            value = stockQuantity,
                            onValueChange = { stockQuantity = it },
                            label = { Text("Estoque Atual", fontSize = 11.sp) },
                            textStyle = androidx.compose.ui.text.TextStyle(fontSize = 13.sp),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.weight(1f),
                            singleLine = true,
                            shape = RoundedCornerShape(16.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = specHeaderTint,
                                unfocusedBorderColor = borderCol,
                                focusedLabelColor = specHeaderTint,
                                unfocusedLabelColor = textSecondary,
                                focusedContainerColor = surfaceCol,
                                unfocusedContainerColor = surfaceCol,
                                focusedTextColor = textPrimary,
                                unfocusedTextColor = textPrimary
                            )
                        )
                    }

                    // Description Field with 16.dp corners and theme
                    OutlinedTextField(
                        value = description,
                        onValueChange = { description = it },
                        label = { Text("Descrição / Ficha Técnica (Opcional)", fontSize = 12.sp) },
                        placeholder = { Text("Tamanho, materiais, normas correspondentes...", fontSize = 12.sp) },
                        textStyle = androidx.compose.ui.text.TextStyle(fontSize = 13.sp),
                        modifier = Modifier.fillMaxWidth().height(100.dp),
                        shape = RoundedCornerShape(16.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = specHeaderTint,
                            unfocusedBorderColor = borderCol,
                            focusedLabelColor = specHeaderTint,
                            unfocusedLabelColor = textSecondary,
                            focusedContainerColor = surfaceCol,
                            unfocusedContainerColor = surfaceCol,
                            focusedTextColor = textPrimary,
                            unfocusedTextColor = textPrimary
                        )
                    )

                    if (errorText.isNotEmpty()) {
                        Text(
                            text = errorText,
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(top = 4.dp)
                        )
                    }

                    Spacer(modifier = Modifier.height(8.dp))
                    Spacer(modifier = Modifier.navigationBarsPadding())
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DeliveryFormPage(
    delivery: EpiDelivery?,
    collaborators: List<Collaborator>,
    epis: List<Epi>,
    onDismiss: () -> Unit,
    onSave: (collaboratorId: String, epiId: String, date: String, quantity: Int, observations: String) -> Unit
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

    val specHeaderBg = if (isDark) Color(0xFF2E1B4E) else Color(0xFFF3EDF7)
    val specHeaderTint = if (isDark) Color(0xFFC084FC) else Color(0xFF6750A4)

    var selectedCollaborator by remember { mutableStateOf(collaborators.find { c -> c.collaboratorId == delivery?.collaboratorId }) }
    var selectedEpi by remember { mutableStateOf(epis.find { e -> e.epiId == delivery?.epiId }) }
    var deliveryDate by remember { mutableStateOf(delivery?.deliveryDate ?: SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date())) }
    var quantity by remember { mutableStateOf(delivery?.quantity?.toString() ?: "1") }
    var observations by remember { mutableStateOf(delivery?.observations ?: "") }

    var collabDropdownExpanded by remember { mutableStateOf(false) }
    var epiDropdownExpanded by remember { mutableStateOf(false) }

    var collabError by remember { mutableStateOf(false) }
    var epiError by remember { mutableStateOf(false) }
    var errorText by remember { mutableStateOf("") }

    val focusManager = LocalFocusManager.current
    val scrollState = rememberScrollState()

    if (scrollState.isScrollInProgress) {
        focusManager.clearFocus()
    }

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
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(Unit) {
                        detectTapGestures(onTap = {
                            focusManager.clearFocus()
                        })
                    }
            ) {
                // Form TopBar with statusBarsPadding and background surfaceCol
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .background(surfaceCol)
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(buttonBgCol)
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
                        text = if (delivery == null) "Lançar Nova Entrega" else "Editar Entrega",
                        color = textPrimary,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.weight(1f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )

                    Spacer(modifier = Modifier.width(12.dp))

                    // Save V button in the topbar
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(buttonBgCol)
                            .clickable {
                                if (selectedCollaborator == null) {
                                    collabError = true
                                    errorText = "O trabalhador é obrigatório!"
                                } else if (selectedEpi == null) {
                                    epiError = true
                                    errorText = "O Equipamento (EPI) é obrigatório!"
                                } else {
                                    onSave(
                                        selectedCollaborator!!.collaboratorId,
                                        selectedEpi!!.epiId,
                                        deliveryDate,
                                        quantity.toIntOrNull() ?: 1,
                                        observations
                                    )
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

                HorizontalDivider(color = dividerCol)

        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(scrollState)
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Replicated Section Header styled to match CollaboratorFormPage
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(8.dp))
                    .background(specHeaderBg)
                    .padding(horizontal = 12.dp, vertical = 8.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Assignment,
                        contentDescription = null,
                        tint = specHeaderTint,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "REGISTRO DE VINCULAÇÃO E ENTREGA",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = specHeaderTint
                    )
                }
            }

            // Collaborator selection
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("Selecione o Trabalhador*", fontWeight = FontWeight.Bold, fontSize = 11.sp, color = textPrimary)
                Box(modifier = Modifier.fillMaxWidth()) {
                    OutlinedTextField(
                        value = selectedCollaborator?.name ?: "Selecione o profissional...",
                        onValueChange = {},
                        readOnly = true,
                        isError = collabError,
                        textStyle = androidx.compose.ui.text.TextStyle(fontSize = 13.sp),
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        leadingIcon = { Icon(Icons.Default.Person, contentDescription = null, tint = specHeaderTint) },
                        trailingIcon = {
                            IconButton(onClick = { collabDropdownExpanded = !collabDropdownExpanded }) {
                                Icon(
                                    imageVector = if (collabDropdownExpanded) Icons.Default.ArrowDropUp else Icons.Default.ArrowDropDown,
                                    contentDescription = null,
                                    tint = specHeaderTint
                                )
                            }
                        },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = specHeaderTint,
                            unfocusedBorderColor = borderCol,
                            focusedLabelColor = specHeaderTint,
                            unfocusedLabelColor = textSecondary,
                            focusedContainerColor = surfaceCol,
                            unfocusedContainerColor = surfaceCol,
                            focusedTextColor = textPrimary,
                            unfocusedTextColor = textPrimary
                        )
                    )
                    Box(modifier = Modifier.matchParentSize().clickable { collabDropdownExpanded = true })

                    DropdownMenu(
                        expanded = collabDropdownExpanded,
                        onDismissRequest = { collabDropdownExpanded = false },
                        modifier = Modifier
                            .fillMaxWidth(0.9f)
                            .background(surfaceCol, RoundedCornerShape(12.dp))
                    ) {
                        collaborators.forEach { c ->
                            DropdownMenuItem(
                                text = { Text(c.name, color = textPrimary) },
                                onClick = {
                                    selectedCollaborator = c
                                    collabError = false
                                    collabDropdownExpanded = false
                                    errorText = ""
                                }
                            )
                        }
                    }
                }
            }

            // EPI selection
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("Selecione o Equipamento*", fontWeight = FontWeight.Bold, fontSize = 11.sp, color = textPrimary)
                Box(modifier = Modifier.fillMaxWidth()) {
                    OutlinedTextField(
                        value = selectedEpi?.name?.let { "$it (CA: ${selectedEpi?.ca})" } ?: "Selecione o EPI...",
                        onValueChange = {},
                        readOnly = true,
                        isError = epiError,
                        textStyle = androidx.compose.ui.text.TextStyle(fontSize = 13.sp),
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        leadingIcon = { Icon(Icons.Default.Shield, contentDescription = null, tint = Color(0xFF129E91)) },
                        trailingIcon = {
                            IconButton(onClick = { epiDropdownExpanded = !epiDropdownExpanded }) {
                                Icon(
                                    imageVector = if (epiDropdownExpanded) Icons.Default.ArrowDropUp else Icons.Default.ArrowDropDown,
                                    contentDescription = null,
                                    tint = specHeaderTint
                                )
                            }
                        },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = specHeaderTint,
                            unfocusedBorderColor = borderCol,
                            focusedLabelColor = specHeaderTint,
                            unfocusedLabelColor = textSecondary,
                            focusedContainerColor = surfaceCol,
                            unfocusedContainerColor = surfaceCol,
                            focusedTextColor = textPrimary,
                            unfocusedTextColor = textPrimary
                        )
                    )
                    Box(modifier = Modifier.matchParentSize().clickable { epiDropdownExpanded = true })

                    DropdownMenu(
                        expanded = epiDropdownExpanded,
                        onDismissRequest = { epiDropdownExpanded = false },
                        modifier = Modifier
                            .fillMaxWidth(0.9f)
                            .background(surfaceCol, RoundedCornerShape(12.dp))
                    ) {
                        epis.forEach { e ->
                            val quantityText = "Estoque: ${e.stockQuantity} un"
                            DropdownMenuItem(
                                text = { Text("${e.name} (CA: ${e.ca}) — $quantityText", color = textPrimary) },
                                onClick = {
                                    selectedEpi = e
                                    epiError = false
                                    epiDropdownExpanded = false
                                    errorText = ""
                                }
                            )
                        }
                    }
                }
            }

            // Date and Quantity Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedTextField(
                    value = deliveryDate,
                    onValueChange = { deliveryDate = it },
                    label = { Text("Data da Entrega*", fontSize = 12.sp) },
                    placeholder = { Text("YYYY-MM-DD", fontSize = 12.sp) },
                    textStyle = androidx.compose.ui.text.TextStyle(fontSize = 13.sp),
                    modifier = Modifier.weight(1.3f),
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = specHeaderTint,
                        unfocusedBorderColor = borderCol,
                        focusedLabelColor = specHeaderTint,
                        unfocusedLabelColor = textSecondary,
                        focusedContainerColor = surfaceCol,
                        unfocusedContainerColor = surfaceCol,
                        focusedTextColor = textPrimary,
                        unfocusedTextColor = textPrimary
                    )
                )

                OutlinedTextField(
                    value = quantity,
                    onValueChange = { quantity = it },
                    label = { Text("Qtd Entregue", fontSize = 12.sp) },
                    textStyle = androidx.compose.ui.text.TextStyle(fontSize = 13.sp),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.weight(0.7f),
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = specHeaderTint,
                        unfocusedBorderColor = borderCol,
                        focusedLabelColor = specHeaderTint,
                        unfocusedLabelColor = textSecondary,
                        focusedContainerColor = surfaceCol,
                        unfocusedContainerColor = surfaceCol,
                        focusedTextColor = textPrimary,
                        unfocusedTextColor = textPrimary
                    )
                )
            }

            // Observations
            OutlinedTextField(
                value = observations,
                onValueChange = { observations = it },
                label = { Text("Observações (Opcional)", fontSize = 12.sp) },
                placeholder = { Text("E.g., Substituição por desgaste natural...", fontSize = 12.sp) },
                textStyle = androidx.compose.ui.text.TextStyle(fontSize = 13.sp),
                modifier = Modifier.fillMaxWidth().height(80.dp),
                shape = RoundedCornerShape(16.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = specHeaderTint,
                    unfocusedBorderColor = borderCol,
                    focusedLabelColor = specHeaderTint,
                    unfocusedLabelColor = textSecondary,
                    focusedContainerColor = surfaceCol,
                    unfocusedContainerColor = surfaceCol,
                    focusedTextColor = textPrimary,
                    unfocusedTextColor = textPrimary
                )
            )

            if (errorText.isNotEmpty()) {
                Text(
                    text = errorText,
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(top = 4.dp)
                )
            }

            Spacer(modifier = Modifier.height(8.dp))
            Spacer(modifier = Modifier.navigationBarsPadding())
        }
    }
}
        }
    }

// ------------------- HELPERS -------------------

private fun calculateExpirationDate(startDateStr: String, validityMonths: Int): String {
    return try {
        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
        val date = sdf.parse(startDateStr) ?: Date()
        val calendar = Calendar.getInstance()
        calendar.time = date
        calendar.add(Calendar.MONTH, validityMonths)
        sdf.format(calendar.time)
    } catch (e: Exception) {
        startDateStr // fallback
    }
}

private fun isDeliveryExpired(expirationDateStr: String): Boolean {
    return try {
        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
        val currentDate = Date()
        val expirationDate = sdf.parse(expirationDateStr) ?: return false
        expirationDate.before(currentDate)
    } catch (e: Exception) {
        false
    }
}

private fun filterDeliveriesByPeriod(deliveries: List<EpiDelivery>, period: String): List<EpiDelivery> {
    if (period == "Todo o histórico" || period == "Todo período") return deliveries
    try {
        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
        val limitCalendar = Calendar.getInstance()
        if (period == "Últimos 12 meses") {
            limitCalendar.add(Calendar.MONTH, -12)
        } else if (period == "Últimos 6 meses") {
            limitCalendar.add(Calendar.MONTH, -6)
        }
        val limitTime = limitCalendar.time
        return deliveries.filter { d ->
            val parsedDate = sdf.parse(d.deliveryDate) ?: Date()
            parsedDate.after(limitTime)
        }
    } catch (e: Exception) {
        return deliveries // Fallback
    }
}
