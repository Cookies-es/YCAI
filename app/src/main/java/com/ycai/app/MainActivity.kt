package com.ycai.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import kotlinx.coroutines.launch
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val Night = Color(0xFF090A11)
private val Surface = Color(0xFF121521)
private val Surface2 = Color(0xFF191E2D)
private val Stroke = Color(0xFF292F43)
private val MainText = Color(0xFFF5F4FC)
private val Muted = Color(0xFF969DB2)
private val Violet = Color(0xFF9B75FF)
private val VioletBright = Color(0xFF713BFF)
private val Mint = Color(0xFFB8F7D0)
private val Blue = Color(0xFF73B7FF)

private enum class Page(val label: String) {
    CHAT("Чат"), HISTORY("История"), MEMORY("Память"), SETTINGS("Настройки")
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = android.graphics.Color.rgb(9, 10, 17)
        window.navigationBarColor = android.graphics.Color.rgb(9, 10, 17)
        setContent { YCAIApp() }
    }
}

@Composable
private fun YCAIApp() {
    var page by remember { mutableStateOf(Page.CHAT) }
    MaterialTheme(colorScheme = darkColorScheme(
        primary = Violet, onPrimary = Color.White, background = Night,
        surface = Surface, onSurface = MainText, onBackground = MainText,
        secondary = Mint
    )) {
        Scaffold(
            containerColor = Night,
            bottomBar = {
                NavigationBar(
                    modifier = Modifier.height(76.dp),
                    containerColor = Color(0xFF0E111B),
                    tonalElevation = 0.dp
                ) {
                    val entries = listOf(
                        Page.CHAT to Icons.Default.ChatBubbleOutline,
                        Page.HISTORY to Icons.Default.History,
                        Page.MEMORY to Icons.Default.AutoAwesome,
                        Page.SETTINGS to Icons.Default.Settings
                    )
                    entries.forEach { (item, icon) ->
                        NavigationBarItem(
                            selected = page == item,
                            onClick = { page = item },
                            icon = { Icon(icon, contentDescription = item.label, modifier = Modifier.size(21.dp)) },
                            label = { Text(item.label, fontSize = 10.sp) },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = Violet,
                                selectedTextColor = Violet,
                                indicatorColor = Color(0xFF29203F),
                                unselectedIconColor = Muted,
                                unselectedTextColor = Muted
                            )
                        )
                    }
                }
            }
        ) { padding ->
            Column(Modifier.fillMaxSize().padding(padding)) {
                TopBar(onNewChat = { page = Page.CHAT })
                when (page) {
                    Page.CHAT -> ChatPage()
                    Page.HISTORY -> HistoryPage()
                    Page.MEMORY -> MemoryPage()
                    Page.SETTINGS -> SettingsPage()
                }
            }
        }
    }
}

@Composable
private fun BrandMark(size: androidx.compose.ui.unit.Dp = 42.dp) {
    Box(
        Modifier.size(size).clip(RoundedCornerShape(size / 3)).background(
            Brush.linearGradient(listOf(Color(0xFFC6A7FF), VioletBright, Color(0xFF4020A0)))
        ),
        contentAlignment = Alignment.Center
    ) {
        Icon(Icons.Default.AutoAwesome, contentDescription = "YCAI", tint = Color.White, modifier = Modifier.size(size * .55f))
    }
}

@Composable
private fun TopBar(onNewChat: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().padding(start = 19.dp, end = 15.dp, top = 12.dp, bottom = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        BrandMark()
        Spacer(Modifier.width(11.dp))
        Column(Modifier.weight(1f)) {
            Text("YCAI", color = MainText, fontSize = 19.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 1.4.sp)
            Text("YOUR AI SPACE", color = Muted, fontSize = 8.sp, letterSpacing = 1.8.sp)
        }
        Box(
            Modifier.clip(CircleShape).background(Color(0xFF1C2030)).padding(horizontal = 9.dp, vertical = 7.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(6.dp).background(Color(0xFFFFC56E), CircleShape))
                Spacer(Modifier.width(6.dp))
                Text("В РАЗРАБОТКЕ", color = Color(0xFFFFC56E), fontSize = 8.sp, fontWeight = FontWeight.Bold)
            }
        }
        Spacer(Modifier.width(5.dp))
        IconButton(onClick = onNewChat, modifier = Modifier.size(38.dp)) {
            Icon(Icons.Default.Add, contentDescription = "Новый чат", tint = MainText)
        }
    }
}

@Composable
private fun ChatPage() {
    data class ChatMessage(val text: String, val fromUser: Boolean)
    var endpoint by remember { mutableStateOf("") }
    var apiKey by remember { mutableStateOf("") }
    var draft by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    val messages = remember { mutableStateListOf<ChatMessage>() }
    val scope = rememberCoroutineScope()

    Column(Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
        Card(
            modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
            colors = CardDefaults.cardColors(containerColor = Surface),
            border = BorderStroke(1.dp, Stroke),
            shape = RoundedCornerShape(16.dp)
        ) {
            Column(Modifier.padding(12.dp)) {
                Text("ПОДКЛЮЧЕНИЕ К СЕРВЕРУ", color = Muted, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(6.dp))
                OutlinedTextField(
                    value = endpoint, onValueChange = { endpoint = it },
                    modifier = Modifier.fillMaxWidth(), singleLine = true,
                    label = { Text("HTTPS адрес API") },
                    placeholder = { Text("https://ai.example.com") }
                )
                OutlinedTextField(
                    value = apiKey, onValueChange = { apiKey = it },
                    modifier = Modifier.fillMaxWidth(), singleLine = true,
                    label = { Text("API-ключ (не публикуй его)") }
                )
                Text("Ключ хранится только в памяти экрана и не вшит в APK.", color = Muted, fontSize = 10.sp)
            }
        }
        LazyColumn(
            modifier = Modifier.weight(1f).fillMaxWidth(),
            contentPadding = PaddingValues(vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (messages.isEmpty()) {
                item {
                    Column(Modifier.fillMaxWidth().padding(vertical = 22.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        BrandMark(48.dp)
                        Spacer(Modifier.height(12.dp))
                        Text("YCAI готова к подключению", color = MainText, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                        Text("Укажи адрес своего сервера с обученной моделью.", color = Muted, fontSize = 12.sp, textAlign = TextAlign.Center)
                    }
                }
            }
            items(messages.size) { index ->
                val message = messages[index]
                Row(Modifier.fillMaxWidth(), horizontalArrangement = if (message.fromUser) Arrangement.End else Arrangement.Start) {
                    Box(
                        Modifier.widthIn(max = 300.dp).clip(RoundedCornerShape(16.dp))
                            .background(if (message.fromUser) Color(0xFF29203F) else Surface)
                            .padding(12.dp)
                    ) { Text(message.text, color = MainText, fontSize = 13.sp, lineHeight = 19.sp) }
                }
            }
            if (busy) item { Text("YCAI формирует ответ…", color = Muted, fontSize = 11.sp) }
            error?.let { problem -> item { Text(problem, color = Color(0xFFFF9A9A), fontSize = 11.sp) } }
        }
        Row(
            Modifier.fillMaxWidth().padding(bottom = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedTextField(
                value = draft, onValueChange = { draft = it },
                modifier = Modifier.weight(1f),
                placeholder = { Text("Напиши сообщение…") },
                enabled = !busy, maxLines = 4
            )
            Spacer(Modifier.width(8.dp))
            IconButton(
                enabled = !busy && draft.isNotBlank(),
                onClick = {
                    val prompt = draft.trim()
                    draft = ""
                    error = null
                    messages.add(ChatMessage(prompt, true))
                    busy = true
                    scope.launch {
                        try {
                            val answer = YcaiApi.generate(endpoint, apiKey, prompt)
                            messages.add(ChatMessage(answer, false))
                        } catch (e: Exception) {
                            error = e.message ?: "Не удалось связаться с сервером."
                        } finally {
                            busy = false
                        }
                    }
                },
                modifier = Modifier.size(48.dp).clip(CircleShape).background(Violet)
            ) { Icon(Icons.Default.Send, contentDescription = "Отправить", tint = Color.White) }
        }
    }
}

@Composable
private fun SuggestionCard(icon: androidx.compose.ui.graphics.vector.ImageVector, title: String, subtitle: String, tint: Color) {
    Row(
        Modifier.fillMaxWidth().padding(top = 9.dp).clip(RoundedCornerShape(16.dp))
            .background(Surface).border(1.dp, Stroke, RoundedCornerShape(16.dp)).padding(13.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(Modifier.size(37.dp).clip(RoundedCornerShape(12.dp)).background(tint.copy(alpha = .13f)), contentAlignment = Alignment.Center) {
            Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(19.dp))
        }
        Spacer(Modifier.width(11.dp))
        Column(Modifier.weight(1f)) {
            Text(title, color = MainText, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
            Text(subtitle, color = Muted, fontSize = 10.sp)
        }
        Icon(Icons.Default.ChevronRight, contentDescription = null, tint = Muted, modifier = Modifier.size(18.dp))
    }
}

@Composable
private fun ComposerDisabled() {
    Column(
        Modifier.fillMaxWidth().background(Color(0xFF0E111B))
            .padding(start = 17.dp, end = 17.dp, top = 10.dp, bottom = 9.dp)
    ) {
        Row(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(Surface2)
                .padding(horizontal = 14.dp, vertical = 13.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(Icons.Default.Add, contentDescription = null, tint = Muted, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(10.dp))
            Text("Модель скоро будет готова...", color = Muted, fontSize = 12.sp, modifier = Modifier.weight(1f))
            Box(Modifier.size(34.dp).clip(CircleShape).background(Color(0xFF35275A)), contentAlignment = Alignment.Center) {
                Icon(Icons.Default.Lock, contentDescription = "Чат недоступен", tint = Violet, modifier = Modifier.size(16.dp))
            }
        }
        Text("Ответы появятся после обучения собственной модели", color = Muted, fontSize = 9.sp, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth().padding(top = 7.dp))
    }
}

@Composable
private fun PageHeading(title: String, subtitle: String) {
    Column(Modifier.padding(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 13.dp)) {
        Text(title, color = MainText, fontSize = 27.sp, fontWeight = FontWeight.Bold, letterSpacing = (-.5).sp)
        Text(subtitle, color = Muted, fontSize = 12.sp)
    }
}

@Composable
private fun HistoryPage() {
    Column(Modifier.fillMaxSize()) {
        PageHeading("История", "Твои недавние разговоры")
        Column(
            Modifier.fillMaxSize().padding(horizontal = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            EmptyIllustration(Icons.Default.History, Violet)
            Spacer(Modifier.height(17.dp))
            Text("Здесь пока тихо", color = MainText, fontSize = 18.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(6.dp))
            Text("Когда появятся первые диалоги с YCAI, они будут сохранены здесь.", color = Muted, fontSize = 12.sp, lineHeight = 18.sp, textAlign = TextAlign.Center)
        }
    }
}

@Composable
private fun MemoryPage() {
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 20.dp)) {
        item { PageHeading("Память", "Контекст, который помогает модели понимать тебя") }
        item {
            Column(Modifier.padding(horizontal = 20.dp)) {
                Card(
                    colors = CardDefaults.cardColors(containerColor = Surface),
                    shape = RoundedCornerShape(21.dp),
                    border = BorderStroke(1.dp, Stroke)
                ) {
                    Column(Modifier.padding(17.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            EmptyIcon(Icons.Default.AutoAwesome, Violet)
                            Spacer(Modifier.width(10.dp))
                            Column {
                                Text("Память YCAI", color = MainText, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                                Text("Персональный контекст", color = Muted, fontSize = 10.sp)
                            }
                        }
                        Spacer(Modifier.height(14.dp))
                        Text("Система памяти ещё не подключена. В будущем здесь можно будет просматривать и редактировать факты, которые модель сохраняет с твоего разрешения.", color = Muted, fontSize = 12.sp, lineHeight = 19.sp)
                        Spacer(Modifier.height(14.dp))
                        StatusPill("ОЖИДАЕТ ИНТЕГРАЦИИ", Color(0xFFFFC56E))
                    }
                }
                Spacer(Modifier.height(13.dp))
                InfoTile(Icons.Default.Security, "Контроль данных", "Настройки приватности и управления памятью появятся вместе с системой хранения.")
                InfoTile(Icons.Default.EditNote, "Твои правила", "Можно будет задать предпочтения для стиля и формата ответов.")
            }
        }
    }
}

@Composable
private fun SettingsPage() {
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 24.dp)) {
        item { PageHeading("Настройки", "Всё для комфортной работы с YCAI") }
        item {
            Column(Modifier.padding(horizontal = 20.dp)) {
                Card(
                    colors = CardDefaults.cardColors(containerColor = Surface),
                    shape = RoundedCornerShape(21.dp),
                    border = BorderStroke(1.dp, Stroke)
                ) {
                    Column(Modifier.padding(17.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            BrandMark(42.dp)
                            Spacer(Modifier.width(12.dp))
                            Column(Modifier.weight(1f)) {
                                Text("YCAI", color = MainText, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                                Text("Собственная AI-платформа", color = Muted, fontSize = 10.sp)
                            }
                            Text("v0.2.0", color = Violet, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                        }
                        Spacer(Modifier.height(15.dp))
                        Text("Визуальная оболочка приложения готова. Модель, память и обучение будут подключаться отдельными этапами.", color = Muted, fontSize = 12.sp, lineHeight = 19.sp)
                    }
                }
                Spacer(Modifier.height(20.dp))
                Text("МОДЕЛЬ И ОБУЧЕНИЕ", color = Muted, fontSize = 9.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.4.sp)
                InfoTile(Icons.Default.Memory, "Архитектура модели", "Decoder-only Transformer • PyTorch")
                InfoTile(Icons.Default.School, "Обучение", "Пока не запускалось • веса отсутствуют")
                InfoTile(Icons.Default.Tune, "Параметры", "Экспериментальная конфигурация MVP")
                Spacer(Modifier.height(18.dp))
                Text("ПРИЛОЖЕНИЕ", color = Muted, fontSize = 9.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.4.sp)
                InfoTile(Icons.Default.Palette, "Внешний вид", "Тёмная тема • фиолетовые акценты")
                InfoTile(Icons.Default.Info, "О приложении", "YCAI — независимый эксперимент по созданию собственной модели")
            }
        }
    }
}

@Composable
private fun EmptyIllustration(icon: androidx.compose.ui.graphics.vector.ImageVector, tint: Color) {
    Box(
        Modifier.size(104.dp).clip(RoundedCornerShape(34.dp))
            .background(Brush.linearGradient(listOf(Color(0xFF29203F), Color(0xFF171B2A)))),
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(42.dp))
    }
}

@Composable
private fun EmptyIcon(icon: androidx.compose.ui.graphics.vector.ImageVector, tint: Color) {
    Box(Modifier.size(37.dp).clip(RoundedCornerShape(12.dp)).background(tint.copy(alpha = .13f)), contentAlignment = Alignment.Center) {
        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(19.dp))
    }
}

@Composable
private fun StatusPill(label: String, tint: Color) {
    Box(Modifier.clip(CircleShape).background(tint.copy(alpha = .12f)).padding(horizontal = 10.dp, vertical = 6.dp)) {
        Text(label, color = tint, fontSize = 9.sp, fontWeight = FontWeight.Bold, letterSpacing = .5.sp)
    }
}

@Composable
private fun InfoTile(icon: androidx.compose.ui.graphics.vector.ImageVector, title: String, subtitle: String) {
    Row(
        Modifier.fillMaxWidth().padding(top = 9.dp).clip(RoundedCornerShape(16.dp))
            .background(Surface).padding(13.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        EmptyIcon(icon, Violet)
        Spacer(Modifier.width(11.dp))
        Column(Modifier.weight(1f)) {
            Text(title, color = MainText, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
            Text(subtitle, color = Muted, fontSize = 10.sp, lineHeight = 15.sp)
        }
        Icon(Icons.Default.ChevronRight, contentDescription = null, tint = Muted, modifier = Modifier.size(18.dp))
    }
}
