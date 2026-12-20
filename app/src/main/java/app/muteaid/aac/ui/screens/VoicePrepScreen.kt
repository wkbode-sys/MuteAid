package app.muteaid.aac.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import app.muteaid.aac.data.ParsedExportSummary
import app.muteaid.aac.model.AppSettings
import app.muteaid.aac.model.HarvestedPhrase
import app.muteaid.aac.ui.i18n.UiStrings
import app.muteaid.aac.ui.theme.fontFamilyForText

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun VoicePrepScreen(
    settings: AppSettings,
    strings: UiStrings,
    isListeningMode: Boolean,
    listeningStatus: String,
    lastTranscript: String,
    importedFileName: String?,
    parsedExport: ParsedExportSummary?,
    harvestQueue: List<HarvestedPhrase>,
    onStartListening: () -> Unit,
    onStopListening: () -> Unit,
    onToggleMessageBanking: (Boolean) -> Unit,
    onOpenVoicePacks: () -> Unit,
    onFilePicked: (Uri) -> Unit,
    onExtractPhrases: (senderFilter: String?, stripPrivate: Boolean) -> Unit,
    onToggleHarvestItem: (String) -> Unit,
    onUpdateHarvestCategory: (String, String) -> Unit,
    onDismissHarvestItem: (String) -> Unit,
    onPreviewHarvestPhrase: (HarvestedPhrase) -> Unit,
    onApproveSelected: (saveToQuickPhrases: Boolean) -> Unit,
    onClearQueue: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var selectedSender by remember(parsedExport) {
        mutableStateOf(parsedExport?.detectedSenders?.firstOrNull())
    }
    var stripPrivateInfo by remember { mutableStateOf(true) }

    val filePicker = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) onFilePicked(uri)
    }

    val permLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { results ->
        if (results[Manifest.permission.RECORD_AUDIO] == true) {
            onStartListening()
        }
    }

    fun requestPermissionsAndStartListening() {
        val needed = mutableListOf<String>()
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            needed.add(Manifest.permission.RECORD_AUDIO)
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            needed.add(Manifest.permission.POST_NOTIFICATIONS)
        }
        if (needed.isEmpty()) {
            onStartListening()
        } else {
            permLauncher.launch(needed.toTypedArray())
        }
    }

    val selectedCount = harvestQueue.count { it.selected }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 12.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        contentPadding = PaddingValues(bottom = 28.dp)
    ) {
        // Privacy guarantee banner
        item {
            Surface(
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        Icons.Default.Shield,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(Modifier.width(10.dp))
                    Text(
                        text = "100% On-Device & Private. MuteAid never reads other apps in the background and never uploads your messages or audio.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
            }
        }

        // Section 1: Opt-In Listening Mode (Pre-Muteness Prep)
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Default.Mic,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Spacer(Modifier.width(8.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = strings.voicePrepListeningTitle,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = "Pre-muteness phrase prep while you still have your voice",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Text(
                        text = "Transcribes locally with a clear persistent notification whenever the mic is active. Raw audio is discarded immediately unless you opt into Message Banking below.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onToggleMessageBanking(!settings.messageBankingInListeningMode) }
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
                            Text("Message Banking (Save Real Voice)", fontWeight = FontWeight.Medium)
                            Text(
                                text = "Save short clips of your actual voice alongside captured phrases (requires offline Whisper/SenseVoice pack)",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = settings.messageBankingInListeningMode,
                            onCheckedChange = onToggleMessageBanking
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = {
                                if (isListeningMode) onStopListening() else requestPermissionsAndStartListening()
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (isListeningMode) MaterialTheme.colorScheme.error
                                else MaterialTheme.colorScheme.primary
                            ),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                if (isListeningMode) Icons.Default.Stop else Icons.Default.Mic,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(if (isListeningMode) strings.voicePrepStopListening else strings.voicePrepStartListening)
                        }
                        OutlinedButton(onClick = onOpenVoicePacks) {
                            Icon(Icons.Default.Download, null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("ASR Packs")
                        }
                    }

                    if (isListeningMode || lastTranscript.isNotBlank()) {
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(10.dp)) {
                                Text(
                                    text = "Status: $listeningStatus",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.SemiBold
                                )
                                if (lastTranscript.isNotBlank()) {
                                    Spacer(Modifier.height(4.dp))
                                    Text(
                                        text = "Last captured: \"$lastTranscript\"",
                                        style = MaterialTheme.typography.bodySmall
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Section 2: Learn from My Messages (Local Export Importer)
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Default.FolderOpen,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Spacer(Modifier.width(8.dp))
                        Column {
                            Text(
                                text = strings.voicePrepImportTitle,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = "WhatsApp Export chat (.txt), Email (.eml / .mbox), or .csv",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Text(
                        text = "In WhatsApp, open any chat → Menu → More → Export chat → Without media. Then select that .txt file here to harvest your recurring phrases locally.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    OutlinedButton(
                        onClick = {
                            filePicker.launch(arrayOf("text/*", "message/*", "application/octet-stream", "*/*"))
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Default.FolderOpen, null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(importedFileName?.let { "$it" } ?: strings.voicePrepPickFile)
                    }

                    if (parsedExport != null) {
                        HorizontalDivider()
                        if (parsedExport.detectedSenders.isNotEmpty()) {
                            Text(
                                text = "Filter to only your own messages:",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                FilterChip(
                                    selected = selectedSender == null,
                                    onClick = { selectedSender = null },
                                    label = { Text("All lines") }
                                )
                                parsedExport.detectedSenders.forEach { sender ->
                                    FilterChip(
                                        selected = selectedSender == sender,
                                        onClick = { selectedSender = sender },
                                        label = { Text(sender) }
                                    )
                                }
                            }
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { stripPrivateInfo = !stripPrivateInfo },
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "Strip URLs, phone numbers & emails",
                                style = MaterialTheme.typography.bodySmall,
                                modifier = Modifier.weight(1f)
                            )
                            Switch(checked = stripPrivateInfo, onCheckedChange = { stripPrivateInfo = it })
                        }

                        Button(
                            onClick = { onExtractPhrases(selectedSender, stripPrivateInfo) },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Extract Recurring Phrases (${parsedExport.totalLinesParsed} lines)")
                        }
                    }
                }
            }
        }

        // Section 3: Review & Approve Queue
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${strings.voicePrepReviewTitle} (${harvestQueue.size})",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.primary
                )
                if (harvestQueue.isNotEmpty()) {
                    TextButton(onClick = onClearQueue) {
                        Text("Clear Queue")
                    }
                }
            }
        }

        if (harvestQueue.isEmpty()) {
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "No harvested phrases waiting for review yet. Import a WhatsApp chat export, share a phrase to MuteAid, or turn on Listening Mode to build your personal phrase bank!",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(14.dp)
                    )
                }
            }
        } else {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = { onApproveSelected(true) },
                        enabled = selectedCount > 0,
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Default.CheckCircle, null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("${strings.voicePrepKeepSelected} ($selectedCount)")
                    }
                    OutlinedButton(
                        onClick = { onApproveSelected(false) },
                        enabled = selectedCount > 0
                    ) {
                        Text("Learn Only")
                    }
                }
            }

            items(harvestQueue, key = { it.id }) { item ->
                HarvestReviewCard(
                    item = item,
                    settings = settings,
                    onToggle = { onToggleHarvestItem(item.id) },
                    onCategoryChanged = { cat -> onUpdateHarvestCategory(item.id, cat) },
                    onPreview = { onPreviewHarvestPhrase(item) },
                    onDismiss = { onDismissHarvestItem(item.id) }
                )
            }
        }
    }
}

@Composable
private fun HarvestReviewCard(
    item: HarvestedPhrase,
    settings: AppSettings,
    onToggle: () -> Unit,
    onCategoryChanged: (String) -> Unit,
    onPreview: () -> Unit,
    onDismiss: () -> Unit
) {
    val quickCategories = listOf("Everyday", "Faith", "Home", "Medical", "Food & Drink")
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Checkbox(checked = item.selected, onCheckedChange = { onToggle() })
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = item.text,
                        fontFamily = fontFamilyForText(item.text, settings.spokenLanguage),
                        fontSize = if (settings.largePrint) 19.sp else 15.sp,
                        fontWeight = FontWeight.Medium
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "${item.source.label} • ×${item.count}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (!item.audioClipPath.isNullOrBlank()) {
                            Text(
                                text = "• Real Voice Saved",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
                IconButton(onClick = onPreview) {
                    Icon(
                        if (!item.audioClipPath.isNullOrBlank()) Icons.Default.GraphicEq
                        else Icons.AutoMirrored.Filled.VolumeUp,
                        contentDescription = "Preview phrase"
                    )
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Default.Close, contentDescription = "Dismiss")
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                quickCategories.forEach { cat ->
                    FilterChip(
                        selected = item.suggestedCategory == cat,
                        onClick = { onCategoryChanged(cat) },
                        label = { Text(cat, fontSize = 12.sp) }
                    )
                }
            }
        }
    }
}
