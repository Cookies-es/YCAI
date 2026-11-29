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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Send
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private val Night = Color(0xFF090A11)
private val Surface = Color(0xFF141827)
private val Violet = Color(0xFF9B75FF)
private val Muted = Color(0xFF969DB2)
private val MainText = Color(0xFFF5F4FC)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = android.graphics.Color.rgb(9, 10, 17)
        window.navigationBarColor = android.graphics.Color.rgb(9, 10, 17)
        setContent { YCAIChat() }
    }
}

private data class Message(val text: String, val fromUser: Boolean)

@Composable
private fun YCAIChat() {
    val context = androidx.compose.ui.platform.LocalContext.current
    val messages = remember { mutableStateListOf<Message>() }
    var draft by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var status by remember { mutableStateOf("Загрузка локальной модели…") }
    var model by remember { mutableStateOf<YcaiLocalModel?>(null) }
    val scope = rememberCoroutineScope()

    DisposableEffect(Unit) {
        var loaded: YcaiLocalModel? = null
        try {
            loaded = YcaiLocalModel(context.applicationContext)
            model = loaded
            status = "Работает на устройстве • без интернета"
        } catch (error: Exception) {
            status = "Модель не найдена. Установи APK из сборки обучения."
        }
        onDispose { loaded?.close() }
    }

    MaterialTheme(colorScheme = darkColorScheme(primary = Violet, background = Night, surface = Surface)) {
        Scaffold(
            containerColor = Night,
            topBar = {
                Row(
                    Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        Modifier.size(43.dp).clip(RoundedCornerShape(14.dp)).background(
                            Brush.linearGradient(listOf(Color(0xFFC6A7FF), Color(0xFF5428C8)))
                        ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Default.AutoAwesome, contentDescription = "YCAI", tint = Color.White)
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text("YCAI", color = MainText, fontSize = 20.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 1.5.sp)
                        Text("СОБСТВЕННАЯ НЕЙРОСЕТЬ", color = Muted, fontSize = 9.sp, letterSpacing = 1.2.sp)
                    }
                    Box(Modifier.clip(CircleShape).background(Color(0xFF1D2B27)).padding(horizontal = 10.dp, vertical = 7.dp)) {
                        Text("LOCAL", color = Color(0xFF8FE0B2), fontSize = 9.sp, fontWeight = FontWeight.Bold)
                    }
                }
            },
            bottomBar = {
                Row(
                    Modifier.fillMaxWidth().background(Color(0xFF0E111B)).padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = draft, onValueChange = { draft = it },
                        modifier = Modifier.weight(1f), enabled = !busy && model != null,
                        placeholder = { Text("Сообщение для YCAI…") }, maxLines = 4,
                        shape = RoundedCornerShape(18.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    IconButton(
                        enabled = !busy && model != null && draft.isNotBlank(),
                        onClick = {
                            val prompt = draft.trim()
                            draft = ""
                            messages.add(Message(prompt, true))
                            busy = true
                            scope.launch {
                                try {
                                    val answer = withContext(Dispatchers.Default) {
                                        YcaiConversation.quickReply(prompt) ?: model?.generate(prompt).orEmpty()
                                    }
                                    messages.add(Message(answer.ifBlank { "Модель пока не смогла сформировать ответ." }, false))
                                } catch (error: Exception) {
                                    messages.add(Message("Ошибка локального запуска: ${error.message ?: "неизвестная ошибка"}", false))
                                } finally {
                                    busy = false
                                }
                            }
                        },
                        modifier = Modifier.size(48.dp).clip(CircleShape).background(Violet)
                    ) { Icon(Icons.Default.Send, contentDescription = "Отправить", tint = Color.White) }
                }
            }
        ) { padding ->
            Column(Modifier.fillMaxSize().padding(padding).padding(horizontal = 16.dp)) {
                Text(status, color = Muted, fontSize = 10.sp, modifier = Modifier.padding(vertical = 8.dp))
                LazyColumn(
                    Modifier.weight(1f).fillMaxWidth(),
                    contentPadding = PaddingValues(vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (messages.isEmpty()) {
                        item {
                            Column(
                                Modifier.fillMaxWidth().padding(top = 70.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text("Твоя нейросеть.", color = MainText, fontSize = 25.sp, fontWeight = FontWeight.Bold)
                                Spacer(Modifier.height(8.dp))
                                Text("YCAI запускает собственную модель прямо на телефоне.", color = Muted, fontSize = 12.sp)
                                Spacer(Modifier.height(6.dp))
                                Text("Без VPS • без внешних API • без чужих весов", color = Violet, fontSize = 11.sp)
                            }
                        }
                    }
                    items(messages) { message ->
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = if (message.fromUser) Arrangement.End else Arrangement.Start) {
                            Surface(
                                color = if (message.fromUser) Color(0xFF30234D) else Surface,
                                shape = RoundedCornerShape(17.dp),
                                modifier = Modifier.widthIn(max = 310.dp)
                            ) {
                                Text(message.text, color = MainText, fontSize = 14.sp, lineHeight = 20.sp, modifier = Modifier.padding(13.dp))
                            }
                        }
                    }
                    if (busy) item { Text("YCAI генерирует локально…", color = Muted, fontSize = 11.sp) }
                }
            }
        }
    }
}
