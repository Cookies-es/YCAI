package com.ycai.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val Navy = Color(0xFF151A2D)
private val Panel = Color(0xFF202740)
private val Lime = Color(0xFFC8FF59)
private val Muted = Color(0xFF9BA4BC)
private val Background = Color(0xFF101525)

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
    var screen by remember { mutableStateOf(Screen.CHAT) }
    var input by remember { mutableStateOf("") }
    val messages = remember {
        mutableStateListOf(
            ChatMessage("Привет! Я YCAI. Сейчас я работаю в демонстрационном режиме. На следующем этапе подключим языковую модель.", false)
        )
    }

    MaterialTheme(
        colorScheme = darkColorScheme(
            primary = Lime,
            background = Background,
            surface = Panel,
            onPrimary = Navy,
            onBackground = Color.White,
            onSurface = Color.White
        )
    ) {
        Scaffold(
            containerColor = Background,
            bottomBar = {
                NavigationBar(containerColor = Navy, contentColor = Color.White) {
                    val entries = listOf(
                        Screen.CHAT to Icons.Default.Chat,
                        Screen.MEMORY to Icons.Default.Psychology,
                        Screen.LEARN to Icons.Default.School,
                        Screen.KNOWLEDGE to Icons.Default.MenuBook,
                        Screen.SETTINGS to Icons.Default.Settings
                    )
                    entries.forEach { (item, icon) ->
                        NavigationBarItem(
                            selected = screen == item,
                            onClick = { screen = item },
                            icon = { Icon(icon, contentDescription = item.title) },
                            label = { Text(item.title, fontSize = 10.sp) },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = Lime,
                                selectedTextColor = Lime,
                                indicatorColor = Panel,
                                unselectedIconColor = Muted,
                                unselectedTextColor = Muted
                            )
                        )
                    }
                }
            }
        ) { padding ->
            Column(
                Modifier.fillMaxSize().padding(padding).padding(horizontal = 18.dp)
            ) {
                Header()
                when (screen) {
                    Screen.CHAT -> ChatScreen(messages, input, { input = it }, {
                        val question = input.trim()
                        if (question.isNotEmpty()) {
                            messages.add(ChatMessage(question, true))
                            messages.add(ChatMessage(
                                "Сообщение принято. Для полноценного ответа подключим AI Engine на следующем этапе. Сейчас это тестовый интерфейс.",
                                false
                            ))
                            input = ""
                        }
                    })
                    Screen.MEMORY -> InfoScreen(
                        "Память YCAI",
                        "Здесь будут храниться факты и предпочтения, которые ты разрешишь запоминать.",
                        listOf("Просмотр сохранённых фактов", "Удаление отдельных записей", "Очистка истории памяти")
                    )
                    Screen.LEARN -> InfoScreen(
                        "Обучение YCAI",
                        "Создавай пары вопрос–ответ и оценивай качество ответов. Пока это каркас будущей системы обучения.",
                        listOf("Добавление примеров", "Оценка ответов", "Экспорт датасета для Fine-tuning")
                    )
                    Screen.KNOWLEDGE -> InfoScreen(
                        "База знаний",
                        "В будущем здесь можно будет добавлять документы и искать по их содержимому.",
                        listOf("PDF и TXT", "Индексация документов", "Поиск по материалам (RAG)")
                    )
                    Screen.SETTINGS -> InfoScreen(
                        "Настройки",
                        "Характер: нейтральный. Режим: гибридный.",
                        listOf("Облачная модель — будет подключена позже", "Локальная модель — будет подключена позже", "Приватность и хранение данных")
                    )
                }
            }
        }
    }
}

@Composable
fun Header() {
    Row(
        Modifier.fillMaxWidth().padding(top = 18.dp, bottom = 18.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column {
            Text("YCAI", color = Color.White, fontSize = 27.sp, fontWeight = FontWeight.Bold)
            Text("YOUR COGNITIVE AI", color = Muted, fontSize = 10.sp, letterSpacing = 2.sp)
        }
        Surface(color = Panel, shape = CircleShape) {
            Row(Modifier.padding(horizontal = 12.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(7.dp).background(Lime, CircleShape))
                Spacer(Modifier.width(7.dp))
                Text("DEMO MODE", color = Lime, fontSize = 10.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
fun ChatScreen(
    messages: List<ChatMessage>,
    input: String,
    onInput: (String) -> Unit,
    onSend: () -> Unit
) {
    Column(Modifier.fillMaxSize()) {
        Text("Чат", color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.SemiBold)
        Text("Общение с YCAI", color = Muted, fontSize = 13.sp)
        Spacer(Modifier.height(14.dp))
        LazyColumn(
            modifier = Modifier.weight(1f).fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            items(messages) { message ->
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = if (message.fromUser) Arrangement.End else Arrangement.Start
                ) {
                    Surface(
                        color = if (message.fromUser) Color(0xFF35452B) else Panel,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.widthIn(max = 310.dp)
                    ) {
                        Text(
                            message.text,
                            Modifier.padding(13.dp),
                            color = Color.White,
                            fontSize = 14.sp
                        )
                    }
                }
            }
        }
        Row(
            Modifier.fillMaxWidth().padding(vertical = 12.dp)
                .background(Panel, RoundedCornerShape(18.dp))
                .padding(horizontal = 14.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            BasicTextField(
                value = input,
                onValueChange = onInput,
                modifier = Modifier.weight(1f).padding(vertical = 9.dp),
                textStyle = androidx.compose.ui.text.TextStyle(color = Color.White, fontSize = 14.sp),
                decorationBox = { inner ->
                    if (input.isEmpty()) Text("Напиши сообщение...", color = Muted, fontSize = 14.sp)
                    inner()
                }
            )
            IconButton(onClick = onSend) {
                Icon(Icons.Default.Send, contentDescription = "Отправить", tint = Lime)
            }
        }
    }
}

@Composable
fun InfoScreen(title: String, description: String, bullets: List<String>) {
    Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Text(title, color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.SemiBold)
        Surface(color = Panel, shape = RoundedCornerShape(18.dp)) {
            Column(Modifier.padding(18.dp)) {
                Text(description, color = Color.White, fontSize = 14.sp)
            }
        }
        bullets.forEach { item ->
            Surface(color = Panel, shape = RoundedCornerShape(12.dp)) {
                Row(Modifier.fillMaxWidth().padding(15.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.CheckCircleOutline, contentDescription = null, tint = Lime)
                    Spacer(Modifier.width(10.dp))
                    Text(item, color = Color.White, fontSize = 13.sp)
                }
            }
        }
    }
}
