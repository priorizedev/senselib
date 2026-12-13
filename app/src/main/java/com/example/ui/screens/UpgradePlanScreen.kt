package com.example.ui.screens

import android.widget.Toast
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import android.app.Activity
import android.view.Window
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.window.DialogWindowProvider
import androidx.core.view.WindowCompat

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun UpgradePlanScreen(
    isDark: Boolean,
    userEmail: String = "usuario@priorizesst.com",
    onDismiss: () -> Unit,
    onShowSqlScript: () -> Unit = {}
) {
    val context = LocalContext.current
    val view = LocalView.current
    val scrollState = rememberScrollState()

    var selectedCycle by remember { mutableStateOf("anual") } // "mensal" or "anual"
    var showCheckoutModal by remember { mutableStateOf(false) }

    // Theme Colors
    val bgCol = if (isDark) Color(0xFF0F172A) else Color(0xFFF8FAFC)
    val cardBgCol = if (isDark) Color(0xFF1E293B) else Color.White
    val surfaceVariantCol = if (isDark) Color(0xFF334155) else Color(0xFFE2E8F0)
    val borderCol = if (isDark) Color(0xFF334155) else Color(0xFFE2E8F0)
    val textPrimary = if (isDark) Color.White else Color(0xFF1E293B)
    val textSecondary = if (isDark) Color(0xFF94A3B8) else Color(0xFF64748B)
    val primaryCol = if (isDark) Color(0xFF2DD4BF) else Color(0xFF129E91)
    val goldCol = Color(0xFFF59E0B)

    // Synchronize window status bar & navigation bar colors
    SideEffect {
        var parent = view.parent
        var window: Window? = null
        while (parent != null) {
            if (parent is DialogWindowProvider) {
                window = parent.window
                break
            }
            parent = parent.parent
        }
        if (window == null) {
            window = (view.context as? Activity)?.window
        }
        window?.let { w ->
            w.setLayout(
                android.view.ViewGroup.LayoutParams.MATCH_PARENT,
                android.view.ViewGroup.LayoutParams.MATCH_PARENT
            )
            w.clearFlags(android.view.WindowManager.LayoutParams.FLAG_DIM_BEHIND)
            w.clearFlags(android.view.WindowManager.LayoutParams.FLAG_TRANSLUCENT_STATUS)
            w.addFlags(android.view.WindowManager.LayoutParams.FLAG_DRAWS_SYSTEM_BAR_BACKGROUNDS)
            WindowCompat.setDecorFitsSystemWindows(w, false)
            w.statusBarColor = cardBgCol.toArgb()
            w.navigationBarColor = bgCol.toArgb()
            WindowCompat.getInsetsController(w, w.decorView).apply {
                isAppearanceLightStatusBars = !isDark
                isAppearanceLightNavigationBars = !isDark
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(bgCol)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            // Header bar with close button "X" only (No circle background, clean icon)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = { onDismiss() }) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Fechar",
                        tint = textPrimary,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }

            // Scrollable Content
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(scrollState)
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // HERO BANNER
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.Transparent)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                brush = Brush.linearGradient(
                                    colors = if (isDark) listOf(
                                        Color(0xFF0F172A),
                                        Color(0xFF1E293B),
                                        Color(0xFF132D2E)
                                    ) else listOf(
                                        Color(0xFF0F172A),
                                        Color(0xFF1E293B),
                                        Color(0xFF0F766E)
                                    )
                                ),
                                shape = RoundedCornerShape(20.dp)
                            )
                            .border(
                                1.dp,
                                goldCol.copy(alpha = 0.5f),
                                RoundedCornerShape(20.dp)
                            )
                            .padding(20.dp)
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Box(
                                modifier = Modifier
                                    .size(54.dp)
                                    .clip(CircleShape)
                                    .background(goldCol.copy(alpha = 0.2f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Stars,
                                    contentDescription = null,
                                    tint = goldCol,
                                    modifier = Modifier.size(32.dp)
                                )
                            }

                            Spacer(modifier = Modifier.height(12.dp))

                            Text(
                                text = "PLANO PREMIUM",
                                fontSize = 20.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                                textAlign = TextAlign.Center
                            )

                            Text(
                                text = "Gestão ocupacional sem limites para você e sua equipe",
                                fontSize = 12.sp,
                                color = Color(0xFFCBD5E1),
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(top = 4.dp)
                            )
                        }
                    }
                }

                // CICLO DE PLANO SELECTOR
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = cardBgCol),
                    border = BorderStroke(1.dp, borderCol)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Escolha a Modalidade",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                color = textPrimary
                            )

                            if (selectedCycle == "anual") {
                                Surface(
                                    color = Color(0xFFDCFCE7),
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Text(
                                        text = "30% de Desconto Anual",
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFF15803D),
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(surfaceVariantCol)
                                .padding(4.dp),
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            val monthlyBg by animateColorAsState(
                                if (selectedCycle == "mensal") primaryCol else Color.Transparent,
                                label = "monthlyBg"
                            )
                            val yearlyBg by animateColorAsState(
                                if (selectedCycle == "anual") primaryCol else Color.Transparent,
                                label = "yearlyBg"
                            )

                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(monthlyBg)
                                    .clickable { selectedCycle = "mensal" }
                                    .padding(vertical = 12.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text(
                                        text = "Mensal",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (selectedCycle == "mensal") Color.White else textSecondary
                                    )
                                    Text(
                                        text = "R$ 29,90/mês",
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = if (selectedCycle == "mensal") Color.White else textPrimary
                                    )
                                }
                            }

                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(yearlyBg)
                                    .clickable { selectedCycle = "anual" }
                                    .padding(vertical = 12.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text(
                                        text = "Anual",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (selectedCycle == "anual") Color.White else textSecondary
                                    )
                                    Text(
                                        text = "R$ 249,00/ano",
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = if (selectedCycle == "anual") Color.White else textPrimary
                                    )
                                }
                            }
                        }
                    }
                }

                // BENEFÍCIOS INCLUSOS (Sem descrição)
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = cardBgCol),
                    border = BorderStroke(1.dp, borderCol)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Text(
                            text = "O que está incluso no seu plano:",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = textPrimary
                        )

                        HorizontalDivider(color = borderCol)

                        BenefitRow(
                            icon = Icons.Default.Business,
                            title = "Empresas & Trabalhadores Ilimitados",
                            isDark = isDark
                        )
                        BenefitRow(
                            icon = Icons.Default.PictureAsPdf,
                            title = "Laudos e Relatórios em PDF sem marca d'água",
                            isDark = isDark
                        )
                        BenefitRow(
                            icon = Icons.Default.CloudSync,
                            title = "Sincronização em Nuvem Supabase Realtime",
                            isDark = isDark
                        )
                        BenefitRow(
                            icon = Icons.Default.FolderZip,
                            title = "Acesso à Biblioteca de Arquivos NR SST",
                            isDark = isDark
                        )
                        BenefitRow(
                            icon = Icons.Default.SupportAgent,
                            title = "Suporte SST Especializado 24/7",
                            isDark = isDark
                        )
                    }
                }

                // AÇÃO DE ASSINATURA
                Button(
                    onClick = { showCheckoutModal = true },
                    colors = ButtonDefaults.buttonColors(containerColor = primaryCol),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Lock,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (selectedCycle == "anual") "Assinar Plano Anual - R$ 249,00" else "Assinar Plano Mensal - R$ 29,90",
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp
                    )
                }

                Spacer(modifier = Modifier.height(48.dp))
                Spacer(modifier = Modifier.windowInsetsBottomHeight(WindowInsets.navigationBars))
            }
        }
    }

    if (showCheckoutModal) {
        AlertDialog(
            onDismissRequest = { showCheckoutModal = false },
            title = {
                Text("Checkout Stripe API", fontWeight = FontWeight.Bold)
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Iniciando pagamento seguro com a API Stripe...",
                        fontSize = 13.sp
                    )
                    Text(
                        text = "Email: $userEmail\nModalidade: ${if (selectedCycle == "anual") "Anual (R$ 249,00/ano)" else "Mensal (R$ 29,90/mês)"}",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = primaryCol
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        showCheckoutModal = false
                        Toast.makeText(context, "Conectando ao serviço de pagamento Stripe...", Toast.LENGTH_SHORT).show()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = primaryCol)
                ) {
                    Text("Prosseguir para Pagamento")
                }
            },
            dismissButton = {
                TextButton(onClick = { showCheckoutModal = false }) {
                    Text("Cancelar")
                }
            }
        )
    }
}

@Composable
private fun BenefitRow(
    icon: ImageVector,
    title: String,
    isDark: Boolean
) {
    val textPrimary = if (isDark) Color.White else Color(0xFF1E293B)
    val iconTint = if (isDark) Color(0xFF2DD4BF) else Color(0xFF129E91)

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(if (isDark) Color(0xFF132D3E) else Color(0xFFE0F2FE)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = iconTint,
                modifier = Modifier.size(20.dp)
            )
        }

        Text(
            text = title,
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold,
            color = textPrimary,
            modifier = Modifier.weight(1f)
        )

        Icon(
            imageVector = Icons.Default.CheckCircle,
            contentDescription = null,
            tint = Color(0xFF10B981),
            modifier = Modifier.size(18.dp)
        )
    }
}

