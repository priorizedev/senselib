package com.example.ui.screens

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.Instructor

val DEFAULT_QUALIFICATIONS = listOf(
    "Engenheiro de Segurança do Trabalho",
    "Técnico de Segurança do Trabalho",
    "Médico do Trabalho",
    "Enfermeiro do Trabalho",
    "Fisioterapeuta do Trabalho",
    "Ergonomista",
    "Instrutor Técnico Normativo (NRs)",
    "Consultor / Especialista SST",
    "Outro / Específico"
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InstructorsScreen(
    instructors: List<Instructor>,
    onAddInstructor: (
        name: String,
        document: String,
        registration: String,
        qualification: String,
        phone: String,
        email: String,
        signatureUrl: String,
        isActive: Boolean
    ) -> Unit,
    onUpdateInstructor: (Instructor) -> Unit,
    onDeleteInstructor: (String) -> Unit,
    onBackClick: () -> Unit
) {
    val context = LocalContext.current
    val isDark = com.example.ui.theme.LocalIsDarkTheme.current
    val bgCol = if (isDark) Color(0xFF0F172A) else Color(0xFFF8FAFC)
    val cardBgCol = if (isDark) Color(0xFF1E293B) else Color.White
    val borderCol = if (isDark) Color(0xFF334155) else Color(0xFFE2E8F0)
    val textPrimary = if (isDark) Color.White else Color(0xFF0F172A)
    val textSecondary = if (isDark) Color(0xFF94A3B8) else Color(0xFF64748B)
    val primaryColor = if (isDark) Color(0xFF2DD4BF) else Color(0xFF129E91)

    // Blue badge styling
    val badgeBg = if (isDark) Color(0xFF1E3A8A) else Color(0xFFEFF6FF)
    val badgeText = if (isDark) Color(0xFF93C5FD) else Color(0xFF1D4ED8)

    var showFormPage by remember { mutableStateOf(false) }
    var instructorToEdit by remember { mutableStateOf<Instructor?>(null) }
    var instructorToDelete by remember { mutableStateOf<Instructor?>(null) }
    var instructorToDetail by remember { mutableStateOf<Instructor?>(null) }

    var searchQuery by remember { mutableStateOf("") }
    var statusFilter by remember { mutableStateOf("Todos") }

    val filteredList = remember(instructors, searchQuery, statusFilter) {
        instructors.filter { inst ->
            val matchesQuery = searchQuery.isBlank() ||
                inst.name.contains(searchQuery, ignoreCase = true) ||
                inst.qualification.contains(searchQuery, ignoreCase = true) ||
                inst.registration.contains(searchQuery, ignoreCase = true) ||
                inst.document.contains(searchQuery, ignoreCase = true)

            val matchesStatus = when (statusFilter) {
                "Ativos" -> inst.isActive
                "Inativos" -> !inst.isActive
                else -> true
            }
            matchesQuery && matchesStatus
        }
    }

    if (instructorToDetail != null) {
        InstructorDetailScreen(
            instructor = instructorToDetail!!,
            onBackClick = { instructorToDetail = null },
            onEditClick = { inst ->
                instructorToDetail = null
                instructorToEdit = inst
            },
            onDeleteClick = { inst ->
                instructorToDetail = null
                instructorToDelete = inst
            }
        )
        return
    }

    if (showFormPage || instructorToEdit != null) {
        InstructorFormPage(
            instructor = instructorToEdit,
            onDismiss = {
                showFormPage = false
                instructorToEdit = null
            },
            onSave = { name, document, registration, qualification, phone, email, signatureUrl, isActive ->
                if (instructorToEdit != null) {
                    val updated = instructorToEdit!!.copy(
                        name = name,
                        document = document,
                        registration = registration,
                        qualification = qualification,
                        phone = phone,
                        email = email,
                        signatureUrl = signatureUrl,
                        isActive = isActive
                    )
                    onUpdateInstructor(updated)
                    Toast.makeText(context, "Responsável atualizado com sucesso!", Toast.LENGTH_SHORT).show()
                } else {
                    onAddInstructor(name, document, registration, qualification, phone, email, signatureUrl, isActive)
                    Toast.makeText(context, "Responsável cadastrado com sucesso!", Toast.LENGTH_SHORT).show()
                }
                showFormPage = false
                instructorToEdit = null
            }
        )
        return
    }

    val surfaceVariantCol = if (isDark) Color(0xFF334155) else Color(0xFFF1F5F9)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(bgCol)
    ) {
        // Modern top bar styled perfectly to match collaborators list
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .background(cardBgCol)
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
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
                    tint = primaryColor,
                    modifier = Modifier.size(20.dp)
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            Text(
                text = "Responsáveis Técnicos",
                color = textPrimary,
                fontSize = 16.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.weight(1f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            IconButton(
                onClick = { showFormPage = true },
                modifier = Modifier.size(32.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.PersonAdd,
                    contentDescription = "Adicionar Responsável",
                    tint = primaryColor,
                    modifier = Modifier.size(20.dp)
                )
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
            // Metrics Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                val totalCount = instructors.size
                val activeCount = instructors.count { it.isActive }
                val registeredCount = instructors.count { it.registration.isNotBlank() }

                Card(
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = cardBgCol),
                    border = BorderStroke(1.dp, borderCol)
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text("Total", fontSize = 11.sp, color = textSecondary)
                        Text("$totalCount", fontSize = 22.sp, fontWeight = FontWeight.Bold, color = textPrimary)
                    }
                }
                Card(
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = cardBgCol),
                    border = BorderStroke(1.dp, borderCol)
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text("Ativos", fontSize = 11.sp, color = textSecondary)
                        Text("$activeCount", fontSize = 22.sp, fontWeight = FontWeight.Bold, color = if (isDark) Color(0xFF34D399) else Color(0xFF059669))
                    }
                }
                Card(
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = cardBgCol),
                    border = BorderStroke(1.dp, borderCol)
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text("Com registro", fontSize = 11.sp, color = textSecondary)
                        Text("$registeredCount", fontSize = 22.sp, fontWeight = FontWeight.Bold, color = primaryColor)
                    }
                }
            }

            // Search Bar
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                modifier = Modifier.fillMaxWidth(),
                placeholder = { Text("Buscar responsável técnico", fontSize = 13.sp) },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = textSecondary) },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { searchQuery = "" }) {
                            Icon(Icons.Default.Close, contentDescription = "Limpar", tint = textSecondary)
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    unfocusedContainerColor = cardBgCol,
                    focusedContainerColor = cardBgCol,
                    unfocusedBorderColor = borderCol,
                    focusedBorderColor = primaryColor
                )
            )

            // Status Filter Chips
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                listOf("Todos", "Ativos", "Inativos").forEach { status ->
                    val isSelected = statusFilter == status
                    FilterChip(
                        selected = isSelected,
                        onClick = { statusFilter = status },
                        label = { Text(status, fontSize = 12.sp, fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = primaryColor,
                            selectedLabelColor = Color.White,
                            containerColor = cardBgCol,
                            labelColor = textSecondary
                        ),
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = isSelected,
                            borderColor = if (isSelected) primaryColor else borderCol
                        )
                    )
                }
            }

            // Instructors List
            if (filteredList.isEmpty()) {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 24.dp),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = cardBgCol),
                    border = BorderStroke(1.dp, borderCol)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(32.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .size(64.dp)
                                .clip(CircleShape)
                                .background(primaryColor.copy(alpha = 0.12f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Badge,
                                contentDescription = null,
                                tint = primaryColor,
                                modifier = Modifier.size(32.dp)
                            )
                        }
                        Spacer(modifier = Modifier.height(16.dp))
                        Text(
                            text = if (instructors.isEmpty()) "Nenhum responsável técnico cadastrado" else "Nenhum resultado para a busca",
                            fontWeight = FontWeight.Bold,
                            fontSize = 16.sp,
                            color = textPrimary,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Cadastre profissionais habilitados para ministrar treinamentos, assinar laudos e prescrever ações de SST.",
                            fontSize = 13.sp,
                            color = textSecondary,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp)
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        Button(
                            onClick = { showFormPage = true },
                            colors = ButtonDefaults.buttonColors(containerColor = primaryColor),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Cadastrar Responsável", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    filteredList.forEach { inst ->
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { instructorToDetail = inst },
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = cardBgCol),
                            border = BorderStroke(1.dp, borderCol)
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                // Card Top Bar (No circle avatar)
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.Top
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = inst.name,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 14.sp,
                                            color = textPrimary
                                        )
                                        if (inst.qualification.isNotBlank()) {
                                            Surface(
                                                shape = RoundedCornerShape(6.dp),
                                                color = badgeBg,
                                                modifier = Modifier.padding(top = 4.dp)
                                            ) {
                                                Text(
                                                    text = inst.qualification,
                                                    fontSize = 11.sp,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = badgeText,
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                                )
                                            }
                                        }
                                    }

                                    Spacer(modifier = Modifier.width(8.dp))

                                    // Status Badge in ALL CAPS
                                    Surface(
                                        shape = RoundedCornerShape(20.dp),
                                        color = if (inst.isActive) (if (isDark) Color(0xFF065F46) else Color(0xFFD1FAE5)) else (if (isDark) Color(0xFF334155) else Color(0xFFF1F5F9))
                                    ) {
                                        Text(
                                            text = if (inst.isActive) "ATIVO" else "INATIVO",
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = if (inst.isActive) (if (isDark) Color(0xFF6EE7B7) else Color(0xFF047857)) else textSecondary
                                        )
                                    }
                                }

                                // Information details (No Dividers, No Buttons, No Toggle)
                                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    if (inst.registration.isNotBlank()) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Icon(Icons.Default.Verified, contentDescription = null, tint = primaryColor, modifier = Modifier.size(16.dp))
                                            Text("Registro: ", fontSize = 12.sp, color = textSecondary)
                                            Text(inst.registration, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = textPrimary)
                                        }
                                    }
                                    if (inst.document.isNotBlank()) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Icon(Icons.Default.Badge, contentDescription = null, tint = textSecondary, modifier = Modifier.size(16.dp))
                                            Text("CPF/Doc: ", fontSize = 12.sp, color = textSecondary)
                                            Text(inst.document, fontSize = 13.sp, color = textPrimary)
                                        }
                                    }
                                    if (inst.phone.isNotBlank()) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Icon(Icons.Default.Phone, contentDescription = null, tint = textSecondary, modifier = Modifier.size(16.dp))
                                            Text("Telefone: ", fontSize = 12.sp, color = textSecondary)
                                            Text(inst.phone, fontSize = 13.sp, color = textPrimary)
                                        }
                                    }
                                    if (inst.email.isNotBlank()) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Icon(Icons.Default.Email, contentDescription = null, tint = textSecondary, modifier = Modifier.size(16.dp))
                                            Text("E-mail: ", fontSize = 12.sp, color = textSecondary)
                                            Text(inst.email, fontSize = 13.sp, color = textPrimary)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }

    // Delete Confirmation Dialog
    if (instructorToDelete != null) {
        AlertDialog(
            onDismissRequest = { instructorToDelete = null },
            title = { Text("Excluir Responsável?", fontWeight = FontWeight.Bold) },
            text = { Text("Tem certeza que deseja excluir ${instructorToDelete?.name}? Essa ação removerá o cadastro do sistema.") },
            confirmButton = {
                Button(
                    onClick = {
                        instructorToDelete?.let { onDeleteInstructor(it.instructorId) }
                        instructorToDelete = null
                        Toast.makeText(context, "Responsável excluído.", Toast.LENGTH_SHORT).show()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFEF4444))
                ) {
                    Text("Excluir", color = Color.White, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { instructorToDelete = null }) {
                    Text("Cancelar")
                }
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InstructorDetailScreen(
    instructor: Instructor,
    onBackClick: () -> Unit,
    onEditClick: (Instructor) -> Unit,
    onDeleteClick: (Instructor) -> Unit
) {
    val isDark = com.example.ui.theme.LocalIsDarkTheme.current
    val bgCol = if (isDark) Color(0xFF0F172A) else Color(0xFFF8FAFC)
    val cardBgCol = if (isDark) Color(0xFF1E293B) else Color.White
    val borderCol = if (isDark) Color(0xFF334155) else Color(0xFFE2E8F0)
    val textPrimary = if (isDark) Color.White else Color(0xFF0F172A)
    val textSecondary = if (isDark) Color(0xFF94A3B8) else Color(0xFF64748B)
    val primaryColor = if (isDark) Color(0xFF2DD4BF) else Color(0xFF129E91)

    val badgeBg = if (isDark) Color(0xFF1E3A8A) else Color(0xFFEFF6FF)
    val badgeText = if (isDark) Color(0xFF93C5FD) else Color(0xFF1D4ED8)

    val surfaceVariantCol = if (isDark) Color(0xFF334155) else Color(0xFFF1F5F9)
    var menuExpanded by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(bgCol)
    ) {
        // Modern top bar styled perfectly to match collaborators list
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .background(cardBgCol)
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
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
                    tint = primaryColor,
                    modifier = Modifier.size(20.dp)
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            Text(
                text = "Detalhes do Responsável",
                color = textPrimary,
                fontSize = 16.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.weight(1f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            Box {
                IconButton(
                    onClick = { menuExpanded = true },
                    modifier = Modifier.size(32.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.MoreVert,
                        contentDescription = "Mais opções",
                        tint = textPrimary,
                        modifier = Modifier.size(20.dp)
                    )
                }

                DropdownMenu(
                    expanded = menuExpanded,
                    onDismissRequest = { menuExpanded = false },
                    modifier = Modifier.background(cardBgCol)
                ) {
                    DropdownMenuItem(
                        text = { Text("Editar", fontSize = 14.sp, color = textPrimary) },
                        leadingIcon = {
                            Icon(
                                Icons.Default.Edit,
                                contentDescription = null,
                                tint = primaryColor,
                                modifier = Modifier.size(18.dp)
                            )
                        },
                        onClick = {
                            menuExpanded = false
                            onEditClick(instructor)
                        }
                    )
                    HorizontalDivider(color = borderCol)
                    DropdownMenuItem(
                        text = { Text("Excluir", fontSize = 14.sp, color = Color(0xFFEF4444)) },
                        leadingIcon = {
                            Icon(
                                Icons.Default.Delete,
                                contentDescription = null,
                                tint = Color(0xFFEF4444),
                                modifier = Modifier.size(18.dp)
                            )
                        },
                        onClick = {
                            menuExpanded = false
                            onDeleteClick(instructor)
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
            // Header Profile Card
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = cardBgCol),
                border = BorderStroke(1.dp, borderCol)
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Top
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = instructor.name,
                                fontWeight = FontWeight.Bold,
                                fontSize = 16.sp,
                                color = textPrimary
                            )
                            if (instructor.qualification.isNotBlank()) {
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = badgeBg,
                                    modifier = Modifier.padding(top = 4.dp)
                                ) {
                                    Text(
                                        text = instructor.qualification,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = badgeText,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                    )
                                }
                            }
                        }

                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = if (instructor.isActive) (if (isDark) Color(0xFF065F46) else Color(0xFFD1FAE5)) else (if (isDark) Color(0xFF334155) else Color(0xFFF1F5F9))
                        ) {
                            Text(
                                text = if (instructor.isActive) "ATIVO" else "INATIVO",
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (instructor.isActive) (if (isDark) Color(0xFF6EE7B7) else Color(0xFF047857)) else textSecondary
                            )
                        }
                    }
                }
            }

            // Registro e Documentos
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = cardBgCol),
                border = BorderStroke(1.dp, borderCol)
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Text(
                        text = "Registro Profissional & Documentos",
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                        color = textPrimary
                    )

                    HorizontalDivider(color = borderCol)

                    if (instructor.registration.isNotBlank()) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Icon(Icons.Default.Verified, contentDescription = null, tint = primaryColor, modifier = Modifier.size(20.dp))
                            Column {
                                Text("Registro Profissional / Conselho", fontSize = 11.sp, color = textSecondary)
                                Text(instructor.registration, fontSize = 14.sp, fontWeight = FontWeight.Bold, color = textPrimary)
                            }
                        }
                    }

                    if (instructor.document.isNotBlank()) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Icon(Icons.Default.Badge, contentDescription = null, tint = textSecondary, modifier = Modifier.size(20.dp))
                            Column {
                                Text("CPF / Documento", fontSize = 11.sp, color = textSecondary)
                                Text(instructor.document, fontSize = 14.sp, fontWeight = FontWeight.Medium, color = textPrimary)
                            }
                        }
                    }
                }
            }

            // Contato
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = cardBgCol),
                border = BorderStroke(1.dp, borderCol)
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Text(
                        text = "Informações de Contato",
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                        color = textPrimary
                    )

                    HorizontalDivider(color = borderCol)

                    if (instructor.phone.isNotBlank()) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Icon(Icons.Default.Phone, contentDescription = null, tint = textSecondary, modifier = Modifier.size(20.dp))
                            Column {
                                Text("Telefone / WhatsApp", fontSize = 11.sp, color = textSecondary)
                                Text(instructor.phone, fontSize = 14.sp, fontWeight = FontWeight.Medium, color = textPrimary)
                            }
                        }
                    }

                    if (instructor.email.isNotBlank()) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Icon(Icons.Default.Email, contentDescription = null, tint = textSecondary, modifier = Modifier.size(20.dp))
                            Column {
                                Text("E-mail Profissional", fontSize = 11.sp, color = textSecondary)
                                Text(instructor.email, fontSize = 14.sp, fontWeight = FontWeight.Medium, color = textPrimary)
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InstructorFormPage(
    instructor: Instructor? = null,
    onDismiss: () -> Unit,
    onSave: (
        name: String,
        document: String,
        registration: String,
        qualification: String,
        phone: String,
        email: String,
        signatureUrl: String,
        isActive: Boolean
    ) -> Unit
) {
    val isDark = com.example.ui.theme.LocalIsDarkTheme.current
    val bgCol = if (isDark) Color(0xFF0F172A) else Color(0xFFF8FAFC)
    val cardBgCol = if (isDark) Color(0xFF1E293B) else Color.White
    val borderCol = if (isDark) Color(0xFF334155) else Color(0xFFE2E8F0)
    val textPrimary = if (isDark) Color.White else Color(0xFF0F172A)
    val textSecondary = if (isDark) Color(0xFF94A3B8) else Color(0xFF64748B)
    val primaryColor = if (isDark) Color(0xFF2DD4BF) else Color(0xFF129E91)

    val personalHeaderBg = if (isDark) Color(0xFF1E293B) else Color(0xFFEEF2FF)
    val personalHeaderTint = if (isDark) Color(0xFF818CF8) else Color(0xFF4F46E5)

    val profHeaderBg = if (isDark) Color(0xFF132D2E) else Color(0xFFE5F4F1)
    val profHeaderTint = if (isDark) Color(0xFF2DD4BF) else Color(0xFF129E91)

    var name by remember { mutableStateOf(instructor?.name ?: "") }
    var qualification by remember { mutableStateOf(instructor?.qualification ?: "") }
    var customQualification by remember { mutableStateOf("") }
    var registration by remember { mutableStateOf(instructor?.registration ?: "") }
    var document by remember { mutableStateOf(instructor?.document ?: "") }
    var phone by remember { mutableStateOf(instructor?.phone ?: "") }
    var email by remember { mutableStateOf(instructor?.email ?: "") }
    var isActive by remember { mutableStateOf(instructor?.isActive ?: true) }

    var nameError by remember { mutableStateOf(false) }

    // Dropdown state for Qualification
    var qualificationExpanded by remember { mutableStateOf(false) }

    // Pre-select qualification dropdown option
    var selectedQualOption by remember {
        mutableStateOf(
            if (instructor == null || instructor.qualification.isBlank()) {
                DEFAULT_QUALIFICATIONS.first()
            } else if (DEFAULT_QUALIFICATIONS.contains(instructor.qualification)) {
                instructor.qualification
            } else {
                customQualification = instructor.qualification
                "Outro / Específico"
            }
        )
    }

    Scaffold(
        topBar = {
            Column {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .background(cardBgCol)
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val surfaceVariantCol = if (isDark) Color(0xFF334155) else Color(0xFFF1F5F9)
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(surfaceVariantCol)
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
                        text = if (instructor == null) "Novo Responsável Técnico" else "Editar Responsável",
                        color = textPrimary,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.weight(1f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                HorizontalDivider(color = borderCol, thickness = 1.dp)
            }
        },
        bottomBar = {
            Surface(
                color = cardBgCol,
                border = BorderStroke(1.dp, borderCol)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, borderCol)
                    ) {
                        Text("Cancelar", color = textSecondary, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                    }

                    Button(
                        onClick = {
                            if (name.isBlank()) {
                                nameError = true
                                return@Button
                            }
                            val finalQual = if (selectedQualOption == "Outro / Específico") {
                                customQualification.ifBlank { "Outro / Específico" }
                            } else {
                                selectedQualOption
                            }

                            onSave(
                                name.trim(),
                                document.trim(),
                                registration.trim(),
                                finalQual.trim(),
                                phone.trim(),
                                email.trim(),
                                "",
                                isActive
                            )
                        },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = primaryColor)
                    ) {
                        Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Salvar", fontWeight = FontWeight.Bold, color = Color.White, fontSize = 13.sp)
                    }
                }
            }
        },
        containerColor = bgCol
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Card 1: Identificação e Contato
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = cardBgCol),
                border = BorderStroke(1.dp, borderCol)
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Header
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(profHeaderBg),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                Icons.Default.Person,
                                contentDescription = null,
                                tint = profHeaderTint,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Text(
                            "Identificação & Contato",
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp,
                            color = textPrimary
                        )
                    }

                    HorizontalDivider(color = borderCol)

                    // Nome Completo
                    OutlinedTextField(
                        value = name,
                        onValueChange = {
                            name = it
                            nameError = false
                        },
                        label = { Text("Nome Completo *", fontSize = 12.sp) },
                        placeholder = { Text("Ex: Dr. Roberto Alencar", fontSize = 13.sp) },
                        isError = nameError,
                        singleLine = true,
                        leadingIcon = { Icon(Icons.Default.Badge, contentDescription = null, tint = textSecondary, modifier = Modifier.size(18.dp)) },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        textStyle = LocalTextStyle.current.copy(fontSize = 13.sp)
                    )
                    if (nameError) {
                        Text("O nome é obrigatório", color = Color(0xFFEF4444), fontSize = 11.sp, modifier = Modifier.padding(start = 4.dp))
                    }

                    // CPF / Documento
                    OutlinedTextField(
                        value = document,
                        onValueChange = { document = it },
                        label = { Text("CPF / Documento", fontSize = 12.sp) },
                        placeholder = { Text("Ex: 000.111.222-33", fontSize = 13.sp) },
                        singleLine = true,
                        leadingIcon = { Icon(Icons.Default.AssignmentInd, contentDescription = null, tint = textSecondary, modifier = Modifier.size(18.dp)) },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        textStyle = LocalTextStyle.current.copy(fontSize = 13.sp)
                    )

                    // Telefone
                    OutlinedTextField(
                        value = phone,
                        onValueChange = { phone = it },
                        label = { Text("Telefone / WhatsApp", fontSize = 12.sp) },
                        placeholder = { Text("Ex: (11) 98765-4321", fontSize = 13.sp) },
                        singleLine = true,
                        leadingIcon = { Icon(Icons.Default.Phone, contentDescription = null, tint = textSecondary, modifier = Modifier.size(18.dp)) },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        textStyle = LocalTextStyle.current.copy(fontSize = 13.sp)
                    )

                    // Email
                    OutlinedTextField(
                        value = email,
                        onValueChange = { email = it },
                        label = { Text("E-mail Profissional", fontSize = 12.sp) },
                        placeholder = { Text("Ex: responsavel@priorizesst.com.br", fontSize = 13.sp) },
                        singleLine = true,
                        leadingIcon = { Icon(Icons.Default.Email, contentDescription = null, tint = textSecondary, modifier = Modifier.size(18.dp)) },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        textStyle = LocalTextStyle.current.copy(fontSize = 13.sp)
                    )
                }
            }

            // Card 2: Registro Profissional
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = cardBgCol),
                border = BorderStroke(1.dp, borderCol)
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Header (No subtitle phrase)
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(profHeaderBg),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                Icons.Default.VerifiedUser,
                                contentDescription = null,
                                tint = profHeaderTint,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Text(
                            "Registro Profissional",
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp,
                            color = textPrimary
                        )
                    }

                    HorizontalDivider(color = borderCol)

                    // Qualificação Dropdown
                    Text(
                        text = "Qualificação / Especialidade *",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = textPrimary
                    )

                    ExposedDropdownMenuBox(
                        expanded = qualificationExpanded,
                        onExpandedChange = { qualificationExpanded = !qualificationExpanded },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        OutlinedTextField(
                            value = selectedQualOption,
                            onValueChange = {},
                            readOnly = true,
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = qualificationExpanded) },
                            leadingIcon = { Icon(Icons.Default.Work, contentDescription = null, tint = primaryColor, modifier = Modifier.size(18.dp)) },
                            modifier = Modifier
                                .menuAnchor()
                                .fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                            textStyle = LocalTextStyle.current.copy(fontSize = 13.sp),
                            colors = OutlinedTextFieldDefaults.colors(
                                unfocusedBorderColor = borderCol,
                                focusedBorderColor = primaryColor
                            )
                        )

                        ExposedDropdownMenu(
                            expanded = qualificationExpanded,
                            onDismissRequest = { qualificationExpanded = false },
                            modifier = Modifier.background(cardBgCol)
                        ) {
                            DEFAULT_QUALIFICATIONS.forEach { option ->
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            text = option,
                                            fontSize = 13.sp,
                                            fontWeight = if (option == selectedQualOption) FontWeight.Bold else FontWeight.Normal,
                                            color = if (option == selectedQualOption) primaryColor else textPrimary
                                        )
                                    },
                                    onClick = {
                                        selectedQualOption = option
                                        qualificationExpanded = false
                                    },
                                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp)
                                )
                            }
                        }
                    }

                    if (selectedQualOption == "Outro / Específico") {
                        OutlinedTextField(
                            value = customQualification,
                            onValueChange = { customQualification = it },
                            label = { Text("Especifique a qualificação", fontSize = 12.sp) },
                            placeholder = { Text("Ex: Fonoaudiólogo Ocupacional", fontSize = 13.sp) },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                            textStyle = LocalTextStyle.current.copy(fontSize = 13.sp)
                        )
                    }

                    // Registro Profissional
                    OutlinedTextField(
                        value = registration,
                        onValueChange = { registration = it },
                        label = { Text("Registro Profissional / Conselho", fontSize = 12.sp) },
                        placeholder = { Text("Ex: CREA-SP 123456 / MTE 00987 / CRM 65432", fontSize = 13.sp) },
                        singleLine = true,
                        leadingIcon = { Icon(Icons.Default.Verified, contentDescription = null, tint = textSecondary, modifier = Modifier.size(18.dp)) },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        textStyle = LocalTextStyle.current.copy(fontSize = 13.sp)
                    )

                    // Status Switch (Clean toggle row, no subtitle phrase)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Responsável Ativo no Sistema", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = textPrimary)
                        Switch(
                            checked = isActive,
                            onCheckedChange = { isActive = it },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = Color.White,
                                checkedTrackColor = primaryColor,
                                uncheckedThumbColor = if (isDark) Color(0xFF94A3B8) else Color(0xFF64748B),
                                uncheckedTrackColor = if (isDark) Color(0xFF334155) else Color(0xFFE2E8F0),
                                uncheckedBorderColor = Color.Transparent
                            )
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}
