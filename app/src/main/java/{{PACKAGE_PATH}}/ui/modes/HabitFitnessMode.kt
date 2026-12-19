package {{PACKAGE_NAME}}.ui.modes

import android.content.Context
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import {{PACKAGE_NAME}}.ui.components.ThemedSurfaceCard
import {{PACKAGE_NAME}}.utils.AppFeatureConfig
import {{PACKAGE_NAME}}.utils.LocalStore
import kotlinx.coroutines.delay
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

private const val KEY_HABITS = "fitness_daily_habits"
private const val KEY_WATER_ML = "fitness_water_ml"
private const val WATER_GOAL_ML = 2500

data class HabitItem(
    val id: String,
    val title: String,
    val doneToday: Boolean = false,
    val streak: Int = 0
)

private data class WorkoutStep(val name: String, val durationSec: Int, val isRest: Boolean = false)

/**
 * Mode 17: HABIT_FITNESS
 * 3-tab wellness hub:
 * 1. Daily Habit Checklist with persistent streak counter
 * 2. Water Intake Tracker (+250ml buttons + circular progress ring)
 * 3. 7-Minute Home Workout Timer with exercise steps & rest countdown
 */
@Composable
fun HabitFitnessMode(
    modifier: Modifier = Modifier
) {
    val tabs = listOf("Habits", "Water", "Workout")
    var selectedTab by remember { mutableIntStateOf(0) }

    Column(modifier = modifier.fillMaxSize()) {
        TabRow(selectedTabIndex = selectedTab) {
            tabs.forEachIndexed { idx, label ->
                Tab(
                    selected = selectedTab == idx,
                    onClick = { selectedTab = idx },
                    text = { Text(text = label) }
                )
            }
        }
        when (selectedTab) {
            0 -> HabitsTab(modifier = Modifier.weight(1f))
            1 -> WaterTrackerTab(modifier = Modifier.weight(1f))
            else -> WorkoutTimerTab(modifier = Modifier.weight(1f))
        }
    }
}

@Composable
private fun HabitsTab(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    var habits by remember { mutableStateOf(loadHabits(context)) }
    var draftHabit by remember { mutableStateOf("") }

    fun save(updated: List<HabitItem>) {
        habits = updated
        saveHabits(context, updated)
    }

    val doneCount = habits.count { it.doneToday }
    val progress = if (habits.isEmpty()) 0f else doneCount.toFloat() / habits.size.toFloat()

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        ThemedSurfaceCard(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "Today's Progress: $doneCount / ${habits.size}",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                )
                LinearProgressIndicator(progress = { progress }, modifier = Modifier.fillMaxWidth())
            }
        }

        if (AppFeatureConfig.ALLOW_USER_ADD_ITEMS) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = draftHabit,
                    onValueChange = { draftHabit = it },
                    placeholder = { Text(text = "New daily habit...") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                Button(
                    onClick = {
                        val text = draftHabit.trim()
                        if (text.isEmpty()) return@Button
                        save(listOf(HabitItem(UUID.randomUUID().toString(), text, false, 0)) + habits)
                        draftHabit = ""
                    }
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = "Add habit")
                }
            }
        }

        habits.forEach { habit ->
            ThemedSurfaceCard(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Checkbox(
                        checked = habit.doneToday,
                        onCheckedChange = { checked ->
                            save(
                                habits.map {
                                    if (it.id == habit.id) {
                                        val nextStreak = if (checked) it.streak + 1 else (it.streak - 1).coerceAtLeast(0)
                                        it.copy(doneToday = checked, streak = nextStreak)
                                    } else it
                                }
                            )
                        }
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = habit.title,
                            style = MaterialTheme.typography.bodyMedium.copy(
                                fontWeight = FontWeight.SemiBold,
                                textDecoration = if (habit.doneToday) TextDecoration.LineThrough else TextDecoration.None
                            )
                        )
                        Text(
                            text = "Streak: ${habit.streak} days",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    IconButton(onClick = { save(habits.filterNot { it.id == habit.id }) }) {
                        Icon(Icons.Rounded.Delete, contentDescription = "Delete")
                    }
                }
            }
        }

        OutlinedButton(
            onClick = { save(habits.map { it.copy(doneToday = false) }) },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(text = "Start New Day (Keep Streaks)")
        }
    }
}

@Composable
private fun WaterTrackerTab(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    var waterMl by remember { mutableIntStateOf(LocalStore.getInt(context, KEY_WATER_ML, 500)) }
    val progress = (waterMl.toFloat() / WATER_GOAL_ML.toFloat()).coerceIn(0f, 1f)
    val trackColor = MaterialTheme.colorScheme.surfaceContainerHighest
    val ringColor = Color(0xFF0288D1)

    fun updateWater(amount: Int) {
        val next = amount.coerceAtLeast(0)
        waterMl = next
        LocalStore.putInt(context, KEY_WATER_ML, next)
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(modifier = Modifier.size(210.dp), contentAlignment = Alignment.Center) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val strokeWidth = 22f
                drawArc(
                    color = trackColor,
                    startAngle = -90f,
                    sweepAngle = 360f,
                    useCenter = false,
                    style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                )
                drawArc(
                    color = ringColor,
                    startAngle = -90f,
                    sweepAngle = 360f * progress,
                    useCenter = false,
                    style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                )
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(Icons.Rounded.WaterDrop, contentDescription = null, tint = ringColor, modifier = Modifier.size(32.dp))
                Text(
                    text = "$waterMl ml",
                    style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold)
                )
                Text(
                    text = "of $WATER_GOAL_ML ml (${(progress * 100).toInt()}%)",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Button(onClick = { updateWater(waterMl + 250) }) {
                Text(text = "+250 ml Glass")
            }
            OutlinedButton(onClick = { updateWater(waterMl + 500) }) {
                Text(text = "+500 ml Bottle")
            }
        }
        OutlinedButton(onClick = { updateWater(0) }) {
            Icon(
                imageVector = Icons.Rounded.Refresh,
                contentDescription = null,
                modifier = Modifier
                    .padding(end = 6.dp)
                    .size(16.dp)
            )
            Text(text = "Reset Today")
        }
    }
}

@Composable
private fun WorkoutTimerTab(modifier: Modifier = Modifier) {
    val steps = remember {
        listOf(
            WorkoutStep("Jumping Jacks", 30),
            WorkoutStep("Rest", 10, true),
            WorkoutStep("Wall Sit", 30),
            WorkoutStep("Rest", 10, true),
            WorkoutStep("Push-Ups", 30),
            WorkoutStep("Rest", 10, true),
            WorkoutStep("Abdominal Crunches", 30),
            WorkoutStep("Rest", 10, true),
            WorkoutStep("Squats", 30),
            WorkoutStep("Rest", 10, true),
            WorkoutStep("Plank Hold", 30),
            WorkoutStep("Rest", 10, true),
            WorkoutStep("High Knees", 30)
        )
    }

    var stepIndex by remember { mutableIntStateOf(0) }
    var secondsLeft by remember { mutableIntStateOf(steps.first().durationSec) }
    var isRunning by remember { mutableStateOf(false) }

    val currentStep = steps[stepIndex]

    LaunchedEffect(isRunning, stepIndex) {
        while (isRunning) {
            delay(1000L)
            if (secondsLeft > 1) {
                secondsLeft -= 1
            } else {
                if (stepIndex + 1 < steps.size) {
                    stepIndex += 1
                    secondsLeft = steps[stepIndex].durationSec
                } else {
                    isRunning = false
                    secondsLeft = 0
                }
            }
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(
            imageVector = Icons.Rounded.FitnessCenter,
            contentDescription = null,
            tint = if (currentStep.isRest) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(48.dp)
        )
        Text(
            text = currentStep.name,
            style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold)
        )
        Text(
            text = "Step ${stepIndex + 1} of ${steps.size}" + if (currentStep.isRest) " · Recover" else " · Go!",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = "${secondsLeft}s",
            style = MaterialTheme.typography.displayLarge.copy(fontWeight = FontWeight.Bold),
            color = if (currentStep.isRest) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.primary
        )
        LinearProgressIndicator(
            progress = { (stepIndex + 1).toFloat() / steps.size.toFloat() },
            modifier = Modifier.fillMaxWidth()
        )
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            OutlinedButton(onClick = {
                isRunning = false
                stepIndex = 0
                secondsLeft = steps.first().durationSec
            }) {
                Text(text = "Reset")
            }
            Button(onClick = {
                if (secondsLeft == 0) {
                    stepIndex = 0
                    secondsLeft = steps.first().durationSec
                }
                isRunning = !isRunning
            }) {
                Icon(
                    imageVector = if (isRunning) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                    contentDescription = null,
                    modifier = Modifier
                        .padding(end = 6.dp)
                        .size(18.dp)
                )
                Text(text = if (isRunning) "Pause" else "Start")
            }
        }
    }
}

private fun loadHabits(context: Context): List<HabitItem> {
    val array = LocalStore.getJsonArray(context, KEY_HABITS)
    if (array.length() == 0) {
        return listOf(
            HabitItem("h1", "Morning Walk (20 min)", false, 3),
            HabitItem("h2", "Read 10 Pages", false, 5),
            HabitItem("h3", "Sleep Before 11 PM", false, 2)
        )
    }
    val list = mutableListOf<HabitItem>()
    for (i in 0 until array.length()) {
        val o = array.optJSONObject(i) ?: continue
        list.add(
            HabitItem(
                id = o.optString("id").ifBlank { "h_$i" },
                title = o.optString("title"),
                doneToday = o.optBoolean("doneToday", false),
                streak = o.optInt("streak", 0)
            )
        )
    }
    return list
}

private fun saveHabits(context: Context, habits: List<HabitItem>) {
    val array = JSONArray()
    habits.forEach { h ->
        array.put(
            JSONObject().apply {
                put("id", h.id)
                put("title", h.title)
                put("doneToday", h.doneToday)
                put("streak", h.streak)
            }
        )
    }
    LocalStore.putJsonArray(context, KEY_HABITS, array)
}
