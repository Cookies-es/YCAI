package com.ycai.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.arm.aichat.AiChat
import com.arm.aichat.InferenceEngine
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

private val Ink = Color(0xFF10131D)
private val Panel = Color(0xFF191E2B)
private val Raised = Color(0xFF252E40)
private val Lime = Color(0xFFC8FF59)
private val MainText = Color(0xFFF4F6F0)
private val Muted = Color(0xFF9AA4B5)
private val Stroke = Color(0xFF30394B)
private const val PREFS = "ycai_local_data"

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { YcaiApp() }
    }
}

data class ChatMessage(val text: String, val fromUser: Boolean)
enum class Screen(val title: String) {
    CHAT("Чат"), MEMORY("Память"), SETTINGS("Настройки")
}

private fun loadMessages(context: android.content.Context): List<ChatMessage> {
    return runCatching {
        val array = JSONArray(context.getSharedPreferences(PREFS, 0).getString("messages", "[]"))
        buildList {
            for (i in 0 until array.length()) {
                val item = array.getJSONObject(i)
                add(ChatMessage(item.optString("text"), item.optBoolean("user")))
            }
        }
    }.getOrDefault(emptyList())
}

private fun saveMessages(context: android.content.Context, messages: List<ChatMessage>) {
    val array = JSONArray()
    messages.forEach { array.put(JSONObject().put("text", it.text).put("user", it.fromUser)) }
    context.getSharedPreferences(PREFS, 0).edit().putString("messages", array.toString()).apply()
}

private fun loadMemories(context: android.content.Context): List<String> {
    return runCatching {
        val array = JSONArray(context.getSharedPreferences(PREFS, 0).getString("memories", "[]"))
        buildList { for (i in 0 until array.length()) add(array.optString(i)) }
    }.getOrDefault(emptyList())
}

private fun saveMemories(context: android.content.Context, memories: List<String>) {
    val array = JSONArray()
    memories.forEach { array.put(it) }
    context.getSharedPreferences(PREFS, 0).edit().putString("memories", array.toString()).apply()
}

@Composable
fun YcaiApp() {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences(PREFS, 0) }
    val scope = rememberCoroutineScope()
    val engine = remember { AiChat.getInferenceEngine(context.applicationContext) }
    val engineState by engine.state.collectAsState()

    var screen by remember { mutableStateOf(Screen.CHAT) }
    var input by remember { mutableStateOf("") }
    var modelPath by remember { mutableStateOf(prefs.getString("model_path", "") ?: "") }
    var modelStatus by remember { mutableStateOf(if (modelPath.isBlank()) "Модель не выбрана" else "Проверяю модель…") }
    var importing by remember { mutableStateOf(false) }
    var maxTokens by remember { mutableFloatStateOf(prefs.getInt("max_tokens", 512).toFloat()) }
    var systemPrompt by remember {
        mutableStateOf(prefs.getString("system_prompt",
            "Ты YCAI — полезный, точный и дружелюбный ИИ-помощник. Отвечай полно, по существу и на языке пользователя. Если не уверен — прямо скажи об этом. Для программирования давай рабочие примеры и объясняй решения.") ?: "")
    }
    val messages = remember { mutableStateListOf<ChatMessage>().apply { addAll(loadMessages(context)) } }
    val memories = remember { mutableStateListOf<String>().apply { addAll(loadMemories(context)) } }

    val modelPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            scope.launch {
                importing = true
                modelStatus = "Копирую файл модели…"
                try {
                    val modelsDir = File(context.filesDir, "models").apply { mkdirs() }
                    val modelFile = File(modelsDir, "model-${System.currentTimeMillis()}.gguf")
                    withContext(Dispatchers.IO) {
                        val source = context.contentResolver.openInputStream(uri)
                            ?: error("Не удалось открыть выбранный файл")
                        source.use { inputStream ->
                            modelFile.outputStream().use { output -> inputStream.copyTo(output) }
                        }
                    }
                    modelPath = modelFile.absolutePath
                    prefs.edit().putString("model_path", modelPath).apply()
                    modelStatus = "Файл скопирован. Загружаю модель…"
                } catch (e: Exception) {
                    modelStatus = "Ошибка импорта: ${e.message ?: "неизвестная ошибка"}"
                } finally {
                    importing = false
                }
            }
        }
    }

    LaunchedEffect(modelPath) {
        if (modelPath.isBlank()) {
            modelStatus = "Модель не выбрана"
        } else {
            try {
                modelStatus = "Ожидаю запуск движка…"
                val state = engine.state.first {
                    it is InferenceEngine.State.Initialized ||
                        it is InferenceEngine.State.ModelReady ||
                        it is InferenceEngine.State.Error
                }
                if (state is InferenceEngine.State.ModelReady) {
                    withContext(Dispatchers.IO) { engine.cleanUp() }
                } else if (state is InferenceEngine.State.Error) {
                    withContext(Dispatchers.IO) { engine.cleanUp() }
                }
                modelStatus = "Загружаю локальную модель…"
                engine.loadModel(modelPath)
                engine.setSystemPrompt(systemPrompt)
                modelStatus = "Модель готова к работе"
            } catch (e: Exception) {
                modelStatus = "Не удалось загрузить модель: ${e.message ?: "проверь GGUF-файл"}"
            }
        }
    }

    LaunchedEffect(messages.size, messages.lastOrNull()?.text) {
        saveMessages(context, messages)
    }
    LaunchedEffect(memories.size, memories.joinToString("|")) {
        saveMemories(context, memories)
    }

    MaterialTheme(colorScheme = darkColorScheme(
        primary = Lime, onPrimary = Ink, background = Ink,
        surface = Panel, onSurface = MainText, onBackground = MainText
    )) {
        Scaffold(
            containerColor = Ink,
            bottomBar = {
                NavigationBar(containerColor = Color(0xFF151A26), tonalElevation = 0.dp) {
                    val tabs = listOf(
                        Screen.CHAT to Icons.Default.ChatBubbleOutline,
                        Screen.MEMORY to Icons.Default.PsychologyAlt,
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
                    status = if (engineState is InferenceEngine.State.ModelReady) "Локальный ИИ активен" else modelStatus,
                    onNewChat = {
                        messages.clear()
                        input = ""
                        screen = Screen.CHAT
                    }
                )
                when (screen) {
                    Screen.CHAT -> ChatScreen(
                        messages = messages,
                        input = input,
                        onInput = { input = it },
                        onSend = {
                            val q = input.trim()
                            if (q.isNotEmpty()) {
                                messages.add(ChatMessage(q, true))
                                val answerIndex = messages.size
                                messages.add(ChatMessage("", false))
                                input = ""
                                if (engineState is InferenceEngine.State.ModelReady) {
                                    val memoryContext = memories.joinToString("\n") { "- $it" }
                                    val prompt = if (memoryContext.isBlank()) q else
                                        "Сохранённая память о пользователе:\n$memoryContext\n\nЗапрос пользователя:\n$q"
                                    scope.launch {
                                        try {
                                            val answer = StringBuilder()
                                            engine.sendUserPrompt(prompt, maxTokens.toInt()).collect { token ->
                                                answer.append(token)
                                                if (answerIndex < messages.size) {
                                                    messages[answerIndex] = ChatMessage(answer.toString(), false)
                                                }
                                            }
                                            if (answer.isEmpty() && answerIndex < messages.size) {
                                                messages[answerIndex] = ChatMessage("Модель не вернула текст. Попробуй другой запрос или проверь совместимость модели.", false)
                                            }
                                        } catch (e: Exception) {
                                            if (answerIndex < messages.size) {
                                                messages[answerIndex] = ChatMessage("Ошибка генерации: ${e.message ?: "не удалось получить ответ"}", false)
                                            }
                                        }
                                    }
                                } else {
                                    messages[answerIndex] = ChatMessage(
                                        "Сначала выбери GGUF-модель в разделе «Настройки». Сейчас в приложении есть движок ИИ, но без файла весов ему нечего запускать.",
                                        false
                                    )
                                }
                            }
                        }
                    )
                    Screen.MEMORY -> MemoryScreen(
                        memories = memories,
                        onAdd = { fact ->
                            if (fact.isNotBlank()) memories.add(fact.trim())
                        },
                        onDelete = { memories.removeAt(it) }
                    )
                    Screen.SETTINGS -> SettingsScreen(
                        modelPath = modelPath,
                        modelStatus = modelStatus,
                        importing = importing,
                        onPickModel = { modelPicker.launch(arrayOf("*/*")) },
                        maxTokens = maxTokens,
                        onMaxTokens = {
                            maxTokens = it
                            prefs.edit().putInt("max_tokens", it.toInt()).apply()
                        },
                        systemPrompt = systemPrompt,
                        onSystemPrompt = {
                            systemPrompt = it
                            prefs.edit().putString("system_prompt", it).apply()
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun TopBar(status: String, onNewChat: () -> Unit) {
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
            Text(status, color = Muted, fontSize = 10.sp, maxLines = 1)
        }
        IconButton(
            onClick = onNewChat,
            modifier = Modifier.size(42.dp).clip(RoundedCornerShape(14.dp)).background(Panel)
        ) { Icon(Icons.Default.AddComment, "Новый чат", tint = MainText) }
    }
}

@Composable
private fun ChatScreen(
    messages: List<ChatMessage>,
    input: String,
    onInput: (String) -> Unit,
    onSend: () -> Unit
) {
    val listState = rememberLazyListState()
    LaunchedEffect(messages.size, messages.lastOrNull()?.text) {
        if (messages.isNotEmpty()) listState.animateScrollToItem(messages.lastIndex)
    }
    Column(Modifier.fillMaxSize().padding(horizontal = 18.dp)) {
        if (messages.isEmpty()) {
            Column(Modifier.weight(1f).fillMaxWidth(), verticalArrangement = Arrangement.Center) {
                Box(
                    Modifier.size(54.dp).clip(RoundedCornerShape(18.dp)).background(Raised),
                    contentAlignment = Alignment.Center
                ) { Icon(Icons.Default.AutoAwesome, null, tint = Lime, modifier = Modifier.size(27.dp)) }
                Spacer(Modifier.height(22.dp))
                Text("Привет, я YCAI.", color = MainText, fontSize = 30.sp, lineHeight = 36.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(8.dp))
                Text("Локальный ИИ-помощник. Выбери модель в настройках и задавай вопросы.", color = Muted, fontSize = 15.sp, lineHeight = 23.sp)
                Spacer(Modifier.height(20.dp))
                Text("Поддерживаются модели в формате GGUF.", color = Lime, fontSize = 12.sp)
            }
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
        MessageComposer(input, onInput, onSend)
        Spacer(Modifier.height(10.dp))
        Text(
            "Ответы создаются локальной моделью и могут содержать ошибки.",
            color = Color(0xFF687386), fontSize = 10.sp,
            modifier = Modifier.fillMaxWidth().padding(bottom = 7.dp),
            textAlign = TextAlign.Center
        )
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
                Text(message.text.ifBlank { "Думаю…" }, color = Color(0xFFDCE1E9), fontSize = 14.sp, lineHeight = 22.sp)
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
private fun MemoryScreen(
    memories: List<String>,
    onAdd: (String) -> Unit,
    onDelete: (Int) -> Unit
) {
    var draft by remember { mutableStateOf("") }
    Column(Modifier.fillMaxSize().padding(horizontal = 20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Text("Память YCAI", color = MainText, fontSize = 25.sp, fontWeight = FontWeight.Bold)
        Text("Добавляй факты и предпочтения. YCAI будет учитывать их при следующих запросах.", color = Muted, fontSize = 13.sp, lineHeight = 20.sp)
        OutlinedTextField(
            value = draft, onValueChange = { draft = it },
            modifier = Modifier.fillMaxWidth(),
            placeholder = { Text("Например: я изучаю Kotlin и Android") },
            minLines = 2,
            colors = OutlinedTextFieldDefaults.colors(
                focusedTextColor = MainText, unfocusedTextColor = MainText,
                focusedBorderColor = Lime, unfocusedBorderColor = Stroke,
                focusedLabelColor = Lime, cursorColor = Lime
            )
        )
        Button(
            onClick = { onAdd(draft); draft = "" },
            enabled = draft.isNotBlank(),
            colors = ButtonDefaults.buttonColors(containerColor = Lime, contentColor = Ink)
        ) { Icon(Icons.Default.Add, null); Spacer(Modifier.width(6.dp)); Text("Сохранить факт") }
        Text("СОХРАНЁННЫЕ ФАКТЫ · ${memories.size}", color = Muted, fontSize = 10.sp, fontWeight = FontWeight.Bold)
        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            itemsIndexed(memories) { index, fact ->
                Surface(color = Panel, shape = RoundedCornerShape(14.dp), border = BorderStroke(1.dp, Stroke)) {
                    Row(Modifier.fillMaxWidth().padding(13.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(fact, Modifier.weight(1f), color = MainText, fontSize = 13.sp, lineHeight = 19.sp)
                        IconButton(onClick = { onDelete(index) }) {
                            Icon(Icons.Default.DeleteOutline, "Удалить", tint = Muted)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingsScreen(
    modelPath: String,
    modelStatus: String,
    importing: Boolean,
    onPickModel: () -> Unit,
    maxTokens: Float,
    onMaxTokens: (Float) -> Unit,
    systemPrompt: String,
    onSystemPrompt: (String) -> Unit
) {
    Column(
        Modifier.fillMaxSize().padding(horizontal = 20.dp),
        verticalArrangement = Arrangement.spacedBy(15.dp)
    ) {
        Text("Настройки", color = MainText, fontSize = 25.sp, fontWeight = FontWeight.Bold)
        Surface(color = Panel, shape = RoundedCornerShape(18.dp), border = BorderStroke(1.dp, Stroke)) {
            Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Memory, null, tint = Lime)
                    Spacer(Modifier.width(9.dp))
                    Text("Локальная модель", color = MainText, fontWeight = FontWeight.SemiBold)
                }
                Text(modelStatus, color = Muted, fontSize = 12.sp, lineHeight = 18.sp)
                if (modelPath.isNotBlank()) Text(File(modelPath).name, color = Lime, fontSize = 11.sp, maxLines = 2)
                Button(
                    onClick = onPickModel,
                    enabled = !importing,
                    colors = ButtonDefaults.buttonColors(containerColor = Lime, contentColor = Ink)
                ) {
                    if (importing) CircularProgressIndicator(Modifier.size(17.dp), strokeWidth = 2.dp, color = Ink)
                    else Icon(Icons.Default.FolderOpen, null)
                    Spacer(Modifier.width(8.dp))
                    Text(if (importing) "Импорт…" else "Выбрать GGUF-файл")
                }
                Text("Модель хранится на устройстве. После импорта сеть не нужна. Для телефона лучше выбирать небольшие квантованные модели.", color = Muted, fontSize = 11.sp, lineHeight = 17.sp)
            }
        }
        Surface(color = Panel, shape = RoundedCornerShape(18.dp), border = BorderStroke(1.dp, Stroke)) {
            Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Длина ответа", color = MainText, fontWeight = FontWeight.SemiBold)
                Text("${maxTokens.toInt()} токенов максимум", color = Muted, fontSize = 12.sp)
                Slider(
                    value = maxTokens, onValueChange = onMaxTokens,
                    valueRange = 128f..1024f,
                    steps = 6,
                    colors = SliderDefaults.colors(thumbColor = Lime, activeTrackColor = Lime)
                )
                Text("Большие ответы требуют больше времени и оперативной памяти.", color = Muted, fontSize = 11.sp)
            }
        }
        Text("СИСТЕМНЫЕ ИНСТРУКЦИИ", color = Muted, fontSize = 10.sp, fontWeight = FontWeight.Bold)
        OutlinedTextField(
            value = systemPrompt, onValueChange = onSystemPrompt,
            modifier = Modifier.fillMaxWidth(),
            minLines = 4,
            colors = OutlinedTextFieldDefaults.colors(
                focusedTextColor = MainText, unfocusedTextColor = MainText,
                focusedBorderColor = Lime, unfocusedBorderColor = Stroke,
                cursorColor = Lime
            )
        )
        Text("Инструкции применяются при следующей загрузке модели.", color = Muted, fontSize = 11.sp)
    }
}
