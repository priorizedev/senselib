package com.example.ui.screens

import android.widget.Toast
import androidx.compose.animation.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.Company
import com.example.data.Inspection
import com.example.util.PdfReportExporter
import java.text.SimpleDateFormat
import java.util.*

val EXTINTOR_CHECKLIST_QUESTIONS = listOf(
    "O extintor está no local previsto?",
    "Está devidamente sinalizado?",
    "O acesso ao extintor está desobstruído?",
    "O suporte está firme e em boas condições?",
    "O lacre de segurança está intacto?",
    "O pino de segurança está presente?",
    "O manômetro está na faixa verde?",
    "A mangueira está íntegra, sem rachaduras ou ressecamento?",
    "O bico difusor está em boas condições?",
    "O cilindro apresenta sinais de corrosão, amassados ou avarias?",
    "A carga do extintor está dentro da validade?",
    "A inspeção/manutenção está dentro da validade?",
    "O selo do INMETRO está legível?",
    "A etiqueta de identificação está legível?",
    "A etiqueta de inspeção está preenchida corretamente?",
    "O extintor está limpo e em bom estado de conservação?",
    "O tipo de extintor é adequado ao risco do local?",
    "O extintor está visível e sem obstruções?",
    "A altura de instalação está conforme as normas?",
    "Há sinalização de piso quando necessária?",
    "O extintor está protegido contra intempéries (quando aplicável)?",
    "O suporte ou abrigo do extintor está em boas condições?",
    "O acesso ao equipamento pode ser feito rapidamente em caso de emergência?",
    "O número de patrimônio ou identificação está legível (quando aplicável)?",
    "O extintor apresenta indícios de violação ou uso?",
    "O gatilho e a alavanca estão em perfeitas condições?",
    "O extintor está firmemente fixado ao suporte?",
    "O local de instalação corresponde ao definido no plano de emergência?",
    "Existe algum objeto armazenado em frente ao extintor?",
    "O equipamento está apto para uso imediato?"
)

val EPI_CHECKLIST_QUESTIONS = listOf(
    "O colaborador está utilizando os EPIs obrigatórios para a atividade?",
    "Os EPIs estão em bom estado de conservação?",
    "Os EPIs estão limpos e higienizados?",
    "Os EPIs apresentam danos aparentes?",
    "Os EPIs possuem Certificado de Aprovação (CA) válido?",
    "O modelo do EPI é adequado para a atividade executada?",
    "O tamanho do EPI é adequado ao colaborador?",
    "O colaborador foi treinado para utilização do EPI?",
    "O colaborador demonstra utilizar o EPI corretamente?",
    "O colaborador realiza a guarda adequada do EPI?",
    "Os EPIs estão armazenados em local apropriado?",
    "Há necessidade de substituição de algum EPI?",
    "Os óculos de segurança estão em boas condições?",
    "O capacete está sem rachaduras ou deformações?",
    "A jugular do capacete está em boas condições (quando aplicável)?",
    "O protetor auricular está em boas condições de uso?",
    "As luvas estão íntegras e adequadas para a atividade?",
    "O respirador ou máscara está em boas condições e dentro da validade (quando aplicável)?",
    "O calçado de segurança está em boas condições?",
    "O cinturão de segurança está íntegro (quando aplicável)?",
    "Os talabartes e absorvedores de energia estão em boas condições (quando aplicável)?",
    "O colaborador utiliza corretamente os EPIs durante toda a atividade?",
    "Há registro atualizado da entrega dos EPIs ao colaborador?",
    "O colaborador recebeu orientações sobre conservação e substituição dos EPIs?",
    "Os EPIs inspecionados estão aptos para uso seguro?"
)

val MAQUINAS_CHECKLIST_QUESTIONS = listOf(
    "A máquina está identificada com patrimônio ou código?",
    "O equipamento está em condições adequadas de funcionamento?",
    "Há vazamentos de óleo, graxa ou outros fluidos?",
    "Existem sinais de danos estruturais?",
    "As proteções fixas estão instaladas corretamente?",
    "As proteções móveis estão funcionando adequadamente?",
    "Os dispositivos de segurança estão operantes?",
    "O botão de parada de emergência está funcionando?",
    "Os comandos de acionamento estão identificados?",
    "Os comandos apresentam funcionamento normal?",
    "Os cabos elétricos estão íntegros?",
    "As conexões elétricas estão protegidas?",
    "Existe aterramento quando aplicável?",
    "O painel elétrico está fechado e identificado?",
    "Existem partes móveis expostas?",
    "Há risco de esmagamento, corte ou aprisionamento?",
    "O equipamento apresenta ruídos ou vibrações anormais?",
    "A iluminação da área é suficiente para operação?",
    "O local ao redor da máquina está limpo e organizado?",
    "Há obstruções que dificultem a operação segura?",
    "Existe sinalização de segurança adequada?",
    "Os operadores são treinados para utilizar o equipamento?",
    "Os EPIs necessários estão sendo utilizados?",
    "O manual de operação está disponível?",
    "A manutenção preventiva está em dia?",
    "Há registro da última manutenção?",
    "Os dispositivos de bloqueio e etiquetagem (LOTO), quando aplicáveis, estão disponíveis?",
    "Os sistemas hidráulicos ou pneumáticos apresentam funcionamento adequado?",
    "Há risco de incêndio devido ao equipamento?",
    "O equipamento está apto para operação segura?"
)

val TRABALHO_ALTURA_CHECKLIST_QUESTIONS = listOf(
    "A atividade possui Análise de Risco (AR) ou APR?",
    "A Permissão de Trabalho (PT), quando aplicável, foi emitida?",
    "Os trabalhadores possuem treinamento válido para trabalho em altura?",
    "O ASO do trabalhador está válido e apto para a atividade?",
    "As condições climáticas permitem a realização do trabalho?",
    "O local de trabalho foi inspecionado antes do início da atividade?",
    "Há risco de queda de materiais ou ferramentas?",
    "A área abaixo da atividade está isolada e sinalizada?",
    "O acesso ao local de trabalho é seguro?",
    "As escadas utilizadas estão em boas condições?",
    "As plataformas ou andaimes estão em condições adequadas?",
    "Os guarda-corpos estão instalados quando necessários?",
    "Existe sistema de proteção contra quedas adequado?",
    "O cinturão de segurança tipo paraquedista está em boas condições?",
    "O talabarte está íntegro e adequado à atividade?",
    "O absorvedor de energia está em boas condições?",
    "Os conectores e mosquetões estão íntegros e funcionando corretamente?",
    "O ponto de ancoragem está identificado e é adequado?",
    "A linha de vida está em boas condições, quando aplicável?",
    "Os EPIs obrigatórios estão sendo utilizados corretamente?",
    "As ferramentas estão presas para evitar queda?",
    "Os materiais estão armazenados de forma segura?",
    "Há comunicação entre os trabalhadores durante a atividade?",
    "Existe plano de resgate para emergência?",
    "Os trabalhadores conhecem o procedimento de resgate?",
    "Não há improvisações nos sistemas de proteção?",
    "O local está livre de riscos adicionais (energia elétrica, superfícies frágeis, etc.)?",
    "A atividade está sendo executada conforme o procedimento estabelecido?",
    "O local foi deixado em condições seguras após a conclusão da atividade?",
    "A atividade está apta para prosseguir com segurança?"
)

fun getChecklistQuestionsForType(type: String): List<String> {
    return when {
        type.contains("EPI", ignoreCase = true) -> EPI_CHECKLIST_QUESTIONS
        type.contains("Máquina", ignoreCase = true) || type.contains("Equipamento", ignoreCase = true) -> MAQUINAS_CHECKLIST_QUESTIONS
        type.contains("Altura", ignoreCase = true) -> TRABALHO_ALTURA_CHECKLIST_QUESTIONS
        else -> EXTINTOR_CHECKLIST_QUESTIONS
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InspectionsScreen(
    inspections: List<Inspection>,
    company: Company?,
    brandPrimary: Color,
    cardBg: Color,
    textPrimary: Color,
    textSecondary: Color,
    borderCol: Color,
    isDark: Boolean,
    onFormVisibilityChanged: (Boolean) -> Unit = {},
    onBack: () -> Unit,
    onAddInspection: (title: String, inspectorName: String, sector: String, date: String, type: String, status: String, result: String, findings: String, actionPlan: String) -> Unit,
    onUpdateInspection: (Inspection) -> Unit,
    onDeleteInspection: (String) -> Unit,
    onCreateActionPlan: ((title: String, action: String, origin: String) -> Unit)? = null
) {
    val context = LocalContext.current

    var showWizardScreen by remember { mutableStateOf(false) }
    var wizardInitialType by remember { mutableStateOf("Extintores") }
    var showingModelsView by remember { mutableStateOf(false) }
    var selectedModelChecklist by remember { mutableStateOf<String?>(null) } // "extintores" or null

    var searchQuery by remember { mutableStateOf("") }
    var selectedResultFilter by remember { mutableStateOf("Todos") }
    var isFilterVisible by remember { mutableStateOf(false) }
    var isMenuExpanded by remember { mutableStateOf(false) }

    var inspectionToEdit by remember { mutableStateOf<Inspection?>(null) }
    var inspectionToView by remember { mutableStateOf<Inspection?>(null) }
    var inspectionToDelete by remember { mutableStateOf<Inspection?>(null) }

    val isAnyFullScreenActive = showWizardScreen || showingModelsView || (selectedModelChecklist != null) || (inspectionToView != null)
    LaunchedEffect(isAnyFullScreenActive) {
        onFormVisibilityChanged(isAnyFullScreenActive)
    }

    val filteredInspections = remember(inspections, searchQuery, selectedResultFilter) {
        inspections.filter { item ->
            val matchesSearch = item.title.contains(searchQuery, ignoreCase = true) ||
                    item.inspectorName.contains(searchQuery, ignoreCase = true) ||
                    item.sector.contains(searchQuery, ignoreCase = true) ||
                    item.type.contains(searchQuery, ignoreCase = true)

            val matchesFilter = when (selectedResultFilter) {
                "Conforme" -> item.result.contains("100%", ignoreCase = true) || item.result.equals("Conforme", ignoreCase = true)
                "Não Conforme" -> item.result.contains("Não Conforme", ignoreCase = true)
                "Requer Ação" -> item.result.contains("Ação", ignoreCase = true) || item.result.contains("Não Conforme", ignoreCase = true)
                else -> true
            }

            matchesSearch && matchesFilter
        }
    }

    // VIEW CHECKLIST MODEL SCREEN
    if (selectedModelChecklist != null) {
        val (mTitle, mSub, mQuestions) = when (selectedModelChecklist) {
            "epis" -> Triple("Inspeção de EPIs", "Checklist de Equipamentos de Proteção Individual • 25 Itens", EPI_CHECKLIST_QUESTIONS)
            "maquinas" -> Triple("Inspeção de Máquinas e Equipamentos", "Checklist de Segurança Operacional • 30 Itens", MAQUINAS_CHECKLIST_QUESTIONS)
            "trabalho_altura" -> Triple("Inspeção de Trabalho em Altura", "Checklist de Análise de Risco e Sistemas de Queda • 30 Itens", TRABALHO_ALTURA_CHECKLIST_QUESTIONS)
            else -> Triple("Inspeção de Extintores", "Checklist de Prevenção e Combate a Incêndio • 30 Itens", EXTINTOR_CHECKLIST_QUESTIONS)
        }
        ChecklistModelDetailScreen(
            title = mTitle,
            subtitle = mSub,
            questions = mQuestions,
            brandPrimary = brandPrimary,
            cardBg = cardBg,
            textPrimary = textPrimary,
            textSecondary = textSecondary,
            borderCol = borderCol,
            isDark = isDark,
            onBack = { selectedModelChecklist = null },
            onStartInspection = {
                val mappedType = when (selectedModelChecklist) {
                    "epis" -> "EPIs"
                    "maquinas" -> "Máquinas e Equipamentos"
                    "trabalho_altura" -> "Trabalho em Altura"
                    else -> "Extintores"
                }
                wizardInitialType = mappedType
                selectedModelChecklist = null
                showingModelsView = false
                inspectionToEdit = null
                showWizardScreen = true
            }
        )
        return
    }

    // MODELS LIST SCREEN VIEW
    if (showingModelsView) {
        ChecklistModelsListScreen(
            brandPrimary = brandPrimary,
            cardBg = cardBg,
            textPrimary = textPrimary,
            textSecondary = textSecondary,
            borderCol = borderCol,
            isDark = isDark,
            onBack = { showingModelsView = false },
            onSelectModel = { modelKey ->
                selectedModelChecklist = modelKey
            }
        )
        return
    }

    // FULL SCREEN WIZARD FOR NEW/EDIT INSPECTION
    if (showWizardScreen) {
        InspectionWizardScreen(
            inspectionToEdit = inspectionToEdit,
            initialType = wizardInitialType,
            onCreateActionPlan = onCreateActionPlan,
            brandPrimary = brandPrimary,
            cardBg = cardBg,
            textPrimary = textPrimary,
            textSecondary = textSecondary,
            borderCol = borderCol,
            isDark = isDark,
            onClose = {
                showWizardScreen = false
                inspectionToEdit = null
            },
            onSave = { title, inspector, sector, date, type, status, result, findings, actionPlan ->
                if (inspectionToEdit == null) {
                    onAddInspection(title, inspector, sector, date, type, status, result, findings, actionPlan)
                    Toast.makeText(context, "Inspeção salva com sucesso!", Toast.LENGTH_SHORT).show()
                } else {
                    onUpdateInspection(
                        inspectionToEdit!!.copy(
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
                    )
                    Toast.makeText(context, "Inspeção atualizada com sucesso!", Toast.LENGTH_SHORT).show()
                }
                showWizardScreen = false
                inspectionToEdit = null
            }
        )
        return
    }

    if (inspectionToView != null && company != null) {
        InspectionDetailsScreen(
            inspection = inspectionToView!!,
            company = company,
            brandPrimary = brandPrimary,
            cardBg = cardBg,
            textPrimary = textPrimary,
            textSecondary = textSecondary,
            borderCol = borderCol,
            isDark = isDark,
            onCreateActionPlan = onCreateActionPlan,
            onBack = { inspectionToView = null },
            onEdit = {
                inspectionToEdit = inspectionToView
                inspectionToView = null
                showWizardScreen = true
            },
            onDelete = {
                inspectionToDelete = inspectionToView
                inspectionToView = null
            }
        )
        return
    }

    if (inspectionToDelete != null) {
        AlertDialog(
            onDismissRequest = { inspectionToDelete = null },
            title = { Text("Excluir Inspeção", fontWeight = FontWeight.Bold) },
            text = { Text("Deseja realmente excluir a inspeção \"${inspectionToDelete?.title}\"?") },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteInspection(inspectionToDelete!!.inspectionId)
                        inspectionToDelete = null
                        Toast.makeText(context, "Inspeção excluída.", Toast.LENGTH_SHORT).show()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFDC2626))
                ) {
                    Text("Excluir", color = Color.White)
                }
            },
            dismissButton = {
                OutlinedButton(onClick = { inspectionToDelete = null }) {
                    Text("Cancelar")
                }
            }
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
                        text = "Inspeções",
                        color = textPrimary,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.weight(1f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )

                    // Left of 3-dots: '+' Button for Nova Inspeção
                    IconButton(
                        onClick = {
                            inspectionToEdit = null
                            showWizardScreen = true
                        }
                    ) {
                        Icon(
                            imageVector = Icons.Default.Add,
                            contentDescription = "Nova Inspeção",
                            tint = brandPrimary,
                            modifier = Modifier.size(24.dp)
                        )
                    }

                    // 3 Dots Overflow Menu Button
                    Box {
                        IconButton(onClick = { isMenuExpanded = true }) {
                            Icon(
                                imageVector = Icons.Default.MoreVert,
                                contentDescription = "Opções",
                                tint = textPrimary,
                                modifier = Modifier.size(22.dp)
                            )
                        }

                        DropdownMenu(
                            expanded = isMenuExpanded,
                            onDismissRequest = { isMenuExpanded = false },
                            modifier = Modifier
                                .background(cardBg)
                                .border(1.dp, borderCol, RoundedCornerShape(12.dp))
                        ) {
                            DropdownMenuItem(
                                text = {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                            imageVector = Icons.Default.AddCircleOutline,
                                            contentDescription = null,
                                            tint = brandPrimary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(modifier = Modifier.width(10.dp))
                                        Text(
                                            text = "Nova inspeção",
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = textPrimary
                                        )
                                    }
                                },
                                onClick = {
                                    isMenuExpanded = false
                                    inspectionToEdit = null
                                    showWizardScreen = true
                                }
                            )

                            HorizontalDivider(color = borderCol.copy(alpha = 0.5f))

                            DropdownMenuItem(
                                text = {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                            imageVector = Icons.Default.FactCheck,
                                            contentDescription = null,
                                            tint = brandPrimary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(modifier = Modifier.width(10.dp))
                                        Text(
                                            text = "Modelos prontos",
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = textPrimary
                                        )
                                    }
                                },
                                onClick = {
                                    isMenuExpanded = false
                                    showingModelsView = true
                                }
                            )
                        }
                    }
                }
            }
        },
        containerColor = if (isDark) Color(0xFF0F172A) else Color(0xFFF8F9FA)
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            // Search and Filter Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("Buscar inspeções...", fontSize = 13.sp, color = textSecondary) },
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(10.dp),
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = brandPrimary) },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { searchQuery = "" }) {
                                Icon(Icons.Default.Clear, contentDescription = null, tint = textSecondary)
                            }
                        }
                    },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = brandPrimary,
                        unfocusedBorderColor = borderCol,
                        focusedContainerColor = cardBg,
                        unfocusedContainerColor = cardBg
                    )
                )

                Spacer(modifier = Modifier.width(8.dp))

                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(cardBg)
                        .clickable { isFilterVisible = !isFilterVisible }
                        .border(1.dp, if (isFilterVisible) brandPrimary else borderCol, RoundedCornerShape(10.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.FilterList,
                        contentDescription = "Filtrar",
                        tint = if (isFilterVisible) brandPrimary else textSecondary
                    )
                }
            }

            AnimatedVisibility(
                visible = isFilterVisible,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    val filters = listOf("Todos", "Conforme", "Não Conforme", "Requer Ação")
                    filters.forEach { f ->
                        val isSelected = selectedResultFilter == f
                        FilterChip(
                            selected = isSelected,
                            onClick = { selectedResultFilter = f },
                            label = { Text(f, fontSize = 11.sp) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = brandPrimary,
                                selectedLabelColor = Color.White
                            )
                        )
                    }
                }
            }

            if (filteredInspections.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Default.SearchOff, contentDescription = null, tint = textSecondary, modifier = Modifier.size(48.dp))
                        Text("Nenhuma inspeção registrada.", fontSize = 13.sp, color = textSecondary)
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(filteredInspections) { item ->
                        // Modern Reorganized Inspection Card (Without PDF, Edit, Delete buttons)
                        val conformityText = parseConformityText(item.result)
                        val isConforme = item.result.contains("100%", ignoreCase = true) || item.result.equals("Conforme", ignoreCase = true)
                        val badgeBg = if (isConforme) Color(0xFFDCFCE7) else Color(0xFFFEE2E2)
                        val badgeTextCol = if (isConforme) Color(0xFF166534) else Color(0xFF991B1B)

                        val isVencido = item.status.contains("Vencid", ignoreCase = true) || 
                                        item.status.contains("Inativ", ignoreCase = true) ||
                                        item.result.contains("Vencid", ignoreCase = true)

                        val is100Conforme = item.result.contains("100%", ignoreCase = true) || 
                                           item.result.equals("Conforme", ignoreCase = true)

                        val statusBadgeText: String
                        val statusBadgeBg: Color
                        val statusBadgeTxtCol: Color
                        val statusBadgeIcon: ImageVector

                        if (isVencido) {
                            statusBadgeText = "INATIVO"
                            statusBadgeBg = Color(0xFFFEE2E2)
                            statusBadgeTxtCol = Color(0xFF991B1B)
                            statusBadgeIcon = Icons.Default.Cancel
                        } else if (is100Conforme) {
                            statusBadgeText = "CONFORME"
                            statusBadgeBg = Color(0xFFDCFCE7)
                            statusBadgeTxtCol = Color(0xFF166534)
                            statusBadgeIcon = Icons.Default.CheckCircle
                        } else {
                            statusBadgeText = "NÃO CONFORME"
                            statusBadgeBg = Color(0xFFFEE2E2)
                            statusBadgeTxtCol = Color(0xFF991B1B)
                            statusBadgeIcon = Icons.Default.Warning
                        }

                        val idDisplay = if (item.title.contains(" - ")) {
                            item.title.substringAfterLast(" - ")
                        } else {
                            "INSP-#${String.format("%04d", item.inspectionId)}"
                        }

                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { inspectionToView = item }
                                .testTag("inspection_item_${item.inspectionId}"),
                            colors = CardDefaults.cardColors(containerColor = cardBg),
                            border = BorderStroke(1.dp, borderCol),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                // Top row: Type Badge + Conformity Status Badge (CONFORME / NÃO CONFORME / INATIVO)
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(6.dp))
                                            .background(brandPrimary.copy(alpha = 0.12f))
                                            .padding(horizontal = 8.dp, vertical = 3.dp)
                                    ) {
                                        Text(
                                            text = item.type.uppercase(),
                                            fontSize = 9.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = brandPrimary
                                        )
                                    }

                                    // Single Status Badge: CONFORME / NÃO CONFORME / INATIVO
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(6.dp))
                                            .background(statusBadgeBg)
                                            .padding(horizontal = 8.dp, vertical = 3.dp)
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Icon(
                                                imageVector = statusBadgeIcon,
                                                contentDescription = null,
                                                tint = statusBadgeTxtCol,
                                                modifier = Modifier.size(11.dp)
                                            )
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text(
                                                text = statusBadgeText,
                                                fontSize = 9.sp,
                                                fontWeight = FontWeight.ExtraBold,
                                                color = statusBadgeTxtCol
                                            )
                                        }
                                    }
                                }

                                // Title
                                Text(
                                    text = item.title,
                                    fontSize = 13.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = textPrimary,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )

                                // Metadata Row: Identification Code & Date (Removed "Identificação:" label)
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.Default.QrCode, contentDescription = null, tint = brandPrimary, modifier = Modifier.size(14.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(idDisplay, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = textPrimary)
                                    }

                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.Default.Event, contentDescription = null, tint = textSecondary, modifier = Modifier.size(14.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(formatInspectionDateDisplay(item.date), fontSize = 12.sp, color = textSecondary)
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

private fun parseConformityText(result: String): String {
    return if (result.contains("%")) {
        result
    } else if (result.equals("Conforme", ignoreCase = true)) {
        "100% CONFORME"
    } else if (result.equals("Não Conforme", ignoreCase = true)) {
        "NÃO CONFORME"
    } else {
        result.uppercase()
    }
}

private data class ModelCardInfo(
    val key: String,
    val title: String,
    val badgeText: String,
    val desc: String,
    val icon: ImageVector
)

@Composable
private fun ChecklistModelsListScreen(
    brandPrimary: Color,
    cardBg: Color,
    textPrimary: Color,
    textSecondary: Color,
    borderCol: Color,
    isDark: Boolean,
    onBack: () -> Unit,
    onSelectModel: (String) -> Unit
) {
    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .background(cardBg)
                    .padding(horizontal = 16.dp, vertical = 12.dp),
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
                    text = "Modelos de Checklists",
                    color = textPrimary,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        },
        containerColor = if (isDark) Color(0xFF0F172A) else Color(0xFFF8F9FA)
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Text(
                    text = "Selecione um modelo para visualizar os itens do checklist padrão.",
                    fontSize = 13.sp,
                    color = textSecondary
                )
            }

            val modelsList = listOf(
                ModelCardInfo("extintores", "Inspeção de Extintores", "30 ITENS", "Vistoria técnica de prevenção e combate a incêndios, manômetro, carga e sinalização.", Icons.Default.FactCheck),
                ModelCardInfo("epis", "Inspeção de EPIs", "25 ITENS", "Verificação do uso, conservação, higienização, CA e integridade dos EPIs.", Icons.Default.Shield),
                ModelCardInfo("maquinas", "Inspeção de Máquinas e Equipamentos", "30 ITENS", "Inspeção de proteções fixas e móveis, paradas de emergência, painéis e LOTO.", Icons.Default.Build),
                ModelCardInfo("trabalho_altura", "Inspeção de Trabalho em Altura", "30 ITENS", "Verificação de AR/PT, cinturões, talabartes, linhas de vida e ancoragem.", Icons.Default.Height)
            )

            items(modelsList) { m ->
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(124.dp)
                        .clickable { onSelectModel(m.key) },
                    colors = CardDefaults.cardColors(containerColor = cardBg),
                    border = BorderStroke(1.dp, if (isDark) Color(0xFF334155) else Color(0xFFE2E8F0)),
                    shape = RoundedCornerShape(16.dp),
                    elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(52.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(brandPrimary.copy(alpha = 0.12f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = m.icon,
                                contentDescription = null,
                                tint = brandPrimary,
                                modifier = Modifier.size(26.dp)
                            )
                        }

                        Spacer(modifier = Modifier.width(14.dp))

                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.Center
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = m.title,
                                    fontSize = 14.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = textPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f, fill = false)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(brandPrimary.copy(alpha = 0.15f))
                                        .padding(horizontal = 8.dp, vertical = 3.dp)
                                ) {
                                    Text(
                                        text = m.badgeText,
                                        fontSize = 9.5.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = brandPrimary
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(6.dp))

                            Text(
                                text = m.desc,
                                fontSize = 12.sp,
                                color = textSecondary,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                lineHeight = 16.sp
                            )
                        }

                        Spacer(modifier = Modifier.width(8.dp))

                        Icon(
                            imageVector = Icons.Default.ChevronRight,
                            contentDescription = null,
                            tint = brandPrimary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ChecklistModelDetailScreen(
    title: String,
    subtitle: String,
    questions: List<String>,
    brandPrimary: Color,
    cardBg: Color,
    textPrimary: Color,
    textSecondary: Color,
    borderCol: Color,
    isDark: Boolean,
    onBack: () -> Unit,
    onStartInspection: () -> Unit
) {
    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .background(cardBg)
                    .padding(horizontal = 16.dp, vertical = 12.dp),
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
                        text = "Modelo de checklist",
                        color = textPrimary,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = title,
                        color = textSecondary,
                        fontSize = 11.sp
                    )
                }
            }
        },
        bottomBar = {
            Surface(
                color = cardBg,
                tonalElevation = 8.dp,
                border = BorderStroke(1.dp, borderCol),
                modifier = Modifier.navigationBarsPadding()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp)
                ) {
                    Button(
                        onClick = onStartInspection,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = brandPrimary),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Icon(Icons.Default.PlayArrow, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Iniciar Inspeção com este Checklist", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                    }
                }
            }
        },
        containerColor = if (isDark) Color(0xFF0F172A) else Color(0xFFF8F9FA)
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            item {
                Text(
                    text = "Itens do Checklist Visual (${questions.size} itens):",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = textSecondary,
                    modifier = Modifier.padding(bottom = 6.dp)
                )
            }

            itemsIndexed(questions) { index, rawQ ->
                val q = rawQ.replace(Regex("^\\d+\\.\\s*"), "")
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = cardBg),
                    border = BorderStroke(1.dp, borderCol),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(28.dp)
                                .clip(CircleShape)
                                .background(brandPrimary.copy(alpha = 0.15f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "${index + 1}",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = brandPrimary
                            )
                        }

                        Spacer(modifier = Modifier.width(12.dp))

                        Text(
                            text = q,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium,
                            color = textPrimary,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun InspectionWizardScreen(
    inspectionToEdit: Inspection?,
    initialType: String = "Extintores",
    onCreateActionPlan: ((title: String, action: String, origin: String) -> Unit)? = null,
    brandPrimary: Color,
    cardBg: Color,
    textPrimary: Color,
    textSecondary: Color,
    borderCol: Color,
    isDark: Boolean,
    onClose: () -> Unit,
    onSave: (title: String, inspector: String, sector: String, date: String, type: String, status: String, result: String, findings: String, actionPlan: String) -> Unit
) {
    val context = LocalContext.current
    var step by remember { mutableIntStateOf(1) } // 1: General Info, 2: Checklist Items, 3: Results & Actions

    var title by remember { mutableStateOf(inspectionToEdit?.title ?: "Inspeção de Extintores") }
    var identificacao by remember { mutableStateOf("") } // Campo de Identificação
    var inspectorName by remember { mutableStateOf(inspectionToEdit?.inspectorName ?: "") }
    var sector by remember { mutableStateOf(inspectionToEdit?.sector ?: "") }
    var date by remember { mutableStateOf(inspectionToEdit?.date ?: SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date())) }
    var type by remember { mutableStateOf(inspectionToEdit?.type ?: initialType) }

    // Step 3 specific fields
    var prazoCorrecaoDate by remember { mutableStateOf(SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date(System.currentTimeMillis() + 15L * 24 * 60 * 60 * 1000))) }
    var prazoValidadeSelected by remember { mutableStateOf("1 Ano") }

    // Map of question index -> option ("Conforme", "Não Conforme", "N/A")
    val checklistAnswers = remember { mutableStateMapOf<Int, String>() }
    // Map of question index -> corrective action string
    val checklistActions = remember { mutableStateMapOf<Int, String>() }

    val currentQuestions = remember(type) { getChecklistQuestionsForType(type) }

    // Initialize default answers to "Conforme" whenever type changes
    LaunchedEffect(type) {
        checklistAnswers.clear()
        currentQuestions.indices.forEach { idx ->
            checklistAnswers[idx] = "Conforme"
        }
    }

    val totalItems = currentQuestions.size
    val conformeCount = checklistAnswers.values.count { it == "Conforme" }
    val naoConformeCount = checklistAnswers.values.count { it == "Não Conforme" }
    val naCount = checklistAnswers.values.count { it == "N/A" }
    val evaluatedCount = totalItems - naCount
    val conformityPercentage = if (evaluatedCount > 0) (conformeCount * 100) / evaluatedCount else 100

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
                            .clickable {
                                if (step > 1) step-- else onClose()
                            },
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
                            text = if (inspectionToEdit == null) "Nova Inspeção" else "Editar Inspeção",
                            color = textPrimary,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "ETAPA $step DE 3 • ${
                                when (step) {
                                    1 -> "Dados Gerais"
                                    2 -> "Checklist de Verificação"
                                    else -> "Resultado e Ações"
                                }
                            }",
                            color = brandPrimary,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    IconButton(onClick = onClose) {
                        Icon(Icons.Default.Close, contentDescription = "Fechar", tint = textSecondary)
                    }
                }

                LinearProgressIndicator(
                    progress = { step / 3.0f },
                    modifier = Modifier.fillMaxWidth(),
                    color = brandPrimary,
                    trackColor = borderCol
                )
            }
        },
        bottomBar = {
            val screenBg = if (isDark) Color(0xFF0F172A) else Color(0xFFF8F9FA)
            Surface(
                color = screenBg,
                tonalElevation = 0.dp,
                modifier = Modifier.navigationBarsPadding()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (step > 1) {
                        TextButton(
                            onClick = { step-- },
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.height(48.dp)
                        ) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null, tint = brandPrimary, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Etapa anterior", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = brandPrimary)
                        }
                    }

                    Button(
                        onClick = {
                            if (step == 1) {
                                if (title.isBlank() || inspectorName.isBlank() || sector.isBlank()) {
                                    Toast.makeText(context, "Preencha os campos obrigatórios (*)", Toast.LENGTH_SHORT).show()
                                    return@Button
                                }
                                step = 2
                            } else if (step == 2) {
                                step = 3
                            } else {
                                // Finalize and Save on Step 3
                                val finalTitle = if (identificacao.isNotBlank()) "$title - $identificacao" else title
                                val nonConformitiesList = mutableListOf<String>()
                                val actionPlansList = mutableListOf<String>()

                                EXTINTOR_CHECKLIST_QUESTIONS.indices.forEach { idx ->
                                    val ans = checklistAnswers[idx] ?: "Conforme"
                                    if (ans == "Não Conforme") {
                                        val questionText = EXTINTOR_CHECKLIST_QUESTIONS[idx]
                                        val act = checklistActions[idx].orEmpty()
                                        nonConformitiesList.add("Item ${idx + 1}: Não Conforme ($questionText)")
                                        if (act.isNotBlank()) {
                                            actionPlansList.add("Item ${idx + 1}: $act")
                                        }
                                    }
                                }

                                val resultSummary = "$conformityPercentage% Conforme"
                                val findingsSummary = if (naoConformeCount > 0) {
                                    "Taxa de Conformidade: $conformityPercentage%\n" +
                                            "Constatadas $naoConformeCount não conformidade(s):\n" +
                                            nonConformitiesList.joinToString("\n")
                                } else {
                                    "Taxa de Conformidade: 100%\nTodos os $totalItems itens do checklist estão em plena conformidade."
                                }

                                val actionPlanSummary = if (naoConformeCount > 0) {
                                    "PRAZO PARA CORREÇÃO: ${formatInspectionDateDisplay(prazoCorrecaoDate)}\n" +
                                            if (actionPlansList.isNotEmpty()) actionPlansList.joinToString("\n") else "Adequar itens não conformes."
                                } else {
                                    "PRAZO DE VALIDADE DA INSPEÇÃO: $prazoValidadeSelected\nManter rotina de inspeção periódica conforme plano de SST."
                                }

                                onSave(
                                    finalTitle,
                                    inspectorName,
                                    sector,
                                    date,
                                    type,
                                    "Concluída",
                                    resultSummary,
                                    findingsSummary,
                                    actionPlanSummary
                                )
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = brandPrimary),
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                    ) {
                        if (step < 3) {
                            Text("Próxima etapa", fontWeight = FontWeight.Bold, fontSize = 13.sp, maxLines = 1, softWrap = false)
                            Spacer(modifier = Modifier.width(4.dp))
                            Icon(Icons.Default.ArrowForward, contentDescription = null, modifier = Modifier.size(16.dp))
                        } else {
                            Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Concluir inspeção", fontWeight = FontWeight.Bold, fontSize = 12.5.sp, maxLines = 1, softWrap = false)
                        }
                    }
                }
            }
        },
        containerColor = if (isDark) Color(0xFF0F172A) else Color(0xFFF8F9FA)
    ) { innerPadding ->
        if (step == 1) {
            // STEP 1: GENERAL INFO FORM
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = cardBg),
                    border = BorderStroke(1.dp, borderCol),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Text(
                            text = "Informações Básicas da Vistoria",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = textPrimary
                        )

                        // All fields follow the exact modern design pattern
                        InspectionFormField(
                            label = "Título da Inspeção*",
                            value = title,
                            onValueChange = { title = it },
                            placeholder = "Ex: Inspeção de Extintores - Bloco A",
                            icon = Icons.Default.Assignment
                        )

                        InspectionFormField(
                            label = "Identificação (Nº Patrimônio / Código / Local)*",
                            value = identificacao,
                            onValueChange = { identificacao = it },
                            placeholder = "Ex: EXT-01 ou PAT-4029",
                            icon = Icons.Default.QrCode
                        )

                        InspectionFormField(
                            label = "Responsável / Inspetor Técnico*",
                            value = inspectorName,
                            onValueChange = { inspectorName = it },
                            placeholder = "Ex: Eng. Roberto Silva",
                            icon = Icons.Default.Person
                        )

                        InspectionFormField(
                            label = "Setor / Local Vistoriado*",
                            value = sector,
                            onValueChange = { sector = it },
                            placeholder = "Ex: Almoxarifado Central",
                            icon = Icons.Default.Place
                        )

                        DatePickerField(
                            label = "Data da Realização*",
                            value = date,
                            onValueChange = { date = it }
                        )
                    }
                }

                // Tipo de Inspeção - Modern Dropdown Selector
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = cardBg),
                    border = BorderStroke(1.dp, borderCol),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "Tipo de Inspeção*",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = textPrimary
                        )

                        val inspectionTypes = listOf(
                            "Extintores",
                            "EPIs",
                            "Máquinas e Equipamentos",
                            "Trabalho em Altura"
                        )
                        var expandedTypeDropdown by remember { mutableStateOf(false) }

                        Box(modifier = Modifier.fillMaxWidth()) {
                            OutlinedTextField(
                                value = type,
                                onValueChange = {},
                                readOnly = true,
                                singleLine = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { expandedTypeDropdown = true },
                                enabled = false,
                                textStyle = androidx.compose.ui.text.TextStyle(fontSize = 13.sp, color = textPrimary),
                                colors = OutlinedTextFieldDefaults.colors(
                                    disabledTextColor = textPrimary,
                                    disabledBorderColor = borderCol,
                                    disabledLeadingIconColor = brandPrimary,
                                    disabledTrailingIconColor = brandPrimary,
                                    disabledContainerColor = if (isDark) Color(0xFF1E293B) else Color.White
                                ),
                                leadingIcon = {
                                    Icon(Icons.Default.FactCheck, contentDescription = null, tint = brandPrimary, modifier = Modifier.size(20.dp))
                                },
                                trailingIcon = {
                                    IconButton(onClick = { expandedTypeDropdown = !expandedTypeDropdown }) {
                                        Icon(
                                            imageVector = if (expandedTypeDropdown) Icons.Default.ArrowDropUp else Icons.Default.ArrowDropDown,
                                            contentDescription = "Selecionar Tipo",
                                            tint = brandPrimary
                                        )
                                    }
                                },
                                shape = RoundedCornerShape(10.dp)
                            )

                            Box(
                                modifier = Modifier
                                    .matchParentSize()
                                    .clickable { expandedTypeDropdown = true }
                            )

                            DropdownMenu(
                                expanded = expandedTypeDropdown,
                                onDismissRequest = { expandedTypeDropdown = false },
                                modifier = Modifier
                                    .fillMaxWidth(0.85f)
                                    .background(cardBg)
                            ) {
                                inspectionTypes.forEach { tOpt ->
                                    DropdownMenuItem(
                                        text = {
                                            Text(
                                                text = tOpt,
                                                fontSize = 13.sp,
                                                fontWeight = if (type == tOpt) FontWeight.Bold else FontWeight.Normal,
                                                color = if (type == tOpt) brandPrimary else textPrimary
                                            )
                                        },
                                        leadingIcon = {
                                            Icon(
                                                imageVector = Icons.Default.FactCheck,
                                                contentDescription = null,
                                                tint = if (type == tOpt) brandPrimary else textSecondary,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        },
                                        onClick = {
                                            type = tOpt
                                            expandedTypeDropdown = false
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        } else if (step == 2) {
            // STEP 2: CHECKLIST ITEMS FORM (Without top summary container)
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                itemsIndexed(currentQuestions) { idx, qText ->
                    val selectedOption = checklistAnswers[idx] ?: "Conforme"
                    val currentAction = checklistActions[idx].orEmpty()

                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = cardBg),
                        border = BorderStroke(
                            width = 1.dp,
                            color = when (selectedOption) {
                                "Não Conforme" -> Color(0xFFEF4444)
                                "Conforme" -> Color(0xFF10B981).copy(alpha = 0.5f)
                                else -> borderCol
                            }
                        ),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = qText,
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = textPrimary
                            )

                            // Option selector row with smaller font & modern compact buttons
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                val options = listOf(
                                    Triple("Conforme", Color(0xFF10B981), Icons.Default.Check),
                                    Triple("Não Conforme", Color(0xFFEF4444), Icons.Default.Close),
                                    Triple("N/A", Color(0xFF6B7280), Icons.Default.Remove)
                                )

                                options.forEach { (optName, optColor, optIcon) ->
                                    val isOptSelected = selectedOption == optName
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(30.dp) // Sleek compact height
                                            .clip(RoundedCornerShape(6.dp))
                                            .background(
                                                if (isOptSelected) optColor else if (isDark) Color(0xFF334155) else Color(0xFFF1F5F9)
                                            )
                                            .clickable {
                                                checklistAnswers[idx] = optName
                                            },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.Center
                                        ) {
                                            Icon(
                                                imageVector = optIcon,
                                                contentDescription = null,
                                                tint = if (isOptSelected) Color.White else textSecondary,
                                                modifier = Modifier.size(12.dp)
                                            )
                                            Spacer(modifier = Modifier.width(3.dp))
                                            Text(
                                                text = optName,
                                                fontSize = 9.5.sp, // Reduced font size
                                                fontWeight = if (isOptSelected) FontWeight.Bold else FontWeight.Medium,
                                                color = if (isOptSelected) Color.White else textSecondary
                                            )
                                        }
                                    }
                                }
                            }

                            // If Non-Conformity, show action input
                            AnimatedVisibility(visible = selectedOption == "Não Conforme") {
                                Column(modifier = Modifier.padding(top = 2.dp)) {
                                    OutlinedTextField(
                                        value = currentAction,
                                        onValueChange = { checklistActions[idx] = it },
                                        placeholder = { Text("Digitar ação corretiva necessária...", fontSize = 11.sp) },
                                        modifier = Modifier.fillMaxWidth(),
                                        singleLine = true,
                                        shape = RoundedCornerShape(6.dp),
                                        colors = OutlinedTextFieldDefaults.colors(
                                            focusedBorderColor = Color(0xFFEF4444),
                                            unfocusedBorderColor = Color(0xFFFCA5A5)
                                        )
                                    )
                                }
                            }
                        }
                    }
                }
            }
        } else {
            // STEP 3: RESULTADO E AÇÕES (MODERN ELEGANT REDESIGN)
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // High-Impact Score Card
                val isSuccess = naoConformeCount == 0
                val primaryColor = if (isSuccess) Color(0xFF10B981) else Color(0xFFEF4444)
                val cardBgColor = if (isSuccess) (if (isDark) Color(0xFF064E3B) else Color(0xFFECFDF5)) else (if (isDark) Color(0xFF7F1D1D) else Color(0xFFFEF2F2))

                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = cardBgColor),
                    border = BorderStroke(1.5.dp, primaryColor.copy(alpha = 0.6f)),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(primaryColor.copy(alpha = 0.15f))
                                .padding(horizontal = 10.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = "TAXA DE CONFORMIDADE DA INSPEÇÃO",
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = primaryColor
                            )
                        }

                        Text(
                            text = "$conformityPercentage%",
                            fontSize = 44.sp,
                            fontWeight = FontWeight.Black,
                            color = primaryColor
                        )

                        // Styled Linear Progress Indicator
                        LinearProgressIndicator(
                            progress = { conformityPercentage / 100f },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(8.dp)
                                .clip(RoundedCornerShape(4.dp)),
                            color = primaryColor,
                            trackColor = primaryColor.copy(alpha = 0.2f)
                        )

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = if (isSuccess) Icons.Default.CheckCircle else Icons.Default.Warning,
                                contentDescription = null,
                                tint = primaryColor,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = if (isSuccess) "100% CONFORME • PRONTO PARA USO" else "REQUER ADEQUAÇÃO ($naoConformeCount ITEM/NS)",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Normal,
                                color = primaryColor
                            )
                        }
                    }
                }

                // Metric Micro-Cards Grid
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Resumo dos Resultados",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = textPrimary
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        // Total Evaluated
                        Card(
                            modifier = Modifier.weight(1f),
                            colors = CardDefaults.cardColors(containerColor = cardBg),
                            border = BorderStroke(1.dp, borderCol),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text("Avaliados", fontSize = 11.sp, color = textSecondary)
                                Text("$totalItems Itens", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = textPrimary)
                            }
                        }

                        // Conformes
                        Card(
                            modifier = Modifier.weight(1f),
                            colors = CardDefaults.cardColors(containerColor = cardBg),
                            border = BorderStroke(1.dp, Color(0xFF10B981).copy(alpha = 0.4f)),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text("Conformes", fontSize = 11.sp, color = Color(0xFF10B981))
                                Text("$conformeCount", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = Color(0xFF10B981))
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        // Não Conformes
                        Card(
                            modifier = Modifier.weight(1f),
                            colors = CardDefaults.cardColors(containerColor = cardBg),
                            border = BorderStroke(1.dp, Color(0xFFEF4444).copy(alpha = 0.4f)),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text("Não Conformes", fontSize = 11.sp, color = Color(0xFFEF4444))
                                Text("$naoConformeCount", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = Color(0xFFEF4444))
                            }
                        }

                        // N/A
                        Card(
                            modifier = Modifier.weight(1f),
                            colors = CardDefaults.cardColors(containerColor = cardBg),
                            border = BorderStroke(1.dp, borderCol),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text("Não Aplicável", fontSize = 11.sp, color = textSecondary)
                                Text("$naCount", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = textSecondary)
                            }
                        }
                    }
                }

                // Non-conformities & Actions List Section
                if (naoConformeCount > 0) {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = cardBg),
                        border = BorderStroke(1.dp, borderCol),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = "Não Conformidades e Ações Requeridas ($naoConformeCount)",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFFDC2626)
                            )

                            currentQuestions.indices.forEach { idx ->
                                val ans = checklistAnswers[idx] ?: "Conforme"
                                if (ans == "Não Conforme") {
                                    val qText = currentQuestions.getOrElse(idx) { "Item ${idx + 1}" }
                                    val actText = checklistActions[idx].orEmpty()

                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(if (isDark) Color(0xFF1E293B) else Color(0xFFFFF1F1))
                                            .padding(12.dp),
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Text(
                                            text = "Item ${idx + 1}: $qText",
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = textPrimary
                                        )
                                        Text(
                                            text = if (actText.isNotBlank()) "Ação: $actText" else "Ação: Nenhuma ação detalhada.",
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = Color(0xFFDC2626)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Deadline Input Date Field
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = cardBg),
                        border = BorderStroke(1.dp, borderCol),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Text(
                                text = "Prazo para Correção das Não Conformidades*",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = textPrimary
                            )

                            DatePickerField(
                                label = "Data Limite para Adequação",
                                value = prazoCorrecaoDate,
                                onValueChange = { prazoCorrecaoDate = it }
                            )
                        }
                    }
                } else {
                    // 100% Conformity: Validity Selector Dropdown
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = cardBg),
                        border = BorderStroke(1.dp, borderCol),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = "Prazo de Validade da Inspeção*",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = textPrimary
                            )
                            Text(
                                text = "Selecione o período de validade desta vistoria técnica:",
                                fontSize = 11.sp,
                                color = textSecondary
                            )

                            val validityOptions = listOf("1 Mês", "3 Meses", "6 Meses", "1 Ano", "2 Anos")
                            var expandedValidityDropdown by remember { mutableStateOf(false) }

                            Box(modifier = Modifier.fillMaxWidth()) {
                                OutlinedTextField(
                                    value = prazoValidadeSelected,
                                    onValueChange = {},
                                    readOnly = true,
                                    singleLine = true,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { expandedValidityDropdown = true },
                                    enabled = false,
                                    textStyle = androidx.compose.ui.text.TextStyle(fontSize = 13.sp, color = textPrimary),
                                    colors = OutlinedTextFieldDefaults.colors(
                                        disabledTextColor = textPrimary,
                                        disabledBorderColor = borderCol,
                                        disabledLeadingIconColor = brandPrimary,
                                        disabledTrailingIconColor = brandPrimary,
                                        disabledContainerColor = if (isDark) Color(0xFF1E293B) else Color.White
                                    ),
                                    leadingIcon = {
                                        Icon(Icons.Default.Event, contentDescription = null, tint = brandPrimary, modifier = Modifier.size(20.dp))
                                    },
                                    trailingIcon = {
                                        IconButton(onClick = { expandedValidityDropdown = !expandedValidityDropdown }) {
                                            Icon(
                                                imageVector = if (expandedValidityDropdown) Icons.Default.ArrowDropUp else Icons.Default.ArrowDropDown,
                                                contentDescription = "Selecionar Validade",
                                                tint = brandPrimary
                                            )
                                        }
                                    },
                                    shape = RoundedCornerShape(10.dp)
                                )

                                Box(
                                    modifier = Modifier
                                        .matchParentSize()
                                        .clickable { expandedValidityDropdown = true }
                                )

                                DropdownMenu(
                                    expanded = expandedValidityDropdown,
                                    onDismissRequest = { expandedValidityDropdown = false },
                                    modifier = Modifier
                                        .fillMaxWidth(0.85f)
                                        .background(cardBg)
                                ) {
                                    validityOptions.forEach { vOpt ->
                                        DropdownMenuItem(
                                            text = {
                                                Text(
                                                    text = vOpt,
                                                    fontSize = 13.sp,
                                                    fontWeight = if (prazoValidadeSelected == vOpt) FontWeight.Bold else FontWeight.Normal,
                                                    color = if (prazoValidadeSelected == vOpt) brandPrimary else textPrimary
                                                )
                                            },
                                            leadingIcon = {
                                                Icon(
                                                    imageVector = Icons.Default.Event,
                                                    contentDescription = null,
                                                    tint = if (prazoValidadeSelected == vOpt) brandPrimary else textSecondary,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            },
                                            onClick = {
                                                prazoValidadeSelected = vOpt
                                                expandedValidityDropdown = false
                                            }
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

@Composable
fun InspectionFormField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String = "",
    icon: ImageVector? = null,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier.fillMaxWidth()) {
        Text(
            text = label,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.padding(bottom = 4.dp)
        )
        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            textStyle = androidx.compose.ui.text.TextStyle(fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurface),
            placeholder = if (placeholder.isNotEmpty()) { { Text(placeholder, fontSize = 12.sp) } } else null,
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
            leadingIcon = if (icon != null) {
                { Icon(icon, contentDescription = null, modifier = Modifier.size(18.dp), tint = MaterialTheme.colorScheme.primary) }
            } else null,
            shape = RoundedCornerShape(10.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = MaterialTheme.colorScheme.primary,
                unfocusedBorderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)
            )
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DatePickerField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit
) {
    var showDialog by remember { mutableStateOf(false) }

    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = label,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.padding(bottom = 4.dp)
        )
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f), RoundedCornerShape(10.dp))
                .clickable { showDialog = true }
                .padding(horizontal = 12.dp, vertical = 14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.CalendarToday,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = formatInspectionDateDisplay(value),
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                Icon(
                    imageVector = Icons.Default.ArrowDropDown,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }

    if (showDialog) {
        val datePickerState = rememberDatePickerState()
        DatePickerDialog(
            onDismissRequest = { showDialog = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        datePickerState.selectedDateMillis?.let { millis ->
                            val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
                            onValueChange(sdf.format(Date(millis)))
                        }
                        showDialog = false
                    }
                ) {
                    Text("OK")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDialog = false }) {
                    Text("Cancelar")
                }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun InspectionDetailsScreen(
    inspection: Inspection,
    company: Company,
    brandPrimary: Color,
    cardBg: Color,
    textPrimary: Color,
    textSecondary: Color,
    borderCol: Color,
    isDark: Boolean,
    onCreateActionPlan: ((title: String, action: String, origin: String) -> Unit)? = null,
    onBack: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val context = LocalContext.current
    var showChecklistItems by remember { mutableStateOf(true) }
    var showMenu by remember { mutableStateOf(false) }

    val currentQuestions = remember(inspection.type) {
        getChecklistQuestionsForType(inspection.type)
    }

    val conformityText = parseConformityText(inspection.result)
    val is100Conforme = inspection.result.contains("100%", ignoreCase = true) || inspection.result.equals("Conforme", ignoreCase = true)
    val isVencido = inspection.status.contains("Vencid", ignoreCase = true) || 
                    inspection.status.contains("Inativ", ignoreCase = true) ||
                    inspection.result.contains("Vencid", ignoreCase = true)

    val statusBadgeText: String
    val statusBadgeBg: Color
    val statusBadgeTxtCol: Color
    val statusBadgeIcon: ImageVector

    if (isVencido) {
        statusBadgeText = "INATIVO"
        statusBadgeBg = Color(0xFFFEE2E2)
        statusBadgeTxtCol = Color(0xFF991B1B)
        statusBadgeIcon = Icons.Default.Cancel
    } else if (is100Conforme) {
        statusBadgeText = "CONFORME"
        statusBadgeBg = Color(0xFFDCFCE7)
        statusBadgeTxtCol = Color(0xFF166534)
        statusBadgeIcon = Icons.Default.CheckCircle
    } else {
        statusBadgeText = "NÃO CONFORME"
        statusBadgeBg = Color(0xFFFEE2E2)
        statusBadgeTxtCol = Color(0xFF991B1B)
        statusBadgeIcon = Icons.Default.Warning
    }

    val conformityValColor = if (is100Conforme) Color(0xFF166534) else Color(0xFFDC2626)

    val idDisplay = if (inspection.title.contains(" - ")) {
        inspection.title.substringAfterLast(" - ")
    } else {
        "INSP-#${String.format("%04d", inspection.inspectionId)}"
    }

    val displayStatus = if (isVencido) "${inspection.status} (Inativo)" else inspection.status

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
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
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
                            text = "Detalhes da Inspeção",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = textPrimary
                        )
                    }

                    Box {
                        IconButton(onClick = { showMenu = true }) {
                            Icon(
                                imageVector = Icons.Default.MoreVert,
                                contentDescription = "Opções",
                                tint = brandPrimary
                            )
                        }

                        DropdownMenu(
                            expanded = showMenu,
                            onDismissRequest = { showMenu = false },
                            modifier = Modifier.background(cardBg)
                        ) {
                            DropdownMenuItem(
                                text = { Text("Gerar PDF", fontSize = 13.sp, color = textPrimary) },
                                leadingIcon = {
                                    Icon(Icons.Default.PictureAsPdf, contentDescription = null, tint = brandPrimary, modifier = Modifier.size(18.dp))
                                },
                                onClick = {
                                    showMenu = false
                                    PdfReportExporter.exportInspectionReport(context, company, inspection)
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("Editar", fontSize = 13.sp, color = textPrimary) },
                                leadingIcon = {
                                    Icon(Icons.Default.Edit, contentDescription = null, tint = brandPrimary, modifier = Modifier.size(18.dp))
                                },
                                onClick = {
                                    showMenu = false
                                    onEdit()
                                }
                            )
                            HorizontalDivider(color = borderCol, thickness = 1.dp)
                            DropdownMenuItem(
                                text = { Text("Excluir", fontSize = 13.sp, color = Color(0xFFDC2626), fontWeight = FontWeight.Bold) },
                                leadingIcon = {
                                    Icon(Icons.Default.Delete, contentDescription = null, tint = Color(0xFFDC2626), modifier = Modifier.size(18.dp))
                                },
                                onClick = {
                                    showMenu = false
                                    onDelete()
                                }
                            )
                        }
                    }
                }
                HorizontalDivider(color = borderCol, thickness = 1.dp)
            }
        },
        containerColor = if (isDark) Color(0xFF0F172A) else Color(0xFFF8F9FA)
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Header Hero Card
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = cardBg),
                border = BorderStroke(1.dp, borderCol),
                shape = RoundedCornerShape(14.dp)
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
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(brandPrimary.copy(alpha = 0.15f))
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = inspection.type.uppercase(),
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold,
                                color = brandPrimary
                            )
                        }

                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(statusBadgeBg)
                                .padding(horizontal = 10.dp, vertical = 4.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = statusBadgeIcon,
                                    contentDescription = null,
                                    tint = statusBadgeTxtCol,
                                    modifier = Modifier.size(12.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = statusBadgeText,
                                    fontSize = 9.5.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = statusBadgeTxtCol
                                )
                            }
                        }
                    }

                    Text(
                        text = inspection.title,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = textPrimary
                    )
                }
            }

            // Card: Informações Gerais da Vistoria
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = cardBg),
                border = BorderStroke(1.dp, borderCol),
                shape = RoundedCornerShape(14.dp)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "Informações Gerais da Vistoria",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = textPrimary
                    )

                    InspectionDetailRow(
                        icon = Icons.Default.QrCode,
                        label = "Identificação (Nº / Código)",
                        value = idDisplay,
                        textPrimary = textPrimary,
                        textSecondary = textSecondary,
                        brandPrimary = brandPrimary
                    )

                    InspectionDetailRow(
                        icon = Icons.Default.FactCheck,
                        label = "Porcentagem de Conformidade",
                        value = conformityText,
                        valueColor = conformityValColor,
                        textPrimary = textPrimary,
                        textSecondary = textSecondary,
                        brandPrimary = brandPrimary
                    )

                    InspectionDetailRow(
                        icon = Icons.Default.Person,
                        label = "Responsável / Inspetor",
                        value = inspection.inspectorName,
                        textPrimary = textPrimary,
                        textSecondary = textSecondary,
                        brandPrimary = brandPrimary
                    )

                    InspectionDetailRow(
                        icon = Icons.Default.Place,
                        label = "Setor / Local Vistoriado",
                        value = inspection.sector,
                        textPrimary = textPrimary,
                        textSecondary = textSecondary,
                        brandPrimary = brandPrimary
                    )

                    InspectionDetailRow(
                        icon = Icons.Default.Event,
                        label = "Data da Realização",
                        value = formatInspectionDateDisplay(inspection.date),
                        textPrimary = textPrimary,
                        textSecondary = textSecondary,
                        brandPrimary = brandPrimary
                    )

                    InspectionDetailRow(
                        icon = Icons.Default.Assignment,
                        label = "Status do Registro",
                        value = displayStatus,
                        textPrimary = textPrimary,
                        textSecondary = textSecondary,
                        brandPrimary = brandPrimary
                    )
                }
            }

            // Card: Diagnóstico e Constatações
            if (inspection.findings.isNotBlank()) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = cardBg),
                    border = BorderStroke(1.dp, borderCol),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "Diagnóstico e Constatações",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = textPrimary
                        )
                        Text(
                            text = inspection.findings,
                            fontSize = 13.sp,
                            color = textSecondary,
                            lineHeight = 18.sp
                        )
                    }
                }
            }

            // Card: Plano de Ação e Prazos
            if (inspection.actionPlan.isNotBlank()) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = cardBg),
                    border = BorderStroke(1.dp, borderCol),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "Plano de Ação e Prazos",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = textPrimary
                        )
                        Text(
                            text = inspection.actionPlan,
                            fontSize = 13.sp,
                            color = textSecondary,
                            lineHeight = 18.sp
                        )
                    }
                }
            }

            // Standalone Header Card for Checklist Items
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { showChecklistItems = !showChecklistItems },
                colors = CardDefaults.cardColors(containerColor = cardBg),
                border = BorderStroke(1.dp, borderCol),
                shape = RoundedCornerShape(14.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.FactCheck,
                            contentDescription = null,
                            tint = brandPrimary,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Lista do Checklist (${currentQuestions.size} Itens)",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = textPrimary
                        )
                    }

                    Icon(
                        imageVector = if (showChecklistItems) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                        contentDescription = "Alternar Visualização",
                        tint = textSecondary
                    )
                }
            }

            // Expanded Full-Width Cards for Checklist Items (No surrounding white card container)
            if (showChecklistItems) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    currentQuestions.forEachIndexed { index, rawQuestion ->
                        val question = rawQuestion.replace(Regex("^\\d+\\.\\s*"), "")
                        val isNonConforming = inspection.findings.contains("Item ${index + 1}: Não Conforme", ignoreCase = true)
                        val badgeColor = if (isNonConforming) Color(0xFFEF4444) else Color(0xFF10B981)
                        val badgeBgColor = if (isNonConforming) Color(0xFFFEF2F2) else Color(0xFFECFDF5)
                        val badgeLabel = if (isNonConforming) "Não Conforme" else "Conforme"

                        val itemActionMatch = Regex("Item ${index + 1}:\\s*(.*)", RegexOption.IGNORE_CASE).find(inspection.actionPlan)
                        val itemActionText = itemActionMatch?.groupValues?.getOrNull(1)?.trim().orEmpty()

                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(containerColor = cardBg),
                            border = BorderStroke(1.dp, borderCol),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(
                                        modifier = Modifier.weight(1f),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "${index + 1}.",
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = brandPrimary
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = question,
                                            fontSize = 12.sp,
                                            color = textPrimary
                                        )
                                    }

                                    Spacer(modifier = Modifier.width(8.dp))

                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(6.dp))
                                            .background(badgeBgColor)
                                            .padding(horizontal = 8.dp, vertical = 3.dp)
                                    ) {
                                        Text(
                                            text = badgeLabel,
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = badgeColor
                                        )
                                    }
                                }

                                if (isNonConforming) {
                                    if (itemActionText.isNotBlank()) {
                                        Text(
                                            text = "Ação registrada: $itemActionText",
                                            fontSize = 11.5.sp,
                                            color = textSecondary,
                                            fontWeight = FontWeight.Medium
                                        )
                                    }

                                    Button(
                                        onClick = {
                                            val planTitle = if (itemActionText.isNotBlank()) itemActionText else "Adequação: $question"
                                            val planDescription = "$planTitle - origem inspeção"
                                            onCreateActionPlan?.invoke(planTitle, planDescription, "Inspeção")
                                        },
                                        colors = ButtonDefaults.buttonColors(containerColor = brandPrimary),
                                        shape = RoundedCornerShape(8.dp),
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                        modifier = Modifier.padding(top = 2.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.AddTask,
                                            contentDescription = null,
                                            tint = Color.White,
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("Criar Plano de Ação", fontSize = 11.sp, color = Color.White, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(80.dp))
            Spacer(modifier = Modifier.navigationBarsPadding())
        }
    }
}

@Composable
fun InspectionDetailRow(
    icon: ImageVector,
    label: String,
    value: String,
    valueColor: Color? = null,
    textPrimary: Color,
    textSecondary: Color,
    brandPrimary: Color
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(32.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(brandPrimary.copy(alpha = 0.12f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = brandPrimary,
                modifier = Modifier.size(16.dp)
            )
        }
        Spacer(modifier = Modifier.width(12.dp))
        Column {
            Text(
                text = label,
                fontSize = 11.sp,
                color = textSecondary
            )
            Text(
                text = value,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                color = valueColor ?: textPrimary
            )
        }
    }
}

private fun formatInspectionDateDisplay(dateStr: String): String {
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
