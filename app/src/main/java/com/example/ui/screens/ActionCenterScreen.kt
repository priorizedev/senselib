package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.*
import com.example.ui.theme.LocalIsDarkTheme
import java.text.SimpleDateFormat
import java.util.*

// Model representing a unified pending action in Central de Ações
data class ActionCenterItem(
    val id: String,
    val title: String,
    val subtitle: String,
    val category: ActionCategory,
    val priority: ActionPriority,
    val deadline: String, // YYYY-MM-DD
    val daysOverdue: Int = 0,
    val statusText: String,
    val responsible: String = "",
    val sector: String = "",
    val targetTab: SstTab
)

enum class ActionCategory(val displayName: String, val icon: ImageVector, val color: Color) {
    ACTION_PLAN("Plano de Ação", Icons.Default.TaskAlt, Color(0xFF129E91)),
    ASO("Saúde / ASO", Icons.Default.Assignment, Color(0xFF2563EB)),
    EPI("Gestão EPI", Icons.Default.Shield, Color(0xFF7C3AED)),
    TRAINING("Treinamento", Icons.Default.School, Color(0xFFD97706)),
    INSPECTION("Inspeção", Icons.Default.FactCheck, Color(0xFFEA580C)),
    OCCURRENCE("Ocorrência", Icons.Default.Warning, Color(0xFFDC2626))
}

enum class ActionPriority(val label: String, val level: Int, val color: Color) {
    CRITICAL("Crítica", 1, Color(0xFFDC2626)),
    HIGH("Alta", 2, Color(0xFFEA580C)),
    MEDIUM("Média", 3, Color(0xFFD97706)),
    LOW("Baixa", 4, Color(0xFF166534))
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ActionCenterScreen(
    company: Company,
    actionPlans: List<ActionPlan>,
    asos: List<Aso>,
    epiDeliveries: List<EpiDelivery>,
    epis: List<Epi>,
    collaboratorTrainings: List<CollaboratorTraining>,
    trainings: List<Training>,
    inspections: List<Inspection>,
    occurrences: List<Occurrence>,
    collaborators: List<Collaborator>,
    onNavigateToModule: (SstTab, String?) -> Unit,
    onBackClick: () -> Unit
) {
    val isDark = LocalIsDarkTheme.current
    val brandPrimary = Color(0xFF129E91)
    val bgCanvas = if (isDark) Color(0xFF0F172A) else Color(0xFFF8FAFC)
    val cardBg = if (isDark) Color(0xFF1E293B) else Color.White
    val textPrimary = if (isDark) Color(0xFFF1F5F9) else Color(0xFF0F172A)
    val textSecondary = if (isDark) Color(0xFF94A3B8) else Color(0xFF64748B)

    val dateFormat = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
    val todayDateStr = dateFormat.format(Date())

    // Aggregate all items needing attention dynamically
    val aggregatedActions = remember(
        actionPlans, asos, epiDeliveries, epis, collaboratorTrainings,
        trainings, inspections, occurrences, collaborators, todayDateStr
    ) {
        val list = mutableListOf<ActionCenterItem>()

        // 1. Action Plans (Planos de Ação)
        actionPlans.forEach { plan ->
            val isDone = plan.status.equals("Concluído", ignoreCase = true) || plan.status.equals("Arquivado", ignoreCase = true)
            if (!isDone) {
                val isOverdue = plan.deadline.isNotBlank() && plan.deadline < todayDateStr
                val daysOver = if (isOverdue) calculateDaysDiff(plan.deadline, todayDateStr) else 0

                val priority = when {
                    isOverdue || plan.priority.equals("Crítica", ignoreCase = true) -> ActionPriority.CRITICAL
                    plan.priority.equals("Alta", ignoreCase = true) -> ActionPriority.HIGH
                    plan.priority.equals("Média", ignoreCase = true) -> ActionPriority.MEDIUM
                    else -> ActionPriority.LOW
                }

                list.add(
                    ActionCenterItem(
                        id = "plan_${plan.planId}",
                        title = plan.title,
                        subtitle = "Plano de ação (${plan.origin} • ${plan.actionType})",
                        category = ActionCategory.ACTION_PLAN,
                        priority = priority,
                        deadline = plan.deadline,
                        daysOverdue = daysOver,
                        statusText = if (isOverdue) "Atrasado há $daysOver dia(s)" else "Status: ${plan.status}",
                        responsible = plan.responsibleName,
                        sector = plan.sector,
                        targetTab = SstTab.ACTION_PLANS
                    )
                )
            }
        }

        // 2. ASOs Vencidos ou Inaptos
        asos.forEach { aso ->
            val collab = collaborators.find { it.collaboratorId == aso.collaboratorId }
            val collabName = collab?.name ?: "Colaborador #${aso.collaboratorId}"
            val isInapt = aso.result.equals("Inapto", ignoreCase = true)
            val isOverdue = aso.expirationDate.isNotBlank() && aso.expirationDate < todayDateStr
            val daysOver = if (isOverdue) calculateDaysDiff(aso.expirationDate, todayDateStr) else 0

            if (isInapt || isOverdue) {
                list.add(
                    ActionCenterItem(
                        id = "aso_${aso.asoId}",
                        title = if (isInapt) "ASO Inapto: $collabName" else "ASO Vencido: $collabName",
                        subtitle = "Exame ${aso.asoType} - ${collab?.role ?: "Geral"}",
                        category = ActionCategory.ASO,
                        priority = if (isInapt || daysOver > 15) ActionPriority.CRITICAL else ActionPriority.HIGH,
                        deadline = aso.expirationDate,
                        daysOverdue = daysOver,
                        statusText = if (isInapt) "Resultado: INAPTO" else "Vencido há $daysOver dia(s)",
                        responsible = collabName,
                        sector = collab?.sector ?: "",
                        targetTab = SstTab.ASO
                    )
                )
            }
        }

        // 3. EPI Deliveries & Expirations
        epiDeliveries.forEach { del ->
            val collab = collaborators.find { it.collaboratorId == del.collaboratorId }
            val epi = epis.find { it.epiId == del.epiId }
            val collabName = collab?.name ?: "Colaborador"
            val epiName = epi?.name ?: "EPI #${del.epiId}"
            val isOverdue = del.expirationDate.isNotBlank() && del.expirationDate < todayDateStr
            val daysOver = if (isOverdue) calculateDaysDiff(del.expirationDate, todayDateStr) else 0

            if (isOverdue) {
                list.add(
                    ActionCenterItem(
                        id = "epi_${del.deliveryId}",
                        title = "Substituição EPI Vencida: $epiName",
                        subtitle = "Entregue a $collabName",
                        category = ActionCategory.EPI,
                        priority = if (daysOver > 10) ActionPriority.CRITICAL else ActionPriority.HIGH,
                        deadline = del.expirationDate,
                        daysOverdue = daysOver,
                        statusText = "Substituição atrasada em $daysOver dia(s)",
                        responsible = collabName,
                        sector = collab?.sector ?: "",
                        targetTab = SstTab.EPI
                    )
                )
            }
        }

        // 4. Treinamentos do Colaborador Vencidos
        collaboratorTrainings.forEach { ct ->
            val collab = collaborators.find { it.collaboratorId == ct.collaboratorId }
            val tr = trainings.find { it.trainingId == ct.trainingId }
            val collabName = collab?.name ?: "Colaborador"
            val trName = tr?.name ?: "Treinamento NR"
            val isOverdue = ct.expirationDate.isNotBlank() && isDateExpired(ct.expirationDate)
            val daysOver = if (isOverdue) calculateDaysDiff(normalizeToDbDate(ct.expirationDate), todayDateStr) else 0

            if (isOverdue) {
                list.add(
                    ActionCenterItem(
                        id = "tr_${ct.id}",
                        title = "Treinamento Vencido: $trName",
                        subtitle = "Pendente para $collabName",
                        category = ActionCategory.TRAINING,
                        priority = if (daysOver > 30) ActionPriority.CRITICAL else ActionPriority.HIGH,
                        deadline = ct.expirationDate,
                        daysOverdue = daysOver,
                        statusText = "Reciclagem vencida há $daysOver dia(s)",
                        responsible = collabName,
                        sector = collab?.sector ?: "",
                        targetTab = SstTab.TRAININGS
                    )
                )
            }
        }

        // 5. Inspeções de Segurança Pendentes ou Não Conformes
        inspections.forEach { insp ->
            val isNonConform = insp.result.contains("Não", ignoreCase = true) || insp.result.contains("Atenção", ignoreCase = true)
            val isPending = insp.status.equals("Pendente", ignoreCase = true) || insp.status.equals("Em andamento", ignoreCase = true)

            if (isNonConform || isPending) {
                list.add(
                    ActionCenterItem(
                        id = "insp_${insp.inspectionId}",
                        title = "Inspeção: ${insp.title}",
                        subtitle = "Inspetor: ${insp.inspectorName} (${insp.sector})",
                        category = ActionCategory.INSPECTION,
                        priority = if (isNonConform) ActionPriority.CRITICAL else ActionPriority.MEDIUM,
                        deadline = insp.date,
                        daysOverdue = 0,
                        statusText = if (isNonConform) "Resultado: ${insp.result}" else "Status: ${insp.status}",
                        responsible = insp.inspectorName,
                        sector = insp.sector,
                        targetTab = SstTab.INSPECTIONS
                    )
                )
            }
        }

        // 6. Ocorrências Abertas / Graves
        occurrences.forEach { occ ->
            val collab = collaborators.find { it.collaboratorId == occ.collaboratorId }
            val collabName = collab?.name ?: "Colaborador #${occ.collaboratorId}"
            val isClosed = occ.status.equals("Concluído", ignoreCase = true) || occ.status.equals("Arquivado", ignoreCase = true)
            if (!isClosed) {
                val isSevere = occ.severity.equals("Alta", ignoreCase = true) || occ.severity.equals("Crítica", ignoreCase = true) || occ.type.contains("Acidente", ignoreCase = true)
                list.add(
                    ActionCenterItem(
                        id = "occ_${occ.occurrenceId}",
                        title = "Ocorrência: ${occ.type} ($collabName)",
                        subtitle = "${occ.description} • Local: ${occ.local}",
                        category = ActionCategory.OCCURRENCE,
                        priority = if (isSevere) ActionPriority.CRITICAL else ActionPriority.HIGH,
                        deadline = occ.date,
                        daysOverdue = 0,
                        statusText = "Status: ${occ.status} • Severidade: ${occ.severity}",
                        responsible = collabName,
                        sector = collab?.sector ?: occ.local,
                        targetTab = SstTab.OCCURRENCES
                    )
                )
            }
        }

        // Sort automatically by Priority level (Critical first), then by daysOverdue descending
        list.sortedWith(compareBy({ it.priority.level }, { -it.daysOverdue }))
    }

    // Filters
    var searchQuery by remember { mutableStateOf("") }
    var selectedCategoryFilter by remember { mutableStateOf<ActionCategory?>(null) }
    var selectedPriorityFilter by remember { mutableStateOf<ActionPriority?>(null) }
    var showFilterPanel by remember { mutableStateOf(false) }

    val filteredActions = remember(aggregatedActions, searchQuery, selectedCategoryFilter, selectedPriorityFilter) {
        aggregatedActions.filter { item ->
            val matchesSearch = searchQuery.isBlank() ||
                    item.title.contains(searchQuery, ignoreCase = true) ||
                    item.subtitle.contains(searchQuery, ignoreCase = true) ||
                    item.responsible.contains(searchQuery, ignoreCase = true) ||
                    item.sector.contains(searchQuery, ignoreCase = true)

            val matchesCategory = selectedCategoryFilter == null || item.category == selectedCategoryFilter
            val matchesPriority = selectedPriorityFilter == null || item.priority == selectedPriorityFilter

            matchesSearch && matchesCategory && matchesPriority
        }
    }

    // Counts for KPIs
    val criticalCount = aggregatedActions.count { it.priority == ActionPriority.CRITICAL }
    val highCount = aggregatedActions.count { it.priority == ActionPriority.HIGH }
    val totalPendingCount = aggregatedActions.size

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

                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = "Central de Ações",
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Bold,
                                color = textPrimary
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Box(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(if (totalPendingCount > 0) Color(0xFFDC2626) else Color(0xFF166534))
                                    .padding(horizontal = 8.dp, vertical = 2.dp)
                            ) {
                                Text(
                                    text = "$totalPendingCount",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White
                                )
                            }
                        }
                    }

                    // Toggle Filter button
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(
                                if (showFilterPanel || searchQuery.isNotEmpty() || selectedCategoryFilter != null || selectedPriorityFilter != null)
                                    brandPrimary.copy(alpha = 0.15f)
                                else if (isDark) Color(0xFF334155) else Color(0xFFF1F5F9)
                            )
                            .clickable { showFilterPanel = !showFilterPanel },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.FilterList,
                            contentDescription = "Filtros",
                            tint = brandPrimary,
                            modifier = Modifier.size(20.dp)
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
            contentPadding = PaddingValues(top = 14.dp, bottom = 88.dp)
        ) {
            // Header Hero KPI Summary Banner
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = cardBg),
                    border = BorderStroke(1.dp, if (isDark) Color(0xFF334155) else Color(0xFFE2E8F0)),
                    shape = RoundedCornerShape(16.dp),
                    elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(brandPrimary.copy(alpha = 0.15f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Bolt,
                                    contentDescription = null,
                                    tint = brandPrimary,
                                    modifier = Modifier.size(20.dp)
                                )
                            }

                            Spacer(modifier = Modifier.width(10.dp))

                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Resumo Geral de SST",
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = textPrimary
                                )
                                Text(
                                    text = "Toque em qualquer item para navegar direto ao módulo correspondente",
                                    fontSize = 11.sp,
                                    color = textSecondary
                                )
                            }
                        }

                        HorizontalDivider(color = textSecondary.copy(alpha = 0.12f))

                        // Priority breakdown cards
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            ActionSummaryChip(
                                label = "Críticas",
                                count = criticalCount,
                                color = Color(0xFFDC2626),
                                isSelected = selectedPriorityFilter == ActionPriority.CRITICAL,
                                onClick = {
                                    selectedPriorityFilter = if (selectedPriorityFilter == ActionPriority.CRITICAL) null else ActionPriority.CRITICAL
                                },
                                modifier = Modifier.weight(1f)
                            )
                            ActionSummaryChip(
                                label = "Alta Prioridade",
                                count = highCount,
                                color = Color(0xFFEA580C),
                                isSelected = selectedPriorityFilter == ActionPriority.HIGH,
                                onClick = {
                                    selectedPriorityFilter = if (selectedPriorityFilter == ActionPriority.HIGH) null else ActionPriority.HIGH
                                },
                                modifier = Modifier.weight(1f)
                            )
                            ActionSummaryChip(
                                label = "Total Pendentes",
                                count = totalPendingCount,
                                color = brandPrimary,
                                isSelected = selectedPriorityFilter == null && selectedCategoryFilter == null,
                                onClick = {
                                    selectedPriorityFilter = null
                                    selectedCategoryFilter = null
                                },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }

            // Search & Category Filter Section (Collapsible)
            item {
                AnimatedVisibility(visible = showFilterPanel) {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = cardBg),
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.dp, if (isDark) Color(0xFF334155) else Color(0xFFE2E8F0)),
                        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedTextField(
                                value = searchQuery,
                                onValueChange = { searchQuery = it },
                                placeholder = { Text("Buscar por título, colaborador, setor...", fontSize = 12.sp) },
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
                                    .testTag("input_search_action_center"),
                                textStyle = androidx.compose.ui.text.TextStyle(fontSize = 12.sp),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = brandPrimary,
                                    unfocusedBorderColor = textSecondary.copy(alpha = 0.3f)
                                )
                            )

                            Text("Filtrar por Categoria:", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = textSecondary)
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                item {
                                    FilterChip(
                                        selected = selectedCategoryFilter == null,
                                        onClick = { selectedCategoryFilter = null },
                                        label = { Text("Todas (${aggregatedActions.size})", fontSize = 11.sp) },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = brandPrimary,
                                            selectedLabelColor = Color.White
                                        )
                                    )
                                }

                                items(ActionCategory.values()) { cat ->
                                    val countForCat = aggregatedActions.count { it.category == cat }
                                    FilterChip(
                                        selected = selectedCategoryFilter == cat,
                                        onClick = {
                                            selectedCategoryFilter = if (selectedCategoryFilter == cat) null else cat
                                        },
                                        leadingIcon = {
                                            Icon(cat.icon, contentDescription = null, tint = if (selectedCategoryFilter == cat) Color.White else cat.color, modifier = Modifier.size(14.dp))
                                        },
                                        label = { Text("${cat.displayName} ($countForCat)", fontSize = 11.sp) },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = cat.color,
                                            selectedLabelColor = Color.White
                                        )
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // List Title
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Ações Requeridas (${filteredActions.size})",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = textPrimary
                    )

                    if (searchQuery.isNotEmpty() || selectedCategoryFilter != null || selectedPriorityFilter != null) {
                        TextButton(
                            onClick = {
                                searchQuery = ""
                                selectedCategoryFilter = null
                                selectedPriorityFilter = null
                            },
                            contentPadding = PaddingValues(0.dp)
                        ) {
                            Text("Limpar Filtros", fontSize = 11.sp, color = brandPrimary)
                        }
                    }
                }
            }

            // Empty State
            if (filteredActions.isEmpty()) {
                item {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = cardBg),
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.dp, if (isDark) Color(0xFF334155) else Color(0xFFE2E8F0)),
                        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 16.dp)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(36.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.CheckCircleOutline,
                                contentDescription = null,
                                tint = Color(0xFF166534),
                                modifier = Modifier.size(54.dp)
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            Text(
                                text = "Tudo em dia!",
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                                color = textPrimary
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Nenhuma pendência ou vencimento encontrado para os filtros selecionados.",
                                fontSize = 12.sp,
                                color = textSecondary,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            } else {
                items(filteredActions, key = { it.id }) { action ->
                    ActionCenterCardItem(
                        action = action,
                        onResolveClick = {
                            onNavigateToModule(action.targetTab, action.id)
                        }
                    )
                }
            }
        }
    }
}

@Composable
fun ActionSummaryChip(
    label: String,
    count: Int,
    color: Color,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isDark = LocalIsDarkTheme.current
    val textPrimary = if (isDark) Color(0xFFF1F5F9) else Color(0xFF0F172A)

    OutlinedCard(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.outlinedCardColors(
            containerColor = if (isSelected) color.copy(alpha = 0.15f) else Color.Transparent
        ),
        border = CardDefaults.outlinedCardBorder(enabled = true).copy(
            brush = androidx.compose.ui.graphics.SolidColor(if (isSelected) color else color.copy(alpha = 0.3f))
        ),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = count.toString(),
                fontSize = 18.sp,
                fontWeight = FontWeight.ExtraBold,
                color = color
            )
            Text(
                text = label,
                fontSize = 9.5.sp,
                color = textPrimary,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun ActionCenterCardItem(
    action: ActionCenterItem,
    onResolveClick: () -> Unit
) {
    val isDark = LocalIsDarkTheme.current
    val cardBg = if (isDark) Color(0xFF1E293B) else Color.White
    val textPrimary = if (isDark) Color(0xFFF1F5F9) else Color(0xFF0F172A)
    val textSecondary = if (isDark) Color(0xFF94A3B8) else Color(0xFF64748B)

    Card(
        colors = CardDefaults.cardColors(containerColor = cardBg),
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, if (isDark) Color(0xFF334155) else Color(0xFFE2E8F0)),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onResolveClick() }
            .testTag("action_center_item_${action.id}")
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Top Row Badges: Category & Priority
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Category Tag
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(action.category.color.copy(alpha = 0.12f))
                        .padding(horizontal = 8.dp, vertical = 3.dp)
                ) {
                    Icon(
                        imageVector = action.category.icon,
                        contentDescription = null,
                        tint = action.category.color,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = action.category.displayName.uppercase(),
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = action.category.color
                    )
                }

                // Priority Tag
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(action.priority.color.copy(alpha = 0.15f))
                        .padding(horizontal = 8.dp, vertical = 3.dp)
                ) {
                    Text(
                        text = "PRIORIDADE ${action.priority.label.uppercase()}",
                        fontSize = 9.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = action.priority.color
                    )
                }
            }

            // Title & Subtitle
            Text(
                text = action.title,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                color = textPrimary
            )

            Text(
                text = action.subtitle,
                fontSize = 12.sp,
                color = textSecondary
            )

            // Info Bar: Responsible & Status Text
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(textSecondary.copy(alpha = 0.06f), RoundedCornerShape(10.dp))
                    .padding(8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (action.responsible.isNotBlank()) {
                    Column {
                        Text("Responsável / Colaborador", fontSize = 9.sp, color = textSecondary)
                        Text(
                            text = "${action.responsible}${if (action.sector.isNotBlank()) " (${action.sector})" else ""}",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = textPrimary
                        )
                    }
                } else {
                    Spacer(modifier = Modifier.width(1.dp))
                }

                Column(horizontalAlignment = Alignment.End) {
                    Text("Situação", fontSize = 9.sp, color = textSecondary)
                    Text(
                        text = action.statusText,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (action.daysOverdue > 0 || action.priority == ActionPriority.CRITICAL) Color(0xFFDC2626) else textPrimary
                    )
                }
            }

            // Resolve Action Button
            Button(
                onClick = onResolveClick,
                colors = ButtonDefaults.buttonColors(containerColor = action.category.color),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("btn_resolve_${action.id}")
            ) {
                Icon(
                    imageVector = Icons.Default.Launch,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "Resolver no Módulo de ${action.category.displayName}",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

// Helper function to calculate day differences between two YYYY-MM-DD strings
private fun calculateDaysDiff(startDateStr: String, endDateStr: String): Int {
    return try {
        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
        val start = sdf.parse(startDateStr)
        val end = sdf.parse(endDateStr)
        if (start != null && end != null) {
            val diff = end.time - start.time
            (diff / (1000 * 60 * 60 * 24)).toInt().coerceAtLeast(0)
        } else {
            0
        }
    } catch (e: Exception) {
        0
    }
}
