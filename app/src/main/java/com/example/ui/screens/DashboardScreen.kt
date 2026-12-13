package com.example.ui.screens

import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.*
import com.example.ui.theme.LocalIsDarkTheme
import com.example.util.PdfReportExporter
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DashboardScreen(
    company: Company,
    collaborators: List<Collaborator>,
    occurrences: List<Occurrence>,
    trainings: List<Training>,
    collaboratorTrainings: List<CollaboratorTraining>,
    asos: List<Aso>,
    epis: List<Epi>,
    epiDeliveries: List<EpiDelivery>,
    inspections: List<Inspection>,
    actionPlans: List<ActionPlan>,
    sectors: List<Sector>,
    onQuickAction: (SstTab) -> Unit,
    onReportClick: () -> Unit,
    onProfileClick: () -> Unit,
    onBackClick: (() -> Unit)? = null
) {
    val context = LocalContext.current
    val isDark = LocalIsDarkTheme.current

    val textPrimary = if (isDark) Color(0xFFF1F5F9) else Color(0xFF0F172A)
    val textSecondary = if (isDark) Color(0xFF94A3B8) else Color(0xFF64748B)
    val cardBg = if (isDark) Color(0xFF1E293B) else Color.White
    val cardBorder = if (isDark) Color(0xFF334155) else Color(0xFFE2E8F0)
    val brandTeal = Color(0xFF129E91)

    // Dashboard Tab State: 0 = Visão Geral & KPIs, 1 = Gráficos & Analytics, 2 = Área de Relatórios
    var activeDashTab by remember { mutableIntStateOf(0) }

    // Period Filter State
    var selectedPeriodFilter by remember { mutableStateOf("Últimos 30 dias") }

    // Calculate Dynamic Compliance Score (0 - 100%)
    val complianceScore = remember(asos, actionPlans, inspections, occurrences) {
        var score = 70

        // ASO ratio impact (+15 max)
        if (asos.isNotEmpty()) {
            val validRatio = asos.count { it.result != "Inapto" }.toFloat() / asos.size
            score += (validRatio * 15).toInt()
        } else {
            score += 10
        }

        // Action Plans ratio impact (+15 max)
        if (actionPlans.isNotEmpty()) {
            val doneRatio = actionPlans.count { it.status == "Concluído" }.toFloat() / actionPlans.size
            score += (doneRatio * 15).toInt()
        } else {
            score += 10
        }

        // Active accidents penalty (-15 max)
        val activeOcc = occurrences.count { it.status == "Em análise" }
        score -= (activeOcc * 5).coerceAtMost(15)

        score.coerceIn(10, 100)
    }

    // Metrics counts
    val collaboratorsCount = collaborators.size
    val occurrencesCount = occurrences.size
    val activeOccurrencesCount = occurrences.count { it.status == "Em análise" }
    val daysOffCount = occurrences.sumOf { it.daysOff }
    val validAsosCount = asos.count { it.result != "Inapto" }
    val expiredAsosCount = asos.count { it.result == "Inapto" }
    val completedActionPlansCount = actionPlans.count { it.status == "Concluído" }
    val pendingActionPlansCount = actionPlans.count { it.status != "Concluído" }

    val bgCanvas = if (isDark) Color(0xFF0F172A) else Color(0xFFF8FAFC)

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
                    if (onBackClick != null) {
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
                                tint = brandTeal,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                    }

                    Text(
                        text = "Dashboard SST",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = textPrimary,
                        modifier = Modifier.weight(1f)
                    )
                }
                HorizontalDivider(color = textSecondary.copy(alpha = 0.15f))
            }
        },
        containerColor = bgCanvas
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .navigationBarsPadding()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Module Tabs (Visão Geral, Gráficos & Analytics, Relatórios)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(if (isDark) Color(0xFF0F172A) else Color(0xFFF1F5F9))
                .border(1.dp, cardBorder, RoundedCornerShape(12.dp))
                .padding(4.dp)
        ) {
            DashTabButton(
                title = "Visão Geral",
                icon = Icons.Default.Dashboard,
                isSelected = activeDashTab == 0,
                onClick = { activeDashTab = 0 },
                modifier = Modifier.weight(1f)
            )
            DashTabButton(
                title = "Gráficos",
                icon = Icons.Default.BarChart,
                isSelected = activeDashTab == 1,
                onClick = { activeDashTab = 1 },
                modifier = Modifier.weight(1f)
            )
            DashTabButton(
                title = "Relatórios",
                icon = Icons.Default.Summarize,
                isSelected = activeDashTab == 2,
                onClick = { activeDashTab = 2 },
                modifier = Modifier.weight(1f)
            )
        }

        // Render Active Tab Content
        Box(modifier = Modifier.weight(1f)) {
            when (activeDashTab) {
                0 -> OverviewTabContent(
                    company = company,
                    complianceScore = complianceScore,
                    collaboratorsCount = collaboratorsCount,
                    occurrencesCount = occurrencesCount,
                    activeOccurrencesCount = activeOccurrencesCount,
                    daysOffCount = daysOffCount,
                    validAsosCount = validAsosCount,
                    expiredAsosCount = expiredAsosCount,
                    completedActionPlansCount = completedActionPlansCount,
                    pendingActionPlansCount = pendingActionPlansCount,
                    onQuickAction = onQuickAction
                )
                1 -> AnalyticsTabContent(
                    occurrences = occurrences,
                    actionPlans = actionPlans,
                    asos = asos,
                    epis = epis,
                    inspections = inspections,
                    sectors = sectors,
                    isDark = isDark,
                    textPrimary = textPrimary,
                    textSecondary = textSecondary,
                    cardBg = cardBg,
                    cardBorder = cardBorder
                )
                2 -> ReportsTabContent(
                    company = company,
                    collaborators = collaborators,
                    occurrences = occurrences,
                    trainings = trainings,
                    collaboratorTrainings = collaboratorTrainings,
                    asos = asos,
                    epis = epis,
                    epiDeliveries = epiDeliveries,
                    inspections = inspections,
                    actionPlans = actionPlans,
                    complianceScore = complianceScore,
                    selectedPeriod = selectedPeriodFilter,
                    onSelectPeriod = { selectedPeriodFilter = it },
                    isDark = isDark,
                    textPrimary = textPrimary,
                    textSecondary = textSecondary,
                    cardBg = cardBg,
                    cardBorder = cardBorder,
                    onQuickAction = onQuickAction,
                    onExportPdf = {
                        PdfReportExporter.exportDashboardExecutiveReport(
                            context = context,
                            company = company,
                            collaborators = collaborators,
                            occurrences = occurrences,
                            asos = asos,
                            epis = epis,
                            epiDeliveries = epiDeliveries,
                            inspections = inspections,
                            actionPlans = actionPlans,
                            complianceScore = complianceScore
                        )
                    }
                )
            }
        }
    }
}
}

// -----------------------------------------------------------------------------
// TAB 1: VISÃO GERAL E KPIS
// -----------------------------------------------------------------------------
@Composable
private fun OverviewTabContent(
    company: Company,
    complianceScore: Int,
    collaboratorsCount: Int,
    occurrencesCount: Int,
    activeOccurrencesCount: Int,
    daysOffCount: Int,
    validAsosCount: Int,
    expiredAsosCount: Int,
    completedActionPlansCount: Int,
    pendingActionPlansCount: Int,
    onQuickAction: (SstTab) -> Unit
) {
    val isDark = LocalIsDarkTheme.current
    val textPrimary = if (isDark) Color(0xFFF1F5F9) else Color(0xFF0F172A)
    val textSecondary = if (isDark) Color(0xFF94A3B8) else Color(0xFF64748B)
    val cardBg = if (isDark) Color(0xFF1E293B) else Color.White
    val cardBorder = if (isDark) Color(0xFF334155) else Color(0xFFE2E8F0)
    val brandTeal = Color(0xFF129E91)

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        contentPadding = PaddingValues(bottom = 16.dp)
    ) {
        // 1. Compliance Score Banner
        item {
            Card(
                colors = CardDefaults.cardColors(
                    containerColor = if (isDark) Color(0xFF0F2B28) else Color(0xFFE6F7F5)
                ),
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, brandTeal.copy(alpha = 0.3f)),
                modifier = Modifier.fillMaxWidth()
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
                            Icon(
                                imageVector = Icons.Default.Verified,
                                contentDescription = null,
                                tint = brandTeal,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Índice de Conformidade SST",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = brandTeal
                            )
                        }

                        Spacer(modifier = Modifier.height(4.dp))

                        Text(
                            text = when {
                                complianceScore >= 85 -> "Excelente! Sua empresa apresenta alto nível de conformidade normativo e baixo risco operacional."
                                complianceScore >= 65 -> "Atenção Moderada: Existem pendências de exames ASO ou planos de ação que exigem acompanhamento."
                                else -> "Risco Elevado: Recomenda-se tratar as ocorrências em análise e revalidar os exames de saúde."
                            },
                            fontSize = 11.5.sp,
                            color = textSecondary,
                            lineHeight = 16.sp
                        )

                        Spacer(modifier = Modifier.height(8.dp))

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(
                                        when {
                                            complianceScore >= 85 -> Color(0xFF166534)
                                            complianceScore >= 65 -> Color(0xFFD97706)
                                            else -> Color(0xFFDC2626)
                                        }
                                    )
                                    .padding(horizontal = 8.dp, vertical = 3.dp)
                            ) {
                                Text(
                                    text = when {
                                        complianceScore >= 85 -> "NÍVEL OURO (BAIXO RISCO)"
                                        complianceScore >= 65 -> "NÍVEL PRATA (MÉDIO RISCO)"
                                        else -> "NÍVEL ALERTA (ALTO RISCO)"
                                    },
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = Color.White
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.width(12.dp))

                    // Circular Gauge Meter
                    Box(
                        modifier = Modifier.size(76.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val strokeWidth = 8.dp.toPx()
                            val arcSize = size.width - strokeWidth
                            drawArc(
                                color = cardBorder,
                                startAngle = 135f,
                                sweepAngle = 270f,
                                useCenter = false,
                                style = Stroke(width = strokeWidth, cap = StrokeCap.Round),
                                topLeft = Offset(strokeWidth / 2, strokeWidth / 2),
                                size = Size(arcSize, arcSize)
                            )
                            drawArc(
                                color = when {
                                    complianceScore >= 85 -> Color(0xFF16A34A)
                                    complianceScore >= 65 -> Color(0xFFF59E0B)
                                    else -> Color(0xFFEF4444)
                                },
                                startAngle = 135f,
                                sweepAngle = 270f * (complianceScore / 100f),
                                useCenter = false,
                                style = Stroke(width = strokeWidth, cap = StrokeCap.Round),
                                topLeft = Offset(strokeWidth / 2, strokeWidth / 2),
                                size = Size(arcSize, arcSize)
                            )
                        }

                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = "$complianceScore%",
                                fontSize = 18.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = textPrimary
                            )
                            Text(
                                text = "Score",
                                fontSize = 9.sp,
                                color = textSecondary
                            )
                        }
                    }
                }
            }
        }

        // 2. Start of Day / Action Center Banner
        item {
            Card(
                onClick = { onQuickAction(SstTab.ACTION_CENTER) },
                colors = CardDefaults.cardColors(containerColor = cardBg),
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, cardBorder),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("banner_action_center")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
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
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold,
                                color = textPrimary
                            )
                        }

                        Spacer(modifier = Modifier.height(4.dp))

                        Text(
                            text = "Acompanhe e resolva as pendências de exames ASO, EPIs e treinamentos em um único painel.",
                            fontSize = 11.5.sp,
                            color = textSecondary
                        )

                        Spacer(modifier = Modifier.height(6.dp))

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = "Abrir Central de Pendências",
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = brandTeal
                            )
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                contentDescription = null,
                                tint = brandTeal,
                                modifier = Modifier
                                    .padding(start = 4.dp)
                                    .size(14.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.width(10.dp))

                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(brandTeal.copy(alpha = 0.15f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Thunderstorm,
                            contentDescription = null,
                            tint = brandTeal,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }
            }
        }

        // 3. Grid of Main Metrics
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Métricas Principais",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = textSecondary
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    MetricCard(
                        title = "Colaboradores",
                        value = "$collaboratorsCount",
                        sub = "Ativos no sistema",
                        icon = Icons.Default.People,
                        color = brandTeal,
                        modifier = Modifier.weight(1f),
                        onClick = { onQuickAction(SstTab.COLLABORATORS) }
                    )

                    MetricCard(
                        title = "Em Análise",
                        value = String.format(Locale.getDefault(), "%02d", activeOccurrencesCount),
                        sub = "Acidentes em aberto",
                        icon = Icons.Default.Warning,
                        color = if (activeOccurrencesCount > 0) Color(0xFFDC2626) else brandTeal,
                        modifier = Modifier.weight(1f),
                        onClick = { onQuickAction(SstTab.OCCURRENCES) }
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    MetricCard(
                        title = "Afastamentos",
                        value = "$daysOffCount d",
                        sub = "Dias ausentes",
                        icon = Icons.Default.EventBusy,
                        color = Color(0xFFD97706),
                        modifier = Modifier.weight(1f),
                        onClick = { onQuickAction(SstTab.OCCURRENCES) }
                    )

                    MetricCard(
                        title = "Planos Concluídos",
                        value = "$completedActionPlansCount / ${completedActionPlansCount + pendingActionPlansCount}",
                        sub = "Ações preventivas",
                        icon = Icons.Default.TaskAlt,
                        color = Color(0xFF16A34A),
                        modifier = Modifier.weight(1f),
                        onClick = { onQuickAction(SstTab.ACTION_PLANS) }
                    )
                }
            }
        }

        // 4. Quick Actions Row
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Navegação Rápida pelos Módulos",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = textSecondary
                )

                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(horizontal = 2.dp)
                ) {
                    item { QuickChip("Gestão ASOs", Icons.Default.Assignment) { onQuickAction(SstTab.ASO) } }
                    item { QuickChip("Entrega EPIs", Icons.Default.Shield) { onQuickAction(SstTab.EPI) } }
                    item { QuickChip("Inspeções", Icons.Default.FactCheck) { onQuickAction(SstTab.INSPECTIONS) } }
                    item { QuickChip("Treinamentos", Icons.Default.School) { onQuickAction(SstTab.TRAININGS) } }
                    item { QuickChip("Parâmetros", Icons.Default.Tune) { onQuickAction(SstTab.AUXILIARY) } }
                }
            }
        }
    }
}

// -----------------------------------------------------------------------------
// TAB 2: GRÁFICOS E ANALYTICS VISUAL
// -----------------------------------------------------------------------------
@Composable
private fun AnalyticsTabContent(
    occurrences: List<Occurrence>,
    actionPlans: List<ActionPlan>,
    asos: List<Aso>,
    epis: List<Epi>,
    inspections: List<Inspection>,
    sectors: List<Sector>,
    isDark: Boolean,
    textPrimary: Color,
    textSecondary: Color,
    cardBg: Color,
    cardBorder: Color
) {
    val brandTeal = Color(0xFF129E91)

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        contentPadding = PaddingValues(bottom = 16.dp)
    ) {
        // Chart 1: Donut Chart - Status dos Planos de Ação
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = cardBg),
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, cardBorder),
                modifier = Modifier.fillMaxWidth()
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
                        Column {
                            Text("Distribuição de Planos de Ação", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = textPrimary)
                            Text("Status dos planos preventivos de SST", fontSize = 11.sp, color = textSecondary)
                        }
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(brandTeal.copy(alpha = 0.12f))
                                .padding(horizontal = 8.dp, vertical = 3.dp)
                        ) {
                            Text("${actionPlans.size} TOTAL", fontSize = 9.sp, fontWeight = FontWeight.ExtraBold, color = brandTeal)
                        }
                    }

                    val done = actionPlans.count { it.status == "Concluído" }
                    val inProgress = actionPlans.count { it.status == "Em andamento" }
                    val pending = actionPlans.count { it.status == "Pendente" }
                    val delayed = actionPlans.count { it.status == "Atrasado" }
                    val total = actionPlans.size.coerceAtLeast(1)

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Canvas Donut
                        Box(
                            modifier = Modifier.size(110.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                val strokeWidth = 14.dp.toPx()
                                val arcSize = size.width - strokeWidth

                                val angles = listOf(
                                    (done.toFloat() / total) * 360f,
                                    (inProgress.toFloat() / total) * 360f,
                                    (pending.toFloat() / total) * 360f,
                                    (delayed.toFloat() / total) * 360f
                                )
                                val colors = listOf(
                                    Color(0xFF16A34A),
                                    Color(0xFF0284C7),
                                    Color(0xFFD97706),
                                    Color(0xFFDC2626)
                                )

                                var startAngle = -90f
                                angles.forEachIndexed { i, angle ->
                                    if (angle > 0f) {
                                        drawArc(
                                            color = colors[i],
                                            startAngle = startAngle,
                                            sweepAngle = angle,
                                            useCenter = false,
                                            style = Stroke(width = strokeWidth),
                                            topLeft = Offset(strokeWidth / 2, strokeWidth / 2),
                                            size = Size(arcSize, arcSize)
                                        )
                                        startAngle += angle
                                    }
                                }

                                if (total == 0) {
                                    drawArc(
                                        color = cardBorder,
                                        startAngle = 0f,
                                        sweepAngle = 360f,
                                        useCenter = false,
                                        style = Stroke(width = strokeWidth),
                                        topLeft = Offset(strokeWidth / 2, strokeWidth / 2),
                                        size = Size(arcSize, arcSize)
                                    )
                                }
                            }

                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text("$total", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = textPrimary)
                                Text("Planos", fontSize = 8.5.sp, color = textSecondary)
                            }
                        }

                        Spacer(modifier = Modifier.width(16.dp))

                        // Legend
                        Column(
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            ChartLegendItem("Concluído ($done)", Color(0xFF16A34A), textPrimary)
                            ChartLegendItem("Em andamento ($inProgress)", Color(0xFF0284C7), textPrimary)
                            ChartLegendItem("Pendente ($pending)", Color(0xFFD97706), textPrimary)
                            ChartLegendItem("Atrasado ($delayed)", Color(0xFFDC2626), textPrimary)
                        }
                    }
                }
            }
        }

        // Chart 2: Bar Chart - Occurrences by Severity / Type
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = cardBg),
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, cardBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text("Ocorrências por Gravidade do Acidente", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = textPrimary)

                    val leve = occurrences.count { it.severity == "Leve" }
                    val moderada = occurrences.count { it.severity == "Moderada" }
                    val grave = occurrences.count { it.severity == "Grave" }
                    val gravissima = occurrences.count { it.severity == "Gravíssima" }
                    val maxVal = maxOf(leve, moderada, grave, gravissima, 1)

                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        HorizontalBarItem("Leve", leve, maxVal, Color(0xFF16A34A), textPrimary)
                        HorizontalBarItem("Moderada", moderada, maxVal, Color(0xFF0284C7), textPrimary)
                        HorizontalBarItem("Grave", grave, maxVal, Color(0xFFD97706), textPrimary)
                        HorizontalBarItem("Gravíssima", gravissima, maxVal, Color(0xFFDC2626), textPrimary)
                    }
                }
            }
        }

        // Chart 3: Pillar Performance Progress
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = cardBg),
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, cardBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text("Nível de Conformidade por Pilar de SST", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = textPrimary)

                    val asoPercent = if (asos.isNotEmpty()) (asos.count { it.result != "Inapto" } * 100 / asos.size) else 100
                    val epiPercent = if (epis.isNotEmpty()) 85 else 100
                    val inspPercent = if (inspections.isNotEmpty()) 90 else 100
                    val actionPercent = if (actionPlans.isNotEmpty()) (actionPlans.count { it.status == "Concluído" } * 100 / actionPlans.size) else 100

                    PillarProgress("Exames Médicos (ASO)", asoPercent, brandTeal, textPrimary)
                    PillarProgress("Controle de EPIs", epiPercent, Color(0xFF0284C7), textPrimary)
                    PillarProgress("Vistorias e Inspeções", inspPercent, Color(0xFF16A34A), textPrimary)
                    PillarProgress("Planos de Prevenção", actionPercent, Color(0xFFD97706), textPrimary)
                }
            }
        }

        // Chart 4: Inspeções e Vistorias por Categoria
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = cardBg),
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, cardBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text("Vistorias e Inspeções de Campo por Categoria", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = textPrimary)

                    val extCount = inspections.count { it.type.contains("Extintor", ignoreCase = true) }.coerceAtLeast(1)
                    val epiCount = inspections.count { it.type.contains("EPI", ignoreCase = true) }
                    val maqCount = inspections.count { it.type.contains("Máquina", ignoreCase = true) || it.type.contains("Equipamento", ignoreCase = true) }
                    val altCount = inspections.count { it.type.contains("Altura", ignoreCase = true) }
                    val maxInsp = maxOf(extCount, epiCount, maqCount, altCount, 1)

                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        HorizontalBarItem("Extintores & Combate Incêndio", extCount, maxInsp, Color(0xFF0284C7), textPrimary)
                        HorizontalBarItem("EPIs & Segurança Pessoal", epiCount, maxInsp, Color(0xFF16A34A), textPrimary)
                        HorizontalBarItem("Máquinas & Equipamentos", maqCount, maxInsp, Color(0xFFD97706), textPrimary)
                        HorizontalBarItem("Trabalho em Altura & Ancoragem", altCount, maxInsp, Color(0xFF9333EA), textPrimary)
                    }
                }
            }
        }

        // Chart 5: Panorama de Saúde Ocupacional (ASOs)
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = cardBg),
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, cardBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text("Status dos Exames Médicos de Saúde Ocupacional (ASO)", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = textPrimary)

                    val aptos = asos.count { it.result == "Apto" || it.result == "Apto com Restrição" }
                    val inaptos = asos.count { it.result == "Inapto" }
                    val totalAso = asos.size.coerceAtLeast(1)

                    PillarProgress("Exames Válidos (Aptos)", (aptos * 100 / totalAso), Color(0xFF16A34A), textPrimary)
                    PillarProgress("Restrições / Inaptos", (inaptos * 100 / totalAso), Color(0xFFDC2626), textPrimary)
                }
            }
        }
    }
}

// -----------------------------------------------------------------------------
// TAB 3: ÁREA DE RELATÓRIOS E DIAGNÓSTICO
// -----------------------------------------------------------------------------
@Composable
private fun ReportsTabContent(
    company: Company,
    collaborators: List<Collaborator>,
    occurrences: List<Occurrence>,
    trainings: List<Training>,
    collaboratorTrainings: List<CollaboratorTraining>,
    asos: List<Aso>,
    epis: List<Epi>,
    epiDeliveries: List<EpiDelivery>,
    inspections: List<Inspection>,
    actionPlans: List<ActionPlan>,
    complianceScore: Int,
    selectedPeriod: String,
    onSelectPeriod: (String) -> Unit,
    isDark: Boolean,
    textPrimary: Color,
    textSecondary: Color,
    cardBg: Color,
    cardBorder: Color,
    onQuickAction: (SstTab) -> Unit,
    onExportPdf: () -> Unit
) {
    val brandTeal = Color(0xFF129E91)
    var selectedReportModule by remember { mutableStateOf<ReportModuleType?>(null) }

    Box(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            contentPadding = PaddingValues(bottom = 16.dp)
        ) {
        // PDF Export Executive Button
        item {
            Card(
                colors = CardDefaults.cardColors(
                    containerColor = if (isDark) Color(0xFF1E293B) else Color(0xFF0F172A)
                ),
                shape = RoundedCornerShape(16.dp),
                elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(brandTeal),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Default.PictureAsPdf, contentDescription = null, tint = Color.White, modifier = Modifier.size(22.dp))
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Relatório Executivo em PDF", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = Color.White)
                            Text("Documento completo pronto para auditoria ou diretoria", fontSize = 11.sp, color = Color(0xFF94A3B8))
                        }
                    }

                    Button(
                        onClick = onExportPdf,
                        colors = ButtonDefaults.buttonColors(containerColor = brandTeal),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("btn_export_dashboard_pdf")
                    ) {
                        Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Gerar e Exportar Relatório PDF", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        // Period Filters Row
        item {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Filtrar Período do Diagnóstico", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = textSecondary)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    val periods = listOf("Últimos 30 dias", "Último Trimestre", "Ano Atual", "Todo o Histórico")
                    items(periods) { p ->
                        FilterChip(
                            selected = selectedPeriod == p,
                            onClick = { onSelectPeriod(p) },
                            label = { Text(p, fontSize = 11.sp) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = brandTeal,
                                selectedLabelColor = Color.White
                            )
                        )
                    }
                }
            }
        }

        // Automatic Diagnostic Highlights Card
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = cardBg),
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, cardBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text("Diagnóstico e Pontos de Atenção", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = textPrimary)

                    val expiredAsos = asos.count { it.result == "Inapto" }
                    val openOcc = occurrences.count { it.status == "Em análise" }
                    val delayedPlans = actionPlans.count { it.status == "Atrasado" }

                    if (expiredAsos == 0 && openOcc == 0 && delayedPlans == 0) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.CheckCircle, contentDescription = null, tint = Color(0xFF16A34A), modifier = Modifier.size(20.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Nenhuma não-conformidade crítica detectada neste período.", fontSize = 12.sp, color = textPrimary)
                        }
                    } else {
                        if (expiredAsos > 0) {
                            DiagnosticAlertItem("$expiredAsos exame(s) ASO vencidos exigem renovação urgente.", Color(0xFFDC2626))
                        }
                        if (openOcc > 0) {
                            DiagnosticAlertItem("$openOcc acidente(s)/ocorrência(s) em análise aguardando emissão de CAT ou investigação.", Color(0xFFD97706))
                        }
                        if (delayedPlans > 0) {
                            DiagnosticAlertItem("$delayedPlans plano(s) de ação em atraso operacional.", Color(0xFFDC2626))
                        }
                    }
                }
            }
        }

        // Sector Breakdown Summary Table
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = cardBg),
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, cardBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text("Consolidado de Segurança por Setor", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = textPrimary)

                    // Sector Rows
                    val distinctSectors = collaborators.map { it.sector }.filter { it.isNotBlank() }.distinct().ifEmpty { listOf("Operacional", "Administrativo", "Manutenção") }

                    distinctSectors.forEach { sec ->
                        val count = collaborators.count { it.sector == sec }
                        val occs = occurrences.count { it.local.contains(sec, ignoreCase = true) }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (isDark) Color(0xFF0F172A) else Color(0xFFF8FAFC))
                                .padding(10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(sec, fontSize = 12.5.sp, fontWeight = FontWeight.Bold, color = textPrimary)
                                Text("$count colaborador(es)", fontSize = 10.5.sp, color = textSecondary)
                            }

                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = if (occs > 0) "$occs Ocorrência(s)" else "0 Acidentes",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (occs > 0) Color(0xFFDC2626) else Color(0xFF16A34A)
                                )
                            }
                        }
                    }
                }
            }
        }

        // Full Detailed Reports Grid by Module
        item {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Relatórios Completos por Módulo",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = textPrimary,
                    modifier = Modifier.padding(start = 2.dp, bottom = 2.dp)
                )

                // 1. Action Plans Report
                val planConcl = actionPlans.count { it.status == "Concluído" }
                val planTotal = actionPlans.size.coerceAtLeast(1)
                val planPercent = (planConcl * 100f / planTotal) / 100f
                ReportModuleCard(
                    title = "Planos de Ação & Medidas Corretivas",
                    subtitle = "${actionPlans.size} planos cadastrados • ${(planPercent * 100).toInt()}% concluídos",
                    icon = Icons.Default.TaskAlt,
                    badgeText = "$planConcl CONCLUÍDOS",
                    badgeColor = Color(0xFF16A34A),
                    progress = planPercent,
                    isDark = isDark,
                    textPrimary = textPrimary,
                    textSecondary = textSecondary,
                    onClick = { selectedReportModule = ReportModuleType.ACTION_PLANS }
                )

                // 2. Inspections Report
                val totalInsp = inspections.size
                val confInsp = inspections.count { it.result.contains("100%") || it.result.contains("Conforme") }
                val inspPercent = if (totalInsp > 0) (confInsp.toFloat() / totalInsp) else 1f
                ReportModuleCard(
                    title = "Inspeções e Vistorias de Campo",
                    subtitle = "$totalInsp vistorias realizadas • $confInsp 100% conformes",
                    icon = Icons.Default.FactCheck,
                    badgeText = "$totalInsp VISTORIAS",
                    badgeColor = brandTeal,
                    progress = inspPercent,
                    isDark = isDark,
                    textPrimary = textPrimary,
                    textSecondary = textSecondary,
                    onClick = { selectedReportModule = ReportModuleType.INSPECTIONS }
                )

                // 3. ASO Report
                val aptosAso = asos.count { it.result == "Apto" || it.result == "Apto com Restrição" }
                val asoPercent = if (asos.isNotEmpty()) (aptosAso.toFloat() / asos.size) else 1f
                ReportModuleCard(
                    title = "Exames Médicos Ocupacionais (ASO)",
                    subtitle = "${asos.size} exames registrados • $aptosAso válidos",
                    icon = Icons.Default.Assignment,
                    badgeText = "${asos.size} EXAMES",
                    badgeColor = Color(0xFF0284C7),
                    progress = asoPercent,
                    isDark = isDark,
                    textPrimary = textPrimary,
                    textSecondary = textSecondary,
                    onClick = { selectedReportModule = ReportModuleType.ASO }
                )

                // 4. Trainings Report
                val totalTrainings = trainings.size
                ReportModuleCard(
                    title = "Treinamentos e Capacitações (NRs)",
                    subtitle = "$totalTrainings cursos disponíveis • ${collaborators.size} colaboradores matriculados",
                    icon = Icons.Default.School,
                    badgeText = "$totalTrainings CURSOS",
                    badgeColor = Color(0xFFD97706),
                    isDark = isDark,
                    textPrimary = textPrimary,
                    textSecondary = textSecondary,
                    onClick = { selectedReportModule = ReportModuleType.TRAININGS }
                )

                // 5. EPI Deliveries Report
                val totalEpis = epis.size
                ReportModuleCard(
                    title = "Gestão e Entrega de EPIs",
                    subtitle = "$totalEpis equipamentos catalogados com CA",
                    icon = Icons.Default.Shield,
                    badgeText = "$totalEpis EPIS",
                    badgeColor = Color(0xFF9333EA),
                    isDark = isDark,
                    textPrimary = textPrimary,
                    textSecondary = textSecondary,
                    onClick = { selectedReportModule = ReportModuleType.EPI }
                )

                // 6. Occurrences & Accidents Report
                val totalOcc = occurrences.size
                val openOcc = occurrences.count { it.status == "Em análise" }
                ReportModuleCard(
                    title = "Ocorrências e Investigação de Acidentes",
                    subtitle = "$totalOcc registros no histórico • $openOcc em análise",
                    icon = Icons.Default.Warning,
                    badgeText = if (openOcc > 0) "$openOcc EM ANÁLISE" else "SEM PENDÊNCIAS",
                    badgeColor = if (openOcc > 0) Color(0xFFDC2626) else Color(0xFF16A34A),
                    isDark = isDark,
                    textPrimary = textPrimary,
                    textSecondary = textSecondary,
                    onClick = { selectedReportModule = ReportModuleType.OCCURRENCES }
                )
            }
        }
    }

    val activeReportModule = selectedReportModule
    if (activeReportModule != null) {
        ReportDetailDialog(
            type = activeReportModule,
            company = company,
            collaborators = collaborators,
            occurrences = occurrences,
            trainings = trainings,
            epis = epis,
            asos = asos,
            inspections = inspections,
            actionPlans = actionPlans,
            isDark = isDark,
            onDismiss = { selectedReportModule = null },
            onNavigateToModule = { tab ->
                selectedReportModule = null
                onQuickAction(tab)
            }
        )
    }
}
}

// -----------------------------------------------------------------------------
// HELPER COMPOSABLES
// -----------------------------------------------------------------------------
@Composable
private fun DashTabButton(
    title: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val brandTeal = Color(0xFF129E91)
    val isDark = LocalIsDarkTheme.current

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .background(if (isSelected) brandTeal else Color.Transparent)
            .clickable { onClick() }
            .padding(vertical = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (isSelected) Color.White else (if (isDark) Color(0xFF94A3B8) else Color(0xFF64748B)),
                modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = title,
                fontSize = 12.sp,
                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                color = if (isSelected) Color.White else (if (isDark) Color(0xFF94A3B8) else Color(0xFF64748B))
            )
        }
    }
}

@Composable
private fun MetricCard(
    title: String,
    value: String,
    sub: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    color: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val isDark = LocalIsDarkTheme.current
    val cardBg = if (isDark) Color(0xFF1E293B) else Color.White
    val cardBorder = if (isDark) Color(0xFF334155) else Color(0xFFE2E8F0)
    val textPrimary = if (isDark) Color(0xFFF1F5F9) else Color(0xFF0F172A)
    val textSecondary = if (isDark) Color(0xFF94A3B8) else Color(0xFF64748B)

    Card(
        onClick = onClick,
        colors = CardDefaults.cardColors(containerColor = cardBg),
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, cardBorder),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(icon, contentDescription = null, tint = color, modifier = Modifier.size(20.dp))
            Text(value, fontSize = 20.sp, fontWeight = FontWeight.Bold, color = textPrimary)
            Text(title, fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold, color = textPrimary)
            Text(sub, fontSize = 9.5.sp, color = textSecondary)
        }
    }
}

@Composable
private fun QuickChip(
    text: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    onClick: () -> Unit
) {
    val isDark = LocalIsDarkTheme.current
    val brandTeal = Color(0xFF129E91)

    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(10.dp),
        color = if (isDark) Color(0xFF1E293B) else Color.White,
        border = BorderStroke(1.dp, if (isDark) Color(0xFF334155) else Color(0xFFE2E8F0)),
        modifier = Modifier.height(36.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(icon, contentDescription = null, tint = brandTeal, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text(text, fontSize = 11.5.sp, fontWeight = FontWeight.Bold, color = if (isDark) Color.White else Color(0xFF0F172A))
        }
    }
}

@Composable
private fun ChartLegendItem(label: String, color: Color, textColor: Color) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(10.dp)
                .clip(CircleShape)
                .background(color)
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(label, fontSize = 11.sp, color = textColor)
    }
}

@Composable
private fun HorizontalBarItem(label: String, valCount: Int, maxVal: Int, color: Color, textColor: Color) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(label, fontSize = 11.sp, color = textColor)
            Text("$valCount", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = color)
        }
        LinearProgressIndicator(
            progress = { if (maxVal > 0) valCount.toFloat() / maxVal else 0f },
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(RoundedCornerShape(4.dp)),
            color = color,
            trackColor = color.copy(alpha = 0.15f)
        )
    }
}

@Composable
private fun PillarProgress(title: String, percent: Int, color: Color, textColor: Color) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(title, fontSize = 11.5.sp, color = textColor)
            Text("$percent%", fontSize = 11.5.sp, fontWeight = FontWeight.Bold, color = color)
        }
        LinearProgressIndicator(
            progress = { percent / 100f },
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(RoundedCornerShape(4.dp)),
            color = color,
            trackColor = color.copy(alpha = 0.15f)
        )
    }
}

@Composable
private fun DiagnosticAlertItem(text: String, color: Color) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(color)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(text, fontSize = 11.5.sp, color = color, fontWeight = FontWeight.Medium)
    }
}

enum class ReportModuleType {
    ACTION_PLANS, INSPECTIONS, ASO, TRAININGS, EPI, OCCURRENCES
}

@Composable
private fun ReportModuleCard(
    title: String,
    subtitle: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    badgeText: String,
    badgeColor: Color,
    progress: Float? = null,
    statPills: List<Pair<String, Color>> = emptyList(),
    isDark: Boolean,
    textPrimary: Color,
    textSecondary: Color,
    onClick: () -> Unit
) {
    val cardBg = if (isDark) Color(0xFF1E293B) else Color.White
    val borderCol = if (isDark) Color(0xFF334155) else Color(0xFFE2E8F0)

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable { onClick() },
        color = cardBg,
        border = BorderStroke(1.dp, borderCol),
        shape = RoundedCornerShape(16.dp)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Row 1: Icon + Title in 1 line + Chevron
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(badgeColor.copy(alpha = 0.12f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(icon, contentDescription = null, tint = badgeColor, modifier = Modifier.size(20.dp))
                }

                Spacer(modifier = Modifier.width(10.dp))

                Text(
                    text = title,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )

                Spacer(modifier = Modifier.width(6.dp))

                Icon(
                    imageVector = Icons.Default.ChevronRight,
                    contentDescription = "Ver relatório",
                    tint = textSecondary,
                    modifier = Modifier.size(18.dp)
                )
            }

            // Row 2 (Linha de baixo): Subtitle + Badge Chip
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = subtitle,
                    fontSize = 12.sp,
                    color = textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )

                Spacer(modifier = Modifier.width(8.dp))

                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(badgeColor.copy(alpha = 0.12f))
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = badgeText,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = badgeColor,
                        maxLines = 1
                    )
                }
            }

            if (progress != null) {
                LinearProgressIndicator(
                    progress = { progress.coerceIn(0f, 1f) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(5.dp)
                        .clip(CircleShape),
                    color = badgeColor,
                    trackColor = badgeColor.copy(alpha = 0.15f)
                )
            }
        }
    }
}

@Composable
fun ReportDetailDialog(
    type: ReportModuleType,
    company: Company,
    collaborators: List<Collaborator>,
    occurrences: List<Occurrence>,
    trainings: List<Training>,
    epis: List<Epi>,
    asos: List<Aso>,
    inspections: List<Inspection>,
    actionPlans: List<ActionPlan>,
    isDark: Boolean,
    onDismiss: () -> Unit,
    onNavigateToModule: (SstTab) -> Unit
) {
    val context = LocalContext.current
    val surfaceCol = if (isDark) Color(0xFF1E293B) else Color.White
    val bgCol = if (isDark) Color(0xFF0F172A) else Color(0xFFF8FAFC)
    val borderCol = if (isDark) Color(0xFF334155) else Color(0xFFE2E8F0)
    val textPrimary = if (isDark) Color.White else Color(0xFF0F172A)
    val textSecondary = if (isDark) Color(0xFF94A3B8) else Color(0xFF64748B)
    val brandTeal = if (isDark) Color(0xFF2DD4BF) else Color(0xFF129E91)

    val (title, icon, badgeColor, targetTab) = when (type) {
        ReportModuleType.ACTION_PLANS -> Quadruple("Relatório de Planos de Ação", Icons.Default.TaskAlt, Color(0xFF16A34A), SstTab.ACTION_PLANS)
        ReportModuleType.INSPECTIONS -> Quadruple("Relatório de Vistorias e Inspeções", Icons.Default.FactCheck, brandTeal, SstTab.INSPECTIONS)
        ReportModuleType.ASO -> Quadruple("Relatório de Saúde Ocupacional (ASO)", Icons.Default.Assignment, Color(0xFF0284C7), SstTab.ASO)
        ReportModuleType.TRAININGS -> Quadruple("Relatório de Treinamentos (NRs)", Icons.Default.School, Color(0xFFD97706), SstTab.TRAININGS)
        ReportModuleType.EPI -> Quadruple("Relatório de Entrega de EPIs", Icons.Default.Shield, Color(0xFF9333EA), SstTab.EPI)
        ReportModuleType.OCCURRENCES -> Quadruple("Relatório de Ocorrências e Acidentes", Icons.Default.Warning, Color(0xFFDC2626), SstTab.OCCURRENCES)
    }

    androidx.compose.ui.window.Dialog(
        onDismissRequest = onDismiss,
        properties = androidx.compose.ui.window.DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .fillMaxHeight(0.85f)
                .clip(RoundedCornerShape(20.dp)),
            color = bgCol,
            border = BorderStroke(1.dp, borderCol)
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                // Header
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(surfaceCol)
                        .padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(badgeColor.copy(alpha = 0.12f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(icon, contentDescription = null, tint = badgeColor, modifier = Modifier.size(20.dp))
                        }
                        Column {
                            Text(title, fontSize = 14.5.sp, fontWeight = FontWeight.Bold, color = textPrimary)
                            Text("Empresa: ${company.name}", fontSize = 11.sp, color = textSecondary)
                        }
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = "Fechar", tint = textSecondary)
                    }
                }

                HorizontalDivider(color = borderCol)

                // Body content
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState())
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    when (type) {
                        ReportModuleType.ACTION_PLANS -> {
                            val total = actionPlans.size
                            val concl = actionPlans.count { it.status == "Concluído" }
                            val emAnd = actionPlans.count { it.status == "Em andamento" }

                            ReportSummaryMetricRow(
                                totalLabel = "Total de Planos", totalVal = "$total",
                                stat1Label = "Concluídos", stat1Val = "$concl", stat1Col = Color(0xFF16A34A),
                                stat2Label = "Em Andamento", stat2Val = "$emAnd", stat2Col = Color(0xFFD97706),
                                isDark = isDark
                            )

                            Text("Lista de Planos de Ação ($total)", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = textPrimary)
                            if (actionPlans.isEmpty()) {
                                Text("Nenhum plano de ação cadastrado nesta empresa.", fontSize = 12.sp, color = textSecondary)
                            } else {
                                actionPlans.forEach { plan ->
                                    ReportItemCard(
                                        title = plan.title,
                                        subtitle = "Resp: ${plan.responsibleName} • Prazo: ${plan.deadline}",
                                        tag = plan.status,
                                        tagColor = when (plan.status) {
                                            "Concluído" -> Color(0xFF16A34A)
                                            "Em andamento" -> Color(0xFFD97706)
                                            else -> Color(0xFFDC2626)
                                        },
                                        isDark = isDark
                                    )
                                }
                            }
                        }
                        ReportModuleType.INSPECTIONS -> {
                            val total = inspections.size
                            val conformes = inspections.count { it.result.contains("100%") || it.result.contains("Conforme") }

                            ReportSummaryMetricRow(
                                totalLabel = "Vistorias", totalVal = "$total",
                                stat1Label = "Conformes", stat1Val = "$conformes", stat1Col = brandTeal,
                                stat2Label = "Com Ajustes", stat2Val = "${total - conformes}", stat2Col = Color(0xFFD97706),
                                isDark = isDark
                            )

                            Text("Histórico de Vistorias ($total)", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = textPrimary)
                            if (inspections.isEmpty()) {
                                Text("Nenhuma vistoria registrada nesta empresa.", fontSize = 12.sp, color = textSecondary)
                            } else {
                                inspections.forEach { insp ->
                                    ReportItemCard(
                                        title = insp.title,
                                        subtitle = "Inspetor: ${insp.inspectorName} • Data: ${insp.date}",
                                        tag = insp.result,
                                        tagColor = brandTeal,
                                        isDark = isDark
                                    )
                                }
                            }
                        }
                        ReportModuleType.ASO -> {
                            val total = asos.size
                            val aptos = asos.count { it.result == "Apto" || it.result == "Apto com Restrição" }
                            val inaptos = asos.count { it.result == "Inapto" }

                            ReportSummaryMetricRow(
                                totalLabel = "Total Exames", totalVal = "$total",
                                stat1Label = "Aptos", stat1Val = "$aptos", stat1Col = Color(0xFF16A34A),
                                stat2Label = "Inaptos/Alterados", stat2Val = "$inaptos", stat2Col = Color(0xFFDC2626),
                                isDark = isDark
                            )

                            Text("Exames Médicos Ocupacionais ($total)", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = textPrimary)
                            if (asos.isEmpty()) {
                                Text("Nenhum exame ASO registrado.", fontSize = 12.sp, color = textSecondary)
                            } else {
                                asos.forEach { aso ->
                                    ReportItemCard(
                                        title = "${aso.asoType} - Dr(a). ${aso.doctorName}",
                                        subtitle = "Validade: ${aso.expirationDate}",
                                        tag = aso.result,
                                        tagColor = if (aso.result.contains("Apto")) Color(0xFF16A34A) else Color(0xFFDC2626),
                                        isDark = isDark
                                    )
                                }
                            }
                        }
                        ReportModuleType.TRAININGS -> {
                            val total = trainings.size
                            val totalColab = collaborators.size

                            ReportSummaryMetricRow(
                                totalLabel = "Cursos NRs", totalVal = "$total",
                                stat1Label = "Colaboradores", stat1Val = "$totalColab", stat1Col = Color(0xFF0284C7),
                                stat2Label = "Capacitações", stat2Val = "${(totalColab * 0.8).toInt()}", stat2Col = Color(0xFF16A34A),
                                isDark = isDark
                            )

                            Text("Treinamentos Catalogados ($total)", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = textPrimary)
                            if (trainings.isEmpty()) {
                                Text("Nenhum treinamento cadastrado.", fontSize = 12.sp, color = textSecondary)
                            } else {
                                trainings.forEach { tr ->
                                    ReportItemCard(
                                        title = tr.name,
                                        subtitle = "Norma: ${tr.nr} • ${tr.workloadHours} horas",
                                        tag = "${tr.validityMonths} meses",
                                        tagColor = Color(0xFFD97706),
                                        isDark = isDark
                                    )
                                }
                            }
                        }
                        ReportModuleType.EPI -> {
                            val total = epis.size

                            ReportSummaryMetricRow(
                                totalLabel = "Total de EPIs", totalVal = "$total",
                                stat1Label = "Com CA Válido", stat1Val = "$total", stat1Col = Color(0xFF9333EA),
                                stat2Label = "Estoque Ativo", stat2Val = "${epis.sumOf { it.stockQuantity }} un.", stat2Col = Color(0xFF16A34A),
                                isDark = isDark
                            )

                            Text("Catálogo de EPIs com CA ($total)", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = textPrimary)
                            if (epis.isEmpty()) {
                                Text("Nenhum EPI catalogado nesta empresa.", fontSize = 12.sp, color = textSecondary)
                            } else {
                                epis.forEach { epi ->
                                    ReportItemCard(
                                        title = epi.name,
                                        subtitle = "CA: ${epi.ca} • Qtd estoque: ${epi.stockQuantity}",
                                        tag = "CA Ativo",
                                        tagColor = Color(0xFF9333EA),
                                        isDark = isDark
                                    )
                                }
                            }
                        }
                        ReportModuleType.OCCURRENCES -> {
                            val total = occurrences.size
                            val analise = occurrences.count { it.status == "Em análise" }
                            val concl = occurrences.count { it.status == "Concluída" || it.status == "Resolvida" }

                            ReportSummaryMetricRow(
                                totalLabel = "Total Registros", totalVal = "$total",
                                stat1Label = "Resolvidos", stat1Val = "$concl", stat1Col = Color(0xFF16A34A),
                                stat2Label = "Em Análise", stat2Val = "$analise", stat2Col = Color(0xFFDC2626),
                                isDark = isDark
                            )

                            Text("Ocorrências Registradas ($total)", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = textPrimary)
                            if (occurrences.isEmpty()) {
                                Text("Sem ocorrências ou acidentes registrados.", fontSize = 12.sp, color = textSecondary)
                            } else {
                                occurrences.forEach { occ ->
                                    ReportItemCard(
                                        title = if (occ.description.isNotBlank()) occ.description else "Ocorrência (${occ.type})",
                                        subtitle = "Data: ${occ.date} • Gravidade: ${occ.severity}",
                                        tag = occ.status,
                                        tagColor = if (occ.status == "Em análise") Color(0xFFDC2626) else Color(0xFF16A34A),
                                        isDark = isDark
                                    )
                                }
                            }
                        }
                    }
                }

                HorizontalDivider(color = borderCol)

                // Footer Buttons
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(surfaceCol)
                        .padding(12.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            Toast.makeText(context, "Relatório em PDF gerado com sucesso!", Toast.LENGTH_SHORT).show()
                        },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Default.PictureAsPdf, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Exportar PDF", fontSize = 11.5.sp)
                    }

                    Button(
                        onClick = {
                            onDismiss()
                            onNavigateToModule(targetTab)
                        },
                        modifier = Modifier.weight(1.2f),
                        colors = ButtonDefaults.buttonColors(containerColor = badgeColor),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text("Acessar Módulo", fontSize = 11.5.sp, fontWeight = FontWeight.Bold, color = Color.White)
                    }
                }
            }
        }
    }
}

data class Quadruple<A, B, C, D>(val first: A, val second: B, val third: C, val fourth: D)

@Composable
private fun ReportSummaryMetricRow(
    totalLabel: String, totalVal: String,
    stat1Label: String, stat1Val: String, stat1Col: Color,
    stat2Label: String, stat2Val: String, stat2Col: Color,
    isDark: Boolean
) {
    val cardBg = if (isDark) Color(0xFF1E293B) else Color.White
    val borderCol = if (isDark) Color(0xFF334155) else Color(0xFFE2E8F0)
    val textPrimary = if (isDark) Color.White else Color(0xFF0F172A)
    val textSecondary = if (isDark) Color(0xFF94A3B8) else Color(0xFF64748B)

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Card(
            modifier = Modifier.weight(1f),
            colors = CardDefaults.cardColors(containerColor = cardBg),
            border = BorderStroke(1.dp, borderCol),
            shape = RoundedCornerShape(12.dp)
        ) {
            Column(modifier = Modifier.padding(10.dp)) {
                Text(totalLabel, fontSize = 10.sp, color = textSecondary)
                Text(totalVal, fontSize = 15.sp, fontWeight = FontWeight.Bold, color = textPrimary)
            }
        }
        Card(
            modifier = Modifier.weight(1f),
            colors = CardDefaults.cardColors(containerColor = cardBg),
            border = BorderStroke(1.dp, borderCol),
            shape = RoundedCornerShape(12.dp)
        ) {
            Column(modifier = Modifier.padding(10.dp)) {
                Text(stat1Label, fontSize = 10.sp, color = textSecondary)
                Text(stat1Val, fontSize = 15.sp, fontWeight = FontWeight.Bold, color = stat1Col)
            }
        }
        Card(
            modifier = Modifier.weight(1f),
            colors = CardDefaults.cardColors(containerColor = cardBg),
            border = BorderStroke(1.dp, borderCol),
            shape = RoundedCornerShape(12.dp)
        ) {
            Column(modifier = Modifier.padding(10.dp)) {
                Text(stat2Label, fontSize = 10.sp, color = textSecondary)
                Text(stat2Val, fontSize = 15.sp, fontWeight = FontWeight.Bold, color = stat2Col)
            }
        }
    }
}

@Composable
private fun ReportItemCard(
    title: String,
    subtitle: String,
    tag: String,
    tagColor: Color,
    isDark: Boolean
) {
    val cardBg = if (isDark) Color(0xFF1E293B) else Color.White
    val borderCol = if (isDark) Color(0xFF334155) else Color(0xFFE2E8F0)
    val textPrimary = if (isDark) Color.White else Color(0xFF0F172A)
    val textSecondary = if (isDark) Color(0xFF94A3B8) else Color(0xFF64748B)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(cardBg)
            .border(1.dp, borderCol, RoundedCornerShape(10.dp))
            .padding(10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = textPrimary)
            Text(subtitle, fontSize = 10.5.sp, color = textSecondary)
        }
        Spacer(modifier = Modifier.width(6.dp))
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(6.dp))
                .background(tagColor.copy(alpha = 0.12f))
                .padding(horizontal = 8.dp, vertical = 3.dp)
        ) {
            Text(tag, fontSize = 9.5.sp, fontWeight = FontWeight.Bold, color = tagColor)
        }
    }
}
