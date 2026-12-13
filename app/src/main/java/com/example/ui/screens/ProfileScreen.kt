package com.example.ui.screens

import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.BuildConfig
import com.example.data.supabase.SyncLog
import com.example.data.supabase.SyncStatus
import com.example.data.supabase.AuthPreferences
import com.example.data.supabase.SupabaseAuthManager
import com.example.data.supabase.UserPlanInfo
import com.example.util.NetworkUtils

@Composable
fun ProfileScreen(
    userEmail: String = "priorizesst@gmail.com",
    userName: String = "Rafael",
    isOfflineMode: Boolean = false,
    isDarkTheme: Boolean,
    syncStatus: SyncStatus = SyncStatus.Idle,
    syncLogs: List<SyncLog> = emptyList(),
    onDarkThemeToggle: (Boolean) -> Unit,
    onShowSqlScript: () -> Unit = {},
    onSyncSupabase: () -> Unit = {},
    onDismiss: () -> Unit,
    onLogout: () -> Unit
) {
    var showPlanDialog by remember { mutableStateOf(false) }
    var showTermsDialog by remember { mutableStateOf(false) }
    var showContactDialog by remember { mutableStateOf(false) }
    var showLibraryScreen by remember { mutableStateOf(false) }
    var showAdminSyncScreen by remember { mutableStateOf(false) }

    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val authPreferences = remember { AuthPreferences(context) }
    val authManager = remember { SupabaseAuthManager(authPreferences) }
    var userPlanInfo by remember { mutableStateOf(UserPlanInfo(email = userEmail)) }

    LaunchedEffect(userEmail) {
        if (userEmail.isNotBlank()) {
            val fetched = authManager.fetchUserPlanInfo(userEmail)
            userPlanInfo = fetched
        }
        onSyncSupabase()
    }
    val isDark = isDarkTheme
    val bgCol = if (isDark) Color(0xFF0F172A) else Color(0xFFF8FAFC)
    val surfaceCol = if (isDark) Color(0xFF1E293B) else Color.White
    val surfaceVariantCol = if (isDark) Color(0xFF334155) else Color(0xFFF1F5F9)
    val dividerCol = if (isDark) Color(0xFF334155) else Color(0xFFE2E8F0)
    val textPrimary = if (isDark) Color.White else Color(0xFF1E293B)
    val textSecondary = if (isDark) Color(0xFF94A3B8) else Color(0xFF64748B)
    val primaryCol = if (isDark) Color(0xFF2DD4BF) else Color(0xFF129E91)
    val borderCol = if (isDark) Color(0xFF334155) else Color(0xFFE2E8F0)

    val badgeBg = if (isDark) Color(0xFF132D2E) else Color(0xFFE5F4F1)
    val badgeBorder = if (isDark) Color(0xFF225E59) else Color(0xFFB2DFD6)
    val badgeText = if (isDark) Color(0xFF2DD4BF) else Color(0xFF129E91)

    val cardBgCol = surfaceCol

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(bgCol)
            .navigationBarsPadding()
    ) {
        // Modern top bar header matching the rest of the application screens
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .background(surfaceCol)
                .padding(horizontal = 16.dp, vertical = 16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Elegant back button with theme-aware background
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
                    tint = primaryCol,
                    modifier = Modifier.size(20.dp)
                )
            }

            Spacer(modifier = Modifier.width(16.dp))

            Text(
                text = "Perfil do Usuário",
                color = textPrimary,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.weight(1f)
            )
        }

        HorizontalDivider(color = dividerCol, thickness = 1.dp)

        // Scrollable menu list with beautiful modern design elements
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Card 1: Main User Profile Info Card
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = cardBgCol),
                border = BorderStroke(1.dp, borderCol)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    // Profile initials avatar layout with deep teal/purple brand gradient
                    Box(
                        modifier = Modifier
                            .size(72.dp)
                            .background(
                                brush = Brush.linearGradient(
                                    colors = listOf(primaryCol, Color(0xFF14B8A6))
                                ),
                                shape = CircleShape
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = userName.take(1).uppercase(),
                            color = Color.White,
                            fontSize = 32.sp,
                            fontWeight = FontWeight.Black
                        )
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    Text(
                        text = userName,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        color = textPrimary,
                        textAlign = TextAlign.Center
                    )

                    Spacer(modifier = Modifier.height(2.dp))

                    Text(
                        text = userEmail,
                        fontSize = 14.sp,
                        color = textSecondary,
                        fontWeight = FontWeight.Medium,
                        textAlign = TextAlign.Center
                    )

                    Spacer(modifier = Modifier.height(14.dp))

                    // Plan Badge (FREE vs PREMIUM)
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (userPlanInfo.isEffectivePremium) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(30.dp))
                                    .background(badgeBg)
                                    .border(1.dp, badgeBorder, RoundedCornerShape(30.dp))
                                    .padding(horizontal = 12.dp, vertical = 6.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Star,
                                        contentDescription = null,
                                        tint = badgeText,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Text(
                                        text = "PLANO PREMIUM",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = badgeText,
                                        letterSpacing = 0.5.sp
                                    )
                                }
                            }
                        } else {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(30.dp))
                                    .background(if (isDark) Color(0xFF3F2D13) else Color(0xFFFEF3C7))
                                    .border(1.dp, Color(0xFFF59E0B), RoundedCornerShape(30.dp))
                                    .padding(horizontal = 12.dp, vertical = 6.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Lock,
                                        contentDescription = null,
                                        tint = Color(0xFFD97706),
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Text(
                                        text = "PLANO FREE",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFFD97706),
                                        letterSpacing = 0.5.sp
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Section 1.8: Biblioteca SST & Planilhas
            Text(
                text = "RECURSOS E CONTEÚDOS",
                fontSize = 11.sp,
                color = textSecondary,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.sp,
                modifier = Modifier.padding(start = 4.dp, top = 4.dp)
            )

            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = cardBgCol),
                border = BorderStroke(1.dp, borderCol)
            ) {
                Column {
                    ProfileMenuItem(
                        icon = Icons.Default.FolderZip,
                        iconBg = if (isDark) Color(0xFF3B2500) else Color(0xFFFEF3C7),
                        iconColor = if (isDark) Color(0xFFFBBF24) else Color(0xFFD97706),
                        title = "Biblioteca SST",
                        subTitle = "Modelos, checklists, treinamentos e planilhas para download",
                        isDark = isDark,
                        onClick = {
                            if (NetworkUtils.isNetworkAvailable(context)) {
                                showLibraryScreen = true
                            } else {
                                Toast.makeText(
                                    context,
                                    "Não é possível conectar.",
                                    Toast.LENGTH_LONG
                                ).show()
                            }
                        }
                    )
                }
            }

            // Section 2 Header Title
            Text(
                text = "CONFIGURAÇÕES DA CONTA",
                fontSize = 11.sp,
                color = textSecondary,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.sp,
                modifier = Modifier.padding(start = 4.dp, top = 4.dp)
            )

            // Card 2: Account Preferences Card Group
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = cardBgCol),
                border = BorderStroke(1.dp, borderCol)
            ) {
                Column {
                    // Item 1: Configuração do Plano
                    ProfileMenuItem(
                        icon = Icons.Default.CreditCard,
                        iconBg = if (isDark) Color(0xFF132D3E) else Color(0xFFE0F2FE),
                        iconColor = if (isDark) Color(0xFF38BDF8) else Color(0xFF0284C7),
                        title = "Configuração do plano",
                        subTitle = if (userPlanInfo.isEffectivePremium) "Gerenciar faturamento e assinaturas" else "Adquirir Plano Premium e recursos",
                        isDark = isDark,
                        onClick = {
                            scope.launch {
                                val fetched = authManager.fetchUserPlanInfo(userEmail)
                                userPlanInfo = fetched
                                showPlanDialog = true
                            }
                        }
                    )

                    HorizontalDivider(color = dividerCol, thickness = 1.dp, modifier = Modifier.padding(horizontal = 16.dp))

                    // Item 2: Modo Escuro switch row
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .background(if (isDark) Color(0xFF3F3F1B) else Color(0xFFFEF9C3), CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (isDark) Icons.Default.DarkMode else Icons.Default.LightMode,
                                contentDescription = null,
                                tint = if (isDark) Color(0xFFFACC15) else Color(0xFFCA8A04),
                                modifier = Modifier.size(20.dp)
                            )
                        }

                        Spacer(modifier = Modifier.width(12.dp))

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Modo escuro",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                color = textPrimary
                            )
                            Text(
                                text = "Alternar tema claro ou escuro",
                                fontSize = 12.sp,
                                color = textSecondary
                            )
                        }

                        Switch(
                            checked = isDark,
                            onCheckedChange = onDarkThemeToggle,
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = if (isDark) Color(0xFF2DD4BF) else Color(0xFF0396FF),
                                checkedTrackColor = if (isDark) Color(0xFF134E4A) else Color(0xFFD0E8FF),
                                uncheckedThumbColor = Color(0xFF94A3B8),
                                uncheckedTrackColor = if (isDark) Color(0xFF334155) else Color(0xFFE2E8F0)
                            )
                        )
                    }
                }
            }

            // Section 3 Header Title
            Text(
                text = "SUPORTE E INSTITUCIONAL",
                fontSize = 11.sp,
                color = textSecondary,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.sp,
                modifier = Modifier.padding(start = 4.dp, top = 4.dp)
            )

            // Card 3: Institutional Info Card Group
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = cardBgCol),
                border = BorderStroke(1.dp, borderCol)
            ) {
                Column {
                    // Item 1: Termos de Uso
                    ProfileMenuItem(
                        icon = Icons.Default.Gavel,
                        iconBg = if (isDark) Color(0xFF2E1B4E) else Color(0xFFF5F3FF),
                        iconColor = if (isDark) Color(0xFFC084FC) else Color(0xFF7C3AED),
                        title = "Termos de uso",
                        subTitle = "Políticas legais e de privacidade",
                        isDark = isDark,
                        onClick = { showTermsDialog = true }
                    )

                    HorizontalDivider(color = dividerCol, thickness = 1.dp, modifier = Modifier.padding(horizontal = 16.dp))

                    // Item 2: Fale conosco
                    ProfileMenuItem(
                        icon = Icons.Default.SupportAgent,
                        iconBg = if (isDark) Color(0xFF064E3B) else Color(0xFFECFDF5),
                        iconColor = if (isDark) Color(0xFF34D399) else Color(0xFF059669),
                        title = "Fale conosco",
                        subTitle = "Dúvidas, reclamações e suporte",
                        isDark = isDark,
                        onClick = { showContactDialog = true }
                    )

                    HorizontalDivider(color = dividerCol, thickness = 1.dp, modifier = Modifier.padding(horizontal = 16.dp))

                    // Item 3: Versão do App (Hold 3 seconds for ADM access in DEBUG builds only)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .then(
                                if (BuildConfig.DEBUG) {
                                    Modifier.pointerInput(Unit) {
                                        awaitEachGesture {
                                            awaitFirstDown(requireUnconsumed = false)
                                            val job = scope.launch {
                                                delay(3000)
                                                showAdminSyncScreen = true
                                                Toast.makeText(context, "Sincronização (ADM) acessada", Toast.LENGTH_SHORT).show()
                                            }
                                            waitForUpOrCancellation()
                                            job.cancel()
                                        }
                                    }
                                } else {
                                    Modifier
                                }
                            )
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .background(surfaceVariantCol, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Info,
                                contentDescription = null,
                                tint = textSecondary,
                                modifier = Modifier.size(20.dp)
                            )
                        }

                        Spacer(modifier = Modifier.width(12.dp))

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Versão do app",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                color = textPrimary
                            )
                        }

                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(surfaceVariantCol)
                                .padding(horizontal = 10.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = "1.3",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = textPrimary
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Logout Action Button (Large primary red text card)
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onLogout() },
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = if (isDark) Color(0xFF451A1A) else Color(0xFFFEF2F2)),
                border = BorderStroke(1.dp, if (isDark) Color(0xFF7F1D1D) else Color(0xFFFCA5A5))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.ExitToApp,
                        contentDescription = "Desconectar",
                        tint = if (isDark) Color(0xFFFCA5A5) else Color(0xFFDC2626),
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Sair",
                        color = if (isDark) Color(0xFFFCA5A5) else Color(0xFFDC2626),
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Spacer(modifier = Modifier.height(24.dp))
        }
    }

    // --- DIALOGS FOR PROFILE ITEMS ---

    if (showLibraryScreen) {
        Dialog(
            onDismissRequest = { showLibraryScreen = false },
            properties = DialogProperties(
                usePlatformDefaultWidth = false,
                decorFitsSystemWindows = false
            )
        ) {
            LibraryScreen(
                isDark = isDark,
                onDismiss = { showLibraryScreen = false }
            )
        }
    }

    // 1. Plan Config Screen (Full Screen)
    if (showPlanDialog) {
        Dialog(
            onDismissRequest = { showPlanDialog = false },
            properties = DialogProperties(
                usePlatformDefaultWidth = false,
                decorFitsSystemWindows = false
            )
        ) {
            if (userPlanInfo.isEffectivePremium) {
                PlanConfigScreen(
                    isDark = isDark,
                    userEmail = userEmail,
                    userName = userName,
                    userPlanInfo = userPlanInfo,
                    onDismiss = { showPlanDialog = false },
                    onShowSqlScript = onShowSqlScript
                )
            } else {
                UpgradePlanScreen(
                    isDark = isDark,
                    userEmail = userEmail,
                    onDismiss = { showPlanDialog = false },
                    onShowSqlScript = onShowSqlScript
                )
            }
        }
    }

    // 2. Terms of Use Dialog
    if (showTermsDialog) {
        Dialog(
            onDismissRequest = { showTermsDialog = false },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .fillMaxHeight(0.85f)
                    .padding(24.dp),
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = surfaceCol),
                elevation = CardDefaults.cardElevation(defaultElevation = 12.dp),
                border = BorderStroke(1.dp, borderCol)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(20.dp)
                ) {
                    Text(
                        text = "Termos de Uso e Privacidade",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = textPrimary
                    )

                    Spacer(modifier = Modifier.height(12.dp))
                    HorizontalDivider(color = dividerCol)
                    Spacer(modifier = Modifier.height(12.dp))

                    // Scrollable Legal Terms Content
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = "Bem-vindo ao Priorize SST. Ao utilizar este aplicativo, você concorda com nossos termos e diretrizes de confidencialidade de dados.",
                            fontSize = 13.sp,
                            color = textPrimary,
                            lineHeight = 18.sp
                        )

                        Text(
                            text = "1. Privacidade e Segurança dos Dados",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = primaryCol
                        )
                        Text(
                            text = "O Priorize SST gerencia cadastros de funcionários e relatórios de segurança do trabalho relevantes para a CIPA e outras instâncias normativas. Assumimos total responsabilidade técnica em manter essas informações armazenadas localmente com o máximo nível de encapsulamento seguro, aderente à Lei Geral de Proteção de Dados (LGPD). Seus dados não são vendidos ou partilhados com terceiros sob hipótese alguma.",
                            fontSize = 12.sp,
                            color = textSecondary,
                            lineHeight = 17.sp
                        )

                        Text(
                            text = "2. Responsabilidades do Usuário",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = primaryCol
                        )
                        Text(
                            text = "Ao preencher formulários de acidentes e ocorrências no trabalho, você garante que as informações declaradas são inteiramente verídicas. O uso indevido de registros falsos ou fraudulentos violará estes termos de uso.",
                            fontSize = 12.sp,
                            color = textSecondary,
                            lineHeight = 17.sp
                        )

                        Text(
                            text = "3. Direitos de Propriedade",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = primaryCol
                        )
                        Text(
                            text = "Todo o design visual, ferramentas de inteligência analítica e layout estruturado do app são de propriedade intelectual absoluta da Priorize SST. Você possui direito pessoal intransferível para fins internos de segurança do trabalho do seu respectivo grupo empresarial corporativo.",
                            fontSize = 12.sp,
                            color = textSecondary,
                            lineHeight = 17.sp
                        )
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    Button(
                        onClick = { showTermsDialog = false },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = primaryCol,
                            contentColor = if (isDark) Color(0xFF0F172A) else Color.White
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(44.dp)
                    ) {
                        Text("Aceitar", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }

    // 3. Fale conosco Dialog
    if (showContactDialog) {
        Dialog(
            onDismissRequest = { showContactDialog = false },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(24.dp)
                    .wrapContentHeight(),
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = surfaceCol),
                elevation = CardDefaults.cardElevation(defaultElevation = 12.dp),
                border = BorderStroke(1.dp, borderCol)
            ) {
                Column(
                    modifier = Modifier.padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.ChatBubbleOutline,
                        contentDescription = null,
                        tint = primaryCol,
                        modifier = Modifier.size(54.dp)
                    )

                    Text(
                        text = "Suporte e Fale Conosco",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = textPrimary
                    )

                    HorizontalDivider(color = dividerCol)

                    Text(
                        text = "Precisa de ajuda com o Priorize SST? Entre em contato diretamente com nossos canais de atendimento digital prioritário:",
                        fontSize = 13.sp,
                        color = textSecondary,
                        textAlign = TextAlign.Center,
                        lineHeight = 18.sp
                    )

                    Spacer(modifier = Modifier.height(6.dp))

                    // Contact Row 1 - E-mail
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(surfaceVariantCol)
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.Email,
                            contentDescription = null,
                            tint = if (isDark) Color(0xFF38BDF8) else Color(0xFF0396FF),
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(
                                text = "E-mail de Suporte",
                                fontSize = 11.sp,
                                color = textSecondary,
                                fontWeight = FontWeight.Medium
                            )
                            Text(
                                text = "priorizedev@gmail.com",
                                fontSize = 13.sp,
                                color = textPrimary,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    // Contact Row 2 - Whatsapp
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(surfaceVariantCol)
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.Phone,
                            contentDescription = null,
                            tint = if (isDark) Color(0xFF4ADE80) else Color(0xFF16A34A),
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(
                                text = "WhatsApp Comercial",
                                fontSize = 11.sp,
                                color = textSecondary,
                                fontWeight = FontWeight.Medium
                            )
                            Text(
                                text = "55 20131547",
                                fontSize = 13.sp,
                                color = textPrimary,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(4.dp))

                    Button(
                        onClick = { showContactDialog = false },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = primaryCol,
                            contentColor = if (isDark) Color(0xFF0F172A) else Color.White
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(44.dp)
                    ) {
                        Text("Fechar", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }

    // 4. Admin Sync Screen Dialog (DEBUG builds only)
    if (BuildConfig.DEBUG && showAdminSyncScreen) {
        Dialog(
            onDismissRequest = { showAdminSyncScreen = false },
            properties = DialogProperties(
                usePlatformDefaultWidth = false,
                decorFitsSystemWindows = false
            )
        ) {
            AdminSyncScreen(
                syncStatus = syncStatus,
                syncLogs = syncLogs,
                isDark = isDark,
                onSyncSupabase = onSyncSupabase,
                onDismiss = { showAdminSyncScreen = false }
            )
        }
    }
}

@Composable
fun AdminSyncScreen(
    syncStatus: SyncStatus,
    syncLogs: List<SyncLog>,
    isDark: Boolean,
    onSyncSupabase: () -> Unit,
    onDismiss: () -> Unit
) {
    val bgCol = if (isDark) Color(0xFF0F172A) else Color(0xFFF8FAFC)
    val cardBgCol = if (isDark) Color(0xFF1E293B) else Color.White
    val surfaceVariantCol = if (isDark) Color(0xFF334155) else Color(0xFFF1F5F9)
    val dividerCol = if (isDark) Color(0xFF334155) else Color(0xFFE2E8F0)
    val borderCol = if (isDark) Color(0xFF334155) else Color(0xFFE2E8F0)
    val textPrimary = if (isDark) Color.White else Color(0xFF1E293B)
    val textSecondary = if (isDark) Color(0xFF94A3B8) else Color(0xFF64748B)
    val primaryCol = if (isDark) Color(0xFF2DD4BF) else Color(0xFF129E91)

    val adminBadgeBg = if (isDark) Color(0xFF3B2500) else Color(0xFFFEF3C7)
    val adminBadgeTxt = if (isDark) Color(0xFFFBBF24) else Color(0xFFD97706)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(bgCol)
            .navigationBarsPadding()
    ) {
        // Modern Top Bar Header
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

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Sincronização (ADM)",
                    color = textPrimary,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Uso exclusivo de administradores",
                    color = textSecondary,
                    fontSize = 11.sp
                )
            }

            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(20.dp))
                    .background(adminBadgeBg)
                    .padding(horizontal = 10.dp, vertical = 4.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Shield,
                        contentDescription = null,
                        tint = adminBadgeTxt,
                        modifier = Modifier.size(12.dp)
                    )
                    Text(
                        text = "ADM",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Black,
                        color = adminBadgeTxt
                    )
                }
            }
        }

        HorizontalDivider(color = dividerCol, thickness = 1.dp)

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Manual Sync Action Card
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = cardBgCol),
                border = BorderStroke(1.dp, borderCol)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .background(if (isDark) Color(0xFF064E3B) else Color(0xFFD1FAE5), CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Sync,
                                contentDescription = null,
                                tint = if (isDark) Color(0xFF34D399) else Color(0xFF059669),
                                modifier = Modifier.size(20.dp)
                            )
                        }

                        Column {
                            Text(
                                text = "Sincronização Manual",
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold,
                                color = textPrimary
                            )
                            Text(
                                text = "Enviar e receber dados atualizados da nuvem",
                                fontSize = 12.sp,
                                color = textSecondary
                            )
                        }
                    }

                    // Status Banner
                    val statusBg = when (syncStatus) {
                        is SyncStatus.Syncing -> if (isDark) Color(0xFF132D3E) else Color(0xFFE0F2FE)
                        is SyncStatus.Success -> if (isDark) Color(0xFF064E3B) else Color(0xFFD1FAE5)
                        is SyncStatus.Error -> if (isDark) Color(0xFF451A1A) else Color(0xFFFEF2F2)
                        else -> if (isDark) Color(0xFF064E3B) else Color(0xFFD1FAE5)
                    }
                    val statusText = when (syncStatus) {
                        is SyncStatus.Syncing -> "Sincronizando dados..."
                        is SyncStatus.Success -> "Status: Sincronizado com sucesso"
                        is SyncStatus.Error -> "Status: Erro na sincronização"
                        else -> "Status: Sincronizado"
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(statusBg)
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        when (syncStatus) {
                            is SyncStatus.Syncing -> {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(16.dp),
                                    strokeWidth = 2.dp,
                                    color = primaryCol
                                )
                            }
                            is SyncStatus.Error -> {
                                Icon(
                                    imageVector = Icons.Default.Error,
                                    contentDescription = null,
                                    tint = if (isDark) Color(0xFFFCA5A5) else Color(0xFFDC2626),
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                            else -> {
                                Icon(
                                    imageVector = Icons.Default.CheckCircle,
                                    contentDescription = null,
                                    tint = if (isDark) Color(0xFF34D399) else Color(0xFF059669),
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.width(8.dp))

                        Text(
                            text = statusText,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = textPrimary
                        )
                    }

                    Button(
                        onClick = onSyncSupabase,
                        enabled = syncStatus !is SyncStatus.Syncing,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = primaryCol,
                            contentColor = Color.White
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.CloudSync,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Text("Sincronizar Manualmente Agora", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                        }
                    }
                }
            }

            // Sync Logs Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "LOGS DE SINCRONIZAÇÃO",
                    fontSize = 11.sp,
                    color = textSecondary,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.sp
                )

                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(surfaceVariantCol)
                        .padding(horizontal = 8.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = "${syncLogs.size} registro(s)",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = textSecondary
                    )
                }
            }

            // Sync Logs List
            if (syncLogs.isEmpty()) {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = cardBgCol),
                    border = BorderStroke(1.dp, borderCol)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.ListAlt,
                                contentDescription = null,
                                tint = textSecondary,
                                modifier = Modifier.size(36.dp)
                            )
                            Text(
                                text = "Nenhum log de sincronização registrado.",
                                fontSize = 14.sp,
                                color = textSecondary,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(syncLogs) { log ->
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                            colors = CardDefaults.cardColors(containerColor = cardBgCol),
                            border = BorderStroke(1.dp, borderCol)
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = log.timestamp,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = textSecondary
                                    )

                                    val isSuccess = log.status.contains("Sucesso", ignoreCase = true)
                                    val isError = log.status.contains("Erro", ignoreCase = true)
                                    val chipBg = when {
                                        isSuccess -> if (isDark) Color(0xFF064E3B) else Color(0xFFD1FAE5)
                                        isError -> if (isDark) Color(0xFF7F1D1D) else Color(0xFFFEE2E2)
                                        else -> if (isDark) Color(0xFF78350F) else Color(0xFFFEF3C7)
                                    }
                                    val chipTxt = when {
                                        isSuccess -> if (isDark) Color(0xFF34D399) else Color(0xFF059669)
                                        isError -> if (isDark) Color(0xFFFCA5A5) else Color(0xFFDC2626)
                                        else -> if (isDark) Color(0xFFFBBF24) else Color(0xFFD97706)
                                    }

                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(6.dp))
                                            .background(chipBg)
                                            .padding(horizontal = 8.dp, vertical = 2.dp)
                                    ) {
                                        Text(
                                            text = log.status.uppercase(),
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = chipTxt
                                        )
                                    }
                                }

                                Text(
                                    text = "Gatilho: ${log.trigger}",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = textPrimary
                                )

                                if (log.details.isNotBlank()) {
                                    Text(
                                        text = log.details,
                                        fontSize = 12.sp,
                                        color = textSecondary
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
fun ProfileMenuItem(
    icon: ImageVector,
    iconBg: Color,
    iconColor: Color,
    title: String,
    subTitle: String,
    isDark: Boolean,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .background(iconBg, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = iconColor,
                modifier = Modifier.size(20.dp)
            )
        }

        Spacer(modifier = Modifier.width(12.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                color = if (isDark) Color.White else Color(0xFF1E293B)
            )
            Text(
                text = subTitle,
                fontSize = 12.sp,
                color = if (isDark) Color(0xFF94A3B8) else Color(0xFF64748B)
            )
        }

        Icon(
            imageVector = Icons.Default.ChevronRight,
            contentDescription = null,
            tint = if (isDark) Color(0xFF64748B) else Color(0xFF94A3B8),
            modifier = Modifier.size(20.dp)
        )
    }
}

@Composable
fun PlanDetailRow(
    label: String,
    value: String,
    isDark: Boolean
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            fontSize = 12.sp,
            color = if (isDark) Color(0xFF94A3B8) else Color(0xFF64748B),
            fontWeight = FontWeight.Medium
        )
        Text(
            text = value,
            fontSize = 12.sp,
            color = if (isDark) Color.White else Color(0xFF1E293B),
            fontWeight = FontWeight.Bold
        )
    }
}
