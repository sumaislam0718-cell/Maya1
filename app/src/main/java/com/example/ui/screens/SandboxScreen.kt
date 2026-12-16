package com.example.ui.screens

import android.content.Intent
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.CheckBox
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Web
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.SandboxWorkItem
import com.example.data.SandboxWorkType
import com.example.ui.MayaViewModel
import com.example.ui.StreamState
import com.example.ui.theme.CosmicSurface
import com.example.ui.theme.CosmicSurfaceElevated
import com.example.ui.theme.DeepCosmicNavy
import com.example.ui.theme.MidnightVoid

@Composable
fun SandboxScreen(
    viewModel: MayaViewModel,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    @Suppress("DEPRECATION")
    val clipboardManager = LocalClipboardManager.current

    val sandboxState by viewModel.sandboxItemsState.collectAsStateWithLifecycle()
    val selectedId by viewModel.selectedSandboxId.collectAsStateWithLifecycle()
    val isThinking by viewModel.isThinking.collectAsStateWithLifecycle()
    val aiErrorBanner by viewModel.aiErrorBanner.collectAsStateWithLifecycle()

    var taskDraft by remember { mutableStateOf("") }
    var copiedNotice by remember { mutableStateOf<String?>(null) }

    val items = (sandboxState as? StreamState.Success)?.data.orEmpty()
    val activeItem = remember(items, selectedId) {
        items.firstOrNull { it.id == selectedId } ?: items.firstOrNull()
    }

    val exportFileLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("*/*")
    ) { uri ->
        val item = activeItem ?: return@rememberLauncherForActivityResult
        if (uri != null) {
            try {
                context.contentResolver.openOutputStream(uri)?.use { out ->
                    out.write(item.content.toByteArray(Charsets.UTF_8))
                }
                copiedNotice = "ফোন স্টোরেজে ফাইল সেভ করা হয়েছে!"
            } catch (e: Exception) {
                copiedNotice = "ফাইল সেভ করা যায়নি: ${e.localizedMessage}"
            }
        }
    }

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
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "মায়ার স্যান্ডবক্স",
                        style = MaterialTheme.typography.headlineMedium
                    )
                    Text(
                        text = "যেকোনো কাজ বলো বা লেখো—টুল, তালিকা, লেখা বা কোড এখানেই তৈরি হবে।",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (isThinking) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(26.dp),
                        strokeWidth = 2.5.dp
                    )
                }
            }

            // Task Input Bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = taskDraft,
                    onValueChange = { taskDraft = it },
                    placeholder = { Text("মায়াকে কী কাজ করতে বলবে?") },
                    singleLine = true,
                    shape = RoundedCornerShape(22.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = MaterialTheme.colorScheme.onSurface,
                        unfocusedTextColor = MaterialTheme.colorScheme.onSurface,
                        cursorColor = MaterialTheme.colorScheme.primary,
                        focusedBorderColor = MaterialTheme.colorScheme.primary,
                        unfocusedBorderColor = MaterialTheme.colorScheme.outline,
                        focusedContainerColor = CosmicSurface,
                        unfocusedContainerColor = CosmicSurface
                    ),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                    keyboardActions = KeyboardActions(
                        onSend = {
                            if (taskDraft.isNotBlank() && !isThinking) {
                                val cmd = taskDraft
                                taskDraft = ""
                                viewModel.runWorkInSandbox(cmd)
                            }
                        }
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("sandbox_task_input")
                )
                Spacer(modifier = Modifier.width(8.dp))
                FilledIconButton(
                    onClick = {
                        if (taskDraft.isNotBlank() && !isThinking) {
                            val cmd = taskDraft
                            taskDraft = ""
                            viewModel.runWorkInSandbox(cmd)
                        }
                    },
                    enabled = taskDraft.isNotBlank() && !isThinking,
                    modifier = Modifier
                        .size(52.dp)
                        .testTag("sandbox_run_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.Send,
                        contentDescription = "স্যান্ডবক্সে কাজ চালাও"
                    )
                }
            }

            // Bengali Quick-Work Chips
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val presets = listOf(
                    "মিনি ক্যালকুলেটর বানাও" to "স্যান্ডবক্সে আমার জন্য একটা সুন্দর ইন্টারেক্টিভ মিনি ক্যালকুলেটর বানাও",
                    "ধাঁধা ও কুইজ" to "স্যান্ডবক্সে বাংলায় মজার ইন্টারেক্টিভ ধাঁধা ও কুইজ গেম তৈরি করো",
                    "টিক-ট্যাক-টো গেম" to "স্যান্ডবক্সে সুন্দর ডার্ক থিমে খেলার জন্য টিক-ট্যাক-টো (Tic-Tac-Toe) গেম তৈরি করো",
                    "আজকের কাজের লিস্ট" to "আজকের জন্য একটা কাজের চেকলিস্ট তৈরি করো",
                    "বাংলা কবিতা লিখো" to "বৃষ্টি আর মন ভালো করার মতো একটা সুন্দর বাংলা কবিতা লিখে দাও",
                    "দৈনিক রুটিন বানাও" to "পড়াশোনা ও কাজের জন্য একটা স্বাস্থ্যকর দৈনিক রুটিন চেকলিস্ট তৈরি করো",
                    "ফোকাস টাইমার" to "স্যান্ডবক্সে একটা সুন্দর ২৫ মিনিটের পোমোডোরো ফোকাস টাইমার তৈরি করো"
                )
                presets.forEach { (label, prompt) ->
                    AssistChip(
                        onClick = { if (!isThinking) viewModel.runWorkInSandbox(prompt) },
                        enabled = !isThinking,
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Rounded.AutoAwesome,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                        },
                        label = { Text(label) },
                        colors = AssistChipDefaults.assistChipColors(containerColor = CosmicSurfaceElevated)
                    )
                }
            }

            AnimatedVisibility(visible = aiErrorBanner != null || copiedNotice != null) {
                val msg = aiErrorBanner ?: copiedNotice ?: ""
                Surface(
                    color = if (aiErrorBanner != null) {
                        MaterialTheme.colorScheme.error.copy(alpha = 0.16f)
                    } else {
                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f)
                    },
                    shape = RoundedCornerShape(14.dp),
                    onClick = {
                        viewModel.clearBanners()
                        copiedNotice = null
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = msg,
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (aiErrorBanner != null) {
                            MaterialTheme.colorScheme.error
                        } else {
                            MaterialTheme.colorScheme.onPrimaryContainer
                        },
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }

            // Saved Sandbox Switcher Strip
            if (items.isNotEmpty()) {
                Text(
                    text = "মায়ার তৈরি কাজসমূহ (${items.size})",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.secondary
                )
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(vertical = 2.dp)
                ) {
                    items(items, key = { it.id }) { item ->
                        val isSelected = activeItem?.id == item.id
                        val wType = SandboxWorkType.fromRaw(item.workType)
                        Surface(
                            color = if (isSelected) MaterialTheme.colorScheme.primaryContainer else CosmicSurface,
                            shape = RoundedCornerShape(14.dp),
                            onClick = { viewModel.selectSandboxItem(item.id) },
                            modifier = Modifier
                                .widthIn(min = 120.dp, max = 210.dp)
                                .border(
                                    width = if (isSelected) 1.5.dp else 1.dp,
                                    color = if (isSelected) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
                                    },
                                    shape = RoundedCornerShape(14.dp)
                                )
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = workTypeIcon(wType),
                                    contentDescription = wType.label,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = item.title.ifBlank { wType.label },
                                    style = MaterialTheme.typography.labelLarge,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }

            // Main Sandbox Runner Stage
            when (sandboxState) {
                is StreamState.Loading -> {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(220.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator()
                    }
                }
                is StreamState.Error -> {
                    Surface(
                        color = MaterialTheme.colorScheme.error.copy(alpha = 0.16f),
                        shape = RoundedCornerShape(18.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = (sandboxState as StreamState.Error).message,
                            color = MaterialTheme.colorScheme.error,
                            modifier = Modifier.padding(16.dp)
                        )
                    }
                }
                is StreamState.Success -> {
                    if (activeItem == null) {
                        SandboxEmptyStage(
                            onTryDemo = {
                                if (!isThinking) {
                                    viewModel.runWorkInSandbox(
                                        "স্যান্ডবক্সে আমার জন্য একটা সুন্দর ইন্টারেক্টিভ মিনি ক্যালকুলেটর বানাও"
                                    )
                                }
                            }
                        )
                    } else {
                        SandboxWorkStage(
                            item = activeItem,
                            onSpeak = {
                                val wType = SandboxWorkType.fromRaw(activeItem.workType)
                                val toRead = if (wType == SandboxWorkType.INTERACTIVE_WIDGET) {
                                    "তোমার জন্য স্যান্ডবক্সে ${activeItem.title} তৈরি করেছি। এখন ব্যবহার করে দেখো।"
                                } else {
                                    activeItem.content
                                }
                                viewModel.speakText(toRead)
                            },
                            onCopy = {
                                @Suppress("DEPRECATION")
                                clipboardManager.setText(AnnotatedString(activeItem.content))
                                copiedNotice = "কপি করা হয়েছে!"
                            },
                            onShare = {
                                val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                    type = "text/plain"
                                    putExtra(Intent.EXTRA_SUBJECT, activeItem.title)
                                    putExtra(Intent.EXTRA_TEXT, activeItem.content)
                                }
                                context.startActivity(
                                    Intent.createChooser(shareIntent, activeItem.title)
                                )
                            },
                            onExport = {
                                val wType = SandboxWorkType.fromRaw(activeItem.workType)
                                val ext = if (wType == SandboxWorkType.INTERACTIVE_WIDGET) "html" else "txt"
                                val safeName = activeItem.title
                                    .replace(Regex("[^a-zA-Z0-9_\\-]"), "_")
                                    .ifBlank { "maya_work" }
                                exportFileLauncher.launch("${safeName}.$ext")
                            },
                            onDelete = { viewModel.deleteSandboxItem(activeItem.id) },
                            onToggleChecklistLine = { idx ->
                                viewModel.toggleSandboxChecklistLine(activeItem, idx)
                            }
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@Composable
private fun SandboxWorkStage(
    item: SandboxWorkItem,
    onSpeak: () -> Unit,
    onCopy: () -> Unit,
    onShare: () -> Unit,
    onExport: () -> Unit,
    onDelete: () -> Unit,
    onToggleChecklistLine: (Int) -> Unit
) {
    val workType = SandboxWorkType.fromRaw(item.workType)

    Surface(
        color = CosmicSurface,
        shape = RoundedCornerShape(20.dp),
        tonalElevation = 3.dp,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("sandbox_active_stage")
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = workTypeIcon(workType),
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = workType.label,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
                Spacer(modifier = Modifier.weight(1f))
                IconButton(onClick = onSpeak, modifier = Modifier.testTag("sandbox_speak_button")) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.VolumeUp,
                        contentDescription = "মায়ার কণ্ঠে শোনো",
                        tint = MaterialTheme.colorScheme.secondary
                    )
                }
                IconButton(onClick = onCopy, modifier = Modifier.testTag("sandbox_copy_button")) {
                    Icon(
                        imageVector = Icons.Rounded.ContentCopy,
                        contentDescription = "কপি করো",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(onClick = onExport, modifier = Modifier.testTag("sandbox_export_button")) {
                    Icon(
                        imageVector = Icons.Rounded.Download,
                        contentDescription = "ফাইল সেভ করো",
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
                IconButton(onClick = onShare, modifier = Modifier.testTag("sandbox_share_button")) {
                    Icon(
                        imageVector = Icons.Rounded.Share,
                        contentDescription = "শেয়ার করো",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(onClick = onDelete, modifier = Modifier.testTag("sandbox_delete_button")) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteOutline,
                        contentDescription = "মুছে ফেলো",
                        tint = MaterialTheme.colorScheme.error
                    )
                }
            }

            Text(
                text = item.title.ifBlank { workType.label },
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.SemiBold
            )

            when (workType) {
                SandboxWorkType.INTERACTIVE_WIDGET -> {
                    InteractiveWidgetRunner(
                        itemKey = "${item.id}_${item.updatedAtMillis}",
                        rawHtml = item.content
                    )
                }
                SandboxWorkType.CHECKLIST -> {
                    ChecklistRunner(
                        content = item.content,
                        completedCsv = item.completedIndicesCsv,
                        onToggleLine = onToggleChecklistLine
                    )
                }
                SandboxWorkType.CODE -> {
                    Surface(
                        color = CosmicSurfaceElevated,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        SelectionContainer {
                            Text(
                                text = item.content,
                                style = MaterialTheme.typography.bodyMedium.copy(fontFamily = FontFamily.Monospace),
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(14.dp)
                            )
                        }
                    }
                }
                SandboxWorkType.DOCUMENT -> {
                    Surface(
                        color = CosmicSurfaceElevated,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        SelectionContainer {
                            Text(
                                text = item.content,
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.padding(14.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun InteractiveWidgetRunner(
    itemKey: String,
    rawHtml: String
) {
    val bgArgb = CosmicSurfaceElevated.toArgb()
    val htmlDocument = remember(itemKey, rawHtml) {
        val trimmed = rawHtml.trim()
        if (trimmed.contains("<html", ignoreCase = true) ||
            trimmed.contains("<!doctype", ignoreCase = true)
        ) {
            trimmed
        } else {
            """
            <!DOCTYPE html>
            <html>
            <head>
              <meta name="viewport" content="width=device-width, initial-scale=1.0" />
              <style>
                body { font-family: sans-serif; margin: 12px; background: #141C38; color: #F8FAFC; }
                button { background: #38BDF8; color: #070B19; border: none; padding: 10px 14px; border-radius: 10px; font-weight: bold; }
                input { padding: 8px; border-radius: 8px; border: 1px solid #334155; background: #0C1226; color: #F8FAFC; }
              </style>
            </head>
            <body>$trimmed</body>
            </html>
            """.trimIndent()
        }
    }

    AndroidView(
        factory = { ctx ->
            WebView(ctx).apply {
                setBackgroundColor(bgArgb)
                settings.javaScriptEnabled = true
                settings.domStorageEnabled = true
                settings.allowFileAccess = false
                settings.allowContentAccess = false
                webViewClient = WebViewClient()
            }
        },
        update = { webView ->
            if (webView.tag != itemKey) {
                webView.tag = itemKey
                webView.loadDataWithBaseURL(null, htmlDocument, "text/html", "UTF-8", null)
            }
        },
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 340.dp, max = 440.dp)
            .clip(RoundedCornerShape(14.dp))
            .testTag("sandbox_webview_runner")
    )
}

@Composable
private fun ChecklistRunner(
    content: String,
    completedCsv: String,
    onToggleLine: (Int) -> Unit
) {
    val lines = remember(content) {
        content.lines()
            .map { line ->
                line.trim()
                    .removePrefix("- [ ] ")
                    .removePrefix("- [x] ")
                    .removePrefix("- [X] ")
                    .removePrefix("- ")
                    .removePrefix("* ")
            }
            .filter { it.isNotBlank() }
    }
    val completedSet = remember(completedCsv) {
        completedCsv.split(",").mapNotNull { it.trim().toIntOrNull() }.toSet()
    }
    val doneCount = lines.indices.count { it in completedSet }
    val progress = if (lines.isEmpty()) 0f else doneCount.toFloat() / lines.size.toFloat()

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "অগ্রগতি: $doneCount / ${lines.size} সম্পন্ন",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.secondary
            )
        }
        LinearProgressIndicator(
            progress = { progress },
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(RoundedCornerShape(50))
        )

        lines.forEachIndexed { idx, line ->
            val checked = idx in completedSet
            Surface(
                color = CosmicSurfaceElevated,
                shape = RoundedCornerShape(12.dp),
                onClick = { onToggleLine(idx) },
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Checkbox(
                        checked = checked,
                        onCheckedChange = { onToggleLine(idx) }
                    )
                    Text(
                        text = line,
                        style = MaterialTheme.typography.bodyLarge,
                        textDecoration = if (checked) TextDecoration.LineThrough else TextDecoration.None,
                        color = if (checked) {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        } else {
                            MaterialTheme.colorScheme.onSurface
                        },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

@Composable
private fun SandboxEmptyStage(onTryDemo: () -> Unit) {
    Surface(
        color = CosmicSurface,
        shape = RoundedCornerShape(22.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.Build,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(48.dp)
            )
            Text(
                text = "মায়ার আলাদা কাজের স্যান্ডবক্স প্রস্তুত!",
                style = MaterialTheme.typography.titleLarge
            )
            Text(
                text = "এখানে মায়া তোমার জন্য সত্যিকারের কাজ করে দেবে—ইন্টারেক্টিভ মিনি অ্যাপ ও ক্যালকুলেটর, কাজের তালিকা, বাংলা চিঠি-কবিতা বা প্রোগ্রামিং কোড।",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(4.dp))
            AssistChip(
                onClick = onTryDemo,
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                },
                label = { Text("উদাহরণ: মিনি ক্যালকুলেটর বানাও") },
                modifier = Modifier.testTag("sandbox_demo_button")
            )
        }
    }
}

private fun workTypeIcon(type: SandboxWorkType) = when (type) {
    SandboxWorkType.INTERACTIVE_WIDGET -> Icons.Rounded.Web
    SandboxWorkType.CHECKLIST -> Icons.Rounded.CheckBox
    SandboxWorkType.CODE -> Icons.Rounded.Code
    SandboxWorkType.DOCUMENT -> Icons.Rounded.Description
}
