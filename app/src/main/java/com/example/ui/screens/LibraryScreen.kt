package com.example.ui.screens

import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.view.Window
import android.widget.Toast
import androidx.compose.animation.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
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
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import coil.compose.AsyncImage
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.DialogWindowProvider
import androidx.core.view.WindowCompat
import com.example.data.supabase.AuthPreferences
import com.example.data.supabase.SupabaseAuthManager
import com.example.util.NetworkUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray

enum class LibraryCategory(
    val id: String,
    val title: String,
    val description: String,
    val icon: ImageVector,
    val primaryColor: Color,
    val secondaryColor: Color
) {
    DOCUMENTOS("documentos", "Documentos", "PGR, GRO, OS NR-01 e políticas", Icons.Default.Description, Color(0xFF0284C7), Color(0xFF0369A1)),
    TREINAMENTOS("treinamentos", "Treinamentos", "Matriz NRs, cronogramas e presenças", Icons.Default.School, Color(0xFFD97706), Color(0xFFB45309)),
    CHECKLIST("checklist", "Checklist", "Inspeções de EPI, extintores e NR-35", Icons.Default.FactCheck, Color(0xFF7C3AED), Color(0xFF6D28D9)),
    GESTAO_RH("gestao_rh", "Gestão RH", "Absenteísmo, atestados e entrega EPI", Icons.Default.People, Color(0xFF2563EB), Color(0xFF1D4ED8)),
    DASHBOARDS("dashboards", "Dashboards", "Indicadores TF/TG e gráficos Excel", Icons.Default.BarChart, Color(0xFF059669), Color(0xFF047857)),
    QUALIDADE("qualidade", "Qualidade", "RNC, Causa Raiz e Planos 5W2H", Icons.Default.WorkspacePremium, Color(0xFFE11D48), Color(0xFFBE123C)),
    ESTUDOS("estudos", "Estudos", "AET Ergonômica e Laudos Técnicos", Icons.Default.MenuBook, Color(0xFF4F46E5), Color(0xFF4338CA)),
    EMERGENCIAS("emergencias", "Emergências", "PAE, Brigada e Simulado", Icons.Default.Warning, Color(0xFFDC2626), Color(0xFFB91C1C)),
    OUTROS("outros", "Outros", "Calculadora CIPA/SESMT e FISPQ", Icons.Default.FolderZip, Color(0xFF64748B), Color(0xFF475569))
}

data class LibraryItem(
    val id: String,
    val title: String,
    val description: String,
    val category: LibraryCategory,
    val fileFormat: String, // XLSX, PDF, DOCX
    val fileSize: String,
    val downloadsCount: String,
    val rating: String = "4.9",
    val link: String = "",
    val coverImage: String = "",
    val pages: Int = 0,
    val sigla: String = "",
    val password: String = ""
)

fun parseLibraryCategory(rawCat: String): LibraryCategory {
    val norm = rawCat.trim().lowercase()
    return LibraryCategory.entries.firstOrNull { 
        it.id.lowercase() == norm || 
        it.title.lowercase() == norm || 
        it.name.lowercase() == norm ||
        norm.contains(it.id.lowercase())
    } ?: LibraryCategory.OUTROS
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LibraryScreen(
    isDark: Boolean = false,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val isOnline = remember { NetworkUtils.isNetworkAvailable(context) }
    var searchQuery by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf<LibraryCategory?>(null) }

    var itemsList by remember { mutableStateOf<List<LibraryItem>>(emptyList()) }
    var isLoading by remember { mutableStateOf(true) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var reloadTrigger by remember { mutableIntStateOf(0) }
    var selectedDetailItem by remember { mutableStateOf<LibraryItem?>(null) }

    val bgCol = if (isDark) Color(0xFF0F172A) else Color(0xFFF8FAFC)
    val surfaceCol = if (isDark) Color(0xFF1E293B) else Color.White
    val borderCol = if (isDark) Color(0xFF334155) else Color(0xFFE2E8F0)
    val textPrimary = if (isDark) Color.White else Color(0xFF0F172A)
    val textSecondary = if (isDark) Color(0xFF94A3B8) else Color(0xFF64748B)
    val primaryCol = if (isDark) Color(0xFF2DD4BF) else Color(0xFF129E91)

    // Synchronize window status bar & navigation bar colors with topbar background
    val view = LocalView.current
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

    LaunchedEffect(reloadTrigger) {
        if (!isOnline) {
            isLoading = false
            return@LaunchedEffect
        }

        isLoading = true
        errorMessage = null
        withContext(Dispatchers.IO) {
            try {
                val authPrefs = AuthPreferences(context)
                val authManager = SupabaseAuthManager(authPrefs)
                var session = authPrefs.loadSession()
                val baseUrl = session.supabaseUrl.trimEnd('/')
                val anonKey = session.supabaseAnonKey.trim()

                if (!baseUrl.startsWith("https://") || anonKey.isBlank() || session.isOfflineMode) {
                    withContext(Dispatchers.Main) {
                        errorMessage = "Faça login com uma conta online para acessar a Biblioteca."
                        isLoading = false
                    }
                    return@withContext
                }

                if (session.accessToken.isBlank()) {
                    if (authManager.refreshTokenBlocking()) {
                        session = authPrefs.loadSession()
                    }
                }
                var userToken = session.accessToken.trim()
                if (userToken.isBlank()) {
                    withContext(Dispatchers.Main) {
                        errorMessage = "Sessão expirada. Faça login novamente."
                        isLoading = false
                    }
                    return@withContext
                }

                val client = OkHttpClient.Builder().build()
                fun executeLibraryRequest(token: String) = client.newCall(
                    Request.Builder()
                        .url("$baseUrl/rest/v1/library_files?select=*&order=name.asc")
                        .addHeader("apikey", anonKey)
                        .addHeader("Authorization", "Bearer $token")
                        .get()
                        .build()
                ).execute()

                var response = executeLibraryRequest(userToken)
                if (response.code == 401) {
                    response.close()
                    if (authManager.refreshTokenBlocking()) {
                        userToken = authPrefs.loadSession().accessToken.trim()
                        if (userToken.isNotBlank()) {
                            response = executeLibraryRequest(userToken)
                        }
                    }
                }
                response.use { finalResp ->
                if (finalResp.isSuccessful) {
                    val responseBody = finalResp.body?.string() ?: "[]"
                    val jsonArray = JSONArray(responseBody)
                    val fetchedItems = mutableListOf<LibraryItem>()
                    for (i in 0 until jsonArray.length()) {
                        val obj = jsonArray.getJSONObject(i)
                        val enabled = if (obj.has("enabled")) obj.optBoolean("enabled", true) else true
                        if (!enabled) continue

                        val id = obj.optString("id", i.toString())
                        val name = obj.optString("name", obj.optString("title", "Documento"))
                        val description = obj.optString("description", "")
                        val link = obj.optString("link", "")
                        val fileSize = obj.optString("file_size", "1.0 MB")
                        val fileFormat = obj.optString("file_format", "PDF")
                        val pages = obj.optInt("pages", 0)
                        val coverImage = obj.optString("cover_image", obj.optString("cover", ""))
                        val categoryRaw = obj.optString("category", "outros")
                        val sigla = obj.optString("sigla", "")
                        val password = obj.optString("password", "")

                        val category = parseLibraryCategory(categoryRaw)

                        fetchedItems.add(
                            LibraryItem(
                                id = id,
                                title = name,
                                description = description,
                                category = category,
                                fileFormat = fileFormat.ifBlank { "PDF" }.uppercase(),
                                fileSize = fileSize.ifBlank { "1.0 MB" },
                                downloadsCount = if (pages > 0) "$pages pág." else "Disponível",
                                link = link,
                                coverImage = coverImage,
                                pages = pages,
                                sigla = sigla,
                                password = password
                            )
                        )
                    }
                    withContext(Dispatchers.Main) {
                        itemsList = fetchedItems
                        isLoading = false
                    }
                } else {
                    withContext(Dispatchers.Main) {
                        errorMessage = "Não é possível conectar."
                        isLoading = false
                    }
                }
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    errorMessage = "Não é possível conectar."
                    isLoading = false
                }
            }
        }
    }

    // Filtered items based on active category and search query
    val filteredItems = remember(itemsList, searchQuery, selectedCategory) {
        itemsList.filter { item ->
            val matchesCategory = (selectedCategory == null || item.category == selectedCategory)
            val matchesQuery = searchQuery.isBlank() ||
                    item.title.contains(searchQuery, ignoreCase = true) ||
                    item.description.contains(searchQuery, ignoreCase = true) ||
                    item.category.title.contains(searchQuery, ignoreCase = true)
            matchesCategory && matchesQuery
        }
    }

    val allCategories = remember { LibraryCategory.entries.toTypedArray() }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(bgCol)
    ) {
        if (selectedDetailItem != null) {
            val detailItem = selectedDetailItem!!
            FileDetailScreen(
                item = detailItem,
                isDark = isDark,
                onDismiss = { selectedDetailItem = null },
                onDownload = {
                    if (detailItem.link.isNotBlank() && detailItem.link.startsWith("https://", ignoreCase = true)) {
                        try {
                            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(detailItem.link))
                            context.startActivity(intent)
                            Toast.makeText(context, "Baixando arquivo: ${detailItem.title}", Toast.LENGTH_SHORT).show()
                        } catch (e: Exception) {
                            Toast.makeText(context, "Não foi possível abrir o link do arquivo.", Toast.LENGTH_LONG).show()
                        }
                    } else {
                        Toast.makeText(context, "Link seguro (HTTPS) do arquivo não cadastrado.", Toast.LENGTH_LONG).show()
                    }
                }
            )
        } else {
            Column(
                modifier = Modifier.fillMaxSize()
            ) {
        // Modern Top App Bar extending into status bar
        Surface(
            modifier = Modifier.fillMaxWidth(),
            color = surfaceCol,
            shadowElevation = 1.dp
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(if (isDark) Color(0xFF334155) else Color(0xFFF1F5F9))
                    .clickable {
                        if (selectedCategory != null) {
                            selectedCategory = null
                        } else {
                            onDismiss()
                        }
                    },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Voltar",
                    tint = primaryCol,
                    modifier = Modifier.size(20.dp)
                )
            }

            Spacer(modifier = Modifier.width(14.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (selectedCategory != null) selectedCategory!!.title else "Biblioteca SST & Planilhas",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = if (selectedCategory != null)
                        "${selectedCategory!!.description} • Selecione um arquivo para baixar"
                    else
                        "Modelos, checklists e planilhas SST disponíveis",
                    fontSize = 11.5.sp,
                    color = textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }

    HorizontalDivider(color = borderCol)

        // Search bar
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp)
        ) {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = {
                    Text(
                        text = if (selectedCategory != null)
                            "Buscar em ${selectedCategory!!.title}..."
                        else
                            "Buscar planilha, modelo ou checklist...",
                        fontSize = 13.sp,
                        color = textSecondary
                    )
                },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Default.Search,
                        contentDescription = "Buscar",
                        tint = textSecondary,
                        modifier = Modifier.size(20.dp)
                    )
                },
                trailingIcon = if (searchQuery.isNotEmpty()) {
                    {
                        IconButton(onClick = { searchQuery = "" }) {
                            Icon(Icons.Default.Clear, contentDescription = "Limpar", tint = textSecondary)
                        }
                    }
                } else null,
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = surfaceCol,
                    unfocusedContainerColor = surfaceCol,
                    focusedBorderColor = primaryCol,
                    unfocusedBorderColor = borderCol
                )
            )
        }

        if (!isOnline) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp),
                shape = RoundedCornerShape(12.dp),
                color = if (isDark) Color(0xFF450A0A) else Color(0xFFFEF2F2),
                border = BorderStroke(1.dp, if (isDark) Color(0xFF991B1B) else Color(0xFFFCA5A5))
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.WifiOff,
                        contentDescription = "Sem internet",
                        tint = if (isDark) Color(0xFFF87171) else Color(0xFFDC2626),
                        modifier = Modifier.size(22.dp)
                    )
                    Text(
                        text = "Não é possível conectar.",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = if (isDark) Color(0xFFFCA5A5) else Color(0xFF991B1B),
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // Active Category Indicator when inside a specific category
        if (selectedCategory != null) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "${filteredItems.size} disponíveis",
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = primaryCol
                )
            }

            Spacer(modifier = Modifier.height(6.dp))
        }

        if (isLoading) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    CircularProgressIndicator(color = primaryCol)
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = "Carregando biblioteca...",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium,
                        color = textSecondary
                    )
                }
            }
        } else if (errorMessage != null && itemsList.isEmpty()) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        imageVector = Icons.Default.CloudOff,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(48.dp)
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = errorMessage!!,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium,
                        color = textSecondary,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Button(
                        onClick = { reloadTrigger++ },
                        colors = ButtonDefaults.buttonColors(containerColor = primaryCol)
                    ) {
                        Text("Tentar Novamente", fontWeight = FontWeight.Bold)
                    }
                }
            }
        } else {
            // VIEW 1: SECTIONS GRID VIEW (When selectedCategory == null AND searchQuery is blank)
            if (selectedCategory == null && searchQuery.isBlank()) {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Seções da Biblioteca",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = textPrimary
                        )
                        Text(
                            text = "${itemsList.size} arquivos no total",
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = textSecondary
                        )
                    }

                    LazyVerticalGrid(
                        columns = GridCells.Fixed(2),
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 160.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        items(allCategories, key = { it.id }) { category ->
                            val count = itemsList.count { it.category == category }
                            CategoryGridCard(
                                category = category,
                                itemCount = count,
                                isDark = isDark,
                                onClick = { selectedCategory = category }
                            )
                        }
                    }
                }
            } else {
                // VIEW 2: CATEGORY ITEMS DOWNLOAD GRID (When inside a category or searching)
                if (filteredItems.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(
                                imageVector = Icons.Default.FolderOff,
                                contentDescription = null,
                                tint = textSecondary,
                                modifier = Modifier.size(48.dp)
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            Text(
                                text = if (itemsList.isEmpty()) "Nenhum arquivo cadastrado" else "Nenhum arquivo encontrado",
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold,
                                color = textPrimary
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = if (itemsList.isEmpty())
                                    "Nenhum documento disponível no momento."
                                else
                                    "Tente buscar por outro termo ou escolha outra categoria.",
                                fontSize = 12.sp,
                                color = textSecondary,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(horizontal = 24.dp)
                            )
                            if (itemsList.isEmpty()) {
                                Spacer(modifier = Modifier.height(16.dp))
                                Button(
                                    onClick = { reloadTrigger++ },
                                    colors = ButtonDefaults.buttonColors(containerColor = primaryCol)
                                ) {
                                    Text("Atualizar", fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                } else {
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(2),
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 10.dp, bottom = 160.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        items(filteredItems, key = { it.id }) { item ->
                            DownloadableItemCard(
                                item = item,
                                isDark = isDark,
                                onViewDetail = {
                                    selectedDetailItem = item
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

/**
 * Category Card for the 2-per-row main Sections Grid.
 * Shows image/banner above with background gradient and icon, and title below.
 */
@Composable
private fun CategoryGridCard(
    category: LibraryCategory,
    itemCount: Int,
    isDark: Boolean,
    onClick: () -> Unit
) {
    val cardBg = if (isDark) Color(0xFF1E293B) else Color.White
    val borderCol = if (isDark) Color(0xFF334155) else Color(0xFFE2E8F0)
    val textPrimary = if (isDark) Color.White else Color(0xFF0F172A)
    val textSecondary = if (isDark) Color(0xFF94A3B8) else Color(0xFF64748B)

    Card(
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .height(170.dp),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = cardBg),
        border = BorderStroke(1.dp, borderCol),
        elevation = CardDefaults.cardElevation(0.dp)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Image / Cover Banner Top (~110.dp)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(110.dp)
                    .background(
                        brush = Brush.linearGradient(
                            colors = listOf(
                                category.primaryColor,
                                category.secondaryColor
                            )
                        )
                    )
                    .padding(10.dp)
            ) {
                // Background Translucent Decorative Icon
                Icon(
                    imageVector = category.icon,
                    contentDescription = null,
                    tint = Color.White.copy(alpha = 0.20f),
                    modifier = Modifier
                        .size(80.dp)
                        .align(Alignment.CenterEnd)
                        .offset(x = 12.dp, y = 12.dp)
                )

                // Glassmorphism Main Category Icon Container (Center Left)
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color.White.copy(alpha = 0.25f))
                        .border(1.dp, Color.White.copy(alpha = 0.4f), RoundedCornerShape(12.dp))
                        .align(Alignment.CenterStart),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = category.icon,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(24.dp)
                    )
                }

                // File Count Badge (Top Right)
                Surface(
                    modifier = Modifier.align(Alignment.TopEnd),
                    shape = RoundedCornerShape(8.dp),
                    color = Color.Black.copy(alpha = 0.35f)
                ) {
                    Text(
                        text = "$itemCount disponíveis",
                        color = Color.White,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                    )
                }
            }

            // Category Name & Details Below (~60.dp)
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.Center
            ) {
                Text(
                    text = category.title,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = category.description,
                    fontSize = 11.sp,
                    color = textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

/**
 * Downloadable Item Card in 2-column grid when browsing a category.
 * Displays clean cover preview image top, title below, format beside size, and Visualizar button.
 */
@Composable
private fun DownloadableItemCard(
    item: LibraryItem,
    isDark: Boolean,
    onViewDetail: () -> Unit
) {
    val cardBg = if (isDark) Color(0xFF1E293B) else Color.White
    val borderCol = if (isDark) Color(0xFF334155) else Color(0xFFE2E8F0)
    val textPrimary = if (isDark) Color.White else Color(0xFF0F172A)
    val textSecondary = if (isDark) Color(0xFF94A3B8) else Color(0xFF64748B)

    val formatBadgeColor = when (item.fileFormat.uppercase()) {
        "XLSX" -> Color(0xFF16A34A)
        "PDF" -> Color(0xFFDC2626)
        "DOCX" -> Color(0xFF2563EB)
        else -> Color(0xFFD97706)
    }

    Card(
        onClick = onViewDetail,
        modifier = Modifier
            .fillMaxWidth()
            .height(245.dp),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = cardBg),
        border = BorderStroke(1.dp, borderCol),
        elevation = CardDefaults.cardElevation(0.dp)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Clean Image / Cover Preview Top (~100.dp) - No overlays!
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(100.dp)
                    .background(
                        brush = Brush.linearGradient(
                            colors = listOf(
                                item.category.primaryColor,
                                item.category.secondaryColor
                            )
                        )
                    )
            ) {
                if (item.coverImage.isNotBlank() && item.coverImage.startsWith("https://", ignoreCase = true)) {
                    AsyncImage(
                        model = item.coverImage,
                        contentDescription = item.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    // Clean Background Icon
                    Icon(
                        imageVector = item.category.icon,
                        contentDescription = null,
                        tint = Color.White.copy(alpha = 0.25f),
                        modifier = Modifier
                            .size(64.dp)
                            .align(Alignment.Center)
                    )
                }
            }

            // Content Body Below
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(10.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text(
                        text = item.title,
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = textPrimary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        lineHeight = 16.sp
                    )

                    Spacer(modifier = Modifier.height(6.dp))

                    // Format only alongside file size
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(4.dp),
                            color = formatBadgeColor.copy(alpha = 0.12f)
                        ) {
                            Text(
                                text = item.fileFormat,
                                fontSize = 9.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = formatBadgeColor,
                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.5.dp)
                            )
                        }
                        Text(
                            text = "•",
                            fontSize = 10.sp,
                            color = textSecondary
                        )
                        Text(
                            text = item.fileSize,
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Medium,
                            color = textSecondary
                        )
                    }
                }

                Button(
                    onClick = onViewDetail,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(36.dp),
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = item.category.primaryColor
                    )
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Visibility,
                            contentDescription = "Visualizar",
                            modifier = Modifier.size(15.dp)
                        )
                        Text(
                            text = "Visualizar",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}

/**
 * Screen / Dialog displaying specific file details with 16:9 image and Baixar button.
 */
@Composable
private fun FileDetailScreen(
    item: LibraryItem,
    isDark: Boolean,
    onDismiss: () -> Unit,
    onDownload: () -> Unit
) {
    val bgCol = if (isDark) Color(0xFF0F172A) else Color(0xFFF8FAFC)
    val surfaceCol = if (isDark) Color(0xFF1E293B) else Color.White
    val borderCol = if (isDark) Color(0xFF334155) else Color(0xFFE2E8F0)
    val textPrimary = if (isDark) Color.White else Color(0xFF0F172A)
    val textSecondary = if (isDark) Color(0xFF94A3B8) else Color(0xFF64748B)
    val primaryCol = if (isDark) Color(0xFF2DD4BF) else Color(0xFF129E91)

    val formatBadgeColor = when (item.fileFormat.uppercase()) {
        "XLSX" -> Color(0xFF16A34A)
        "PDF" -> Color(0xFFDC2626)
        "DOCX" -> Color(0xFF2563EB)
        else -> Color(0xFFD97706)
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(bgCol)
    ) {
        Column(
            modifier = Modifier.fillMaxSize()
        ) {
            // Top Bar
            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = surfaceCol,
                shadowElevation = 1.dp
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (isDark) Color(0xFF334155) else Color(0xFFF1F5F9))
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

                    Spacer(modifier = Modifier.width(14.dp))

                    Text(
                        text = "Detalhes do Arquivo",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            HorizontalDivider(color = borderCol)

            // Scrollable Content Body
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // 16:9 Aspect Ratio Image Container
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(16f / 9f)
                        .clip(RoundedCornerShape(16.dp))
                        .background(
                            brush = Brush.linearGradient(
                                colors = listOf(
                                    item.category.primaryColor,
                                    item.category.secondaryColor
                                )
                            )
                        )
                        .border(1.dp, borderCol, RoundedCornerShape(16.dp))
                ) {
                    if (item.coverImage.isNotBlank() && item.coverImage.startsWith("https://", ignoreCase = true)) {
                        AsyncImage(
                            model = item.coverImage,
                            contentDescription = item.title,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = item.category.icon,
                                contentDescription = null,
                                tint = Color.White.copy(alpha = 0.85f),
                                modifier = Modifier.size(72.dp)
                            )
                        }
                    }
                }

                // Category & Format Badges Row
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = item.category.primaryColor.copy(alpha = 0.15f),
                        border = BorderStroke(1.dp, item.category.primaryColor.copy(alpha = 0.3f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = item.category.icon,
                                contentDescription = null,
                                tint = item.category.primaryColor,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = item.category.title,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = item.category.primaryColor
                            )
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = formatBadgeColor.copy(alpha = 0.15f),
                        border = BorderStroke(1.dp, formatBadgeColor.copy(alpha = 0.3f))
                    ) {
                        Text(
                            text = item.fileFormat,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = formatBadgeColor,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                        )
                    }
                }

                // Title
                Text(
                    text = item.title,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    color = textPrimary,
                    lineHeight = 26.sp
                )

                // All File Metadata Details Card
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = surfaceCol),
                    border = BorderStroke(1.dp, borderCol)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = "INFORMAÇÕES DO ARQUIVO",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = textSecondary,
                            letterSpacing = 0.8.sp
                        )

                        HorizontalDivider(color = borderCol)

                        FileDetailRow(label = "Formato do Arquivo", value = item.fileFormat, isDark = isDark)
                        FileDetailRow(label = "Tamanho do Arquivo", value = item.fileSize, isDark = isDark)
                        FileDetailRow(label = "Categoria / Seção", value = item.category.title, isDark = isDark)
                        FileDetailRow(label = "Status / Páginas", value = item.downloadsCount, isDark = isDark)

                        if (item.sigla.isNotBlank()) {
                            FileDetailRow(label = "Sigla", value = item.sigla, isDark = isDark)
                        }

                        if (item.password.isNotBlank()) {
                            FileDetailRow(label = "Senha de Acesso", value = item.password, isDark = isDark)
                        }
                    }
                }

                // Description Card
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = surfaceCol),
                    border = BorderStroke(1.dp, borderCol)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "DESCRIÇÃO DO CONTEÚDO",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = textSecondary,
                            letterSpacing = 0.8.sp
                        )

                        HorizontalDivider(color = borderCol)

                        Text(
                            text = if (item.description.isNotBlank()) item.description else "Nenhuma descrição detalhada informada para este documento.",
                            fontSize = 13.5.sp,
                            color = textPrimary,
                            lineHeight = 20.sp
                        )
                    }
                }

                Spacer(modifier = Modifier.height(24.dp))
            }

            // Fixed Bottom Bar with Download Button
            val navBarHeight = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
            val safeBottomSpacing = maxOf(navBarHeight + 24.dp, 76.dp)

            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = surfaceCol,
                shadowElevation = 8.dp
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 24.dp, end = 24.dp, top = 12.dp, bottom = 4.dp)
                    ) {
                        Button(
                            onClick = onDownload,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(44.dp),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = item.category.primaryColor
                            )
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Download,
                                    contentDescription = "Baixar",
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = "Baixar",
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(safeBottomSpacing))
                }
            }
        }
    }
}

@Composable
private fun FileDetailRow(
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
            fontSize = 12.5.sp,
            color = if (isDark) Color(0xFF94A3B8) else Color(0xFF64748B)
        )
        Text(
            text = value,
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold,
            color = if (isDark) Color.White else Color(0xFF0F172A)
        )
    }
}

private fun getSampleLibraryData(): List<LibraryItem> {
    return listOf(
        // 1. DOCUMENTOS
        LibraryItem(
            id = "doc-1",
            title = "Modelo Completo de PGR e GRO 2026",
            description = "Estrutura completa para elaboração do Programa de Gerenciamento de Riscos com matriz 5x5 e inventário automatizado.",
            category = LibraryCategory.DOCUMENTOS,
            fileFormat = "XLSX",
            fileSize = "3.4 MB",
            downloadsCount = "2.8k"
        ),
        LibraryItem(
            id = "doc-2",
            title = "Manual de Políticas e Regras Gerais de SST",
            description = "Diretrizes organizacionais e código de conduta em segurança para integração de novos colaboradores.",
            category = LibraryCategory.DOCUMENTOS,
            fileFormat = "PDF",
            fileSize = "1.8 MB",
            downloadsCount = "1.4k"
        ),
        LibraryItem(
            id = "doc-3",
            title = "Modelo de Ordem de Serviço por Função (NR-01)",
            description = "Documento oficial de orientação de riscos, obrigações e procedimentos operacionais padronizados.",
            category = LibraryCategory.DOCUMENTOS,
            fileFormat = "DOCX",
            fileSize = "850 KB",
            downloadsCount = "3.1k"
        ),

        // 2. TREINAMENTOS
        LibraryItem(
            id = "tr-1",
            title = "Matriz de Capacitação e Validade de NRs",
            description = "Planilha automatizada para gestão do cronograma, carga horária e vencimento de treinamentos obrigatórios.",
            category = LibraryCategory.TREINAMENTOS,
            fileFormat = "XLSX",
            fileSize = "2.1 MB",
            downloadsCount = "4.2k"
        ),
        LibraryItem(
            id = "tr-2",
            title = "Lista de Presença e Registro de Integração",
            description = "Formulário editável para coleta de assinaturas, grade curricular e dados do instrutor.",
            category = LibraryCategory.TREINAMENTOS,
            fileFormat = "PDF",
            fileSize = "620 KB",
            downloadsCount = "2.5k"
        ),
        LibraryItem(
            id = "tr-3",
            title = "Plano Anual de Treinamentos de Segurança",
            description = "Cronograma de metas, planejamento financeiro e calendário mensal de treinamentos NRs por setor.",
            category = LibraryCategory.TREINAMENTOS,
            fileFormat = "XLSX",
            fileSize = "1.4 MB",
            downloadsCount = "1.9k"
        ),

        // 3. CHECKLIST
        LibraryItem(
            id = "chk-1",
            title = "Checklist de Inspeção Diária de EPI e EPC",
            description = "Lista de verificação tática para inspeção visual de EPIs, condições de higienização e higidez dos equipamentos.",
            category = LibraryCategory.CHECKLIST,
            fileFormat = "XLSX",
            fileSize = "1.2 MB",
            downloadsCount = "5.1k"
        ),
        LibraryItem(
            id = "chk-2",
            title = "Checklist de Extintores e Iluminação de Emergência",
            description = "Roteiro de vistoria periódica para manômetros, lacres, acesso e teste de carga dos extintores.",
            category = LibraryCategory.CHECKLIST,
            fileFormat = "XLSX",
            fileSize = "980 KB",
            downloadsCount = "3.8k"
        ),
        LibraryItem(
            id = "chk-3",
            title = "Vistoria de Canteiro e Trabalho em Altura (NR-35)",
            description = "Inspeção preventiva para linhas de vida, cinto paraquedista, pontos de ancoragem e andaimes.",
            category = LibraryCategory.CHECKLIST,
            fileFormat = "XLSX",
            fileSize = "1.6 MB",
            downloadsCount = "2.7k"
        ),

        // 4. GESTÃO RH
        LibraryItem(
            id = "rh-1",
            title = "Controle de Absenteísmo e Atestados Médicos",
            description = "Dashboard dinâmico com consolidação de faltas por CID, setores mais afetados e taxa de frequência.",
            category = LibraryCategory.GESTAO_RH,
            fileFormat = "XLSX",
            fileSize = "2.8 MB",
            downloadsCount = "1.7k"
        ),
        LibraryItem(
            id = "rh-2",
            title = "Ficha Individual de Controle e Entrega de EPI",
            description = "Termo de responsabilidade editável para guarda, uso correto e devolução de EPIs conforme NR-06.",
            category = LibraryCategory.GESTAO_RH,
            fileFormat = "XLSX",
            fileSize = "1.1 MB",
            downloadsCount = "6.3k"
        ),
        LibraryItem(
            id = "rh-3",
            title = "Matriz de Riscos Ocupacionais x Cargos e Salários",
            description = "Mapeamento para RH e SST vinculando cargos, agentes nocivos e exames necessários para eSocial.",
            category = LibraryCategory.GESTAO_RH,
            fileFormat = "XLSX",
            fileSize = "1.9 MB",
            downloadsCount = "2.2k"
        ),

        // 5. DASHBOARDS
        LibraryItem(
            id = "dash-1",
            title = "Dashboard Executivo de Indicadores SST",
            description = "Painel consolidado em Excel com gráficos interativos de acidentes, Taxa de Frequência (TF) e Gravidade (TG).",
            category = LibraryCategory.DASHBOARDS,
            fileFormat = "XLSX",
            fileSize = "4.2 MB",
            downloadsCount = "3.9k"
        ),
        LibraryItem(
            id = "dash-2",
            title = "Painel Gerencial de Controle de Exames ASO",
            description = "Monitoramento visual de exames vencidos, a vencer em 30 dias e percentual de aptidões por unidade.",
            category = LibraryCategory.DASHBOARDS,
            fileFormat = "XLSX",
            fileSize = "2.3 MB",
            downloadsCount = "2.4k"
        ),
        LibraryItem(
            id = "dash-3",
            title = "Dashboard de Medidas Corretivas e Planos 5W2H",
            description = "Acompanhamento em tempo real do status de execução, orçamento e responsáveis das ações prevencionistas.",
            category = LibraryCategory.DASHBOARDS,
            fileFormat = "XLSX",
            fileSize = "3.1 MB",
            downloadsCount = "1.8k"
        ),

        // 6. QUALIDADE
        LibraryItem(
            id = "qual-1",
            title = "Relatório de Não Conformidade (RNC) e Causa Raiz",
            description = "Formulário padronizado com metodologia dos 5 Porquês e Diagrama de Ishikawa para investigação.",
            category = LibraryCategory.QUALIDADE,
            fileFormat = "XLSX",
            fileSize = "1.5 MB",
            downloadsCount = "2.1k"
        ),
        LibraryItem(
            id = "qual-2",
            title = "Plano de Ação 5W2H SST & Meio Ambiente",
            description = "Matriz tática para definição clara de O Quê, Por Quê, Onde, Quando, Quem, Como e Quanto Custa.",
            category = LibraryCategory.QUALIDADE,
            fileFormat = "XLSX",
            fileSize = "1.3 MB",
            downloadsCount = "3.5k"
        ),
        LibraryItem(
            id = "qual-3",
            title = "Matriz de Qualificação de Fornecedores de EPI",
            description = "Tabela de avaliação técnica de fornecedores, verificação de CAs ativos e durabilidade dos produtos.",
            category = LibraryCategory.QUALIDADE,
            fileFormat = "XLSX",
            fileSize = "1.7 MB",
            downloadsCount = "1.2k"
        ),

        // 7. ESTUDOS
        LibraryItem(
            id = "est-1",
            title = "Modelo de Análise Ergonômica do Trabalho (AET)",
            description = "Roteiro completo de avaliação postural (REBA/RULA), organização do trabalho e recomendações ergonômicas.",
            category = LibraryCategory.ESTUDOS,
            fileFormat = "DOCX",
            fileSize = "3.8 MB",
            downloadsCount = "1.6k"
        ),
        LibraryItem(
            id = "est-2",
            title = "Estudo de Carga de Incêndio e Riscos Ambientais",
            description = "Cálculo de megajoules por metro quadrado para determinação de sistemas de proteção contra incêndio.",
            category = LibraryCategory.ESTUDOS,
            fileFormat = "PDF",
            fileSize = "2.6 MB",
            downloadsCount = "1.1k"
        ),
        LibraryItem(
            id = "est-3",
            title = "Modelo de Laudo de Avaliação de Ruído e Calor",
            description = "Relatório quantitativo com methodologies NBR/NHO para dosimetria de ruído e IBUTG de calor.",
            category = LibraryCategory.ESTUDOS,
            fileFormat = "DOCX",
            fileSize = "2.9 MB",
            downloadsCount = "2.0k"
        ),

        // 8. EMERGÊNCIAS
        LibraryItem(
            id = "emg-1",
            title = "Plano de Ação de Emergência (PAE)",
            description = "Procedimentos de resposta rápida, atribuições da brigada, rotas de fuga e acionamento do resgate.",
            category = LibraryCategory.EMERGENCIAS,
            fileFormat = "DOCX",
            fileSize = "3.2 MB",
            downloadsCount = "2.9k"
        ),
        LibraryItem(
            id = "emg-2",
            title = "Ficha e Relatório de Simulado de Evacuação",
            description = "Aferição de tempo de resposta, falhas nos alarmes e nível de preparação dos colaboradores no exercício.",
            category = LibraryCategory.EMERGENCIAS,
            fileFormat = "XLSX",
            fileSize = "1.0 MB",
            downloadsCount = "1.8k"
        ),
        LibraryItem(
            id = "emg-3",
            title = "Guia Ilustrado de Primeiros Socorros no Trabalho",
            description = "Cartilha com instruções passo a passo para queimaduras, engasgo, fraturas e suporte básico de vida.",
            category = LibraryCategory.EMERGENCIAS,
            fileFormat = "PDF",
            fileSize = "1.5 MB",
            downloadsCount = "4.0k"
        ),

        // 9. OUTROS
        LibraryItem(
            id = "out-1",
            title = "Calculadora de Dimensionamento de CIPA e SESMT",
            description = "Ferramenta em Excel que indica quantidade de membros efetivos e suplentes segundo o CNAE e quadro de pessoal.",
            category = LibraryCategory.OUTROS,
            fileFormat = "XLSX",
            fileSize = "2.0 MB",
            downloadsCount = "5.8k"
        ),
        LibraryItem(
            id = "out-2",
            title = "Tabela de Compatibilidade de Produtos Químicos",
            description = "Guia visual para estocagem segura e prevenção de reações de incompabilidade em depósitos.",
            category = LibraryCategory.OUTROS,
            fileFormat = "PDF",
            fileSize = "1.4 MB",
            downloadsCount = "2.3k"
        ),
        LibraryItem(
            id = "out-3",
            title = "Caixa de Sugestões e Melhorias Continuas CIPA",
            description = "Formulário impresso/digital para envio de ideias de segurança por parte dos colaboradores.",
            category = LibraryCategory.OUTROS,
            fileFormat = "DOCX",
            fileSize = "750 KB",
            downloadsCount = "1.3k"
        )
    )
}
