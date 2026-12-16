package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.Cake
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DirectionsWalk
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.RemoveRedEye
import androidx.compose.material.icons.rounded.Timeline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.ActivityLogEntry
import com.example.data.ActivityType
import com.example.data.DailyDiaryEntry
import com.example.data.MemoryCategory
import com.example.data.MemoryEntry
import com.example.data.SpecialDayEntry
import com.example.ui.MayaViewModel
import com.example.ui.StreamState
import com.example.ui.theme.CosmicSurface
import com.example.ui.theme.CosmicSurfaceElevated
import com.example.ui.theme.DeepCosmicNavy
import com.example.ui.theme.MidnightVoid
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MemoryTimelineScreen(
    viewModel: MayaViewModel,
    modifier: Modifier = Modifier
) {
    val profileState by viewModel.profileState.collectAsStateWithLifecycle()
    val memoriesState by viewModel.memoriesState.collectAsStateWithLifecycle()
    val activitiesState by viewModel.activitiesState.collectAsStateWithLifecycle()
    val diariesState by viewModel.diariesState.collectAsStateWithLifecycle()
    val specialDaysState by viewModel.specialDaysState.collectAsStateWithLifecycle()
    val isThinking by viewModel.isThinking.collectAsStateWithLifecycle()

    var selectedTab by remember { mutableIntStateOf(0) }
    var showAddDialog by remember { mutableStateOf(false) }
    var showAddSpecialDayDialog by remember { mutableStateOf(false) }

    val receiptPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            viewModel.analyzePickedPhoto(
                uri,
                "এই ছবি/রসিদ বা নোটের মূল তথ্য পড়ে বাংলায় বুঝিয়ে দাও এবং গুরুত্বপূর্ণ বিষয়গুলো মেমোরিতে সেভ করো।"
            )
        }
    }

    val profile = (profileState as? StreamState.Success)?.data
    val nowMs = System.currentTimeMillis()
    val firstMetMs = (profile?.firstMetMillis ?: nowMs).takeIf { it > 0L } ?: nowMs
    val daysSinceFirstMet = (((nowMs - firstMetMs) / 86_400_000L).toInt() + 1).coerceAtLeast(1)
    val activeDays = (profile?.activeDaysCount ?: 1).coerceAtLeast(1)
    val streakDays = (profile?.currentStreakDays ?: 1).coerceAtLeast(1)
    val totalMessages = profile?.totalMessagesSent ?: 0L

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(MidnightVoid, DeepCosmicNavy)))
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .widthIn(max = 680.dp)
                .align(Alignment.TopCenter)
                .padding(horizontal = 16.dp, vertical = 12.dp)
        ) {
            Text(
                text = "মায়ার স্মৃতি ও দিনলিপি",
                style = MaterialTheme.typography.headlineMedium
            )
            Text(
                text = "মায়া তোমার বলা কথা, পছন্দ, অনুভূতি ও কত দিন ধরে কথা বলছো সব মনে রাখে।",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(modifier = Modifier.height(10.dp))

            Surface(
                color = CosmicSurfaceElevated,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Favorite,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "আমাদের পরিচয়ের ${daysSinceFirstMet}ম দিন",
                            style = MaterialTheme.typography.titleMedium
                        )
                        Text(
                            text = "মোট কথা হয়েছে $activeDays দিন • ধারাবাহিক $streakDays দিন • $totalMessages বার্তা",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                SegmentedButton(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    shape = SegmentedButtonDefaults.itemShape(index = 0, count = 3),
                    icon = { Icon(Icons.Rounded.Memory, contentDescription = null) },
                    modifier = Modifier.testTag("tab_memories_button")
                ) {
                    Text("স্মৃতি")
                }
                SegmentedButton(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    shape = SegmentedButtonDefaults.itemShape(index = 1, count = 3),
                    icon = { Icon(Icons.Rounded.Timeline, contentDescription = null) },
                    modifier = Modifier.testTag("tab_activities_button")
                ) {
                    Text("অ্যাক্টিভিটি")
                }
                SegmentedButton(
                    selected = selectedTab == 2,
                    onClick = { selectedTab = 2 },
                    shape = SegmentedButtonDefaults.itemShape(index = 2, count = 3),
                    icon = { Icon(Icons.Rounded.AutoStories, contentDescription = null) },
                    modifier = Modifier.testTag("tab_diary_button")
                ) {
                    Text("ডায়েরি")
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            when (selectedTab) {
                0 -> MemoriesList(
                    state = memoriesState,
                    onTogglePin = { viewModel.toggleMemoryPin(it) },
                    onDelete = { viewModel.deleteMemory(it.id) }
                )
                1 -> ActivitiesList(state = activitiesState)
                else -> DiaryAndSpecialDaysTab(
                    diariesState = diariesState,
                    specialDaysState = specialDaysState,
                    isGenerating = isThinking,
                    onGenerateTodayDiary = { viewModel.generateTodayDiary() },
                    onUploadReceiptPhoto = {
                        receiptPicker.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    },
                    onOpenAddSpecialDay = { showAddSpecialDayDialog = true },
                    onDeleteSpecialDay = { viewModel.deleteSpecialDay(it) }
                )
            }
        }

        if (selectedTab == 0) {
            FloatingActionButton(
                onClick = { showAddDialog = true },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(20.dp)
                    .testTag("add_memory_fab")
            ) {
                Icon(Icons.Rounded.Add, contentDescription = "Teach Maya a Memory")
            }
        }
    }

    if (showAddDialog) {
        AddMemoryDialog(
            onDismiss = { showAddDialog = false },
            onSave = { fact, category ->
                viewModel.addManualMemory(fact, category)
                showAddDialog = false
            }
        )
    }

    if (showAddSpecialDayDialog) {
        AddSpecialDayDialog(
            onDismiss = { showAddSpecialDayDialog = false },
            onSave = { title, monthDay, note ->
                viewModel.addSpecialDay(title, monthDay, note)
                showAddSpecialDayDialog = false
            }
        )
    }
}

@Composable
private fun MemoriesList(
    state: StreamState<List<MemoryEntry>>,
    onTogglePin: (MemoryEntry) -> Unit,
    onDelete: (MemoryEntry) -> Unit
) {
    when (state) {
        is StreamState.Loading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator()
        }
        is StreamState.Error -> Surface(
            color = MaterialTheme.colorScheme.error.copy(alpha = 0.16f),
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = state.message,
                color = MaterialTheme.colorScheme.error,
                modifier = Modifier.padding(16.dp)
            )
        }
        is StreamState.Success -> {
            val memories = state.data.sortedByDescending { it.pinned }
            if (memories.isEmpty()) {
                EmptyMemoryState(
                    icon = Icons.Rounded.Memory,
                    title = "No memories yet",
                    subtitle = "Talk to Maya or tap + to teach her things you want her to remember forever."
                )
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(bottom = 84.dp)
                ) {
                    items(memories, key = { it.id }) { mem ->
                        MemoryCard(
                            memory = mem,
                            onTogglePin = { onTogglePin(mem) },
                            onDelete = { onDelete(mem) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MemoryCard(
    memory: MemoryEntry,
    onTogglePin: () -> Unit,
    onDelete: () -> Unit
) {
    val dateStr = remember(memory.createdAtMillis) {
        SimpleDateFormat("MMM d, hh:mm a", Locale.getDefault()).format(Date(memory.createdAtMillis))
    }

    Surface(
        color = if (memory.pinned) CosmicSurfaceElevated else CosmicSurface,
        shape = RoundedCornerShape(18.dp),
        tonalElevation = if (memory.pinned) 4.dp else 1.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, top = 12.dp, bottom = 12.dp, end = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text(
                            text = memory.category,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = dateStr,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = memory.fact,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Medium
                )
            }

            IconButton(onClick = onTogglePin) {
                Icon(
                    imageVector = Icons.Rounded.PushPin,
                    contentDescription = if (memory.pinned) "Unpin memory" else "Pin memory",
                    tint = if (memory.pinned) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            IconButton(onClick = onDelete) {
                Icon(
                    imageVector = Icons.Rounded.DeleteOutline,
                    contentDescription = "Delete memory",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun ActivitiesList(state: StreamState<List<ActivityLogEntry>>) {
    when (state) {
        is StreamState.Loading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator()
        }
        is StreamState.Error -> Surface(
            color = MaterialTheme.colorScheme.error.copy(alpha = 0.16f),
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = state.message,
                color = MaterialTheme.colorScheme.error,
                modifier = Modifier.padding(16.dp)
            )
        }
        is StreamState.Success -> {
            if (state.data.isEmpty()) {
                EmptyMemoryState(
                    icon = Icons.Rounded.DirectionsWalk,
                    title = "No activity recorded yet",
                    subtitle = "Walk with your phone, control settings, or ask Maya to look around to populate your timeline."
                )
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(bottom = 24.dp)
                ) {
                    items(state.data, key = { it.id }) { act ->
                        ActivityCard(act)
                    }
                }
            }
        }
    }
}

@Composable
private fun ActivityCard(activity: ActivityLogEntry) {
    val type = ActivityType.fromRaw(activity.activityType)
    val icon = when (type) {
        ActivityType.MOVEMENT -> Icons.Rounded.DirectionsWalk
        ActivityType.PHONE_ACTION -> Icons.Rounded.PhoneAndroid
        ActivityType.EMOTION -> Icons.Rounded.Favorite
        ActivityType.VISION -> Icons.Rounded.RemoveRedEye
        ActivityType.SANDBOX -> Icons.Rounded.Build
    }
    val timeStr = remember(activity.createdAtMillis) {
        SimpleDateFormat("MMM d • hh:mm a", Locale.getDefault()).format(Date(activity.createdAtMillis))
    }

    Surface(
        color = CosmicSurface,
        shape = RoundedCornerShape(18.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.size(44.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = icon,
                        contentDescription = type.label,
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = activity.title,
                    style = MaterialTheme.typography.titleMedium
                )
                if (activity.detail.isNotBlank()) {
                    Text(
                        text = activity.detail,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "$timeStr • ${activity.motionState} • Mood: ${activity.emotionTag}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.secondary
                )
            }
        }
    }
}

@Composable
private fun EmptyMemoryState(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.65f),
            modifier = Modifier.size(56.dp)
        )
        Spacer(modifier = Modifier.height(12.dp))
        Text(text = title, style = MaterialTheme.typography.titleLarge)
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AddMemoryDialog(
    onDismiss: () -> Unit,
    onSave: (String, MemoryCategory) -> Unit
) {
    var fact by remember { mutableStateOf("") }
    var category by remember { mutableStateOf(MemoryCategory.PERSONAL) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Teach Maya a Memory") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = fact,
                    onValueChange = { if (it.length <= 500) fact = it },
                    label = { Text("What should Maya remember?") },
                    placeholder = { Text("e.g. Amar black coffee pochondo") },
                    minLines = 2,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("new_memory_input")
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    MemoryCategory.entries.forEach { cat ->
                        FilterChip(
                            selected = category == cat,
                            onClick = { category = cat },
                            label = { Text(cat.label) }
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { if (fact.isNotBlank()) onSave(fact, category) },
                enabled = fact.isNotBlank(),
                modifier = Modifier.testTag("save_memory_button")
            ) {
                Text("Save Memory")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

@Composable
private fun DiaryAndSpecialDaysTab(
    diariesState: StreamState<List<DailyDiaryEntry>>,
    specialDaysState: StreamState<List<SpecialDayEntry>>,
    isGenerating: Boolean,
    onGenerateTodayDiary: () -> Unit,
    onUploadReceiptPhoto: () -> Unit,
    onOpenAddSpecialDay: () -> Unit,
    onDeleteSpecialDay: (Long) -> Unit
) {
    val diaries = (diariesState as? StreamState.Success)?.data.orEmpty()
    val specialDays = (specialDaysState as? StreamState.Success)?.data.orEmpty()

    LazyColumn(
        verticalArrangement = Arrangement.spacedBy(12.dp),
        contentPadding = PaddingValues(bottom = 24.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = onGenerateTodayDiary,
                    enabled = !isGenerating,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                ) {
                    Text(if (isGenerating) "লিখছে..." else "আজকের ডায়েরি লেখো")
                }
                OutlinedButton(
                    onClick = onUploadReceiptPhoto,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                ) {
                    Icon(Icons.Rounded.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("রসিদ / নোট স্ক্যান")
                }
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Cake, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("বিশেষ দিন ও জন্মদিন", style = MaterialTheme.typography.titleMedium)
                }
                OutlinedButton(onClick = onOpenAddSpecialDay) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("যোগ করো")
                }
            }
        }

        if (specialDays.isEmpty()) {
            item {
                Surface(
                    color = CosmicSurface,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "কোনো জন্মদিন বা বিশেষ দিন এখনো যোগ করা হয়নি।",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(14.dp)
                    )
                }
            }
        } else {
            items(specialDays, key = { "sd_${it.id}" }) { day ->
                Surface(
                    color = CosmicSurfaceElevated,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(start = 14.dp, top = 10.dp, bottom = 10.dp, end = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("${day.title} (${day.monthDay})", style = MaterialTheme.typography.titleSmall)
                            if (day.wishNote.isNotBlank()) {
                                Text(
                                    text = day.wishNote,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        IconButton(onClick = { onDeleteSpecialDay(day.id) }) {
                            Icon(Icons.Rounded.DeleteOutline, contentDescription = "মুছো")
                        }
                    }
                }
            }
        }

        item {
            Spacer(modifier = Modifier.height(4.dp))
            Text("দৈনিক মুড ক্যালেন্ডার ও ডায়েরি", style = MaterialTheme.typography.titleMedium)
        }

        if (diaries.isEmpty()) {
            item {
                Surface(
                    color = CosmicSurface,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "উপরে 'আজকের ডায়েরি লেখো' বাটনে চাপ দিলে মায়া তোমার সারাদিনের অনুভূতি ও কথা নিয়ে ডায়েরি লিখে রাখবে।",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(14.dp)
                    )
                }
            }
        } else {
            items(diaries, key = { "diary_${it.dateKey}" }) { entry ->
                Surface(
                    color = CosmicSurface,
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = entry.dateKey,
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = "${entry.moodLabel} • ${entry.stepsCount} কদম",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.secondary
                            )
                        }
                        Text(
                            text = entry.summaryText,
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AddSpecialDayDialog(
    onDismiss: () -> Unit,
    onSave: (String, String, String) -> Unit
) {
    var title by remember { mutableStateOf("") }
    val todayMd = remember {
        SimpleDateFormat("MM-dd", Locale.US).format(Date())
    }
    var monthDay by remember { mutableStateOf(todayMd) }
    var wishNote by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("নতুন বিশেষ দিন বা জন্মদিন") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { if (it.length <= 50) title = it },
                    label = { Text("উপলক্ষ্য (যেমন: আমার জন্মদিন)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = monthDay,
                    onValueChange = { if (it.length <= 5) monthDay = it },
                    label = { Text("মাস-তারিখ (MM-dd, যেমন 12-16)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = wishNote,
                    onValueChange = { if (it.length <= 180) wishNote = it },
                    label = { Text("মায়া কীভাবে শুভেচ্ছা জানাবে? (ঐচ্ছিক)") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(title, monthDay, wishNote) },
                enabled = title.isNotBlank() && monthDay.length == 5
            ) {
                Text("সেভ করো")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("বাতিল")
            }
        }
    )
}
