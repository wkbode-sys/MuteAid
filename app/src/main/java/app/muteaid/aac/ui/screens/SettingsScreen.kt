package app.muteaid.aac.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.material.icons.automirrored.filled.HelpOutline
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Translate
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
import app.muteaid.aac.model.AppLanguage
import app.muteaid.aac.model.AppSettings
import app.muteaid.aac.model.AttentionSound
import app.muteaid.aac.model.CommunicationProfile
import app.muteaid.aac.model.PronunciationRule
import app.muteaid.aac.model.SpeakMode
import app.muteaid.aac.model.ThemeMode
import app.muteaid.aac.model.TtsEngineMode
import app.muteaid.aac.model.VoiceOption
import app.muteaid.aac.ui.i18n.UiStrings
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    settings: AppSettings,
    strings: UiStrings,
    profiles: List<CommunicationProfile>,
    availableVoices: List<VoiceOption>,
    installedNeuralCount: Int,
    loadedNeuralPackName: String?,
    customWords: List<String>,
    onBack: () -> Unit,
    onOpenVoicePacks: () -> Unit,
    onOpenLanguageCleanup: () -> Unit,
    onOpenGlossary: () -> Unit,
    onSetSpokenLanguage: (AppLanguage) -> Unit,
    onSetHomeLanguage: (AppLanguage) -> Unit,
    onSetBilingualBridge: (Boolean) -> Unit,
    onActivateProfile: (CommunicationProfile) -> Unit,
    onAddProfile: (String, AppLanguage, AppLanguage, Boolean) -> Unit,
    onDeleteProfile: (String) -> Unit,
    onUpdateSettings: ((AppSettings) -> AppSettings) -> Unit,
    onSelectVoiceAndPreview: (String?) -> Unit,
    onPreviewVoice: () -> Unit,
    onRefreshVoices: () -> Unit,
    onOpenVoiceInstaller: (android.content.Context) -> Unit,
    onSavePronunciationRule: (String, String, Boolean, Float) -> Unit,
    onDeletePronunciationRule: (String) -> Unit,
    onTestPronunciationRule: (PronunciationRule) -> Unit,
    onTestAttention: () -> Unit,
    onAddCustomWord: (String) -> Unit,
    onRemoveCustomWord: (String) -> Unit,
    onResetLearned: () -> Unit
) {
    val context = LocalContext.current
    var showVoicePicker by remember { mutableStateOf(false) }
    var showAddProfileDialog by remember { mutableStateOf(false) }
    var newCustomWord by remember { mutableStateOf("") }
    var newPronWritten by remember { mutableStateOf("") }
    var newPronSpoken by remember { mutableStateOf("") }
    var newPronSlow by remember { mutableStateOf(true) }
    var newPronSpeed by remember { mutableStateOf(0.78f) }
    var confirmResetLearned by remember { mutableStateOf(false) }

    val selectedVoiceLabel = remember(settings.selectedVoiceName, availableVoices, settings.spokenLanguage) {
        availableVoices.firstOrNull { it.name == settings.selectedVoiceName }?.displayName
            ?: "Auto (${settings.spokenLanguage.englishName} System Voice)"
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(strings.titleSettings) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    IconButton(onClick = onOpenGlossary) {
                        Icon(Icons.AutoMirrored.Filled.HelpOutline, contentDescription = "Plain-Language Guide")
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
            // 1. Languages, Bilingual Bridge & Contextual Profiles
            SettingsSectionCard(title = strings.settingsLanguagesTitle) {
                val visibleLangs = settings.visibleLanguages()
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Spoken Output (${settings.spokenLanguage.flag} ${settings.spokenLanguage.nativeName})",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.weight(1f)
                    )
                    TextButton(onClick = onOpenLanguageCleanup) {
                        Text("🧹 Manage (${visibleLangs.size}/3)", fontWeight = FontWeight.SemiBold)
                    }
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    visibleLangs.forEach { lang ->
                        FilterChip(
                            selected = settings.spokenLanguage == lang,
                            onClick = { onSetSpokenLanguage(lang) },
                            label = { Text(lang.fullLabel) }
                        )
                    }
                }

                SettingsToggleRow(
                    title = "Bilingual Bridge Mode (Dual-Label Tiles)",
                    subtitle = "Show your native home-language label under each spoken word tile",
                    checked = settings.bilingualBridgeMode,
                    onCheckedChange = onSetBilingualBridge
                )

                if (settings.bilingualBridgeMode) {
                    Text(
                        text = "Home / Reading Language (${settings.homeLanguage.fullLabel})",
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Medium
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        visibleLangs.forEach { lang ->
                            FilterChip(
                                selected = settings.homeLanguage == lang,
                                onClick = { onSetHomeLanguage(lang) },
                                label = { Text(lang.shortBadge + " " + lang.englishName) }
                            )
                        }
                    }
                }

                OutlinedButton(
                    onClick = onOpenLanguageCleanup,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("🧹 Manage Languages & Clean Up Storage (Max 3 Active)")
                }

                SettingsToggleRow(
                    title = "Phonetic Transliteration Bar",
                    subtitle = "Type with a Latin keyboard for Chinese, Japanese, Russian, Armenian, Amharic & Persian",
                    checked = settings.showTransliterationBar,
                    onCheckedChange = { v -> onUpdateSettings { it.copy(showTransliterationBar = v) } }
                )

                HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Contextual Profiles (Language + Voice)",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium
                    )
                    TextButton(onClick = { showAddProfileDialog = true }) {
                        Icon(Icons.Default.Add, null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("New")
                    }
                }

                profiles.forEach { profile ->
                    val isActive = settings.activeProfileId == profile.id
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onActivateProfile(profile) }
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = isActive,
                            onClick = { onActivateProfile(profile) }
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(profile.name, fontWeight = FontWeight.Medium)
                            val desc = if (profile.bilingualBridgeMode && profile.homeLanguage != profile.spokenLanguage) {
                                "Bridge: ${profile.homeLanguage.englishName} → ${profile.spokenLanguage.englishName}"
                            } else {
                                profile.spokenLanguage.fullLabel
                            }
                            Text(
                                text = desc,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (profiles.size > 1) {
                            IconButton(onClick = { onDeleteProfile(profile.id) }) {
                                Icon(Icons.Default.Delete, contentDescription = "Delete profile")
                            }
                        }
                    }
                }
            }

            // 2. Voice & Offline Neural Speech (Sherpa-ONNX)
            SettingsSectionCard(title = strings.settingsVoiceTitle) {
                Button(
                    onClick = onOpenVoicePacks,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Default.Download, null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("${strings.btnOfflinePacks} ($installedNeuralCount)")
                }

                if (loadedNeuralPackName != null) {
                    Text(
                        text = "Active Neural Engine: $loadedNeuralPackName",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                }

                Text(
                    text = "Speech Engine Mode",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium
                )
                TtsEngineMode.entries.forEach { mode ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onUpdateSettings { it.copy(ttsEngineMode = mode) } }
                            .padding(vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = settings.ttsEngineMode == mode,
                            onClick = { onUpdateSettings { it.copy(ttsEngineMode = mode) } }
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

                HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))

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
                            Text("Android System Voice (${settings.spokenLanguage.englishName})", fontWeight = FontWeight.Medium)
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
                        Text(strings.btnTestVoice)
                    }
                    OutlinedButton(
                        onClick = { onOpenVoiceInstaller(context) },
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Default.Translate, null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Android TTS")
                    }
                }

                Spacer(Modifier.height(6.dp))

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

            // 2b. Pronunciation & Slower Emphasis (Invisible on Screen)
            SettingsSectionCard(title = "Pronunciation & Emphasis") {
                Text(
                    text = "Tell MuteAid how to pronounce specific words or names slower and more clearly without changing how they appear on screen. Use a comma (e.g. \"Mute, Aid\") to separate blended words cleanly.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                settings.pronunciationRules.forEach { rule ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "${rule.written}  →  ${rule.spoken}",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Medium
                            )
                            Text(
                                text = if (rule.slowEmphasis) {
                                    "Slower & emphasized (${(rule.speedFactor * 100).toInt()}% speed)"
                                } else {
                                    "Normal speed"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        IconButton(onClick = { onTestPronunciationRule(rule) }) {
                            Icon(Icons.AutoMirrored.Filled.VolumeUp, contentDescription = "Test pronunciation")
                        }
                        IconButton(onClick = { onDeletePronunciationRule(rule.id) }) {
                            Icon(Icons.Default.Delete, contentDescription = "Delete pronunciation rule")
                        }
                    }
                }

                HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))

                OutlinedTextField(
                    value = newPronWritten,
                    onValueChange = { newPronWritten = it },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    label = { Text("Word as shown on screen (e.g. MuteAid)") }
                )
                OutlinedTextField(
                    value = newPronSpoken,
                    onValueChange = { newPronSpoken = it },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    label = { Text("How to say it (optional, e.g. Mute, Aid)") }
                )
                SettingsToggleRow(
                    title = "Speak slower & clearly (emphasize)",
                    subtitle = "Slows down and enunciates this word without changing the rest of the sentence",
                    checked = newPronSlow,
                    onCheckedChange = { newPronSlow = it }
                )
                if (newPronSlow) {
                    Text(
                        text = "Emphasis speed: ${(newPronSpeed * 100).toInt()}%",
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Medium
                    )
                    Slider(
                        value = newPronSpeed,
                        onValueChange = { newPronSpeed = it },
                        valueRange = 0.55f..0.95f
                    )
                }
                OutlinedButton(
                    onClick = {
                        if (newPronWritten.isNotBlank()) {
                            onSavePronunciationRule(newPronWritten, newPronSpoken, newPronSlow, newPronSpeed)
                            newPronWritten = ""
                            newPronSpoken = ""
                        }
                    },
                    enabled = newPronWritten.isNotBlank(),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Default.Add, null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Save Pronunciation Rule")
                }
            }

            // 3. Attention Alert
            SettingsSectionCard(title = strings.settingsAttentionTitle) {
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

            // 4. Display & Accessibility
            SettingsSectionCard(title = strings.settingsDisplayTitle) {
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

            // 5. Personal Vocabulary & Learning
            SettingsSectionCard(title = strings.settingsVocabTitle) {
                Text(
                    text = "MuteAid automatically learns your phrasing in any script (stored privately on your device). Add names, doctors, or favorite words below:",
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

            // 6. Help & Plain-Language Glossary
            SettingsSectionCard(title = strings.settingsHelpTitle) {
                OutlinedButton(
                    onClick = onOpenGlossary,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.AutoMirrored.Filled.HelpOutline, null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(strings.btnOpenGlossary)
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
                    Text("Choose ${settings.spokenLanguage.englishName} Voice")
                    IconButton(onClick = onRefreshVoices) {
                        Icon(Icons.Default.Refresh, contentDescription = "Refresh voices")
                    }
                }
            },
            text = {
                if (availableVoices.isEmpty()) {
                    Text("No system voices reported by Android yet. Try downloading an Offline Neural Voice Pack!")
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 380.dp)
                    ) {
                        item {
                            Text(
                                text = "Voices matching ${settings.spokenLanguage.englishName} are listed first and saved automatically for this language.",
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
                                    Text("Auto Best Voice for Language", fontWeight = FontWeight.Medium)
                                    Text(
                                        "Automatically picks the best offline voice for ${settings.spokenLanguage.englishName}",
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

    if (showAddProfileDialog) {
        AddProfileDialog(
            defaultSpoken = settings.spokenLanguage,
            defaultHome = settings.homeLanguage,
            onDismiss = { showAddProfileDialog = false },
            onSave = { name, spoken, home, bridge ->
                onAddProfile(name, spoken, home, bridge)
                showAddProfileDialog = false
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
private fun AddProfileDialog(
    defaultSpoken: AppLanguage,
    defaultHome: AppLanguage,
    onDismiss: () -> Unit,
    onSave: (String, AppLanguage, AppLanguage, Boolean) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var spoken by remember { mutableStateOf(defaultSpoken) }
    var home by remember { mutableStateOf(defaultHome) }
    var bridge by remember { mutableStateOf(defaultSpoken != defaultHome) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("New Contextual Profile") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Profile Name") },
                    placeholder = { Text("e.g., Leuven Shops (Dutch)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Text("Spoken Language:", style = MaterialTheme.typography.labelMedium)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    AppLanguage.entries.forEach { lang ->
                        FilterChip(
                            selected = spoken == lang,
                            onClick = { spoken = lang },
                            label = { Text(lang.shortBadge + " " + lang.englishName) }
                        )
                    }
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Enable Bilingual Bridge", style = MaterialTheme.typography.bodySmall)
                    Switch(checked = bridge, onCheckedChange = { bridge = it })
                }
                if (bridge) {
                    Text("Home Reading Language:", style = MaterialTheme.typography.labelMedium)
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        AppLanguage.entries.forEach { lang ->
                            FilterChip(
                                selected = home == lang,
                                onClick = { home = lang },
                                label = { Text(lang.shortBadge + " " + lang.englishName) }
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onSave(name, spoken, if (bridge) home else spoken, bridge) },
                enabled = name.isNotBlank()
            ) {
                Text("Create")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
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
