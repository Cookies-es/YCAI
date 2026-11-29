package com.ycai.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.ChatBubbleOutline
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.School
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val Bg = Color(0xFF10131D)
private val Panel = Color(0xFF191F2D)
private val Panel2 = Color(0xFF222B3C)
private val Lime = Color(0xFFC8FF59)
private val Purple = Color(0xFF9B8CFF)
private val White = Color(0xFFF4F6F0)
private val Muted = Color(0xFF9AA4B5)
private val Border = Color(0xFF30394B)

private enum class Tab(val title: String) {
    HOME("Обзор"), CHAT("Чат"), MODEL("Модель")
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = android.graphics.Color.rgb(16, 19, 29)
        window.navigationBarColor = android.graphics.Color.rgb(16, 19, 29)
        setContent { YCAIApp() }
    }
}

@Composable
private fun YCAIApp() {
    var selected by remember { mutableStateOf(Tab.HOME) }
    MaterialTheme(colorScheme = darkColorScheme(
        primary = Lime, onPrimary = Bg, background = Bg, surface = Panel,
        onSurface = White, onBackground = White, secondary = Purple
    )) {
        Scaffold(
            containerColor = Bg,
            bottomBar = {
                NavigationBar(containerColor = Color(0xFF151A26), tonalElevation = 0.dp) {
                    listOf(
                        Tab.HOME to Icons.Default.AutoAwesome,
                        Tab.CHAT to Icons.Default.ChatBubbleOutline,
                        Tab.MODEL to Icons.Default.Memory
                    ).forEach { (tab, icon) ->
                        NavigationBarItem(
                            selected = selected == tab,
                            onClick = { selected = tab },
                            icon = { Icon(icon, contentDescription = tab.title) },
                            label = { Text(tab.title, fontSize = 11.sp) },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = Lime, selectedTextColor = Lime,
                                indicatorColor = Panel2, unselectedIconColor = Muted,
                                unselectedTextColor = Muted
                            )
                        )
                    }
                }
            }
        ) { padding ->
            Column(Modifier.fillMaxSize().padding(padding)) {
                Header()
                when (selected) {
                    Tab.HOME -> HomeScreen(onOpenModel = { selected = Tab.MODEL }, onOpenChat = { selected = Tab.CHAT })
                    Tab.CHAT -> ChatScreen()
                    Tab.MODEL -> ModelScreen()
                }
            }
        }
    }
}

@Composable
private fun Header() {
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 22.dp, vertical = 18.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(Modifier.size(42.dp).background(Lime, RoundedCornerShape(14.dp)), contentAlignment = Alignment.Center) {
            Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = Bg, modifier = Modifier.size(23.dp))
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text("YCAI", color = White, fontSize = 20.sp, fontWeight = FontWeight.Black, letterSpacing = 1.5.sp)
            Text("СОБСТВЕННЫЙ ИСКУССТВЕННЫЙ ИНТЕЛЛЕКТ", color = Muted, fontSize = 8.sp, letterSpacing = 1.sp)
        }
        Box(Modifier.background(Panel2, CircleShape).padding(horizontal = 11.dp, vertical = 7.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(6.dp).background(Lime, CircleShape))
                Spacer(Modifier.width(6.dp))
                Text("CORE DEV", color = Lime, fontSize = 9.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun HomeScreen(onOpenModel: () -> Unit, onOpenChat: () -> Unit) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Column {
                Text("ТВОЯ МОДЕЛЬ. С НУЛЯ.", color = Lime, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.4.sp)
                Spacer(Modifier.height(8.dp))
                Text("YCAI начинает с чистого листа.", color = White, fontSize = 31.sp, lineHeight = 37.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(8.dp))
                Text("Собственная архитектура, собственные веса и свой процесс обучения. Без чужих AI API и предобученных моделей.", color = Muted, fontSize = 14.sp, lineHeight = 21.sp)
            }
        }
        item {
            Card(colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(22.dp), border = androidx.compose.foundation.BorderStroke(1.dp, Border)) {
                Column(Modifier.padding(18.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Memory, contentDescription = null, tint = Lime, modifier = Modifier.size(22.dp))
                        Spacer(Modifier.width(9.dp))
                        Text("СОСТОЯНИЕ ЯДРА", color = Muted, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
                    }
                    Spacer(Modifier.height(17.dp))
                    Text("Архитектура создана", color = White, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(5.dp))
                    Text("Обучение ещё не запускалось. Сохранённых весов пока нет.", color = Muted, fontSize = 13.sp, lineHeight = 19.sp)
                    Spacer(Modifier.height(16.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.CheckCircle, contentDescription = null, tint = Lime, modifier = Modifier.size(17.dp))
                        Spacer(Modifier.width(7.dp))
                        Text("Transformer • случайная инициализация", color = Lime, fontSize = 11.sp)
                    }
                }
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                MetricCard("4", "СЛОЯ", Modifier.weight(1f))
                MetricCard("128", "РАЗМЕР СКРЫТОГО СЛОЯ", Modifier.weight(1f))
                MetricCard("260", "ТОКЕНОВ", Modifier.weight(1f))
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(onClick = onOpenModel, modifier = Modifier.weight(1f), shape = RoundedCornerShape(14.dp), colors = ButtonDefaults.buttonColors(containerColor = Lime, contentColor = Bg)) {
                    Icon(Icons.Default.School, contentDescription = null, modifier = Modifier.size(17.dp))
                    Spacer(Modifier.width(7.dp))
                    Text("О ядре", fontWeight = FontWeight.Bold)
                }
                OutlinedButton(onClick = onOpenChat, modifier = Modifier.weight(1f), shape = RoundedCornerShape(14.dp), border = androidx.compose.foundation.BorderStroke(1.dp, Border), colors = ButtonDefaults.outlinedButtonColors(contentColor = White)) {
                    Icon(Icons.Default.ChatBubbleOutline, contentDescription = null, modifier = Modifier.size(17.dp))
                    Spacer(Modifier.width(7.dp))
                    Text("Открыть чат")
                }
            }
        }
        item {
            Text("ПЛАН РАЗРАБОТКИ", color = Muted, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.2.sp)
            StepRow("01", "Ядро Transformer", "Готов первый экспериментальный код", true)
            StepRow("02", "Обучение с нуля", "Нужен подготовленный текстовый корпус", false)
            StepRow("03", "Проверка качества", "Тесты генерации и сохранения весов", false)
            StepRow("04", "Запуск на Android", "Подключим собственный формат checkpoint", false)
        }
    }
}

@Composable
private fun MetricCard(value: String, label: String, modifier: Modifier = Modifier) {
    Card(modifier, colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(16.dp)) {
        Column(Modifier.padding(12.dp)) {
            Text(value, color = White, fontSize = 21.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(3.dp))
            Text(label, color = Muted, fontSize = 8.sp, lineHeight = 11.sp)
        }
    }
}

@Composable
private fun StepRow(number: String, title: String, subtitle: String, done: Boolean) {
    Row(Modifier.fillMaxWidth().padding(top = 12.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(34.dp).background(if (done) Lime.copy(alpha = .14f) else Panel2, CircleShape), contentAlignment = Alignment.Center) {
            Text(number, color = if (done) Lime else Muted, fontSize = 11.sp, fontWeight = FontWeight.Bold)
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(title, color = White, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
            Text(subtitle, color = Muted, fontSize = 11.sp)
        }
        if (done) Icon(Icons.Default.CheckCircle, contentDescription = "Готово", tint = Lime, modifier = Modifier.size(18.dp))
    }
}

@Composable
private fun ChatScreen() {
    Column(Modifier.fillMaxSize().padding(20.dp)) {
        Text("ЧАТ YCAI", color = White, fontSize = 24.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(7.dp))
        Text("Интерфейс готовится к подключению собственной модели.", color = Muted, fontSize = 13.sp, lineHeight = 19.sp)
        Spacer(Modifier.height(20.dp))
        Card(colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(20.dp), border = androidx.compose.foundation.BorderStroke(1.dp, Border)) {
            Column(Modifier.padding(18.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Memory, contentDescription = null, tint = Lime)
                    Spacer(Modifier.width(9.dp))
                    Text("YCAI CORE", color = White, fontWeight = FontWeight.Bold)
                }
                Spacer(Modifier.height(12.dp))
                Text("Модель ещё не обучена и не подключена к Android. Я не буду подменять её чужим API или выдавать заранее заготовленные ответы за работу нейросети.", color = Muted, fontSize = 13.sp, lineHeight = 20.sp)
                Spacer(Modifier.height(14.dp))
                Text("Чат станет доступен после обучения и интеграции собственного checkpoint.", color = Lime, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
            }
        }
        Spacer(Modifier.weight(1f))
        OutlinedTextField(
            value = "", onValueChange = {}, enabled = false,
            modifier = Modifier.fillMaxWidth(),
            placeholder = { Text("Чат пока недоступен", color = Muted) },
            shape = RoundedCornerShape(16.dp),
            colors = OutlinedTextFieldDefaults.colors(disabledBorderColor = Border, disabledTextColor = Muted)
        )
    }
}

@Composable
private fun ModelScreen() {
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(20.dp), verticalArrangement = Arrangement.spacedBy(13.dp)) {
        item {
            Text("YCAI CORE", color = White, fontSize = 25.sp, fontWeight = FontWeight.Bold)
            Text("Техническая информация о собственной модели", color = Muted, fontSize = 13.sp)
        }
        item { InfoCard("Архитектура", "Decoder-only Transformer на PyTorch. Все параметры создаются случайно при инициализации.") }
        item { InfoCard("Токенизатор", "Собственный UTF-8 byte-level tokenizer: 256 байтовых токенов и 4 специальных ID.") }
        item { InfoCard("Конфигурация MVP", "4 слоя • 4 головы внимания • hidden size 128 • контекст 256 токенов.") }
        item { InfoCard("Формат весов", "Собственный versioned PyTorch checkpoint. Файл появится после первого успешного запуска обучения.") }
        item { InfoCard("Чего пока нет", "Обученного корпуса, готовых весов, instruction tuning и Android inference. Эти этапы ещё впереди.") }
        item {
            Card(colors = CardDefaults.cardColors(containerColor = Panel2), shape = RoundedCornerShape(18.dp)) {
                Row(Modifier.padding(16.dp), verticalAlignment = Alignment.Top) {
                    Icon(Icons.Default.Info, contentDescription = null, tint = Purple)
                    Spacer(Modifier.width(10.dp))
                    Text("Небольшая модель нужна для проверки всей цепочки обучения. Она не будет сопоставима с большими коммерческими ассистентами.", color = White, fontSize = 12.sp, lineHeight = 18.sp)
                }
            }
        }
    }
}

@Composable
private fun InfoCard(title: String, body: String) {
    Card(colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(17.dp), border = androidx.compose.foundation.BorderStroke(1.dp, Border)) {
        Column(Modifier.padding(16.dp)) {
            Text(title, color = Lime, fontSize = 13.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(6.dp))
            Text(body, color = Muted, fontSize = 12.sp, lineHeight = 18.sp)
        }
    }
}
