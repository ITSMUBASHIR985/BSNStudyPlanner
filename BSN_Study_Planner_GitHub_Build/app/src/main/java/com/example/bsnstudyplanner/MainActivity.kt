package com.example.bsnstudyplanner

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

private val Navy = Color(0xFF0B1220)
private val Panel = Color(0xFF172337)
private val Blue = Color(0xFF69A7FF)
private val Muted = Color(0xFFAAB8CC)
private val White = Color(0xFFF4F7FC)

data class Subject(val name: String, val initial: Int, val priority: String, val note: String)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { PlannerApp() }
    }
}

@Composable
fun PlannerApp() {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("bsn_planner", 0) }
    val subjects = remember {
        listOf(
            Subject("Medical-Surgical Nursing-II", 2, "High", "2 chapters reported complete"),
            Subject("Pathophysiology-II", 2, "Medium", "2 chapters reported complete"),
            Subject("Health Assessment-II", 2, "Medium", "2 chapters reported complete"),
            Subject("Applied Psychology", 2, "Very high", "2 units; foundational revision needed"),
            Subject("Professional Ethics", 2, "Very high", "2 units; foundational revision needed"),
            Subject("Pharmacology-II", 1, "High", "1 chapter reported complete")
        )
    }
    var counts by remember {
        mutableStateOf(subjects.indices.map { prefs.getInt("subject_$it", subjects[it].initial) })
    }
    var page by remember { mutableStateOf("Home") }
    var checked by remember { mutableStateOf((0 until 8).filter { prefs.getBoolean("task_$it", false) }.toSet()) }
    var note by remember { mutableStateOf(prefs.getString("notes", "") ?: "") }

    MaterialTheme(colorScheme = darkColorScheme(
        primary = Blue, background = Navy, surface = Panel,
        onBackground = White, onSurface = White, secondary = Muted
    )) {
        Scaffold(
            containerColor = Navy,
            bottomBar = {
                NavigationBar(containerColor = Panel, contentColor = White) {
                    listOf("Home", "Subjects", "Schedule", "Revision", "AI Quiz").forEach { item ->
                        NavigationBarItem(
                            selected = page == item,
                            onClick = { page = item },
                            icon = {
                                Icon(when(item) {
                                    "Home" -> Icons.Default.Home
                                    "Subjects" -> Icons.Default.MenuBook
                                    "Schedule" -> Icons.Default.CalendarMonth
                                    "AI Quiz" -> Icons.Default.Quiz
                                    else -> Icons.Default.Replay
                                }, contentDescription = item)
                            },
                            label = { Text(item, fontSize = 10.sp) }
                        )
                    }
                }
            }
        ) { padding ->
            Column(Modifier.fillMaxSize().padding(padding).background(Navy)) {
                when(page) {
                    "Home" -> HomePage(subjects, counts, checked.size)
                    "Subjects" -> SubjectsPage(subjects, counts) { i, value ->
                        counts = counts.toMutableList().also { it[i] = value }
                        prefs.edit().putInt("subject_$i", value).apply()
                        val widgetManager = android.appwidget.AppWidgetManager.getInstance(context)
                        val widgetIds = widgetManager.getAppWidgetIds(android.content.ComponentName(context, StudyProgressWidget::class.java))
                        StudyProgressWidget().onUpdate(context, widgetManager, widgetIds)
                    }
                    "AI Quiz" -> AiQuizPage()
                    "Schedule" -> SchedulePage(checked) { i, value ->
                        checked = if(value) checked + i else checked - i
                        prefs.edit().putBoolean("task_$i", value).apply()
                    }
                    else -> RevisionPage(note) {
                        note = it
                        prefs.edit().putString("notes", it).apply()
                    }
                }
            }
        }
    }
}

@Composable
fun Header(title: String, subtitle: String) {
    Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 18.dp)) {
        Text("BSN • 4TH SEMESTER", color = Blue, fontSize = 11.sp, fontWeight = FontWeight.Bold)
        Text(title, color = White, fontSize = 25.sp, fontWeight = FontWeight.Bold)
        Text(subtitle, color = Muted, fontSize = 12.sp)
    }
}

@Composable
fun PanelCard(content: @Composable ColumnScope.() -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = Panel),
        shape = RoundedCornerShape(18.dp)
    ) { Column(Modifier.padding(16.dp), content = content) }
}

@Composable
fun HomePage(subjects: List<Subject>, counts: List<Int>, completedTasks: Int) {
    val days = ChronoUnit.DAYS.between(LocalDate.now(), LocalDate.of(2027, 1, 28)).coerceAtLeast(0)
    LazyColumn(contentPadding = PaddingValues(bottom = 18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item { Header("Study Command Center", "Your personal exam preparation hub") }
        item {
            Row(Modifier.padding(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                MetricCard("Days to target", "$days", "28 Jan 2027 • tentative", Modifier.weight(1f))
                MetricCard("Daily tasks", "$completedTasks / 8", "Marked complete", Modifier.weight(1f))
            }
        }
        item {
            Column(Modifier.padding(horizontal = 16.dp)) {
                Text("Your subjects", color = White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
            }
        }
        itemsIndexed(subjects) { i, subject ->
            Column(Modifier.padding(horizontal = 16.dp)) {
                PanelCard {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(subject.name, color = White, fontWeight = FontWeight.SemiBold)
                            Text("${counts[i]} completed • ${subject.priority} priority", color = Muted, fontSize = 12.sp)
                        }
                        Text("›", color = Blue, fontSize = 28.sp)
                    }
                }
            }
        }
        item {
            Text("Keep it consistent. Understand first, memorize second.", color = Muted,
                modifier = Modifier.padding(20.dp), fontSize = 12.sp)
        }
    }
}

@Composable
fun MetricCard(label: String, value: String, sub: String, modifier: Modifier = Modifier) {
    Card(modifier, colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(16.dp)) {
        Column(Modifier.padding(14.dp)) {
            Text(label, color = Muted, fontSize = 11.sp)
            Text(value, color = White, fontSize = 23.sp, fontWeight = FontWeight.Bold)
            Text(sub, color = Muted, fontSize = 10.sp)
        }
    }
}

@Composable
fun SubjectsPage(subjects: List<Subject>, counts: List<Int>, update: (Int, Int) -> Unit) {
    Header("Subjects", "Update your completed chapter count")
    LazyColumn(contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        itemsIndexed(subjects) { i, s ->
            PanelCard {
                Text(s.name, color = White, fontWeight = FontWeight.Bold)
                Text("${s.note} • ${s.priority} priority", color = Muted, fontSize = 11.sp)
                Spacer(Modifier.height(12.dp))
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                    OutlinedButton(onClick = { update(i, (counts[i] - 1).coerceAtLeast(0)) }) { Text("−") }
                    Text("${counts[i]} completed", color = White, fontWeight = FontWeight.Bold)
                    Button(onClick = { update(i, counts[i] + 1) }) { Text("+") }
                }
            }
        }
    }
}

@Composable
fun SchedulePage(checked: Set<Int>, toggle: (Int, Boolean) -> Unit) {
    val tasks = listOf(
        "9:30–10:45 AM  •  Medical-Surgical / Pathophysiology",
        "11:00 AM–12:00 PM  •  Pharmacology-II",
        "12:15–1:00 PM  •  Health Assessment-II",
        "1:00–2:00 PM  •  Revision + MCQs",
        "8:00–8:50 PM  •  Applied Psychology",
        "9:00–9:50 PM  •  Professional Ethics",
        "10:30–11:15 PM  •  Morning topic revision",
        "11:15–11:45 PM  •  MCQs + active recall"
    )
    Header("Daily Schedule", "Tick tasks when you actually finish them")
    LazyColumn(contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        itemsIndexed(tasks) { i, task ->
            PanelCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = i in checked, onCheckedChange = { toggle(i, it) })
                    Text(task, color = White, fontSize = 13.sp)
                }
            }
        }
    }
}

@Composable
fun RevisionPage(note: String, onNote: (String) -> Unit) {
    Header("Revision Hub", "Active recall • MCQs • weak topics")
    Column(Modifier.fillMaxSize().padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        PanelCard {
            Text("Chapter completion method", color = White, fontWeight = FontWeight.Bold)
            listOf("Understand the concept", "Make short notes", "Practice 15–30 MCQs", "Solve scenarios", "Retest after 2–3 days", "Complete final revision").forEach {
                Text("•  $it", color = Muted, fontSize = 13.sp, modifier = Modifier.padding(top = 8.dp))
            }
        }
        PanelCard {
            Text("Weak topics & study notes", color = White, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(
                value = note, onValueChange = onNote, modifier = Modifier.fillMaxWidth(),
                placeholder = { Text("Write difficult concepts or MCQ mistakes...") },
                minLines = 5
            )
            Text("Notes are saved on this device.", color = Muted, fontSize = 10.sp)
        }
    }
}


@Composable
fun AiQuizPage() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val subjects = listOf("Medical-Surgical Nursing-II", "Pathophysiology-II", "Health Assessment-II", "Applied Psychology", "Professional Ethics", "Pharmacology-II")
    var endpoint by remember { mutableStateOf(context.getSharedPreferences("bsn_planner", 0).getString("ai_endpoint", "") ?: "") }
    var subject by remember { mutableStateOf(subjects.first()) }
    var count by remember { mutableStateOf("10") }
    var difficulty by remember { mutableStateOf("Mixed") }
    var loading by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf("") }
    var questions by remember { mutableStateOf<List<JSONObject>>(emptyList()) }
    var index by remember { mutableIntStateOf(0) }
    var score by remember { mutableIntStateOf(0) }
    var selected by remember { mutableIntStateOf(-1) }

    Header("AI Quiz Generator", "Online AI practice • PPT/PDF + medical knowledge")
    Column(Modifier.fillMaxSize().padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        if (questions.isEmpty()) {
            OutlinedTextField(value = endpoint, onValueChange = { endpoint = it }, modifier = Modifier.fillMaxWidth(), label = { Text("Secure HTTPS backend URL") }, placeholder = { Text("https://your-server/mcqs") }, singleLine = true)
            Text("AI requires internet. Keep provider API keys on your secure backend, never inside the APK.", color = Muted, fontSize = 11.sp)
            Text("Subject", color = White)
            subjects.forEach { item ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    RadioButton(selected = subject == item, onClick = { subject = item })
                    Text(item, color = White, fontSize = 12.sp)
                }
            }
            OutlinedTextField(value = count, onValueChange = { count = it.filter(Char::isDigit).take(3) }, label = { Text("Number of MCQs (1–100)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
            OutlinedTextField(value = difficulty, onValueChange = { difficulty = it }, label = { Text("Difficulty (Easy / Medium / Hard / Mixed)") }, singleLine = true)
            Button(enabled = !loading && endpoint.startsWith("https://") && (count.toIntOrNull() ?: 0) in 1..100, onClick = {
                context.getSharedPreferences("bsn_planner", 0).edit().putString("ai_endpoint", endpoint).apply()
                loading = true; error = ""
                scope.launch {
                    try {
                        val result = withContext(Dispatchers.IO) {
                            val connection = URL(endpoint).openConnection() as HttpURLConnection
                            connection.requestMethod = "POST"; connection.connectTimeout = 15000; connection.readTimeout = 30000; connection.doOutput = true
                            connection.setRequestProperty("Content-Type", "application/json")
                            val payload = JSONObject().put("subject", subject).put("count", count.toInt()).put("difficulty", difficulty).put("sourceMode", "uploaded_files_plus_medical_knowledge")
                            connection.outputStream.use { it.write(payload.toString().toByteArray(Charsets.UTF_8)) }
                            val body = (if (connection.responseCode in 200..299) connection.inputStream else connection.errorStream).bufferedReader().use { it.readText() }
                            if (connection.responseCode !in 200..299) error("Backend HTTP ${connection.responseCode}: $body")
                            JSONObject(body).getJSONArray("questions").let { array -> (0 until array.length()).map { array.getJSONObject(it) } }
                        }
                        questions = result; index = 0; score = 0; selected = -1
                        if (result.isEmpty()) error = "Backend returned no questions."
                    } catch (e: Exception) { error = e.message ?: "Could not generate questions." }
                    loading = false
                }
            }) { Text(if (loading) "Generating…" else "Generate MCQs") }
            if (error.isNotBlank()) Text(error, color = Color(0xFFFF9298), fontSize = 12.sp)
        } else if (index < questions.size) {
            val q = questions[index]
            val options = q.optJSONArray("options")
            Text("Question ${index + 1} / ${questions.size}     Score: $score", color = Blue, fontWeight = FontWeight.Bold)
            PanelCard { Text(q.optString("question"), color = White, fontWeight = FontWeight.SemiBold) }
            if (options != null) for (i in 0 until options.length()) {
                val correct = q.optInt("answerIndex", -1)
                val color = when { selected == -1 -> Panel; i == correct -> Color(0xFF176B45); i == selected -> Color(0xFF9B3038); else -> Panel }
                Button(onClick = { if (selected == -1) { selected = i; if (i == correct) score++ } }, modifier = Modifier.fillMaxWidth(), colors = ButtonDefaults.buttonColors(containerColor = color)) { Text(options.optString(i), color = White) }
            }
            if (selected != -1) {
                val correct = q.optInt("answerIndex", -1)
                Text(if (selected == correct) "Correct!" else "Incorrect — correct answer: ${options?.optString(correct)}", color = if (selected == correct) Color(0xFF73E0A5) else Color(0xFFFF9298), fontWeight = FontWeight.Bold)
                Text(q.optString("explanation", "No explanation supplied."), color = Muted, fontSize = 13.sp)
                Button(onClick = { index++; selected = -1 }) { Text(if (index == questions.lastIndex) "Finish" else "Next question") }
            }
        } else {
            PanelCard { Text("Quiz complete", color = White, fontWeight = FontWeight.Bold); Text("Score: $score / ${questions.size}", color = Blue, fontSize = 22.sp) }
            Button(onClick = { questions = emptyList(); index = 0; selected = -1 }) { Text("New quiz") }
        }
    }
}
