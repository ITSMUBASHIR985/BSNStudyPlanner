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
    var checked by remember { mutableStateOf((0 until 8).map { prefs.getBoolean("task_$it", false) }.toSet()) }
    var note by remember { mutableStateOf(prefs.getString("notes", "") ?: "") }

    MaterialTheme(colorScheme = darkColorScheme(
        primary = Blue, background = Navy, surface = Panel,
        onBackground = White, onSurface = White, secondary = Muted
    )) {
        Scaffold(
            containerColor = Navy,
            bottomBar = {
                NavigationBar(containerColor = Panel, contentColor = White) {
                    listOf("Home", "Subjects", "Schedule", "Revision").forEach { item ->
                        NavigationBarItem(
                            selected = page == item,
                            onClick = { page = item },
                            icon = {
                                Icon(when(item) {
                                    "Home" -> Icons.Default.Home
                                    "Subjects" -> Icons.Default.MenuBook
                                    "Schedule" -> Icons.Default.CalendarMonth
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
                    }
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
                PanelCard(Modifier.weight(1f)) {}
            }
        }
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
