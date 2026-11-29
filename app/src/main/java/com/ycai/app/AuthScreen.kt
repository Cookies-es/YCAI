package com.ycai.app

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.launch

@Composable
fun AuthScreen(onAuthenticated: (AuthSession) -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var isRegister by remember { mutableStateOf(false) }
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var confirm by remember { mutableStateOf("") }
    var loading by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

    Column(
        Modifier.fillMaxSize().background(Ink).imePadding().padding(horizontal = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            Modifier.size(58.dp).background(Lime, RoundedCornerShape(19.dp)),
            contentAlignment = Alignment.Center
        ) { Text("Y", color = Ink, fontSize = 30.sp, fontWeight = FontWeight.Black) }
        Spacer(Modifier.height(18.dp))
        Text("YCAI", color = MainText, fontSize = 29.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(6.dp))
        Text("Твой AI-помощник начинается здесь", color = Muted, fontSize = 13.sp)
        Spacer(Modifier.height(30.dp))

        Surface(
            color = Panel, shape = RoundedCornerShape(24.dp),
            border = androidx.compose.foundation.BorderStroke(1.dp, Stroke),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(Modifier.padding(20.dp)) {
                Text(if (isRegister) "Создать аккаунт" else "С возвращением",
                    color = MainText, fontSize = 22.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(6.dp))
                Text(if (isRegister) "Зарегистрируйся с помощью email" else "Войди в свой аккаунт YCAI",
                    color = Muted, fontSize = 13.sp)
                Spacer(Modifier.height(20.dp))
                OutlinedTextField(
                    value = email, onValueChange = { email = it; error = null },
                    modifier = Modifier.fillMaxWidth(), singleLine = true,
                    label = { Text("Email") }, leadingIcon = { Icon(Icons.Default.Email, null) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                    colors = authFieldColors()
                )
                Spacer(Modifier.height(12.dp))
                OutlinedTextField(
                    value = password, onValueChange = { password = it; error = null },
                    modifier = Modifier.fillMaxWidth(), singleLine = true,
                    label = { Text("Пароль") }, leadingIcon = { Icon(Icons.Default.Lock, null) },
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    colors = authFieldColors()
                )
                if (isRegister) {
                    Spacer(Modifier.height(12.dp))
                    OutlinedTextField(
                        value = confirm, onValueChange = { confirm = it; error = null },
                        modifier = Modifier.fillMaxWidth(), singleLine = true,
                        label = { Text("Повтори пароль") },
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                        colors = authFieldColors()
                    )
                }
                if (error != null) {
                    Spacer(Modifier.height(12.dp))
                    Text(error!!, color = Color(0xFFFF8F80), fontSize = 12.sp)
                }
                Spacer(Modifier.height(18.dp))
                Button(
                    onClick = {
                        if (loading) return@Button
                        when {
                            !email.contains("@") -> error = "Проверь email"
                            password.length < 10 -> error = "Пароль должен содержать минимум 10 символов"
                            isRegister && password != confirm -> error = "Пароли не совпадают"
                            else -> {
                                loading = true
                                error = null
                                scope.launch {
                                    try {
                                        val session = AuthRepository.authenticate(email, password, isRegister)
                                        AuthRepository.saveSession(context, session)
                                        onAuthenticated(session)
                                    } catch (e: Exception) {
                                        error = e.message ?: "Не удалось связаться с сервером"
                                    } finally {
                                        loading = false
                                    }
                                }
                            }
                        }
                    },
                    enabled = !loading,
                    modifier = Modifier.fillMaxWidth().height(52.dp),
                    shape = RoundedCornerShape(15.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Lime, contentColor = Ink)
                ) {
                    if (loading) CircularProgressIndicator(Modifier.size(21.dp), color = Ink, strokeWidth = 2.dp)
                    else Text(if (isRegister) "Создать аккаунт" else "Войти", fontWeight = FontWeight.Bold)
                }
                TextButton(
                    onClick = { isRegister = !isRegister; error = null; confirm = "" },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        if (isRegister) "Уже есть аккаунт? Войти" else "Нет аккаунта? Зарегистрироваться",
                        color = Lime, fontSize = 12.sp
                    )
                }
            }
        }
        Spacer(Modifier.height(18.dp))
        Text("Защищённое соединение с сервером YCAI", color = Muted, fontSize = 11.sp)
    }
}

@Composable
private fun authFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedTextColor = MainText,
    unfocusedTextColor = MainText,
    focusedBorderColor = Lime,
    unfocusedBorderColor = Stroke,
    focusedLabelColor = Lime,
    unfocusedLabelColor = Muted,
    focusedLeadingIconColor = Lime,
    unfocusedLeadingIconColor = Muted,
    cursorColor = Lime
)
