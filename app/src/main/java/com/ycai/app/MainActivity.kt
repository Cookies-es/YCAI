package com.ycai.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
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
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.launch

private val Ink = Color(0xFF10131D)
private val Panel = Color(0xFF191E2B)
private val Raised = Color(0xFF252E40)
private val Lime = Color(0xFFC8FF59)
private val MainText = Color(0xFFF4F6F0)
private val Muted = Color(0xFF9AA4B5)
private val Stroke = Color(0xFF30394B)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { YcaiApp() }
    }
}

data class ChatMessage(val text: String, val fromUser: Boolean)
enum class Screen(val title: String) {
    CHAT("Чат"), MEMORY("Память"), LEARN("Обучение"),
    KNOWLEDGE("Знания"), SETTINGS("Настройки")
}

@Composable
fun YcaiApp() {
    val context = LocalContext.current
    var session by remember { mutableStateOf(AuthRepository.loadSession(context)) }
    var screen by remember { mutableStateOf(Screen.CHAT) }
    var input by remember { mutableStateOf("") }
    val messages = remember { mutableStateListOf<ChatMessage>() }

    MaterialTheme(colorScheme = darkColorScheme(
        primary = Lime, onPrimary = Ink, background = Ink,
        surface = Panel, onSurface = MainText, onBackground = MainText
    )) {
        if (session == null) {
            AuthScreen(onAuthenticated = { session = it })
        } else {
        Scaffold(
            containerColor = Ink,
            bottomBar = {
                NavigationBar(containerColor = Color(0xFF151A26), tonalElevation = 0.dp) {
                    val tabs = listOf(
                        Screen.CHAT to Icons.Default.ChatBubbleOutline,
                        Screen.MEMORY to Icons.Default.PsychologyAlt,
                        Screen.LEARN to Icons.Default.AutoAwesome,
                        Screen.KNOWLEDGE to Icons.Default.FolderOpen,
                        Screen.SETTINGS to Icons.Default.Settings
                    )
                    tabs.forEach { (tab, icon) ->
                        NavigationBarItem(
                            selected = screen == tab,
                            onClick = { screen = tab },
                            icon = { Icon(icon, tab.title, Modifier.size(21.dp)) },
                            label = { Text(tab.title, fontSize = 10.sp) },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = Lime, selectedTextColor = Lime,
                                indicatorColor = Raised, unselectedIconColor = Muted,
                                unselectedTextColor = Muted
                            )
                        )
                    }
                }
            }
        ) { padding ->
            Column(Modifier.fillMaxSize().padding(padding)) {
                TopBar(
                    onNewChat = {
                        messages.clear()
                        input = ""
                        screen = Screen.CHAT
                    },
                    onLogout = {
                        AuthRepository.clearSession(context)
                        session = null
                        messages.clear()
                    }
                )
                when (screen) {
                    Screen.CHAT -> ChatScreen(
                        messages, input, { input = it },
                        onSend = {
                            val q = input.trim()
                            if (q.isNotEmpty()) {
                                messages.add(ChatMessage(q, true))
                                messages.add(ChatMessage(
                                    "Я получил сообщение. Сейчас YCAI работает в демонстрационном режиме — подключение языковой модели будет следующим этапом.",
                                    false
                                ))
                                input = ""
                            }
                        },
                        onSuggestion = { q ->
                            messages.add(ChatMessage(q, true))
                            messages.add(ChatMessage(
                                "Хорошая тема! Пока я работаю в демо-режиме и не подключён к языковой модели. Настоящий AI Engine добавим следующим этапом.",
                                false
                            ))
                        }
                    )
                    Screen.MEMORY -> FeatureScreen(
                        Icons.Default.PsychologyAlt, "Память YCAI",
                        "Контекст, который помогает ИИ лучше понимать твои задачи.",
                        listOf("Управление сохранёнными фактами", "Настройка того, что можно запоминать", "Просмотр и удаление отдельных записей"),
                        "Память пока не подключена. Никакие факты не сохраняются."
                    )
                    Screen.LEARN -> FeatureScreen(
                        Icons.Default.AutoAwesome, "Обучение",
                        "Создавай собственную базу примеров для улучшения ответов.",
                        listOf("Примеры вопрос — ответ", "Оценка полезности ответов", "Экспорт набора данных"),
                        "Это будущий интерфейс подготовки данных, а не обучение модели прямо на телефоне."
                    )
                    Screen.KNOWLEDGE -> FeatureScreen(
                        Icons.Default.FolderOpen, "База знаний",
                        "Материалы и документы, к которым YCAI сможет обращаться.",
                        listOf("Добавление PDF и TXT", "Индексация содержимого", "Поиск по документам (RAG)"),
                        "Загрузка и поиск по документам пока не реализованы."
                    )
                    Screen.SETTINGS -> FeatureScreen(
                        Icons.Default.Tune, "Настройки",
                        "Управление поведением, подключениями и приватностью.",
                        listOf("Провайдер и модель ИИ", "Локальный или облачный режим", "Приватность и хранение данных", "Внешний вид приложения"),
                        "Пока это демонстрационный экран. Настройки ещё не сохраняются."
                    )
                }
            }
        }
        }
    }
}

@Composable
private fun TopBar(onNewChat: () -> Unit, onLogout: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().padding(start = 20.dp, end = 16.dp, top = 15.dp, bottom = 13.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            Modifier.size(42.dp).clip(RoundedCornerShape(14.dp))
                .background(Brush.linearGradient(listOf(Color(0xFFD8FF83), Lime, Color(0xFF8FCA42)))),
            contentAlignment = Alignment.Center
        ) { Text("Y", color = Ink, fontSize = 23.sp, fontWeight = FontWeight.Black) }
        Spacer(Modifier.width(11.dp))
        Column(Modifier.weight(1f)) {
            Text("YCAI", color = MainText, fontSize = 20.sp, fontWeight = FontWeight.Bold)
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(6.dp).background(Color(0xFFFFC66D), CircleShape))
                Spacer(Modifier.width(6.dp))
                Text("Демо-режим", color = Muted, fontSize = 11.sp)
            }
        }
        IconButton(
            onClick = onNewChat,
            modifier = Modifier.size(42.dp).clip(RoundedCornerShape(14.dp)).background(Panel)
        ) { Icon(Icons.Default.AddComment, "Новый чат", tint = MainText) }
        Spacer(Modifier.width(7.dp))
        IconButton(
            onClick = onLogout,
            modifier = Modifier.size(42.dp).clip(RoundedCornerShape(14.dp)).background(Panel)
        ) { Icon(Icons.Default.Logout, "Выйти из аккаунта", tint = Muted) }
    }
}

@Composable
private fun ChatScreen(
    messages: List<ChatMessage>,
    input: String,
    onInput: (String) -> Unit,
    onSend: () -> Unit,
    onSuggestion: (String) -> Unit
) {
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()
    LaunchedEffect(messages.size) {
        if (messages.isNotEmpty()) listState.animateScrollToItem(messages.lastIndex)
    }
    Column(Modifier.fillMaxSize().padding(horizontal = 18.dp)) {
        if (messages.isEmpty()) {
            WelcomeContent(onSuggestion, Modifier.weight(1f))
        } else {
            LazyColumn(
                state = listState,
                modifier = Modifier.weight(1f).fillMaxWidth(),
                contentPadding = PaddingValues(top = 12.dp, bottom = 18.dp),
                verticalArrangement = Arrangement.spacedBy(20.dp)
            ) {
                itemsIndexed(messages, key = { index, _ -> index }) { _, message -> MessageRow(message) }
            }
        }
        MessageComposer(input, onInput) {
            onSend()
            scope.launch { if (messages.isNotEmpty()) listState.animateScrollToItem(messages.lastIndex) }
        }
        Spacer(Modifier.height(10.dp))
        Text(
            "YCAI может ошибаться. Проверяй важную информацию.",
            color = Color(0xFF687386), fontSize = 10.sp,
            modifier = Modifier.fillMaxWidth().padding(bottom = 7.dp),
            textAlign = androidx.compose.ui.text.style.TextAlign.Center
        )
    }
}

@Composable
private fun WelcomeContent(onSuggestion: (String) -> Unit, modifier: Modifier = Modifier) {
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.Center) {
        Box(
            Modifier.size(54.dp).clip(RoundedCornerShape(18.dp)).background(Raised),
            contentAlignment = Alignment.Center
        ) { Icon(Icons.Default.AutoAwesome, null, tint = Lime, modifier = Modifier.size(27.dp)) }
        Spacer(Modifier.height(22.dp))
        Text("Привет, я YCAI.", color = MainText, fontSize = 30.sp, lineHeight = 36.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(8.dp))
        Text(
            "Твой AI-помощник для идей, учёбы и проектов. С чего начнём?",
            color = Muted, fontSize = 15.sp, lineHeight = 23.sp
        )
        Spacer(Modifier.height(26.dp))
        Text("ПОПРОБУЙ СПРОСИТЬ", color = Muted, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.4.sp)
        Spacer(Modifier.height(12.dp))
        SuggestionCard(Icons.Default.Code, "Помоги с программированием", "Разберём код или найдём ошибку") {
            onSuggestion("Помоги мне с программированием")
        }
        Spacer(Modifier.height(9.dp))
        SuggestionCard(Icons.Default.Lightbulb, "Придумай идею", "Для приложения, проекта или стартапа") {
            onSuggestion("Помоги придумать идею для проекта")
        }
        Spacer(Modifier.height(9.dp))
        SuggestionCard(Icons.Default.School, "Объясни сложную тему", "Просто, понятно и по шагам") {
            onSuggestion("Объясни мне сложную тему простыми словами")
        }
    }
}

@Composable
private fun SuggestionCard(icon: ImageVector, title: String, subtitle: String, onClick: () -> Unit) {
    Surface(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick),
        color = Panel, shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, Stroke)
    ) {
        Row(Modifier.padding(horizontal = 14.dp, vertical = 13.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, null, tint = Lime, modifier = Modifier.size(21.dp))
            Spacer(Modifier.width(13.dp))
            Column(Modifier.weight(1f)) {
                Text(title, color = MainText, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(3.dp))
                Text(subtitle, color = Muted, fontSize = 11.sp)
            }
            Icon(Icons.Default.ArrowForward, null, tint = Muted, modifier = Modifier.size(16.dp))
        }
    }
}

@Composable
private fun MessageRow(message: ChatMessage) {
    if (message.fromUser) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
            Surface(
                color = Color(0xFF293447),
                shape = RoundedCornerShape(18.dp, 18.dp, 5.dp, 18.dp),
                modifier = Modifier.widthIn(max = 310.dp)
            ) {
                Text(message.text, Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                    color = MainText, fontSize = 14.sp, lineHeight = 21.sp)
            }
        }
    } else {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top) {
            Box(Modifier.size(30.dp).clip(RoundedCornerShape(10.dp)).background(Lime), contentAlignment = Alignment.Center) {
                Text("Y", color = Ink, fontWeight = FontWeight.Black, fontSize = 16.sp)
            }
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text("YCAI", color = MainText, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(5.dp))
                Text(message.text, color = Color(0xFFDCE1E9), fontSize = 14.sp, lineHeight = 22.sp)
            }
        }
    }
}

@Composable
private fun MessageComposer(value: String, onValueChange: (String) -> Unit, onSend: () -> Unit) {
    Surface(
        color = Panel, shape = RoundedCornerShape(23.dp),
        border = BorderStroke(1.dp, Stroke), shadowElevation = 5.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(Modifier.padding(start = 16.dp, end = 8.dp, top = 9.dp, bottom = 9.dp), verticalAlignment = Alignment.Bottom) {
            BasicTextField(
                value = value, onValueChange = onValueChange,
                modifier = Modifier.weight(1f).padding(vertical = 10.dp),
                textStyle = TextStyle(color = MainText, fontSize = 14.sp, lineHeight = 21.sp),
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                maxLines = 5,
                decorationBox = { inner ->
                    Box {
                        if (value.isEmpty()) Text("Спроси о чём-нибудь...", color = Muted, fontSize = 14.sp)
                        inner()
                    }
                }
            )
            Spacer(Modifier.width(8.dp))
            IconButton(
                onClick = onSend, enabled = value.isNotBlank(),
                modifier = Modifier.size(42.dp).clip(CircleShape)
                    .background(if (value.isNotBlank()) Lime else Raised)
            ) {
                Icon(Icons.Default.ArrowUpward, "Отправить",
                    tint = if (value.isNotBlank()) Ink else Muted, modifier = Modifier.size(21.dp))
            }
        }
    }
}

@Composable
private fun FeatureScreen(
    icon: ImageVector,
    title: String,
    subtitle: String,
    features: List<String>,
    note: String
) {
    Column(
        Modifier.fillMaxSize().padding(horizontal = 20.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        Spacer(Modifier.height(8.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(52.dp).clip(RoundedCornerShape(17.dp)).background(Raised), contentAlignment = Alignment.Center) {
                Icon(icon, null, tint = Lime, modifier = Modifier.size(26.dp))
            }
            Spacer(Modifier.width(14.dp))
            Column {
                Text(title, color = MainText, fontSize = 23.sp, fontWeight = FontWeight.Bold)
                Text("В разработке", color = Color(0xFFFFC66D), fontSize = 11.sp)
            }
        }
        Text(subtitle, color = Muted, fontSize = 14.sp, lineHeight = 22.sp)
        Surface(color = Panel, shape = RoundedCornerShape(20.dp), border = BorderStroke(1.dp, Stroke)) {
            Column(Modifier.padding(18.dp)) {
                Text("ВОЗМОЖНОСТИ", color = Muted, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.3.sp)
                Spacer(Modifier.height(15.dp))
                features.forEachIndexed { index, feature ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(28.dp).clip(RoundedCornerShape(9.dp)).background(Raised), contentAlignment = Alignment.Center) {
                            Text("${index + 1}", color = Lime, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                        Spacer(Modifier.width(12.dp))
                        Text(feature, color = MainText, fontSize = 13.sp, lineHeight = 19.sp)
                    }
                    if (index != features.lastIndex) Spacer(Modifier.height(15.dp))
                }
            }
        }
        Surface(color = Color(0xFF242B35), shape = RoundedCornerShape(14.dp)) {
            Row(Modifier.padding(14.dp), verticalAlignment = Alignment.Top) {
                Icon(Icons.Default.Info, null, tint = Color(0xFFFFC66D), modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(10.dp))
                Text(note, color = Muted, fontSize = 12.sp, lineHeight = 18.sp)
            }
        }
    }
}
