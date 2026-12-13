package com.example.ui.screens

import androidx.compose.animation.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.*
import com.example.ui.theme.LocalIsDarkTheme
import java.text.SimpleDateFormat
import java.util.*

data class TimelineEvent(
    val id: String,
    val category: String, // "Admissão", "ASO", "Treinamento", "EPI Entregue", "Ocorrência"
    val title: String,
    val subtitle: String,
    val details: String = "",
    val date: String, // "YYYY-MM-DD"
    val statusText: String = "",
    val statusColor: Color = Color(0xFF10B981),
    val icon: ImageVector,
    val nodeColor: Color
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CollaboratorTimelineScreen(
    collaborator: Collaborator,
    occurrences: List<Occurrence>,
    trainings: List<Training>,
    collaboratorTrainings: List<CollaboratorTraining>,
    asos: List<Aso>,
    epiDeliveries: List<EpiDelivery>,
    epis: List<Epi>,
    onBack: () -> Unit,
    onExportPdf: (() -> Unit)? = null
) {
    val isDark = LocalIsDarkTheme.current
    val bgCol = if (isDark) Color(0xFF0F172A) else Color(0xFFF8F9FA)
    val cardBg = if (isDark) Color(0xFF1E293B) else Color.White
    val textPrimary = if (isDark) Color.White else Color(0xFF1E293B)
    val textSecondary = if (isDark) Color(0xFF94A3B8) else Color(0xFF64748B)
    val brandPrimary = if (isDark) Color(0xFF2DD4BF) else Color(0xFF129E91)
    val borderCol = if (isDark) Color(0xFF334155) else Color(0xFFE2E8F0)

    var selectedFilter by remember { mutableStateOf("Todos") }

    // Aggregate all timeline events
    val allEvents = remember(collaborator, occurrences, collaboratorTrainings, asos, epiDeliveries, epis) {
        val list = mutableListOf<TimelineEvent>()
        val collabId = collaborator.collaboratorId

        // 1. Admission Event
        if (collaborator.admissionDate.isNotBlank()) {
            list.add(
                TimelineEvent(
                    id = "adm_${collaborator.collaboratorId}",
                    category = "Admissão",
                    title = "Admissão",
                    subtitle = "${collaborator.role} • ${collaborator.sector.ifEmpty { "Geral" }}",
                    details = "",
                    date = collaborator.admissionDate,
                    statusText = "ADMITIDO",
                    statusColor = Color(0xFF10B981),
                    icon = Icons.Default.Badge,
                    nodeColor = Color(0xFF3B82F6)
                )
            )
        }

        // 2. ASO Events
        asos.filter { it.collaboratorId == collabId }.forEach { aso ->
            val isExpired = try {
                val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
                val exp = sdf.parse(aso.expirationDate)
                exp != null && exp.before(Date())
            } catch (e: Exception) {
                false
            }

            list.add(
                TimelineEvent(
                    id = "aso_${aso.asoId}",
                    category = "ASO",
                    title = "${aso.asoType} • Validade: ${formatDateDisplay(aso.expirationDate)}",
                    subtitle = if (aso.doctorName.isNotBlank()) "Dr(a). ${aso.doctorName}" else "",
                    details = "",
                    date = aso.examDate,
                    statusText = if (isExpired) "VENCIDO" else aso.result.uppercase(),
                    statusColor = if (isExpired) Color(0xFFEF4444) else if (aso.result == "Apto") Color(0xFF10B981) else Color(0xFFF59E0B),
                    icon = Icons.Default.MedicalServices,
                    nodeColor = Color(0xFF06B6D4)
                )
            )
        }

        // 3. Training Events
        collaboratorTrainings.filter { it.collaboratorId == collabId }.forEach { ct ->
            val tName = trainings.find { it.trainingId == ct.trainingId }?.name ?: "Treinamento ID ${ct.trainingId}"
            val isExpired = try {
                val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
                val exp = sdf.parse(ct.expirationDate)
                exp != null && exp.before(Date())
            } catch (e: Exception) {
                false
            }

            list.add(
                TimelineEvent(
                    id = "ct_${ct.id}",
                    category = "Treinamento",
                    title = tName,
                    subtitle = "${ct.workloadHours}h • Instrutor: ${ct.instructor.ifEmpty { "N/A" }}",
                    details = "",
                    date = ct.completionDate,
                    statusText = if (isExpired) "VENCIDO" else "CONCLUÍDO",
                    statusColor = if (isExpired) Color(0xFFEF4444) else Color(0xFF10B981),
                    icon = Icons.Default.School,
                    nodeColor = Color(0xFF8B5CF6)
                )
            )
        }

        // 4. EPI Delivery Events
        epiDeliveries.filter { it.collaboratorId == collabId }.forEach { ep ->
            val epiName = epis.find { it.epiId == ep.epiId }?.name ?: "EPI ID ${ep.epiId}"
            list.add(
                TimelineEvent(
                    id = "epi_${ep.deliveryId}",
                    category = "EPI Entregue",
                    title = epiName,
                    subtitle = "Qtd: ${ep.quantity} un • Assinatura: ${ep.receiverSignatureType}",
                    details = "",
                    date = ep.deliveryDate,
                    statusText = ep.status.uppercase(),
                    statusColor = Color(0xFF10B981),
                    icon = Icons.Default.Engineering,
                    nodeColor = Color(0xFF10B981)
                )
            )
        }

        // 5. Occurrence Events
        occurrences.filter { it.collaboratorId == collabId }.forEach { occ ->
            list.add(
                TimelineEvent(
                    id = "occ_${occ.occurrenceId}",
                    category = "Ocorrência",
                    title = occ.type,
                    subtitle = "Local: ${occ.local} • Gravidade: ${occ.severity}",
                    details = "",
                    date = occ.date,
                    statusText = occ.severity.uppercase(),
                    statusColor = when(occ.severity) {
                        "Grave", "Fatal" -> Color(0xFFEF4444)
                        "Média" -> Color(0xFFF59E0B)
                        else -> Color(0xFF3B82F6)
                    },
                    icon = Icons.Default.Warning,
                    nodeColor = Color(0xFFEF4444)
                )
            )
        }

        // Sort from newest date to oldest date
        list.sortedByDescending { it.date }
    }

    val filteredEvents = remember(allEvents, selectedFilter) {
        if (selectedFilter == "Todos") allEvents
        else allEvents.filter { it.category == selectedFilter || (selectedFilter == "EPIs" && it.category == "EPI Entregue") || (selectedFilter == "Treinamentos" && it.category == "Treinamento") || (selectedFilter == "Ocorrências" && it.category == "Ocorrência") }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(bgCol)
    ) {
        // TOP APP BAR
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

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Linha do Tempo",
                    color = textPrimary,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = collaborator.name,
                    color = textSecondary,
                    fontSize = 12.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            if (onExportPdf != null) {
                IconButton(onClick = onExportPdf) {
                    Icon(
                        imageVector = Icons.Default.PictureAsPdf,
                        contentDescription = "Exportar PDF",
                        tint = brandPrimary,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
        }
        HorizontalDivider(color = borderCol, thickness = 1.dp)

        // FILTER ROW
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            val categories = listOf("Todos", "Admissão", "ASO", "Treinamentos", "EPIs", "Ocorrências")
            categories.forEach { cat ->
                val isSel = selectedFilter == cat
                FilterChip(
                    selected = isSel,
                    onClick = { selectedFilter = cat },
                    label = { Text(cat, fontSize = 12.sp) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = brandPrimary,
                        selectedLabelColor = Color.White
                    ),
                    shape = RoundedCornerShape(20.dp)
                )
            }
        }

        // TIMELINE EVENTS LIST
        if (filteredEvents.isEmpty()) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Default.Timeline, contentDescription = null, tint = textSecondary, modifier = Modifier.size(48.dp))
                    Text("Nenhum evento registrado nesta categoria.", fontSize = 13.sp, color = textSecondary)
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(0.dp)
            ) {
                itemsIndexed(filteredEvents) { index, event ->
                    val isLast = index == filteredEvents.size - 1

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(IntrinsicSize.Min)
                    ) {
                        // Timeline Connector Left Column
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier
                                .width(36.dp)
                                .fillMaxHeight()
                        ) {
                            // Node Icon Box
                            Box(
                                modifier = Modifier
                                    .size(32.dp)
                                    .clip(CircleShape)
                                    .background(event.nodeColor.copy(alpha = 0.15f))
                                    .border(1.5.dp, event.nodeColor, CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = event.icon,
                                    contentDescription = null,
                                    tint = event.nodeColor,
                                    modifier = Modifier.size(16.dp)
                                )
                            }

                            if (!isLast) {
                                Box(
                                    modifier = Modifier
                                        .width(2.dp)
                                        .weight(1f)
                                        .background(event.nodeColor.copy(alpha = 0.35f))
                                )
                            }
                        }

                        Spacer(modifier = Modifier.width(10.dp))

                        // Event Detail Card Right Column
                        Card(
                            modifier = Modifier
                                .weight(1f)
                                .padding(bottom = 12.dp),
                            colors = CardDefaults.cardColors(containerColor = cardBg),
                            border = BorderStroke(1.dp, borderCol),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(4.dp))
                                            .background(event.nodeColor.copy(alpha = 0.12f))
                                            .padding(horizontal = 6.dp, vertical = 2.dp)
                                    ) {
                                        Text(
                                            text = event.category.uppercase(),
                                            fontSize = 9.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = event.nodeColor
                                        )
                                    }

                                    Text(
                                        text = formatDateDisplay(event.date),
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = textSecondary
                                    )
                                }

                                Text(
                                    text = event.title,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = textPrimary
                                )

                                Text(
                                    text = event.subtitle,
                                    fontSize = 10.5.sp,
                                    color = textSecondary
                                )

                                if (event.details.isNotBlank()) {
                                    HorizontalDivider(color = borderCol.copy(alpha = 0.4f), modifier = Modifier.padding(vertical = 1.dp))
                                    Text(
                                        text = event.details,
                                        fontSize = 9.5.sp,
                                        color = textSecondary
                                    )
                                }

                                if (event.statusText.isNotBlank()) {
                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.End)
                                            .clip(RoundedCornerShape(4.dp))
                                            .background(event.statusColor.copy(alpha = 0.15f))
                                            .padding(horizontal = 6.dp, vertical = 1.dp)
                                    ) {
                                        Text(
                                            text = event.statusText,
                                            fontSize = 9.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = event.statusColor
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

private fun formatDateDisplay(dateStr: String): String {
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
