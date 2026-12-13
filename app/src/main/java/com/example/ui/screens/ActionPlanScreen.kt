package com.example.ui.screens

import android.app.DatePickerDialog
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.ActionPlan
import com.example.data.Collaborator
import com.example.data.Company
import com.example.data.Sector
import com.example.ui.theme.LocalIsDarkTheme
import com.example.ui.viewmodel.SstViewModel
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.*

fun formatDateToBr(isoDate: String): String {
    if (isoDate.isBlank()) return ""
    return try {
        val inputFormat = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
        val outputFormat = SimpleDateFormat("dd/MM/yyyy", Locale.getDefault())
        val date = inputFormat.parse(isoDate)
        if (date != null) outputFormat.format(date) else isoDate
    } catch (e: Exception) {
        isoDate
    }
}

// Helper models for JSON parsing
data class PlanTask(
    val id: String,
    val title: String,
    val completed: Boolean
)

data class PlanEvidence(
    val id: String,
    val type: String, // "FOTO", "DOCUMENTO", "OBSERVACAO"
    val title: String,
    val content: String,
    val date: String
)

data class PlanTimelineEntry(
    val id: String,
    val author: String,
    val action: String,
    val date: String
)

// List of standard values
val ACTION_PLAN_ORIGINS = listOf(
    "Inspeção",
    "Checklist",
    "Ocorrência",
    "Auditoria",
    "ASO",
    "Treinamento",
    "EPI",
    "Equipamento",
    "Documento",
    "Manual"
)

val ACTION_PLAN_TYPES = listOf(
    "Corretiva",
    "Preventiva",
    "Melhoria",
    "Adequação Legal",
    "Manutenção",
    "Capacitação",
    "Saúde Ocupacional",
    "Documentação"
)

val ACTION_PLAN_STATUSES = listOf(
    "Identificado",
    "Planejado",
    "Em execução",
    "Aguardando validação",
    "Concluído",
    "Arquivado"
)

val ACTION_PLAN_PRIORITIES = listOf(
    "Crítica",
    "Alta",
    "Média",
    "Baixa"
)

// Helper functions for JSON conversion
fun parseTasksJson(json: String): List<PlanTask> {
    if (json.isBlank()) return emptyList()
    return try {
        val list = mutableListOf<PlanTask>()
        val array = JSONArray(json)
        for (i in 0 until array.length()) {
            val obj = array.getJSONObject(i)
            list.add(
                PlanTask(
                    id = obj.optString("id", i.toString()),
                    title = obj.optString("title", ""),
                    completed = obj.optBoolean("completed", false)
                )
            )
        }
        list
    } catch (e: Exception) {
        emptyList()
    }
}

fun encodeTasksJson(tasks: List<PlanTask>): String {
    val array = JSONArray()
    for (t in tasks) {
        val obj = JSONObject()
        obj.put("id", t.id)
        obj.put("title", t.title)
        obj.put("completed", t.completed)
        array.put(obj)
    }
    return array.toString()
}

fun parseEvidenceJson(json: String): List<PlanEvidence> {
    if (json.isBlank()) return emptyList()
    return try {
        val list = mutableListOf<PlanEvidence>()
        val array = JSONArray(json)
        for (i in 0 until array.length()) {
            val obj = array.getJSONObject(i)
            list.add(
                PlanEvidence(
                    id = obj.optString("id", i.toString()),
                    type = obj.optString("type", "OBSERVACAO"),
                    title = obj.optString("title", ""),
                    content = obj.optString("content", ""),
                    date = obj.optString("date", "")
                )
            )
        }
        list
    } catch (e: Exception) {
        emptyList()
    }
}

fun encodeEvidenceJson(evidence: List<PlanEvidence>): String {
    val array = JSONArray()
    for (e in evidence) {
        val obj = JSONObject()
        obj.put("id", e.id)
        obj.put("type", e.type)
        obj.put("title", e.title)
        obj.put("content", e.content)
        obj.put("date", e.date)
        array.put(obj)
    }
    return array.toString()
}

fun parseTimelineJson(json: String): List<PlanTimelineEntry> {
    if (json.isBlank()) return emptyList()
    return try {
        val list = mutableListOf<PlanTimelineEntry>()
        val array = JSONArray(json)
        for (i in 0 until array.length()) {
            val obj = array.getJSONObject(i)
            list.add(
                PlanTimelineEntry(
                    id = obj.optString("id", i.toString()),
                    author = obj.optString("author", "Sistema SST"),
                    action = obj.optString("action", ""),
                    date = obj.optString("date", "")
                )
            )
        }
        list
    } catch (e: Exception) {
        emptyList()
    }
}

fun encodeTimelineJson(timeline: List<PlanTimelineEntry>): String {
    val array = JSONArray()
    for (t in timeline) {
        val obj = JSONObject()
        obj.put("id", t.id)
        obj.put("author", t.author)
        obj.put("action", t.action)
        obj.put("date", t.date)
        array.put(obj)
    }
    return array.toString()
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ActionPlanScreen(
    company: Company,
    actionPlans: List<ActionPlan>,
    collaborators: List<Collaborator>,
    sectors: List<Sector>,
    viewModel: SstViewModel,
    initialSelectedPlanId: Long? = null,
    initialCreateNewPlan: Boolean = false,
    initialNewPlanTitle: String? = null,
    initialNewPlanAction: String? = null,
    initialNewPlanOrigin: String? = null,
    onBackClick: () -> Unit
) {
    val isDark = LocalIsDarkTheme.current
    val brandPrimary = Color(0xFF129E91)
    val bgCanvas = if (isDark) Color(0xFF0F172A) else Color(0xFFF8FAFC)
    val cardBg = if (isDark) Color(0xFF1E293B) else Color.White
    val textPrimary = if (isDark) Color(0xFFF1F5F9) else Color(0xFF0F172A)
    val textSecondary = if (isDark) Color(0xFF94A3B8) else Color(0xFF64748B)

    // Ensure sample data is populated if empty
    LaunchedEffect(actionPlans, company) {
        if (actionPlans.isEmpty() && company.companyId.isNotBlank()) {
            val todayStr = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date())
            
            // Sample Plan 1: Checklist - Corretiva
            viewModel.insertActionPlan(
                title = "Adequação de Guarda-Corpo na Plataforma 2",
                description = "Instalação de guarda-corpo e rodapé de acordo com a NR-12 e NR-35 após constatação de risco na última inspeção de rotina.",
                responsibleName = collaborators.firstOrNull()?.name ?: "Carlos Eduardo Silva",
                priority = "Crítica",
                deadline = "2026-08-05",
                notes = "Necessário isolamento de área durante a solda dos suportes.",
                origin = "Checklist",
                actionType = "Corretiva",
                status = "Em execução",
                sector = "Manutenção",
                creationDate = "2026-07-15",
                tasksJson = encodeTasksJson(
                    listOf(
                        PlanTask("1", "Solicitação de orçamento de estrutura metálica", true),
                        PlanTask("2", "Isolamento e sinalização da plataforma", true),
                        PlanTask("3", "Montagem e solda do guarda-corpo", false),
                        PlanTask("4", "Vistoria final e liberação de uso", false)
                    )
                ),
                evidenceJson = encodeEvidenceJson(
                    listOf(
                        PlanEvidence("1", "FOTO", "Foto da não conformidade inicial", "Identificado ausência de rodapé na plataforma elevatória.", "2026-07-15 14:20"),
                        PlanEvidence("2", "DOCUMENTO", "Ordem de Serviço #4820", "OS emitida para equipe de caldeiraria e manutenção mecânica.", "2026-07-16 09:10")
                    )
                ),
                timelineJson = encodeTimelineJson(
                    listOf(
                        PlanTimelineEntry("1", "Engº. Fernando Costa", "Plano de ação registrado a partir do Checklist Mensal NR-12.", "2026-07-15 14:30"),
                        PlanTimelineEntry("2", "Carlos Eduardo Silva", "Status alterado de Identificado para Em execução.", "2026-07-16 08:00"),
                        PlanTimelineEntry("3", "Carlos Eduardo Silva", "Tarefa 'Isolamento e sinalização' concluída.", "2026-07-18 11:15")
                    )
                )
            )

            // Sample Plan 2: Ocorrência - Preventiva
            viewModel.insertActionPlan(
                title = "Treinamento Reciclável de Movimentação de Cargas",
                description = "Ação decorrente de quase-acidente na área de logística durante operação com ponte rolante.",
                responsibleName = collaborators.getOrNull(1)?.name ?: "Mariana Santos",
                priority = "Alta",
                deadline = "2026-08-12",
                notes = "Envolver todos os operadores do turno 1 e 2.",
                origin = "Ocorrência",
                actionType = "Capacitação",
                status = "Planejado",
                sector = "Logística",
                creationDate = "2026-07-20",
                tasksJson = encodeTasksJson(
                    listOf(
                        PlanTask("1", "Elaboração de conteúdo programático", true),
                        PlanTask("2", "Agendamento da sala de treinamento", false),
                        PlanTask("3", "Aplicação do treinamento prático", false)
                    )
                ),
                evidenceJson = encodeEvidenceJson(
                    listOf(
                        PlanEvidence("1", "OBSERVACAO", "Relatório do Quase-Acidente", "Análise de causas raízes apontou necessidade de reforçar amarração.", "2026-07-20 16:45")
                    )
                ),
                timelineJson = encodeTimelineJson(
                    listOf(
                        PlanTimelineEntry("1", "Mariana Santos", "Plano criado após investigação de ocorrência.", "2026-07-20 17:00")
                    )
                )
            )

            // Sample Plan 3: EPI - Adequação Legal
            viewModel.insertActionPlan(
                title = "Substituição de Protetores Auditivos Tipo Concha",
                description = "Renovação e padronização dos abafadores de ruído no setor de usinagem e caldeiraria.",
                responsibleName = "João Pedro Oliveira",
                priority = "Média",
                deadline = "2026-07-20", // Overdue example
                notes = "Verificar C.A. atualizado junto ao fabricante.",
                origin = "EPI",
                actionType = "Adequação Legal",
                status = "Identificado",
                sector = "Usinagem",
                creationDate = "2026-07-10",
                tasksJson = encodeTasksJson(
                    listOf(
                        PlanTask("1", "Levantamento de CA vencidos no estoque", true),
                        PlanTask("2", "Compra de lote com NRRsf superior a 20dB", false)
                    )
                ),
                evidenceJson = encodeEvidenceJson(emptyList()),
                timelineJson = encodeTimelineJson(
                    listOf(
                        PlanTimelineEntry("1", "Sistema SST", "Plano gerado pelo alerta de vencimento de C.A.", "2026-07-10 08:30")
                    )
                )
            )
        }
    }

    // Filter states
    var searchQuery by remember { mutableStateOf("") }
    var selectedStatusFilter by remember { mutableStateOf("Todos") }
    var selectedPriorityFilter by remember { mutableStateOf("Todas") }
    var selectedOriginFilter by remember { mutableStateOf("Todas") }
    var selectedTypeFilter by remember { mutableStateOf("Todos") }
    var selectedSectorFilter by remember { mutableStateOf("Todos") }
    var selectedDeadlineFilter by remember { mutableStateOf("Todos") } // "Todos", "Atrasados", "Hoje", "Esta Semana", "No Prazo"
    var showFilterPanel by remember { mutableStateOf(false) }

    val isFilterActive = searchQuery.isNotEmpty() || selectedStatusFilter != "Todos" ||
            selectedPriorityFilter != "Todas" || selectedOriginFilter != "Todas" ||
            selectedTypeFilter != "Todos" || selectedSectorFilter != "Todos" ||
            selectedDeadlineFilter != "Todos"

    // Dialog & Detail states
    var showCreateDialog by remember(initialCreateNewPlan) { mutableStateOf(initialCreateNewPlan) }
    var planToEdit by remember { mutableStateOf<ActionPlan?>(null) }
    var planToShowDetails by remember(initialSelectedPlanId, actionPlans) {
        mutableStateOf(actionPlans.find {
            it.planId == initialSelectedPlanId?.toString() ||
            (initialSelectedPlanId != null && it.planId.toLongOrNull() == initialSelectedPlanId)
        })
    }

    // Date formatting helper
    val dateFormat = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
    val todayDateStr = dateFormat.format(Date())

    // Filter logic
    val filteredPlans = remember(
        actionPlans, searchQuery, selectedStatusFilter, selectedPriorityFilter,
        selectedOriginFilter, selectedTypeFilter, selectedSectorFilter, selectedDeadlineFilter
    ) {
        actionPlans.filter { plan ->
            val matchesSearch = searchQuery.isBlank() ||
                    plan.title.contains(searchQuery, ignoreCase = true) ||
                    plan.description.contains(searchQuery, ignoreCase = true) ||
                    plan.responsibleName.contains(searchQuery, ignoreCase = true) ||
                    plan.sector.contains(searchQuery, ignoreCase = true)

            val matchesStatus = selectedStatusFilter == "Todos" || plan.status.equals(selectedStatusFilter, ignoreCase = true)
            val matchesPriority = selectedPriorityFilter == "Todas" || plan.priority.equals(selectedPriorityFilter, ignoreCase = true)
            val matchesOrigin = selectedOriginFilter == "Todas" || plan.origin.equals(selectedOriginFilter, ignoreCase = true)
            val matchesType = selectedTypeFilter == "Todos" || plan.actionType.equals(selectedTypeFilter, ignoreCase = true)
            val matchesSector = selectedSectorFilter == "Todos" || plan.sector.equals(selectedSectorFilter, ignoreCase = true)

            val isDone = plan.status.equals("Concluído", ignoreCase = true) || plan.status.equals("Arquivado", ignoreCase = true)
            val isOverdue = plan.deadline.isNotBlank() && plan.deadline < todayDateStr && !isDone

            val matchesDeadline = when (selectedDeadlineFilter) {
                "Atrasados" -> isOverdue
                "Hoje" -> plan.deadline == todayDateStr
                "No Prazo" -> !isOverdue && !isDone
                else -> true
            }

            matchesSearch && matchesStatus && matchesPriority && matchesOrigin && matchesType && matchesSector && matchesDeadline
        }
    }

    // KPI Metrics calculation
    val openCount = actionPlans.count { it.status in listOf("Identificado", "Planejado", "Em execução", "Aguardando validação") }
    val overdueCount = actionPlans.count { it.deadline.isNotBlank() && it.deadline < todayDateStr && it.status !in listOf("Concluído", "Arquivado") }
    val completedCount = actionPlans.count { it.status == "Concluído" }
    val totalCount = actionPlans.size

    val sectorsList = remember(sectors, actionPlans) {
        val set = mutableSetOf<String>()
        sectors.forEach { set.add(it.name) }
        actionPlans.forEach { if (it.sector.isNotBlank()) set.add(it.sector) }
        listOf("Todos") + set.sorted()
    }

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .background(cardBg)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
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
                            tint = brandPrimary,
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    Spacer(modifier = Modifier.width(12.dp))

                    Text(
                        text = "Planos de Ação",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = textPrimary,
                        modifier = Modifier.weight(1f)
                    )

                    // Toggle Filter button
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(
                                if (showFilterPanel || isFilterActive) brandPrimary.copy(alpha = 0.15f)
                                else (if (isDark) Color(0xFF334155) else Color(0xFFF1F5F9))
                            )
                            .clickable { showFilterPanel = !showFilterPanel },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.FilterList,
                            contentDescription = "Filtros",
                            tint = if (showFilterPanel || isFilterActive) brandPrimary else textSecondary,
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    Spacer(modifier = Modifier.width(8.dp))

                    // + Button for "Novo Plano" matching back button colors
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (isDark) Color(0xFF334155) else Color(0xFFF1F5F9))
                            .clickable {
                                planToEdit = null
                                showCreateDialog = true
                            }
                            .testTag("btn_new_action_plan"),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Add,
                            contentDescription = "Novo Plano",
                            tint = brandPrimary,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
                HorizontalDivider(color = textSecondary.copy(alpha = 0.15f))
            }
        },
        containerColor = bgCanvas
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .navigationBarsPadding()
                .padding(innerPadding)
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            contentPadding = PaddingValues(bottom = 88.dp, top = 14.dp)
        ) {
            // Dashboard KPI Cards
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ActionPlanKpiCard(
                        title = "Em Aberto",
                        count = openCount,
                        icon = Icons.Default.PendingActions,
                        color = Color(0xFF2563EB),
                        modifier = Modifier.weight(1f)
                    )
                    ActionPlanKpiCard(
                        title = "Atrasados",
                        count = overdueCount,
                        icon = Icons.Default.Warning,
                        color = Color(0xFFDC2626),
                        modifier = Modifier.weight(1f)
                    )
                    ActionPlanKpiCard(
                        title = "Concluídos",
                        count = completedCount,
                        icon = Icons.Default.CheckCircle,
                        color = Color(0xFF166534),
                        modifier = Modifier.weight(1f)
                    )
                    ActionPlanKpiCard(
                        title = "Total",
                        count = totalCount,
                        icon = Icons.Default.Task,
                        color = brandPrimary,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // Search Bar & Filters Section (Hidden by default, toggleable via TopBar)
            item {
                AnimatedVisibility(visible = showFilterPanel) {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = cardBg),
                        shape = RoundedCornerShape(16.dp),
                        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                        modifier = Modifier.padding(bottom = 8.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            // Search text input
                            OutlinedTextField(
                                value = searchQuery,
                                onValueChange = { searchQuery = it },
                                placeholder = { Text("Buscar por plano de ação", fontSize = 12.sp) },
                                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = textSecondary, modifier = Modifier.size(18.dp)) },
                                trailingIcon = {
                                    if (searchQuery.isNotEmpty()) {
                                        IconButton(onClick = { searchQuery = "" }) {
                                            Icon(Icons.Default.Clear, contentDescription = "Limpar", tint = textSecondary, modifier = Modifier.size(16.dp))
                                        }
                                    }
                                },
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("input_search_plan"),
                                textStyle = androidx.compose.ui.text.TextStyle(fontSize = 12.sp),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = brandPrimary,
                                    unfocusedBorderColor = textSecondary.copy(alpha = 0.3f)
                                )
                            )

                            // Row 1 Filter Chips: Status
                            Text("Status:", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = textSecondary)
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                items(listOf("Todos") + ACTION_PLAN_STATUSES) { statusOpt ->
                                    FilterChip(
                                        selected = selectedStatusFilter == statusOpt,
                                        onClick = { selectedStatusFilter = statusOpt },
                                        label = { Text(statusOpt, fontSize = 11.sp) },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = brandPrimary,
                                            selectedLabelColor = Color.White
                                        )
                                    )
                                }
                            }

                            // Row 2 Filter Chips: Origem
                            Text("Origem:", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = textSecondary)
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                items(listOf("Todas") + ACTION_PLAN_ORIGINS) { originOpt ->
                                    FilterChip(
                                        selected = selectedOriginFilter == originOpt,
                                        onClick = { selectedOriginFilter = originOpt },
                                        label = { Text(originOpt, fontSize = 11.sp) },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = brandPrimary,
                                            selectedLabelColor = Color.White
                                        )
                                    )
                                }
                            }

                            // Row 3 Filter Dropdowns: Prioridade & Tipo & Setor & Prazo
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                FilterDropdownMenu(
                                    label = "Prioridade",
                                    selectedOption = selectedPriorityFilter,
                                    options = listOf("Todas") + ACTION_PLAN_PRIORITIES,
                                    onOptionSelected = { selectedPriorityFilter = it },
                                    modifier = Modifier.weight(1f)
                                )

                                FilterDropdownMenu(
                                    label = "Tipo da Ação",
                                    selectedOption = selectedTypeFilter,
                                    options = listOf("Todos") + ACTION_PLAN_TYPES,
                                    onOptionSelected = { selectedTypeFilter = it },
                                    modifier = Modifier.weight(1f)
                                )
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                FilterDropdownMenu(
                                    label = "Setor",
                                    selectedOption = selectedSectorFilter,
                                    options = sectorsList,
                                    onOptionSelected = { selectedSectorFilter = it },
                                    modifier = Modifier.weight(1f)
                                )

                                FilterDropdownMenu(
                                    label = "Prazo",
                                    selectedOption = selectedDeadlineFilter,
                                    options = listOf("Todos", "Atrasados", "Hoje", "No Prazo"),
                                    onOptionSelected = { selectedDeadlineFilter = it },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }
            }

            // List Header
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Planos Cadastrados (${filteredPlans.size})",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = textPrimary
                    )

                    if (selectedStatusFilter != "Todos" || selectedOriginFilter != "Todas" || selectedPriorityFilter != "Todas" || selectedTypeFilter != "Todos" || searchQuery.isNotEmpty()) {
                        TextButton(
                            onClick = {
                                searchQuery = ""
                                selectedStatusFilter = "Todos"
                                selectedPriorityFilter = "Todas"
                                selectedOriginFilter = "Todas"
                                selectedTypeFilter = "Todos"
                                selectedSectorFilter = "Todos"
                                selectedDeadlineFilter = "Todos"
                            },
                            contentPadding = PaddingValues(0.dp)
                        ) {
                            Text("Limpar Filtros", fontSize = 11.sp, color = brandPrimary)
                        }
                    }
                }
            }

            // List items or Empty state
            if (filteredPlans.isEmpty()) {
                item {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = cardBg),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 16.dp)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(32.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.SearchOff,
                                contentDescription = null,
                                tint = textSecondary,
                                modifier = Modifier.size(48.dp)
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            Text(
                                text = "Nenhum plano de ação encontrado.",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                color = textPrimary
                            )
                            Text(
                                text = "Tente ajustar os filtros ou cadastre um novo plano de ação.",
                                fontSize = 12.sp,
                                color = textSecondary,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            } else {
                items(filteredPlans, key = { it.planId }) { plan ->
                    ActionPlanCardItem(
                        plan = plan,
                        todayDateStr = todayDateStr,
                        onClick = { planToShowDetails = plan },
                        onEdit = {
                            planToEdit = plan
                            showCreateDialog = true
                        },
                        onDelete = {
                            viewModel.deleteActionPlan(plan.planId)
                        }
                    )
                }
            }
        }
    }

    // Modal Form: Create/Edit Action Plan
    if (showCreateDialog) {
        ActionPlanFormModal(
            plan = planToEdit,
            collaborators = collaborators,
            sectors = sectors,
            initialTitle = initialNewPlanTitle,
            initialDescription = initialNewPlanAction,
            initialOrigin = initialNewPlanOrigin,
            onDismiss = { showCreateDialog = false },
            onSave = { title, desc, resp, priority, deadline, notes, origin, actionType, status, sector ->
                if (planToEdit == null) {
                    val initialTimeline = encodeTimelineJson(
                        listOf(
                            PlanTimelineEntry(
                                id = UUID.randomUUID().toString(),
                                author = resp,
                                action = "Plano de Ação registrado com status '$status' (Origem: $origin, Tipo: $actionType).",
                                date = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault()).format(Date())
                            )
                        )
                    )

                    viewModel.insertActionPlan(
                        title = title,
                        description = desc,
                        responsibleName = resp,
                        priority = priority,
                        deadline = deadline,
                        notes = notes,
                        origin = origin,
                        actionType = actionType,
                        status = status,
                        sector = sector,
                        creationDate = todayDateStr,
                        tasksJson = "[]",
                        evidenceJson = "[]",
                        timelineJson = initialTimeline
                    )
                } else {
                    val currentTimeline = parseTimelineJson(planToEdit!!.timelineJson).toMutableList()
                    val nowStr = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault()).format(Date())
                    
                    if (planToEdit!!.status != status) {
                        currentTimeline.add(
                            PlanTimelineEntry(
                                id = UUID.randomUUID().toString(),
                                author = resp,
                                action = "Status alterado de '${planToEdit!!.status}' para '$status'.",
                                date = nowStr
                            )
                        )
                    } else {
                        currentTimeline.add(
                            PlanTimelineEntry(
                                id = UUID.randomUUID().toString(),
                                author = resp,
                                action = "Informações do plano atualizadas.",
                                date = nowStr
                            )
                        )
                    }

                    viewModel.updateActionPlan(
                        planToEdit!!.copy(
                            title = title,
                            description = desc,
                            responsibleName = resp,
                            priority = priority,
                            deadline = deadline,
                            notes = notes,
                            origin = origin,
                            actionType = actionType,
                            status = status,
                            sector = sector,
                            timelineJson = encodeTimelineJson(currentTimeline)
                        )
                    )
                }
                showCreateDialog = false
            }
        )
    }

    // Modal Details View: Action Plan Full Detail View (Tasks, Evidence, Timeline)
    if (planToShowDetails != null) {
        ActionPlanDetailModal(
            plan = planToShowDetails!!,
            viewModel = viewModel,
            onDismiss = { planToShowDetails = null }
        )
    }
}

@Composable
fun ActionPlanKpiCard(
    title: String,
    count: Int,
    icon: ImageVector,
    color: Color,
    modifier: Modifier = Modifier
) {
    val isDark = LocalIsDarkTheme.current
    val cardBg = if (isDark) Color(0xFF1E293B) else Color.White
    val textPrimary = if (isDark) Color(0xFFF1F5F9) else Color(0xFF0F172A)
    val textSecondary = if (isDark) Color(0xFF94A3B8) else Color(0xFF64748B)

    Card(
        colors = CardDefaults.cardColors(containerColor = cardBg),
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, color.copy(alpha = 0.25f)),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(30.dp)
                    .clip(CircleShape)
                    .background(color.copy(alpha = 0.12f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(imageVector = icon, contentDescription = null, tint = color, modifier = Modifier.size(16.dp))
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(text = count.toString(), fontSize = 17.sp, fontWeight = FontWeight.Bold, color = textPrimary)
            Text(text = title, fontSize = 10.sp, fontWeight = FontWeight.Medium, color = textSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
fun FilterDropdownMenu(
    label: String,
    selectedOption: String,
    options: List<String>,
    onOptionSelected: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var expanded by remember { mutableStateOf(false) }
    val isDark = LocalIsDarkTheme.current
    val textPrimary = if (isDark) Color(0xFFF1F5F9) else Color(0xFF0F172A)
    val textSecondary = if (isDark) Color(0xFF94A3B8) else Color(0xFF64748B)
    val cardBg = if (isDark) Color(0xFF1E293B) else Color(0xFFF8FAFC)
    val borderColor = if (isDark) Color(0xFF334155) else Color(0xFFE2E8F0)

    Box(modifier = modifier) {
        Surface(
            onClick = { expanded = true },
            shape = RoundedCornerShape(12.dp),
            color = cardBg,
            border = BorderStroke(1.dp, borderColor),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(label, fontSize = 9.sp, color = textSecondary, fontWeight = FontWeight.Bold)
                    Text(selectedOption, fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold, color = textPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                Icon(Icons.Default.ArrowDropDown, contentDescription = null, tint = Color(0xFF129E91), modifier = Modifier.size(18.dp))
            }
        }

        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            modifier = Modifier.background(if (isDark) Color(0xFF1E293B) else Color.White)
        ) {
            options.forEach { option ->
                DropdownMenuItem(
                    text = {
                        Text(
                            text = option,
                            fontSize = 12.sp,
                            fontWeight = if (option == selectedOption) FontWeight.Bold else FontWeight.Normal,
                            color = if (option == selectedOption) Color(0xFF129E91) else textPrimary
                        )
                    },
                    onClick = {
                        onOptionSelected(option)
                        expanded = false
                    }
                )
            }
        }
    }
}

@Composable
fun ActionPlanCardItem(
    plan: ActionPlan,
    todayDateStr: String,
    onClick: () -> Unit,
    onEdit: (() -> Unit)? = null,
    onDelete: (() -> Unit)? = null
) {
    val isDark = LocalIsDarkTheme.current
    val cardBg = if (isDark) Color(0xFF1E293B) else Color.White
    val textPrimary = if (isDark) Color(0xFFF1F5F9) else Color(0xFF0F172A)
    val textSecondary = if (isDark) Color(0xFF94A3B8) else Color(0xFF64748B)

    val tasks = remember(plan.tasksJson) { parseTasksJson(plan.tasksJson) }
    val completedTasksCount = tasks.count { it.completed }
    val totalTasksCount = tasks.size
    val progressPercent = if (totalTasksCount > 0) (completedTasksCount * 100) / totalTasksCount else 0

    val isDone = plan.status.equals("Concluído", ignoreCase = true) || plan.status.equals("Arquivado", ignoreCase = true)
    val isOverdue = plan.deadline.isNotBlank() && plan.deadline < todayDateStr && !isDone

    val statusColor = when (plan.status) {
        "Identificado" -> Color(0xFFD97706)
        "Planejado" -> Color(0xFF2563EB)
        "Em execução" -> Color(0xFF7C3AED)
        "Aguardando validação" -> Color(0xFFEA580C)
        "Concluído" -> Color(0xFF166534)
        else -> Color(0xFF64748B)
    }

    val priorityColor = when (plan.priority) {
        "Crítica" -> Color(0xFFDC2626)
        "Alta" -> Color(0xFFEA580C)
        "Média" -> Color(0xFFD97706)
        else -> Color(0xFF166534)
    }

    Card(
        colors = CardDefaults.cardColors(containerColor = cardBg),
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, if (isDark) Color(0xFF334155) else Color(0xFFE2E8F0)),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .testTag("plan_card_${plan.planId}")
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Badges Row: Origin & Priority on Left, Status on Far Right
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    // Origin Tag
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(Color(0xFF129E91).copy(alpha = 0.15f))
                            .padding(horizontal = 8.dp, vertical = 2.dp)
                    ) {
                        Text(plan.origin.uppercase(), fontSize = 9.sp, fontWeight = FontWeight.ExtraBold, color = Color(0xFF129E91))
                    }

                    // Priority Tag
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(priorityColor.copy(alpha = 0.15f))
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    ) {
                        Text(plan.priority, fontSize = 9.sp, fontWeight = FontWeight.Bold, color = priorityColor)
                    }
                }

                // Status Tag on far right
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(statusColor.copy(alpha = 0.15f))
                        .padding(horizontal = 8.dp, vertical = 2.dp)
                ) {
                    Text(plan.status, fontSize = 9.5.sp, fontWeight = FontWeight.ExtraBold, color = statusColor)
                }
            }

            // Title
            Text(
                text = plan.title,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                color = textPrimary
            )

            // Description
            if (plan.description.isNotBlank()) {
                Text(
                    text = plan.description,
                    fontSize = 12.sp,
                    color = textSecondary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }

            // Info Grid: Responsible & Deadline (Sector removed)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(textSecondary.copy(alpha = 0.05f), RoundedCornerShape(8.dp))
                    .padding(8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("Responsável", fontSize = 9.sp, color = textSecondary)
                    Text(
                        text = plan.responsibleName,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = textPrimary
                    )
                }

                Column(horizontalAlignment = Alignment.End) {
                    Text("Prazo", fontSize = 9.sp, color = textSecondary)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (isOverdue) {
                            Icon(
                                imageVector = Icons.Default.Warning,
                                contentDescription = null,
                                tint = Color(0xFFDC2626),
                                modifier = Modifier.size(12.dp)
                            )
                            Spacer(modifier = Modifier.width(2.dp))
                        }
                        Text(
                            text = formatDateToBr(plan.deadline).ifBlank { "Sem prazo" },
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (isOverdue) Color(0xFFDC2626) else textPrimary
                        )
                    }
                }
            }

            // Internal Checklist Progress Bar
            if (totalTasksCount > 0) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Progresso de Tarefas", fontSize = 10.sp, color = textSecondary)
                        Text("$completedTasksCount/$totalTasksCount ($progressPercent%)", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = textPrimary)
                    }
                    LinearProgressIndicator(
                        progress = { progressPercent / 100f },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(RoundedCornerShape(3.dp)),
                        color = if (progressPercent == 100) Color(0xFF166534) else Color(0xFF129E91),
                        trackColor = textSecondary.copy(alpha = 0.2f)
                    )
                }
            }

            // Card Footer Action Button (Edit & Delete buttons removed)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(
                    onClick = onClick,
                    contentPadding = PaddingValues(0.dp)
                ) {
                    Text("Ver Detalhes & Checklist", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color(0xFF129E91))
                    Icon(Icons.Default.ChevronRight, contentDescription = null, tint = Color(0xFF129E91), modifier = Modifier.size(16.dp))
                }
            }
        }
    }
}

// Modal Form for Action Plan Creation / Edition (Full Screen View)
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ActionPlanFormModal(
    plan: ActionPlan?,
    collaborators: List<Collaborator>,
    sectors: List<Sector>,
    initialTitle: String? = null,
    initialDescription: String? = null,
    initialOrigin: String? = null,
    onDismiss: () -> Unit,
    onSave: (
        title: String,
        desc: String,
        resp: String,
        priority: String,
        deadline: String,
        notes: String,
        origin: String,
        actionType: String,
        status: String,
        sector: String
    ) -> Unit
) {
    val context = LocalContext.current
    var title by remember { mutableStateOf(plan?.title ?: (initialTitle ?: "")) }
    var description by remember { mutableStateOf(plan?.description ?: (initialDescription ?: "")) }
    var responsibleName by remember { mutableStateOf(plan?.responsibleName ?: (collaborators.firstOrNull()?.name ?: "")) }
    var priority by remember { mutableStateOf(plan?.priority ?: "Alta") }
    var deadline by remember { mutableStateOf(plan?.deadline ?: "2026-08-30") }
    var notes by remember { mutableStateOf(plan?.notes ?: "") }
    var origin by remember { mutableStateOf(plan?.origin ?: (initialOrigin ?: "Inspeção")) }
    var actionType by remember { mutableStateOf(plan?.actionType ?: "Corretiva") }
    var status by remember { mutableStateOf(plan?.status ?: "Identificado") }
    var sector by remember { mutableStateOf(plan?.sector ?: (sectors.firstOrNull()?.name ?: "Produção")) }

    var errorMessage by remember { mutableStateOf("") }

    val isDark = LocalIsDarkTheme.current
    val bgCanvas = if (isDark) Color(0xFF0F172A) else Color(0xFFF8FAFC)
    val cardBg = if (isDark) Color(0xFF1E293B) else Color.White
    val textPrimary = if (isDark) Color(0xFFF1F5F9) else Color(0xFF0F172A)
    val textSecondary = if (isDark) Color(0xFF94A3B8) else Color(0xFF64748B)
    val cardBorder = BorderStroke(1.dp, if (isDark) Color(0xFF334155) else Color(0xFFE2E8F0))

    fun showDatePicker() {
        val calendar = Calendar.getInstance()
        try {
            if (deadline.isNotBlank()) {
                val parts = deadline.split("-")
                if (parts.size == 3) {
                    calendar.set(parts[0].toInt(), parts[1].toInt() - 1, parts[2].toInt())
                }
            }
        } catch (e: Exception) {}

        DatePickerDialog(
            context,
            { _, year, month, dayOfMonth ->
                val cal = Calendar.getInstance()
                cal.set(year, month, dayOfMonth)
                deadline = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(cal.time)
            },
            calendar.get(Calendar.YEAR),
            calendar.get(Calendar.MONTH),
            calendar.get(Calendar.DAY_OF_MONTH)
        ).show()
    }

    fun submitForm() {
        if (title.isBlank()) {
            errorMessage = "Por favor, informe o título do plano de ação."
            return
        }
        if (description.isBlank()) {
            errorMessage = "Por favor, informe a descrição."
            return
        }
        if (responsibleName.isBlank()) {
            errorMessage = "Por favor, informe o responsável."
            return
        }
        if (origin.isBlank()) {
            errorMessage = "Selecione a origem do plano de ação."
            return
        }
        onSave(
            title.trim(),
            description.trim(),
            responsibleName.trim(),
            priority,
            deadline.trim(),
            notes.trim(),
            origin,
            actionType,
            status,
            sector.trim()
        )
    }

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .background(cardBg)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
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
                            tint = Color(0xFF129E91),
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    Spacer(modifier = Modifier.width(12.dp))

                    Text(
                        text = if (plan == null) "Novo Plano de Ação" else "Editar Plano de Ação",
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold,
                        color = textPrimary,
                        modifier = Modifier.weight(1f)
                    )

                    // TopBar Right V Button (Save) matching back button colors
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (isDark) Color(0xFF334155) else Color(0xFFF1F5F9))
                            .clickable { submitForm() }
                            .testTag("btn_save_plan"),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Check,
                            contentDescription = "Salvar Plano",
                            tint = Color(0xFF129E91),
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
                HorizontalDivider(color = textSecondary.copy(alpha = 0.15f))
            }
        },
        containerColor = bgCanvas
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .navigationBarsPadding()
                .padding(innerPadding)
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            contentPadding = PaddingValues(top = 16.dp, bottom = 88.dp)
        ) {
            if (errorMessage.isNotEmpty()) {
                item {
                    Text(
                        text = errorMessage,
                        color = Color(0xFFDC2626),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            // Container 1: Identificação (Título, Origem, Responsável, Setor)
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = cardBg),
                    border = cardBorder,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = "Identificação",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF129E91)
                        )

                        OutlinedTextField(
                            value = title,
                            onValueChange = { title = it },
                            label = { Text("Título do Plano de Ação*") },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("input_plan_title"),
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = Color(0xFF129E91),
                                unfocusedBorderColor = if (isDark) Color(0xFF475569) else Color(0xFFCBD5E1)
                            )
                        )

                        // Origem em Dropdown moderno dentro do container Identificação
                        DropdownSelector(
                            label = "Origem do Plano*",
                            selectedValue = origin,
                            options = ACTION_PLAN_ORIGINS,
                            onSelect = { origin = it },
                            modifier = Modifier.fillMaxWidth()
                        )

                        OutlinedTextField(
                            value = responsibleName,
                            onValueChange = { responsibleName = it },
                            label = { Text("Responsável*") },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("input_plan_resp"),
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = Color(0xFF129E91),
                                unfocusedBorderColor = if (isDark) Color(0xFF475569) else Color(0xFFCBD5E1)
                            )
                        )

                        OutlinedTextField(
                            value = sector,
                            onValueChange = { sector = it },
                            label = { Text("Setor") },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = Color(0xFF129E91),
                                unfocusedBorderColor = if (isDark) Color(0xFF475569) else Color(0xFFCBD5E1)
                            )
                        )
                    }
                }
            }

            // Container 2: Tipo da Ação (Título verde, sem obrigatório, botões centralizados e próximos verticalmente)
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = cardBg),
                    border = cardBorder,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "Tipo da Ação",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF129E91)
                        )

                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            ACTION_PLAN_TYPES.forEach { t ->
                                val isSelected = actionType == t
                                Surface(
                                    onClick = { actionType = t },
                                    shape = RoundedCornerShape(8.dp),
                                    color = if (isSelected) Color(0xFF129E91) else (if (isDark) Color(0xFF334155) else Color(0xFFF1F5F9)),
                                    border = BorderStroke(1.dp, if (isSelected) Color(0xFF129E91) else (if (isDark) Color(0xFF475569) else Color(0xFFCBD5E1)))
                                ) {
                                    Text(
                                        text = t,
                                        fontSize = 11.sp,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                        color = if (isSelected) Color.White else textPrimary,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Container 3: Outros Detalhes (Status em 1 linha dropdown moderno, Prioridade, Prazo, Descrição, Observações)
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = cardBg),
                    border = cardBorder,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = "Outros Detalhes",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF129E91)
                        )

                        // Status em dropdown moderno numa linha só
                        DropdownSelector(
                            label = "Status*",
                            selectedValue = status,
                            options = ACTION_PLAN_STATUSES,
                            onSelect = { status = it },
                            modifier = Modifier.fillMaxWidth()
                        )

                        // Prioridade em dropdown moderno
                        DropdownSelector(
                            label = "Prioridade*",
                            selectedValue = priority,
                            options = ACTION_PLAN_PRIORITIES,
                            onSelect = { priority = it },
                            modifier = Modifier.fillMaxWidth()
                        )

                        // Prazo de Conclusão com seletor de data
                        OutlinedTextField(
                            value = formatDateToBr(deadline),
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("Prazo de Conclusão*") },
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { showDatePicker() }
                                .testTag("input_plan_deadline"),
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = Color(0xFF129E91),
                                unfocusedBorderColor = if (isDark) Color(0xFF475569) else Color(0xFFCBD5E1)
                            ),
                            trailingIcon = {
                                IconButton(onClick = { showDatePicker() }) {
                                    Icon(
                                        imageVector = Icons.Default.CalendarToday,
                                        contentDescription = "Selecionar data",
                                        tint = Color(0xFF129E91),
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                        )

                        // Descrição detalhada
                        OutlinedTextField(
                            value = description,
                            onValueChange = { description = it },
                            label = { Text("Descrição detalhada da ação*") },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(100.dp)
                                .testTag("input_plan_desc"),
                            shape = RoundedCornerShape(12.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = Color(0xFF129E91),
                                unfocusedBorderColor = if (isDark) Color(0xFF475569) else Color(0xFFCBD5E1)
                            )
                        )

                        // Observações adicionais
                        OutlinedTextField(
                            value = notes,
                            onValueChange = { notes = it },
                            label = { Text("Observações adicionais") },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = false,
                            shape = RoundedCornerShape(12.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = Color(0xFF129E91),
                                unfocusedBorderColor = if (isDark) Color(0xFF475569) else Color(0xFFCBD5E1)
                            )
                        )
                    }
                }
            }
        }
    }
}

// Full Detail View (Full Screen View): Checklist, Evidence Attachment, and Audit Timeline
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ActionPlanDetailModal(
    plan: ActionPlan,
    viewModel: SstViewModel,
    onDismiss: () -> Unit
) {
    var activeDetailTab by remember { mutableIntStateOf(0) } // 0 = Detalhes, 1 = Evidências, 2 = Linha do Tempo

    var currentPlan by remember(plan) { mutableStateOf(plan) }
    var tasks by remember(plan) { mutableStateOf(parseTasksJson(plan.tasksJson)) }
    var evidenceList by remember(plan) { mutableStateOf(parseEvidenceJson(plan.evidenceJson)) }
    var timelineList by remember(plan) { mutableStateOf(parseTimelineJson(plan.timelineJson)) }

    var newTaskTitle by remember { mutableStateOf("") }
    var showAddEvidenceDialog by remember { mutableStateOf(false) }
    var showChangeStatusDialog by remember { mutableStateOf(false) }
    var showMoreMenu by remember { mutableStateOf(false) }
    var showDeleteConfirmDialog by remember { mutableStateOf(false) }

    val isDark = LocalIsDarkTheme.current
    val bgCanvas = if (isDark) Color(0xFF0F172A) else Color(0xFFF8FAFC)
    val cardBg = if (isDark) Color(0xFF1E293B) else Color.White
    val textPrimary = if (isDark) Color(0xFFF1F5F9) else Color(0xFF0F172A)
    val textSecondary = if (isDark) Color(0xFF94A3B8) else Color(0xFF64748B)

    val completedTasksCount = tasks.count { it.completed }
    val totalTasksCount = tasks.size
    val progressPercent = if (totalTasksCount > 0) (completedTasksCount * 100) / totalTasksCount else 0

    // Save helper when tasks change
    fun updatePlanStateAndDb(newTasks: List<PlanTask>, newEvidence: List<PlanEvidence>, newTimeline: List<PlanTimelineEntry>) {
        tasks = newTasks
        evidenceList = newEvidence
        timelineList = newTimeline

        val updatedPlan = currentPlan.copy(
            tasksJson = encodeTasksJson(newTasks),
            evidenceJson = encodeEvidenceJson(newEvidence),
            timelineJson = encodeTimelineJson(newTimeline)
        )
        currentPlan = updatedPlan
        viewModel.updateActionPlan(updatedPlan)
    }

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .background(cardBg)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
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
                            tint = Color(0xFF129E91),
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    Spacer(modifier = Modifier.width(12.dp))

                    Text(
                        text = "Detalhes do Plano",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = textPrimary,
                        modifier = Modifier.weight(1f)
                    )

                    Box {
                        IconButton(onClick = { showMoreMenu = true }) {
                            Icon(
                                imageVector = Icons.Default.MoreVert,
                                contentDescription = "Mais opções",
                                tint = textPrimary
                            )
                        }
                        DropdownMenu(
                            expanded = showMoreMenu,
                            onDismissRequest = { showMoreMenu = false },
                            modifier = Modifier.background(cardBg)
                        ) {
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        "Excluir Plano",
                                        fontWeight = FontWeight.Medium,
                                        color = Color(0xFFDC2626)
                                    )
                                },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Default.Delete,
                                        contentDescription = null,
                                        tint = Color(0xFFDC2626)
                                    )
                                },
                                onClick = {
                                    showMoreMenu = false
                                    showDeleteConfirmDialog = true
                                }
                            )
                        }
                    }
                }
                HorizontalDivider(color = textSecondary.copy(alpha = 0.15f))

                // Detail Tabs Row directly below Top Bar (Ensuring single line layout)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (isDark) Color(0xFF0F172A) else Color(0xFFF1F5F9))
                        .border(1.dp, textSecondary.copy(alpha = 0.12f), RoundedCornerShape(10.dp))
                        .padding(3.dp)
                ) {
                    TabButton(
                        text = "Detalhes",
                        icon = Icons.Default.Info,
                        isSelected = activeDetailTab == 0,
                        onClick = { activeDetailTab = 0 },
                        modifier = Modifier.weight(1f)
                    )
                    TabButton(
                        text = "Evidências (${evidenceList.size})",
                        icon = Icons.Default.AttachFile,
                        isSelected = activeDetailTab == 1,
                        onClick = { activeDetailTab = 1 },
                        modifier = Modifier.weight(1f)
                    )
                    TabButton(
                        text = "Linha do tempo (${timelineList.size})",
                        icon = Icons.Default.Timeline,
                        isSelected = activeDetailTab == 2,
                        onClick = { activeDetailTab = 2 },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        },
        containerColor = bgCanvas
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .navigationBarsPadding()
                .padding(innerPadding)
                .padding(horizontal = 16.dp, vertical = 10.dp)
        ) {
            when (activeDetailTab) {
                0 -> {
                    // Detalhes Tab (Plan Details + Checklist)
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        contentPadding = PaddingValues(bottom = 88.dp)
                    ) {
                        // General Plan Overview Card
                        item {
                            Card(
                                colors = CardDefaults.cardColors(containerColor = cardBg),
                                shape = RoundedCornerShape(16.dp),
                                border = BorderStroke(1.dp, textSecondary.copy(alpha = 0.15f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    // Title
                                    Text(
                                        text = currentPlan.title,
                                        fontSize = 16.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = textPrimary
                                    )

                                    // Origin and Action Type tags
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        if (currentPlan.origin.isNotBlank()) {
                                            Box(
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(6.dp))
                                                    .background(Color(0xFF129E91).copy(alpha = 0.15f))
                                                    .padding(horizontal = 8.dp, vertical = 3.dp)
                                            ) {
                                                Text(
                                                    text = currentPlan.origin,
                                                    fontSize = 11.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = Color(0xFF129E91)
                                                )
                                            }
                                        }

                                        if (currentPlan.actionType.isNotBlank()) {
                                            Box(
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(6.dp))
                                                    .background(textSecondary.copy(alpha = 0.15f))
                                                    .padding(horizontal = 8.dp, vertical = 3.dp)
                                            ) {
                                                Text(
                                                    text = currentPlan.actionType,
                                                    fontSize = 11.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = textPrimary
                                                )
                                            }
                                        }
                                    }

                                    // Setor directly as text without container
                                    if (currentPlan.sector.isNotBlank()) {
                                        Text(
                                            text = "Setor: ${currentPlan.sector}",
                                            fontSize = 12.sp,
                                            color = textSecondary
                                        )
                                    }

                                    // Descrição
                                    if (currentPlan.description.isNotBlank()) {
                                        Text(
                                            text = currentPlan.description,
                                            fontSize = 12.5.sp,
                                            color = textPrimary
                                        )
                                    }

                                    // Responsável abaixo da descrição
                                    Text(
                                        text = "Responsável: ${currentPlan.responsibleName}",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = textPrimary
                                    )

                                    // Prazo abaixo do responsável
                                    Text(
                                        text = "Prazo: ${formatDateToBr(currentPlan.deadline)}",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFF129E91)
                                    )

                                    HorizontalDivider(color = textSecondary.copy(alpha = 0.12f))

                                    // Status mostrar ao lado da palavra status, com botão cinza "Alterar"
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Text(
                                                text = "Status:",
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = textSecondary
                                            )

                                            val statusColor = when (currentPlan.status) {
                                                "Identificado" -> Color(0xFFD97706)
                                                "Planejado" -> Color(0xFF2563EB)
                                                "Em execução" -> Color(0xFF7C3AED)
                                                "Aguardando validação" -> Color(0xFFEA580C)
                                                "Concluído" -> Color(0xFF166534)
                                                else -> Color(0xFF64748B)
                                            }

                                            Box(
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(6.dp))
                                                    .background(statusColor.copy(alpha = 0.15f))
                                                    .padding(horizontal = 8.dp, vertical = 3.dp)
                                            ) {
                                                Text(
                                                    text = currentPlan.status,
                                                    fontSize = 11.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = statusColor
                                                )
                                            }
                                        }

                                        // Botão cinza "Alterar"
                                        Surface(
                                            onClick = { showChangeStatusDialog = true },
                                            shape = RoundedCornerShape(8.dp),
                                            color = if (isDark) Color(0xFF334155) else Color(0xFFF1F5F9),
                                            modifier = Modifier.clip(RoundedCornerShape(8.dp))
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.Edit,
                                                    contentDescription = "Alterar",
                                                    tint = if (isDark) Color(0xFF94A3B8) else Color(0xFF64748B),
                                                    modifier = Modifier.size(13.dp)
                                                )
                                                Text(
                                                    text = "Alterar",
                                                    fontSize = 11.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = if (isDark) Color(0xFF94A3B8) else Color(0xFF64748B)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        // Checklist Header & Progress Bar
                        item {
                            Card(
                                colors = CardDefaults.cardColors(containerColor = cardBg),
                                shape = RoundedCornerShape(16.dp),
                                border = BorderStroke(1.dp, textSecondary.copy(alpha = 0.15f)),
                                modifier = Modifier.fillMaxWidth()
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
                                            text = "Checklist de Atividades",
                                            fontSize = 13.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = textPrimary
                                        )
                                        Text(
                                            text = "$completedTasksCount/$totalTasksCount ($progressPercent%)",
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = Color(0xFF129E91)
                                        )
                                    }

                                    LinearProgressIndicator(
                                        progress = { progressPercent / 100f },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(8.dp)
                                            .clip(RoundedCornerShape(4.dp)),
                                        color = if (progressPercent == 100) Color(0xFF166534) else Color(0xFF129E91)
                                    )

                                    // Input to add subtask (sem o círculo no botão +)
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        OutlinedTextField(
                                            value = newTaskTitle,
                                            onValueChange = { newTaskTitle = it },
                                            placeholder = { Text("Adicionar tarefa ao checklist...", fontSize = 12.sp) },
                                            singleLine = true,
                                            modifier = Modifier
                                                .weight(1f)
                                                .testTag("input_new_subtask"),
                                            textStyle = androidx.compose.ui.text.TextStyle(fontSize = 12.sp),
                                            shape = RoundedCornerShape(10.dp),
                                            colors = OutlinedTextFieldDefaults.colors(
                                                focusedBorderColor = Color(0xFF129E91),
                                                unfocusedBorderColor = if (isDark) Color(0xFF475569) else Color(0xFFCBD5E1)
                                            )
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        IconButton(
                                            onClick = {
                                                if (newTaskTitle.isNotBlank()) {
                                                    val updatedTasks = tasks.toMutableList()
                                                    val addedTaskName = newTaskTitle.trim()
                                                    updatedTasks.add(
                                                        PlanTask(
                                                            id = UUID.randomUUID().toString(),
                                                            title = addedTaskName,
                                                            completed = false
                                                        )
                                                    )
                                                    newTaskTitle = ""

                                                    val nowStr = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault()).format(Date())
                                                    val updatedTimeline = timelineList.toMutableList()
                                                    updatedTimeline.add(
                                                        PlanTimelineEntry(
                                                            id = UUID.randomUUID().toString(),
                                                            author = currentPlan.title,
                                                            action = "Tarefa adicionada ao checklist: '$addedTaskName'",
                                                            date = nowStr
                                                        )
                                                    )

                                                    updatePlanStateAndDb(updatedTasks, evidenceList, updatedTimeline)
                                                }
                                            },
                                            modifier = Modifier.size(40.dp)
                                        ) {
                                            Icon(Icons.Default.Add, contentDescription = "Adicionar", tint = Color(0xFF129E91), modifier = Modifier.size(26.dp))
                                        }
                                    }
                                }
                            }
                        }

                        // Checklist items (sem container separado, formato de lista)
                        items(tasks) { task ->
                            Column(modifier = Modifier.fillMaxWidth()) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Checkbox(
                                        checked = task.completed,
                                        onCheckedChange = { isChecked ->
                                            val updatedTasks = tasks.map {
                                                if (it.id == task.id) it.copy(completed = isChecked) else it
                                            }
                                            val nowStr = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault()).format(Date())
                                            val updatedTimeline = timelineList.toMutableList()
                                            val actionText = if (isChecked) "Tarefa marcada como concluída: '${task.title}'" else "Tarefa desmarcada: '${task.title}'"
                                            updatedTimeline.add(
                                                PlanTimelineEntry(
                                                    id = UUID.randomUUID().toString(),
                                                    author = currentPlan.title,
                                                    action = actionText,
                                                    date = nowStr
                                                )
                                            )
                                            updatePlanStateAndDb(updatedTasks, evidenceList, updatedTimeline)
                                        },
                                        colors = CheckboxDefaults.colors(checkedColor = Color(0xFF129E91))
                                    )
                                    Text(
                                        text = task.title,
                                        fontSize = 12.5.sp,
                                        color = textPrimary,
                                        modifier = Modifier.weight(1f)
                                    )
                                    IconButton(
                                        onClick = {
                                            val updatedTasks = tasks.filter { it.id != task.id }
                                            updatePlanStateAndDb(updatedTasks, evidenceList, timelineList)
                                        },
                                        modifier = Modifier.size(28.dp)
                                    ) {
                                        Icon(Icons.Default.Close, contentDescription = "Remover", tint = textSecondary, modifier = Modifier.size(16.dp))
                                    }
                                }
                                HorizontalDivider(color = textSecondary.copy(alpha = 0.1f))
                            }
                        }
                    }
                }

                1 -> {
                    // Evidências Tab
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Button(
                            onClick = { showAddEvidenceDialog = true },
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF129E91)),
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Icon(Icons.Default.AttachFile, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Anexar Evidência (Foto/Doc/Obs)", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }

                        if (evidenceList.isEmpty()) {
                            Text(
                                text = "Nenhuma evidência anexada a este plano.",
                                fontSize = 12.sp,
                                color = textSecondary,
                                modifier = Modifier.padding(vertical = 16.dp)
                            )
                        } else {
                            LazyColumn(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                                contentPadding = PaddingValues(bottom = 88.dp)
                            ) {
                                items(evidenceList) { ev ->
                                    Card(
                                        colors = CardDefaults.cardColors(containerColor = cardBg),
                                        shape = RoundedCornerShape(10.dp),
                                        border = BorderStroke(1.dp, textSecondary.copy(alpha = 0.1f))
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(12.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Icon(
                                                imageVector = when (ev.type) {
                                                    "FOTO" -> Icons.Default.CameraAlt
                                                    "DOCUMENTO" -> Icons.Default.Description
                                                    else -> Icons.Default.Notes
                                                },
                                                contentDescription = null,
                                                tint = Color(0xFF129E91),
                                                modifier = Modifier.size(24.dp)
                                            )
                                            Spacer(modifier = Modifier.width(10.dp))
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(ev.title, fontSize = 12.5.sp, fontWeight = FontWeight.Bold, color = textPrimary)
                                                Text(ev.content, fontSize = 11.5.sp, color = textSecondary)
                                                Text(ev.date, fontSize = 10.sp, color = textSecondary.copy(alpha = 0.7f))
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                2 -> {
                    // Linha do Tempo Tab (Mostrando o título do plano)
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        contentPadding = PaddingValues(bottom = 88.dp)
                    ) {
                        items(timelineList.reversed()) { timelineEntry ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.Top
                            ) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    modifier = Modifier.width(24.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(10.dp)
                                            .clip(CircleShape)
                                            .background(Color(0xFF129E91))
                                    )
                                    Box(
                                        modifier = Modifier
                                            .width(2.dp)
                                            .height(40.dp)
                                            .background(textSecondary.copy(alpha = 0.2f))
                                    )
                                }

                                Card(
                                    colors = CardDefaults.cardColors(containerColor = cardBg),
                                    shape = RoundedCornerShape(10.dp),
                                    border = BorderStroke(1.dp, textSecondary.copy(alpha = 0.1f)),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Column(modifier = Modifier.padding(10.dp)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Text(currentPlan.title, fontSize = 11.5.sp, fontWeight = FontWeight.Bold, color = textPrimary)
                                            Text(timelineEntry.date, fontSize = 10.sp, color = textSecondary)
                                        }
                                        Spacer(modifier = Modifier.height(2.dp))
                                        Text(timelineEntry.action, fontSize = 11.5.sp, color = textSecondary)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // Modal to add new evidence
    if (showAddEvidenceDialog) {
        AddEvidenceDialog(
            onDismiss = { showAddEvidenceDialog = false },
            onAdd = { type, title, content ->
                val nowStr = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault()).format(Date())
                val updatedEvidence = evidenceList.toMutableList()
                updatedEvidence.add(
                    PlanEvidence(
                        id = UUID.randomUUID().toString(),
                        type = type,
                        title = title,
                        content = content,
                        date = nowStr
                    )
                )

                val updatedTimeline = timelineList.toMutableList()
                updatedTimeline.add(
                    PlanTimelineEntry(
                        id = UUID.randomUUID().toString(),
                        author = currentPlan.title,
                        action = "Evidência do tipo $type anexada: '$title'.",
                        date = nowStr
                    )
                )

                updatePlanStateAndDb(tasks, updatedEvidence, updatedTimeline)
                showAddEvidenceDialog = false
            }
        )
    }

    // Modal to change status (Reativo imediatamente na tela)
    if (showChangeStatusDialog) {
        AlertDialog(
            onDismissRequest = { showChangeStatusDialog = false },
            title = {
                Text(
                    text = "Alterar Status do Plano",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = textPrimary
                )
            },
            text = {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ACTION_PLAN_STATUSES.forEach { st ->
                        val isSelected = currentPlan.status == st
                        Surface(
                            onClick = {
                                if (currentPlan.status != st) {
                                    val nowStr = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault()).format(Date())
                                    val updatedTimeline = timelineList.toMutableList()
                                    updatedTimeline.add(
                                        PlanTimelineEntry(
                                            id = UUID.randomUUID().toString(),
                                            author = currentPlan.title,
                                            action = "Status alterado de '${currentPlan.status}' para '$st'.",
                                            date = nowStr
                                        )
                                    )
                                    val updatedPlan = currentPlan.copy(
                                        status = st,
                                        timelineJson = encodeTimelineJson(updatedTimeline)
                                    )
                                    currentPlan = updatedPlan
                                    timelineList = updatedTimeline
                                    viewModel.updateActionPlan(updatedPlan)
                                }
                                showChangeStatusDialog = false
                            },
                            shape = RoundedCornerShape(10.dp),
                            color = if (isSelected) Color(0xFF129E91).copy(alpha = 0.15f) else (if (isDark) Color(0xFF334155) else Color(0xFFF1F5F9)),
                            border = BorderStroke(1.dp, if (isSelected) Color(0xFF129E91) else textSecondary.copy(alpha = 0.2f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = st,
                                    fontSize = 13.sp,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                    color = if (isSelected) Color(0xFF129E91) else textPrimary
                                )
                                if (isSelected) {
                                    Icon(
                                        imageVector = Icons.Default.Check,
                                        contentDescription = "Selecionado",
                                        tint = Color(0xFF129E91),
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = { showChangeStatusDialog = false }) {
                    Text("Cancelar", color = Color(0xFF129E91), fontWeight = FontWeight.Bold)
                }
            },
            containerColor = cardBg,
            shape = RoundedCornerShape(16.dp)
        )
    }

    // Modal to confirm plan deletion
    if (showDeleteConfirmDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirmDialog = false },
            title = {
                Text(
                    text = "Excluir Plano de Ação?",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = textPrimary
                )
            },
            text = {
                Text(
                    text = "Tem certeza que deseja excluir o plano '${currentPlan.title}'? Esta ação é permanente e removerá todas as tarefas e histórico vinculados.",
                    fontSize = 13.5.sp,
                    color = textSecondary
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.deleteActionPlan(currentPlan.planId) {
                            showDeleteConfirmDialog = false
                            onDismiss()
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFDC2626)),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Text("Excluir Plano", color = Color.White, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirmDialog = false }) {
                    Text("Cancelar", color = textSecondary)
                }
            },
            containerColor = cardBg,
            shape = RoundedCornerShape(16.dp)
        )
    }
}

@Composable
fun TabButton(
    text: String,
    icon: ImageVector,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isDark = LocalIsDarkTheme.current
    val cardBg = if (isDark) Color(0xFF1E293B) else Color.White
    val textPrimary = if (isDark) Color(0xFFF1F5F9) else Color(0xFF0F172A)
    val textSecondary = if (isDark) Color(0xFF94A3B8) else Color(0xFF64748B)

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .background(if (isSelected) cardBg else Color.Transparent)
            .clickable { onClick() }
            .padding(horizontal = 4.dp, vertical = 6.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (isSelected) Color(0xFF129E91) else textSecondary,
                modifier = Modifier.size(13.dp)
            )
            Spacer(modifier = Modifier.width(3.dp))
            Text(
                text = text,
                fontSize = 10.5.sp,
                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                color = if (isSelected) textPrimary else textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddEvidenceDialog(
    onDismiss: () -> Unit,
    onAdd: (type: String, title: String, content: String) -> Unit
) {
    var type by remember { mutableStateOf("FOTO") } // "FOTO", "DOCUMENTO", "OBSERVACAO"
    var title by remember { mutableStateOf("") }
    var content by remember { mutableStateOf("") }

    val isDark = LocalIsDarkTheme.current
    val cardBg = if (isDark) Color(0xFF1E293B) else Color.White
    val textPrimary = if (isDark) Color(0xFFF1F5F9) else Color(0xFF0F172A)

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp)),
            color = cardBg
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("Anexar Evidência", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = textPrimary)

                Text("Tipo de Evidência:", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    FilterChip(selected = type == "FOTO", onClick = { type = "FOTO" }, label = { Text("Foto", fontSize = 11.sp) })
                    FilterChip(selected = type == "DOCUMENTO", onClick = { type = "DOCUMENTO" }, label = { Text("Documento", fontSize = 11.sp) })
                    FilterChip(selected = type == "OBSERVACAO", onClick = { type = "OBSERVACAO" }, label = { Text("Observação", fontSize = 11.sp) })
                }

                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Título da Evidência") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = content,
                    onValueChange = { content = it },
                    label = { Text("Descrição / Referência de Arquivo") },
                    modifier = Modifier.fillMaxWidth()
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(onClick = onDismiss) { Text("Cancelar") }
                    Button(
                        onClick = {
                            if (title.isNotBlank()) {
                                onAdd(type, title.trim(), content.trim())
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF129E91))
                    ) {
                        Text("Anexar")
                    }
                }
            }
        }
    }
}

@Composable
fun DropdownSelector(
    label: String,
    selectedValue: String,
    options: List<String>,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var expanded by remember { mutableStateOf(false) }
    val isDark = LocalIsDarkTheme.current
    val textPrimary = if (isDark) Color(0xFFF1F5F9) else Color(0xFF0F172A)
    val cardBg = if (isDark) Color(0xFF1E293B) else Color.White

    Box(modifier = modifier) {
        OutlinedTextField(
            value = selectedValue,
            onValueChange = {},
            readOnly = true,
            label = { Text(label, fontSize = 12.sp) },
            trailingIcon = {
                IconButton(onClick = { expanded = !expanded }) {
                    Icon(Icons.Default.ArrowDropDown, contentDescription = null, tint = textPrimary)
                }
            },
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .clickable { expanded = !expanded },
            singleLine = true,
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = Color(0xFF129E91),
                unfocusedBorderColor = if (isDark) Color(0xFF475569) else Color(0xFFCBD5E1)
            )
        )

        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            modifier = Modifier.background(cardBg)
        ) {
            options.forEach { opt ->
                DropdownMenuItem(
                    text = { Text(opt, fontSize = 13.sp, color = textPrimary) },
                    onClick = {
                        onSelect(opt)
                        expanded = false
                    }
                )
            }
        }
    }
}
