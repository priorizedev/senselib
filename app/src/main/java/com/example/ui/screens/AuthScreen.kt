package com.example.ui.screens

import androidx.compose.animation.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.R
import com.example.data.supabase.AuthPreferences
import com.example.data.supabase.AuthResult
import com.example.data.supabase.SupabaseAuthManager
import com.example.data.supabase.SupabaseConfig
import kotlinx.coroutines.launch

@Composable
fun AuthScreen(
    authPreferences: AuthPreferences,
    authManager: SupabaseAuthManager,
    onAuthSuccess: () -> Unit
) {
    val coroutineScope = rememberCoroutineScope()
    val focusManager = LocalFocusManager.current
    val session by authPreferences.sessionFlow.collectAsState()

    var isLoginTab by remember { mutableStateOf(true) }

    // Form fields
    var nameInput by remember { mutableStateOf("") }
    var emailInput by remember { mutableStateOf("") }
    var passwordInput by remember { mutableStateOf("") }
    var passwordConfirmInput by remember { mutableStateOf("") }

    var isPasswordVisible by remember { mutableStateOf(false) }
    var isPasswordConfirmVisible by remember { mutableStateOf(false) }

    var isLoading by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var successMessage by remember { mutableStateOf<String?>(null) }

    var showConfigDialog by remember { mutableStateOf(false) }
    var urlInput by remember { mutableStateOf(session.supabaseUrl) }
    var keyInput by remember { mutableStateOf(session.supabaseAnonKey) }

    val primaryCol = Color(0xFF129E91)
    val primaryLightCol = Color(0xFF2DD4BF)
    val authBgColor = Color(0xFF151D30)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(authBgColor)
            .clickable(
                interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() },
                indication = null
            ) {
                focusManager.clearFocus()
            }
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Spacer(modifier = Modifier.height(16.dp))

            // App Logo / Sense Pro Logo
            Image(
                painter = painterResource(id = R.drawable.logo_sensepro_ver),
                contentDescription = "Sense Pro Logo",
                modifier = Modifier
                    .size(90.dp)
                    .padding(bottom = 4.dp)
            )

            Spacer(modifier = Modifier.height(16.dp))

            Text(
                text = "Sense Pro",
                fontSize = 28.sp,
                fontWeight = FontWeight.ExtraBold,
                color = Color.White,
                letterSpacing = 0.5.sp
            )

            Text(
                text = "Sistema de Gestão Integrada",
                fontSize = 13.sp,
                color = Color(0xFF94A3B8),
                fontWeight = FontWeight.Medium,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(28.dp))

            // Auth Card
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = Color(0xFF1E293B)),
                border = BorderStroke(1.dp, Color(0xFF334155)),
                elevation = CardDefaults.cardElevation(defaultElevation = 8.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    // Tab Selector: Login vs Cadastro
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color(0xFF0F172A))
                            .padding(4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (isLoginTab) primaryCol else Color.Transparent)
                                .clickable {
                                    isLoginTab = true
                                    errorMessage = null
                                    successMessage = null
                                }
                                .padding(vertical = 10.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "Entrar",
                                color = if (isLoginTab) Color.White else Color(0xFF94A3B8),
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (!isLoginTab) primaryCol else Color.Transparent)
                                .clickable {
                                    isLoginTab = false
                                    errorMessage = null
                                    successMessage = null
                                }
                                .padding(vertical = 10.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "Cadastrar-se",
                                color = if (!isLoginTab) Color.White else Color(0xFF94A3B8),
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(24.dp))

                    // Animated form fields
                    AnimatedContent(
                        targetState = isLoginTab,
                        label = "AuthFormAnimation"
                    ) { targetIsLogin ->
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            if (!targetIsLogin) {
                                // Full Name (Cadastro)
                                OutlinedTextField(
                                    value = nameInput,
                                    onValueChange = { nameInput = it },
                                    label = { Text("Nome Completo") },
                                    placeholder = { Text("ex: Rafael Silva") },
                                    leadingIcon = {
                                        Icon(Icons.Default.Person, contentDescription = null, tint = primaryLightCol)
                                    },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Text, imeAction = ImeAction.Next),
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedBorderColor = primaryLightCol,
                                        unfocusedBorderColor = Color(0xFF475569),
                                        focusedLabelColor = primaryLightCol,
                                        unfocusedLabelColor = Color(0xFF94A3B8),
                                        focusedTextColor = Color.White,
                                        unfocusedTextColor = Color.White
                                    ),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }

                            // Email Field
                            OutlinedTextField(
                                value = emailInput,
                                onValueChange = { emailInput = it },
                                label = { Text("E-mail Profissional") },
                                placeholder = { Text("seu@email.com") },
                                leadingIcon = {
                                    Icon(Icons.Default.Email, contentDescription = null, tint = primaryLightCol)
                                },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email, imeAction = ImeAction.Next),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = primaryLightCol,
                                    unfocusedBorderColor = Color(0xFF475569),
                                    focusedLabelColor = primaryLightCol,
                                    unfocusedLabelColor = Color(0xFF94A3B8),
                                    focusedTextColor = Color.White,
                                    unfocusedTextColor = Color.White
                                ),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            )

                            // Password Field
                            OutlinedTextField(
                                value = passwordInput,
                                onValueChange = { passwordInput = it },
                                label = { Text("Senha") },
                                placeholder = { Text("Mínimo 6 caracteres") },
                                leadingIcon = {
                                    Icon(Icons.Default.Lock, contentDescription = null, tint = primaryLightCol)
                                },
                                trailingIcon = {
                                    IconButton(onClick = { isPasswordVisible = !isPasswordVisible }) {
                                        Icon(
                                            imageVector = if (isPasswordVisible) Icons.Default.Visibility else Icons.Default.VisibilityOff,
                                            contentDescription = "Mostrar senha",
                                            tint = Color(0xFF94A3B8)
                                        )
                                    }
                                },
                                singleLine = true,
                                visualTransformation = if (isPasswordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                                keyboardOptions = KeyboardOptions(
                                    keyboardType = KeyboardType.Password,
                                    imeAction = if (!targetIsLogin) ImeAction.Next else ImeAction.Done
                                ),
                                keyboardActions = KeyboardActions(
                                    onDone = {
                                        focusManager.clearFocus()
                                    }
                                ),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = primaryLightCol,
                                    unfocusedBorderColor = Color(0xFF475569),
                                    focusedLabelColor = primaryLightCol,
                                    unfocusedLabelColor = Color(0xFF94A3B8),
                                    focusedTextColor = Color.White,
                                    unfocusedTextColor = Color.White
                                ),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            )

                            if (!targetIsLogin) {
                                // Confirm Password (Cadastro)
                                OutlinedTextField(
                                    value = passwordConfirmInput,
                                    onValueChange = { passwordConfirmInput = it },
                                    label = { Text("Confirmar Senha") },
                                    placeholder = { Text("Repita a senha") },
                                    leadingIcon = {
                                        Icon(Icons.Default.LockReset, contentDescription = null, tint = primaryLightCol)
                                    },
                                    trailingIcon = {
                                        IconButton(onClick = { isPasswordConfirmVisible = !isPasswordConfirmVisible }) {
                                            Icon(
                                                imageVector = if (isPasswordConfirmVisible) Icons.Default.Visibility else Icons.Default.VisibilityOff,
                                                contentDescription = "Mostrar senha",
                                                tint = Color(0xFF94A3B8)
                                            )
                                        }
                                    },
                                    singleLine = true,
                                    visualTransformation = if (isPasswordConfirmVisible) VisualTransformation.None else PasswordVisualTransformation(),
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, imeAction = ImeAction.Done),
                                    keyboardActions = KeyboardActions(onDone = { focusManager.clearFocus() }),
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedBorderColor = primaryLightCol,
                                        unfocusedBorderColor = Color(0xFF475569),
                                        focusedLabelColor = primaryLightCol,
                                        unfocusedLabelColor = Color(0xFF94A3B8),
                                        focusedTextColor = Color.White,
                                        unfocusedTextColor = Color.White
                                    ),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }
                    }

                    // Error Message Banner
                    errorMessage?.let { err ->
                        Spacer(modifier = Modifier.height(16.dp))
                        Card(
                            colors = CardDefaults.cardColors(containerColor = Color(0xFF451A1A)),
                            border = BorderStroke(1.dp, Color(0xFF7F1D1D)),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Default.ErrorOutline, contentDescription = null, tint = Color(0xFFFCA5A5))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = err,
                                    color = Color(0xFFFCA5A5),
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Medium
                                )
                            }
                        }
                    }

                    // Success Message Banner
                    successMessage?.let { succ ->
                        Spacer(modifier = Modifier.height(16.dp))
                        Card(
                            colors = CardDefaults.cardColors(containerColor = Color(0xFF064E3B)),
                            border = BorderStroke(1.dp, Color(0xFF047857)),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Default.CheckCircle, contentDescription = null, tint = Color(0xFF6EE7B7))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = succ,
                                    color = Color(0xFF6EE7B7),
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Medium
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(24.dp))

                    // Primary Auth Action Button
                    Button(
                        onClick = {
                            focusManager.clearFocus()
                            errorMessage = null
                            successMessage = null

                            if (emailInput.isBlank() || passwordInput.isBlank()) {
                                errorMessage = "Preencha e-mail e senha para continuar."
                                return@Button
                            }
                            if (!android.util.Patterns.EMAIL_ADDRESS.matcher(emailInput.trim()).matches()) {
                                errorMessage = "Informe um endereço de e-mail válido."
                                return@Button
                            }

                            if (!isLoginTab) {
                                if (nameInput.isBlank()) {
                                    errorMessage = "Informe seu nome completo."
                                    return@Button
                                }
                                if (passwordInput != passwordConfirmInput) {
                                    errorMessage = "As senhas não coincidem."
                                    return@Button
                                }
                                val hasLetter = passwordInput.any { it.isLetter() }
                                val hasDigit = passwordInput.any { it.isDigit() }
                                if (passwordInput.length < 8 || !hasLetter || !hasDigit) {
                                    errorMessage = "A senha deve ter no mínimo 8 caracteres, com letras e números."
                                    return@Button
                                }
                            }

                            isLoading = true
                            coroutineScope.launch {
                                val result = if (isLoginTab) {
                                    authManager.signIn(emailInput, passwordInput)
                                } else {
                                    authManager.signUp(emailInput, passwordInput, nameInput)
                                }

                                isLoading = false
                                when (result) {
                                    is AuthResult.Success -> {
                                        if (isLoginTab || result.accessToken.isNotEmpty()) {
                                            successMessage = "Autenticado com sucesso!"
                                            onAuthSuccess()
                                        } else {
                                            successMessage = "Conta criada no Supabase! Verifique seu e-mail para confirmar a conta ou efetue login."
                                            isLoginTab = true
                                        }
                                    }
                                    is AuthResult.Error -> {
                                        errorMessage = result.message
                                    }
                                }
                            }
                        },
                        enabled = !isLoading,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = primaryCol,
                            disabledContainerColor = Color(0xFF334155)
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                    ) {
                        if (isLoading) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(24.dp),
                                color = Color.White,
                                strokeWidth = 2.dp
                            )
                        } else {
                            Text(
                                text = if (isLoginTab) "Entrar no App" else "Criar Minha Conta",
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                        }
                    }
                }
            }
        }
    }
}
