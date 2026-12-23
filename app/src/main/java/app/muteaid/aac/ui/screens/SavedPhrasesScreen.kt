package app.muteaid.aac.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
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
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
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
import app.muteaid.aac.data.MultilingualData
import app.muteaid.aac.model.AppLanguage
import app.muteaid.aac.model.AppSettings
import app.muteaid.aac.model.SavedPhrase
import app.muteaid.aac.ui.i18n.UiStrings
import app.muteaid.aac.ui.theme.fontFamilyForText

@Composable
fun SavedPhrasesScreen(
    phrases: List<SavedPhrase>,
    settings: AppSettings,
    strings: UiStrings,
    isRecordingBankClip: Boolean,
    recordingPhraseId: String?,
    onPhraseTapped: (SavedPhrase) -> Unit,
    onAddPhrase: (String, String) -> Unit,
    onUpdatePhrase: (String, String, String) -> Unit,
    onDeletePhrase: (String) -> Unit,
    onMovePhrase: (String, Boolean) -> Unit,
    onStartRecordBankVoice: (String) -> Unit,
    onStopRecordBankVoice: () -> Unit,
    onRemoveBankVoice: (String) -> Unit,
    onImportLanguagePack: (AppLanguage) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val large = settings.largePrint
    val activeLangCode = settings.spokenLanguage.code

    // Order languages: active spoken language FIRST, then remaining languages by phrase count (most phrases next)
    val availableLanguages = remember(phrases, activeLangCode) {
        val counts = phrases.groupingBy { it.languageCode.lowercase().ifBlank { "en" } }.eachCount()
        counts.keys.sortedWith(
            compareByDescending<String> { it.equals(activeLangCode, ignoreCase = true) }
                .thenByDescending { counts[it] ?: 0 }
                .thenBy { it }
        )
    }

    // Default to "ALL" (sorted with active language at the top!), or user can tap a specific language tab
    var selectedLangFilter by remember { mutableStateOf("ALL") }
    if (selectedLangFilter != "ALL" && selectedLangFilter !in availableLanguages) {
        selectedLangFilter = "ALL"
    }

    // Sort phrases so the active spoken language is always at the top, followed by next-most-populated languages
    val languageOrderedPhrases = remember(phrases, availableLanguages, selectedLangFilter) {
        val langRank = availableLanguages.withIndex().associate { (idx, code) -> code to idx }
        val byLang = if (selectedLangFilter == "ALL") {
            phrases.withIndex()
                .sortedWith(
                    compareBy<IndexedValue<SavedPhrase>> {
                        langRank[it.value.languageCode.lowercase().ifBlank { "en" }] ?: Int.MAX_VALUE
                    }.thenBy { it.index }
                )
                .map { it.value }
        } else {
            phrases.filter { it.languageCode.lowercase().ifBlank { "en" } == selectedLangFilter }
        }
        byLang
    }

    val categories = remember(languageOrderedPhrases) {
        listOf("All") + languageOrderedPhrases.map { it.category }.distinct()
    }
    var selectedCategory by remember { mutableStateOf("All") }
    if (selectedCategory !in categories) selectedCategory = "All"

    var showAddDialog by remember { mutableStateOf(false) }
    var editingPhrase by remember { mutableStateOf<SavedPhrase?>(null) }
    var pendingRecordId by remember { mutableStateOf<String?>(null) }

    val micPermLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        val id = pendingRecordId
        pendingRecordId = null
        if (granted && id != null) {
            onStartRecordBankVoice(id)
        }
    }

    fun requestOrRecord(phraseId: String) {
        if (isRecordingBankClip && recordingPhraseId == phraseId) {
            onStopRecordBankVoice()
            return
        }
        val granted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED
        if (granted) {
            onStartRecordBankVoice(phraseId)
        } else {
            pendingRecordId = phraseId
            micPermLauncher.launch(Manifest.permission.RECORD_AUDIO)
        }
    }

    val filtered = remember(languageOrderedPhrases, selectedCategory) {
        if (selectedCategory == "All") languageOrderedPhrases
        else languageOrderedPhrases.filter { it.category == selectedCategory }
    }

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showAddDialog = true },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary
            ) {
                Icon(Icons.Default.Add, contentDescription = "Add saved phrase")
            }
        },
        modifier = modifier
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 12.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = if (settings.savedPhraseTapSpeaks) strings.phrasesHintSpeak else strings.phrasesHintInsert,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 4.dp)
            )

            // Quick button to load starter phrases for the active non-English language (e.g., Dutch)
            if (settings.spokenLanguage != AppLanguage.ENGLISH) {
                OutlinedButton(
                    onClick = { onImportLanguagePack(settings.spokenLanguage) },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Default.Translate, null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("${strings.phrasesAddStarter} (${settings.spokenLanguage.fullLabel})")
                }
            }

            // Language filter tabs (Active language always first, then next-most languages!)
            if (availableLanguages.size > 1) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    FilterChip(
                        selected = selectedLangFilter == "ALL",
                        onClick = { selectedLangFilter = "ALL" },
                        label = {
                            Text(
                                text = "🌐 ${strings.phrasesAllCategory} (${settings.spokenLanguage.flag}↑)",
                                fontSize = if (large) 15.sp else 12.sp,
                                fontWeight = if (selectedLangFilter == "ALL") FontWeight.SemiBold else FontWeight.Normal
                            )
                        }
                    )
                    availableLanguages.forEach { code ->
                        val lang = AppLanguage.fromCode(code)
                        val isActive = code.equals(activeLangCode, ignoreCase = true)
                        FilterChip(
                            selected = selectedLangFilter == code,
                            onClick = { selectedLangFilter = code },
                            label = {
                                Text(
                                    text = "${lang.flag} ${lang.nativeName}" + if (isActive) " ★" else "",
                                    fontSize = if (large) 15.sp else 12.sp,
                                    fontWeight = if (selectedLangFilter == code || isActive) FontWeight.SemiBold else FontWeight.Normal
                                )
                            }
                        )
                    }
                }
            }

            // Category filter row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                categories.forEach { cat ->
                    FilterChip(
                        selected = cat == selectedCategory,
                        onClick = { selectedCategory = cat },
                        label = {
                            Text(
                                text = if (cat == "All") strings.phrasesAllCategory else cat,
                                fontSize = if (large) 16.sp else 13.sp
                            )
                        }
                    )
                }
            }

            if (filtered.isEmpty()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 48.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "No saved phrases yet.",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "Tap + to add your own quick phrases.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(bottom = 84.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    items(filtered, key = { it.id }) { phrase ->
                        val isThisRecording = isRecordingBankClip && recordingPhraseId == phrase.id
                        val phraseLang = AppLanguage.fromCode(phrase.languageCode)
                        val bridgeSubtitle = if (settings.bilingualBridgeMode && settings.homeLanguage != phraseLang) {
                            phrase.secondaryLabel ?: MultilingualData.translatePhrase(phrase.text, phraseLang, settings.homeLanguage)
                        } else null
                        SavedPhraseCard(
                            phrase = phrase,
                            spokenLanguage = settings.spokenLanguage,
                            bridgeSubtitle = bridgeSubtitle,
                            homeLanguage = settings.homeLanguage,
                            showLanguageBadge = availableLanguages.size > 1 && selectedLangFilter == "ALL",
                            largePrint = large,
                            isRecording = isThisRecording,
                            onTap = { onPhraseTapped(phrase) },
                            onRecordToggle = { requestOrRecord(phrase.id) },
                            onRemoveVoiceClip = { onRemoveBankVoice(phrase.id) },
                            onEdit = { editingPhrase = phrase },
                            onDelete = { onDeletePhrase(phrase.id) },
                            onMoveUp = { onMovePhrase(phrase.id, true) },
                            onMoveDown = { onMovePhrase(phrase.id, false) }
                        )
                    }
                }
            }
        }
    }

    if (showAddDialog) {
        PhraseEditorDialog(
            title = "Add Saved Phrase",
            initialText = "",
            initialCategory = if (selectedCategory == "All") "Essentials" else selectedCategory,
            existingCategories = categories.filterNot { it == "All" },
            onDismiss = { showAddDialog = false },
            onSave = { text, cat ->
                onAddPhrase(text, cat)
                showAddDialog = false
            }
        )
    }

    editingPhrase?.let { phrase ->
        PhraseEditorDialog(
            title = "Edit Saved Phrase",
            initialText = phrase.text,
            initialCategory = phrase.category,
            existingCategories = categories.filterNot { it == "All" },
            onDismiss = { editingPhrase = null },
            onSave = { text, cat ->
                onUpdatePhrase(phrase.id, text, cat)
                editingPhrase = null
            }
        )
    }
}

@Composable
private fun SavedPhraseCard(
    phrase: SavedPhrase,
    spokenLanguage: AppLanguage,
    bridgeSubtitle: String?,
    homeLanguage: AppLanguage,
    showLanguageBadge: Boolean,
    largePrint: Boolean,
    isRecording: Boolean,
    onTap: () -> Unit,
    onRecordToggle: () -> Unit,
    onRemoveVoiceClip: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit
) {
    var menuExpanded by remember { mutableStateOf(false) }

    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onTap)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 14.dp, top = 12.dp, bottom = 12.dp, end = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = if (phrase.hasVoiceClip) Icons.Default.GraphicEq else Icons.AutoMirrored.Filled.VolumeUp,
                contentDescription = null,
                tint = when {
                    phrase.hasVoiceClip -> MaterialTheme.colorScheme.secondary
                    phrase.isIncompleteStarter -> MaterialTheme.colorScheme.tertiary
                    else -> MaterialTheme.colorScheme.primary
                },
                modifier = Modifier.size(if (largePrint) 26.dp else 22.dp)
            )
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = phrase.text,
                    fontFamily = fontFamilyForText(phrase.text, spokenLanguage),
                    fontSize = if (largePrint) 21.sp else 16.sp,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                if (!bridgeSubtitle.isNullOrBlank()) {
                    Text(
                        text = "${homeLanguage.flag} $bridgeSubtitle",
                        fontFamily = fontFamilyForText(bridgeSubtitle, homeLanguage),
                        fontSize = if (largePrint) 16.sp else 13.sp,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                Spacer(Modifier.height(4.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (showLanguageBadge) {
                        val phraseLang = AppLanguage.fromCode(phrase.languageCode)
                        Surface(
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f),
                            shape = RoundedCornerShape(6.dp)
                        ) {
                            Text(
                                text = phraseLang.shortBadge,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        shape = RoundedCornerShape(6.dp)
                    ) {
                        Text(
                            text = phrase.category,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                    if (phrase.hasVoiceClip) {
                        Surface(
                            color = MaterialTheme.colorScheme.secondaryContainer,
                            shape = RoundedCornerShape(6.dp)
                        ) {
                            Text(
                                text = "Real Voice Banked",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                    if (phrase.isIncompleteStarter) {
                        Surface(
                            color = MaterialTheme.colorScheme.tertiaryContainer,
                            shape = RoundedCornerShape(6.dp)
                        ) {
                            Text(
                                text = "Starter • tap to finish",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onTertiaryContainer,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
            }

            if (!phrase.isIncompleteStarter) {
                IconButton(onClick = onRecordToggle) {
                    Icon(
                        imageVector = if (isRecording) Icons.Default.Stop else Icons.Default.Mic,
                        contentDescription = if (isRecording) "Stop recording real voice" else "Record real voice clip",
                        tint = if (isRecording) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            IconButton(onClick = { menuExpanded = true }) {
                Icon(Icons.Default.MoreVert, contentDescription = "Phrase options")
                DropdownMenu(
                    expanded = menuExpanded,
                    onDismissRequest = { menuExpanded = false }
                ) {
                    if (phrase.hasVoiceClip) {
                        DropdownMenuItem(
                            text = { Text("Remove Real Voice Clip") },
                            leadingIcon = { Icon(Icons.Default.Delete, null) },
                            onClick = {
                                menuExpanded = false
                                onRemoveVoiceClip()
                            }
                        )
                    }
                    DropdownMenuItem(
                        text = { Text("Move Up") },
                        leadingIcon = { Icon(Icons.Default.ArrowUpward, null) },
                        onClick = {
                            menuExpanded = false
                            onMoveUp()
                        }
                    )
                    DropdownMenuItem(
                        text = { Text("Move Down") },
                        leadingIcon = { Icon(Icons.Default.ArrowDownward, null) },
                        onClick = {
                            menuExpanded = false
                            onMoveDown()
                        }
                    )
                    DropdownMenuItem(
                        text = { Text("Edit") },
                        leadingIcon = { Icon(Icons.Default.Edit, null) },
                        onClick = {
                            menuExpanded = false
                            onEdit()
                        }
                    )
                    DropdownMenuItem(
                        text = { Text("Delete") },
                        leadingIcon = { Icon(Icons.Default.Delete, null) },
                        onClick = {
                            menuExpanded = false
                            onDelete()
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun PhraseEditorDialog(
    title: String,
    initialText: String,
    initialCategory: String,
    existingCategories: List<String>,
    onDismiss: () -> Unit,
    onSave: (String, String) -> Unit
) {
    var phraseText by remember { mutableStateOf(initialText) }
    var categoryText by remember { mutableStateOf(initialCategory) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = phraseText,
                    onValueChange = { phraseText = it },
                    label = { Text("Phrase") },
                    placeholder = { Text("Tip: end with ... for a sentence starter") },
                    minLines = 2,
                    maxLines = 4,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = categoryText,
                    onValueChange = { categoryText = it },
                    label = { Text("Category") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                if (existingCategories.isNotEmpty()) {
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        existingCategories.forEach { cat ->
                            FilterChip(
                                selected = categoryText == cat,
                                onClick = { categoryText = cat },
                                label = { Text(cat) }
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onSave(phraseText, categoryText) },
                enabled = phraseText.isNotBlank()
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}
