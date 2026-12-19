package app.muteaid.aac.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.InputChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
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
import app.muteaid.aac.model.AppSettings
import app.muteaid.aac.model.AttentionSound
import app.muteaid.aac.model.SpeakMode
import app.muteaid.aac.model.ThemeMode
import app.muteaid.aac.model.VoiceOption
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    settings: AppSettings,
    availableVoices: List<VoiceOption>,
    customWords: List<String>,
    onBack: () -> Unit,
    onUpdateSettings: ((AppSettings) -> AppSettings) -> Unit,
    onSelectVoiceAndPreview: (String?) -> Unit,
    onPreviewVoice: () -> Unit,
    onRefreshVoices: () -> Unit,
    onOpenVoiceInstaller: (android.content.Context) -> Unit,
    onTestAttention: () -> Unit,
    onAddCustomWord: (String) -> Unit,
    onRemoveCustomWord: (String) -> Unit,
    onResetLearned: () -> Unit
) {
    val context = LocalContext.current
    var showVoicePicker by remember { mutableStateOf(false) }
    var newCustomWord by remember { mutableStateOf("") }
    var confirmResetLearned by remember { mutableStateOf(false) }

    val selectedVoiceLabel = remember(settings.selectedVoiceName, availableVoices) {
        availableVoices.firstOrNull { it.name == settings.selectedVoiceName }?.displayName
            ?: "System Default Voice"
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Settings") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 14.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // 1. Voice & Speech Section
            SettingsSectionCard(title = "Voice & Speech") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            onRefreshVoices()
                            showVoicePicker = true
                        }
                        .padding(vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            Icons.Default.RecordVoiceOver,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Spacer(Modifier.width(12.dp))
                        Column {
                            Text("Voice", fontWeight = FontWeight.Medium)
                            Text(
                                text = selectedVoiceLabel,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    TextButton(onClick = {
                        onRefreshVoices()
                        showVoicePicker = true
                    }) {
                        Text("Change")
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = onPreviewVoice,
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.AutoMirrored.Filled.VolumeUp, null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Test Voice")
                    }
                    OutlinedButton(
                        onClick = { onOpenVoiceInstaller(context) },
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Default.Download, null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("More Voices")
                    }
                }

                Spacer(Modifier.height(6.dp))

                // Speed slider
                Text(
                    text = "Speaking Speed: ${String.format(Locale.US, "%.2fx", settings.speechRate)}",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium
                )
                Slider(
                    value = settings.speechRate,
                    onValueChange = { rate -> onUpdateSettings { it.copy(speechRate = rate) } },
                    valueRange = 0.5f..1.8f
                )

                // Pitch slider
                Text(
                    text = "Voice Pitch: ${String.format(Locale.US, "%.2fx", settings.pitch)}",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium
                )
                Slider(
                    value = settings.pitch,
                    onValueChange = { pitch -> onUpdateSettings { it.copy(pitch = pitch) } },
                    valueRange = 0.6f..1.5f
                )

                HorizontalDivider(modifier = Modifier.padding(vertical = 6.dp))

                Text(
                    text = "Speaking Mode",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium
                )
                SpeakMode.entries.forEach { mode ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onUpdateSettings { it.copy(speakMode = mode) } }
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = settings.speakMode == mode,
                            onClick = { onUpdateSettings { it.copy(speakMode = mode) } }
                        )
                        Column {
                            Text(mode.label, fontWeight = FontWeight.Medium)
                            Text(
                                text = mode.description,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                SettingsToggleRow(
                    title = "Auto-clear after speaking",
                    subtitle = "Clears the text box after you tap Speak",
                    checked = settings.autoClearAfterSpeak,
                    onCheckedChange = { v -> onUpdateSettings { it.copy(autoClearAfterSpeak = v) } }
                )
            }

            // 2. Attention Alert (Spoken-style chime + flashlight blink)
            SettingsSectionCard(title = "Attention Alert") {
                Text(
                    text = "Alert Sound",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    AttentionSound.entries.forEach { sound ->
                        FilterChip(
                            selected = settings.attentionSound == sound,
                            onClick = { onUpdateSettings { it.copy(attentionSound = sound) } },
                            label = { Text(sound.label) }
                        )
                    }
                }
                SettingsToggleRow(
                    title = "Blink Flashlight on Alert",
                    subtitle = "Flashes rear LED to get attention in noisy places",
                    checked = settings.attentionFlashlight,
                    onCheckedChange = { v -> onUpdateSettings { it.copy(attentionFlashlight = v) } }
                )
                OutlinedButton(
                    onClick = onTestAttention,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Default.NotificationsActive, null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Test Attention Alert")
                }
            }

            // 3. Display & Accessibility (Spoken-style options)
            SettingsSectionCard(title = "Display & Accessibility") {
                Text(
                    text = "Appearance",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ThemeMode.entries.forEach { mode ->
                        FilterChip(
                            selected = settings.themeMode == mode,
                            onClick = { onUpdateSettings { it.copy(themeMode = mode) } },
                            label = { Text(mode.label) }
                        )
                    }
                }

                SettingsToggleRow(
                    title = "Large Print",
                    subtitle = "Bigger text and larger tap targets across the app",
                    checked = settings.largePrint,
                    onCheckedChange = { v -> onUpdateSettings { it.copy(largePrint = v) } }
                )
                SettingsToggleRow(
                    title = "Word Dividers",
                    subtitle = "Show clear borders around each predicted word",
                    checked = settings.wordDividers,
                    onCheckedChange = { v -> onUpdateSettings { it.copy(wordDividers = v) } }
                )
                SettingsToggleRow(
                    title = "Icons on Predictions",
                    subtitle = "Pair predicted words with helpful visual cues",
                    checked = settings.showPredictionIcons,
                    onCheckedChange = { v -> onUpdateSettings { it.copy(showPredictionIcons = v) } }
                )
                SettingsToggleRow(
                    title = "Saved Phrases: Speak on Tap",
                    subtitle = "Turn off to insert phrases into the editor instead",
                    checked = settings.savedPhraseTapSpeaks,
                    onCheckedChange = { v -> onUpdateSettings { it.copy(savedPhraseTapSpeaks = v) } }
                )
                SettingsToggleRow(
                    title = "Keep Saved Phrases Open",
                    subtitle = "Stay on Saved Phrases after tapping an item",
                    checked = settings.keepSavedPhrasesOpen,
                    onCheckedChange = { v -> onUpdateSettings { it.copy(keepSavedPhrasesOpen = v) } }
                )
            }

            // 4. Personal Vocabulary & Adaptive Predictions
            SettingsSectionCard(title = "Personal Vocabulary & Learning") {
                Text(
                    text = "MuteAid automatically learns your phrasing as you speak (stored privately on your device). Add names, doctors, or favorite words below:",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = newCustomWord,
                        onValueChange = { newCustomWord = it },
                        label = { Text("Custom word or name") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    Button(
                        onClick = {
                            if (newCustomWord.isNotBlank()) {
                                onAddCustomWord(newCustomWord.trim())
                                newCustomWord = ""
                            }
                        },
                        enabled = newCustomWord.isNotBlank()
                    ) {
                        Icon(Icons.Default.Add, contentDescription = "Add word")
                    }
                }

                if (customWords.isNotEmpty()) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        customWords.forEach { word ->
                            InputChip(
                                selected = false,
                                onClick = { onRemoveCustomWord(word) },
                                label = { Text(word) },
                                trailingIcon = {
                                    Icon(
                                        Icons.Default.Close,
                                        contentDescription = "Remove $word",
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            )
                        }
                    }
                }

                OutlinedButton(
                    onClick = { confirmResetLearned = true },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Reset Learned Predictions")
                }
            }

            Spacer(Modifier.height(16.dp))
        }
    }

    if (showVoicePicker) {
        AlertDialog(
            onDismissRequest = { showVoicePicker = false },
            title = {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Choose Voice")
                    IconButton(onClick = onRefreshVoices) {
                        Icon(Icons.Default.Refresh, contentDescription = "Refresh voices")
                    }
                }
            },
            text = {
                if (availableVoices.isEmpty()) {
                    Text("No individual voices reported by Android yet. Using system default voice.")
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 380.dp)
                    ) {
                        item {
                            Text(
                                text = "Tip: HD voices usually sound the most natural. Tap any voice to hear a preview.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(bottom = 8.dp)
                            )
                        }
                        item {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onSelectVoiceAndPreview(null) }
                                    .padding(vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                RadioButton(
                                    selected = settings.selectedVoiceName == null,
                                    onClick = { onSelectVoiceAndPreview(null) }
                                )
                                Column {
                                    Text("System Default Voice", fontWeight = FontWeight.Medium)
                                    Text(
                                        "Uses your phone's default TTS voice",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                        items(availableVoices, key = { it.name }) { voice ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onSelectVoiceAndPreview(voice.name) }
                                    .padding(vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                RadioButton(
                                    selected = settings.selectedVoiceName == voice.name,
                                    onClick = { onSelectVoiceAndPreview(voice.name) }
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(voice.displayName, fontWeight = FontWeight.Medium)
                                    Text(
                                        text = voice.localeDisplay,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showVoicePicker = false }) {
                    Text("Done")
                }
            }
        )
    }

    if (confirmResetLearned) {
        AlertDialog(
            onDismissRequest = { confirmResetLearned = false },
            title = { Text("Reset learned predictions?") },
            text = { Text("This clears the sentence patterns MuteAid has learned from your speech. Your custom words and saved phrases are kept.") },
            confirmButton = {
                TextButton(onClick = {
                    confirmResetLearned = false
                    onResetLearned()
                }) {
                    Text("Reset")
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmResetLearned = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
private fun SettingsSectionCard(
    title: String,
    content: @Composable () -> Unit
) {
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
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.primary
            )
            content()
        }
    }
}

@Composable
private fun SettingsToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(title, fontWeight = FontWeight.Medium)
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
