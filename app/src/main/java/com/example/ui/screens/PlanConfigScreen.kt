package com.example.ui.screens

import android.app.Activity
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.view.Window
import android.widget.Toast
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
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.DialogWindowProvider
import androidx.core.view.WindowCompat

import com.example.data.supabase.UserPlanInfo

@Composable
fun PlanConfigScreen(
    isDark: Boolean,
    userEmail: String = "priorizesst@gmail.com",
    userName: String = "",
    userPlanInfo: UserPlanInfo = UserPlanInfo(),
    onDismiss: () -> Unit,
    onShowSqlScript: () -> Unit = {}
) {
    val context = LocalContext.current
    val view = LocalView.current
    val scrollState = rememberScrollState()

    var showManageStripeModal by remember { mutableStateOf(false) }

    // Theme Colors matching ProfileScreen exactly
    val bgCol = if (isDark) Color(0xFF0F172A) else Color(0xFFF8FAFC)
    val surfaceCol = if (isDark) Color(0xFF1E293B) else Color.White
    val surfaceVariantCol = if (isDark) Color(0xFF334155) else Color(0xFFF1F5F9)
    val dividerCol = if (isDark) Color(0xFF334155) else Color(0xFFE2E8F0)
    val borderCol = if (isDark) Color(0xFF334155) else Color(0xFFE2E8F0)
    val textPrimary = if (isDark) Color.White else Color(0xFF1E293B)
    val textSecondary = if (isDark) Color(0xFF94A3B8) else Color(0xFF64748B)
    val primaryCol = if (isDark) Color(0xFF2DD4BF) else Color(0xFF129E91)
    val greenCol = if (isDark) Color(0xFF10B981) else Color(0xFF059669)
    val badgeBg = if (isDark) Color(0xFF132D2E) else Color(0xFFE5F4F1)
    val badgeBorder = if (isDark) Color(0xFF225E59) else Color(0xFFB2DFD6)
    val badgeText = if (isDark) Color(0xFF2DD4BF) else Color(0xFF129E91)

    // Synchronize window status bar & navigation bar colors with topbar background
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
            w.statusBarColor = surfaceCol.toArgb()
            w.navigationBarColor = bgCol.toArgb()
            WindowCompat.getInsetsController(w, w.decorView).apply {
                isAppearanceLightStatusBars = !isDark
                isAppearanceLightNavigationBars = !isDark
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(bgCol)
            .navigationBarsPadding()
    ) {
        // Top bar header matching ProfileScreen exactly (surfaceCol background + statusBarsPadding)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .background(surfaceCol)
                .padding(horizontal = 16.dp, vertical = 16.dp),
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

            Spacer(modifier = Modifier.width(16.dp))

            Text(
                text = "Configurações do Plano",
                color = textPrimary,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.weight(1f)
            )
        }

        HorizontalDivider(color = dividerCol, thickness = 1.dp)

        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(scrollState)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // CARD 1: DETALHES DO PLANO (Exibição apenas)
            Text(
                text = "DETALHES DO PLANO",
                fontSize = 11.sp,
                color = textSecondary,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.sp,
                modifier = Modifier.padding(start = 4.dp)
            )

            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = surfaceCol),
                border = BorderStroke(1.dp, borderCol)
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .background(primaryCol.copy(alpha = 0.15f), CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Stars,
                                    contentDescription = null,
                                    tint = primaryCol,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                            Column {
                                Text(
                                    text = "PLANO PREMIUM",
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = textPrimary
                                )
                                Text(
                                    text = "Assinatura Ativa",
                                    fontSize = 11.sp,
                                    color = textSecondary
                                )
                            }
                        }

                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(20.dp))
                                .background(if (isDark) Color(0xFF064E3B) else Color(0xFFD1FAE5))
                                .border(
                                    1.dp,
                                    if (isDark) Color(0xFF059669) else Color(0xFF34D399),
                                    RoundedCornerShape(20.dp)
                                )
                                .padding(horizontal = 10.dp, vertical = 4.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .size(6.dp)
                                        .clip(CircleShape)
                                        .background(greenCol)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "ATIVO",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = if (isDark) Color(0xFF34D399) else Color(0xFF047857)
                                )
                            }
                        }
                    }

                    HorizontalDivider(color = dividerCol)

                    PlanInfoDetailItem(
                        label = "Nome do Plano",
                        value = "PLANO PREMIUM",
                        isDark = isDark
                    )

                    PlanInfoDetailItem(
                        label = "Status da Assinatura",
                        value = "Ativo",
                        valueColor = greenCol,
                        isDark = isDark
                    )

                    val displayPrice = when {
                        userPlanInfo.paidAmount.isNotBlank() -> {
                            if (userPlanInfo.paidAmount.contains("0,00")) "R$ 0,00" else userPlanInfo.paidAmount
                        }
                        userPlanInfo.manualOverride -> "R$ 0,00"
                        userPlanInfo.planType.equals("anual", ignoreCase = true) -> "R$ 249,00"
                        else -> "R$ 29,90"
                    }
                    PlanInfoDetailItem(
                        label = "Valor do Plano",
                        value = displayPrice,
                        isDark = isDark
                    )

                    val displayCycle = if (userPlanInfo.planType.equals("anual", ignoreCase = true)) "Anual" else "Mensal"
                    PlanInfoDetailItem(
                        label = "Ciclo de Cobrança",
                        value = displayCycle,
                        isDark = isDark
                    )
                }
            }

            // CARD 2: INFORMAÇÕES DE PAGAMENTO E FATURAMENTO
            Text(
                text = "PAGAMENTO E FATURAMENTO",
                fontSize = 11.sp,
                color = textSecondary,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.sp,
                modifier = Modifier.padding(start = 4.dp)
            )

            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = surfaceCol),
                border = BorderStroke(1.dp, borderCol)
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    val cardLast4 = if (userPlanInfo.cardLast4.isNotBlank()) userPlanInfo.cardLast4 else "4242"
                    PlanInfoDetailItem(
                        label = "Final do Cartão",
                        value = "•••• $cardLast4",
                        icon = Icons.Default.CreditCard,
                        isDark = isDark
                    )

                    val billingDateText = if (userPlanInfo.billingDate.isNotBlank() && userPlanInfo.billingDate.lowercase() != "null" && userPlanInfo.billingDate.lowercase() != "none") userPlanInfo.billingDate else "-"
                    PlanInfoDetailItem(
                        label = "Data de Faturamento",
                        value = billingDateText,
                        icon = Icons.Default.CalendarToday,
                        isDark = isDark
                    )
                }
            }

            // BOTÃO GERENCIAR ASSINATURA
            Button(
                onClick = { showManageStripeModal = true },
                colors = ButtonDefaults.buttonColors(containerColor = primaryCol),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Payment,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Gerenciar Assinatura",
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp
                )
            }

            Spacer(modifier = Modifier.height(48.dp))
            Spacer(modifier = Modifier.windowInsetsBottomHeight(WindowInsets.navigationBars))
        }
    }

    // Modal para Gerenciamento do Stripe
    if (showManageStripeModal) {
        AlertDialog(
            onDismissRequest = { showManageStripeModal = false },
            title = {
                Text(
                    text = "Gerenciamento Stripe",
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "O gerenciamento de pagamentos, troca de cartão e cancelamentos é processado com segurança pelo Stripe Portal.",
                        fontSize = 13.sp
                    )
                    Text(
                        text = "Usuário conectado: $userEmail\nPlano: PLANO PREMIUM\nStatus: Ativo",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = primaryCol
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        showManageStripeModal = false
                        Toast.makeText(context, "Redirecionando para o Portal do Cliente Stripe...", Toast.LENGTH_SHORT).show()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = primaryCol)
                ) {
                    Text("Abrir Portal Stripe")
                }
            },
            dismissButton = {
                TextButton(onClick = { showManageStripeModal = false }) {
                    Text("Cancelar")
                }
            }
        )
    }
}

@Composable
private fun PlanInfoDetailItem(
    label: String,
    value: String,
    icon: ImageVector? = null,
    valueColor: Color? = null,
    isDark: Boolean
) {
    val textPrimary = if (isDark) Color.White else Color(0xFF1E293B)
    val textSecondary = if (isDark) Color(0xFF94A3B8) else Color(0xFF64748B)

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = textSecondary,
                    modifier = Modifier.size(16.dp)
                )
            }
            Text(
                text = label,
                fontSize = 13.sp,
                color = textSecondary,
                fontWeight = FontWeight.Medium
            )
        }
        Text(
            text = value,
            fontSize = 13.sp,
            color = valueColor ?: textPrimary,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
private fun StripeIdRow(
    label: String,
    value: String,
    isDark: Boolean,
    context: Context
) {
    val textPrimary = if (isDark) Color.White else Color(0xFF1E293B)
    val textSecondary = if (isDark) Color(0xFF94A3B8) else Color(0xFF64748B)

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = label,
                fontSize = 11.sp,
                color = textSecondary
            )
            Text(
                text = value,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                color = textPrimary
            )
        }

        IconButton(
            onClick = {
                val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                val clip = ClipData.newPlainText(label, value)
                clipboard.setPrimaryClip(clip)
                Toast.makeText(context, "$label copiado!", Toast.LENGTH_SHORT).show()
            },
            modifier = Modifier.size(28.dp)
        ) {
            Icon(
                imageVector = Icons.Default.ContentCopy,
                contentDescription = "Copiar $label",
                tint = textSecondary,
                modifier = Modifier.size(14.dp)
            )
        }
    }
}
