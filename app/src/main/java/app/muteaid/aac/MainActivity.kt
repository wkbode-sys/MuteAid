package app.muteaid.aac

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bookmarks
import androidx.compose.material.icons.filled.Brush
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import app.muteaid.aac.model.AppLanguage
import app.muteaid.aac.model.AppSettings
import app.muteaid.aac.model.CommunicationProfile
import app.muteaid.aac.model.NeuralPackCatalogItem
import app.muteaid.aac.model.SavedPhrase
import app.muteaid.aac.ui.components.MuteAidBrandIcon
import app.muteaid.aac.ui.i18n.AppStrings
import app.muteaid.aac.ui.screens.DrawPadOverlay
import app.muteaid.aac.ui.screens.GlossaryScreen
import app.muteaid.aac.ui.screens.HistoryScreen
import app.muteaid.aac.ui.screens.SavedPhrasesScreen
import app.muteaid.aac.ui.screens.SettingsScreen
import app.muteaid.aac.ui.screens.ShowLargeOverlay
import app.muteaid.aac.ui.screens.SpeakScreen
import app.muteaid.aac.ui.screens.VoicePacksScreen
import app.muteaid.aac.ui.screens.VoicePrepScreen
import app.muteaid.aac.ui.theme.MuteAidTheme
import app.muteaid.aac.viewmodel.MuteAidViewModel

private enum class MainTab(val label: String) {
    SPEAK("Speak"),
    PHRASES("Phrases"),
    VOICE_PREP("Voice Prep"),
    HISTORY("History")
}

private enum class SubScreen {
    NONE,
    SETTINGS,
    VOICE_PACKS,
    GLOSSARY
}

class MainActivity : ComponentActivity() {

    private val viewModel: MuteAidViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        handleIncomingShareIntent(intent)
        setContent {
            MuteAidApp(viewModel = viewModel)
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleIncomingShareIntent(intent)
    }

    private fun handleIncomingShareIntent(intent: Intent?) {
        if (intent?.action == Intent.ACTION_SEND && intent.type == "text/plain") {
            val sharedText = intent.getStringExtra(Intent.EXTRA_TEXT)
            if (!sharedText.isNullOrBlank()) {
                viewModel.handleSharedText(sharedText)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MuteAidApp(viewModel: MuteAidViewModel) {
    val inputText by viewModel.inputText.collectAsState()
    val selectedContext by viewModel.selectedContext.collectAsState()
    val predictions by viewModel.predictions.collectAsState()
    val transliterations by viewModel.transliterations.collectAsState()
    val savedPhrases by viewModel.savedPhrases.collectAsState()
    val history by viewModel.history.collectAsState()
    val settings by viewModel.settings.collectAsState()
    val profiles by viewModel.profiles.collectAsState()
    val customWords by viewModel.customWords.collectAsState()
    val isSpeaking by viewModel.isSpeaking.collectAsState()
    val isVolumeLow by viewModel.isVolumeLow.collectAsState()
    val availableVoices by viewModel.availableVoices.collectAsState()
    val ttsError by viewModel.ttsError.collectAsState()
    val loadedNeuralPackName by viewModel.loadedNeuralPackName.collectAsState()
    val isAlerting by viewModel.isAlerting.collectAsState()
    val snackbarMessage by viewModel.snackbarMessage.collectAsState()

    val installedPackIds by viewModel.installedPackIds.collectAsState()
    val customPacks by viewModel.customPacks.collectAsState()
    val downloadProgress by viewModel.downloadProgress.collectAsState()

    val harvestQueue by viewModel.harvestQueue.collectAsState()
    val parsedExport by viewModel.parsedExport.collectAsState()
    val importedFileName by viewModel.importedFileName.collectAsState()
    val isListeningMode by viewModel.isListeningMode.collectAsState()
    val listeningStatus by viewModel.listeningStatus.collectAsState()
    val lastListeningTranscript by viewModel.lastListeningTranscript.collectAsState()

    val isRecordingBankClip by viewModel.isRecordingBankClip.collectAsState()
    val recordingPhraseId by viewModel.recordingPhraseId.collectAsState()

    var currentTab by remember { mutableStateOf(MainTab.SPEAK) }
    var activeSubScreen by remember { mutableStateOf(SubScreen.NONE) }
    var previousSubScreen by remember { mutableStateOf(SubScreen.NONE) }
    var showLargeMode by remember { mutableStateOf(false) }
    var showDrawPad by remember { mutableStateOf(false) }
    var showLanguageDialog by remember { mutableStateOf(false) }
    var showLanguageCleanupDialog by remember { mutableStateOf(false) }

    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(snackbarMessage) {
        snackbarMessage?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            viewModel.clearSnackbar()
        }
    }

    val allCatalog = remember(customPacks) { viewModel.modelManager.allCatalogItems() }
    val uiLang = if (settings.bilingualBridgeMode) settings.homeLanguage else settings.spokenLanguage
    val strings = remember(uiLang) { AppStrings.forLanguage(uiLang) }

    MuteAidTheme(themeMode = settings.themeMode) {
        CompositionLocalProvider(
            LocalLayoutDirection provides if (uiLang.isRtl) LayoutDirection.Rtl else LayoutDirection.Ltr
        ) {
        Box(modifier = Modifier.fillMaxSize()) {
        when (activeSubScreen) {
            SubScreen.SETTINGS -> SettingsScreen(
                settings = settings,
                strings = strings,
                profiles = profiles,
                availableVoices = availableVoices,
                installedNeuralCount = installedPackIds.size,
                loadedNeuralPackName = loadedNeuralPackName,
                customWords = customWords,
                onBack = { activeSubScreen = SubScreen.NONE },
                onOpenVoicePacks = {
                    previousSubScreen = SubScreen.SETTINGS
                    activeSubScreen = SubScreen.VOICE_PACKS
                },
                onOpenLanguageCleanup = { showLanguageCleanupDialog = true },
                onOpenGlossary = {
                    previousSubScreen = SubScreen.SETTINGS
                    activeSubScreen = SubScreen.GLOSSARY
                },
                onSetSpokenLanguage = viewModel::setSpokenLanguage,
                onSetHomeLanguage = viewModel::setHomeLanguage,
                onSetBilingualBridge = viewModel::setBilingualBridgeMode,
                onActivateProfile = viewModel::activateProfile,
                onAddProfile = viewModel::addProfile,
                onDeleteProfile = viewModel::deleteProfile,
                onUpdateSettings = viewModel::updateSettings,
                onSelectVoiceAndPreview = viewModel::selectVoiceAndPreview,
                onPreviewVoice = viewModel::previewCurrentVoice,
                onRefreshVoices = viewModel::refreshVoices,
                onOpenVoiceInstaller = viewModel::openSystemVoiceInstaller,
                onSavePronunciationRule = viewModel::savePronunciationRule,
                onDeletePronunciationRule = viewModel::deletePronunciationRule,
                onTestPronunciationRule = viewModel::testPronunciationRule,
                onTestAttention = viewModel::triggerAttentionAlert,
                onAddCustomWord = viewModel::addCustomWord,
                onRemoveCustomWord = viewModel::removeCustomWord,
                onResetLearned = viewModel::resetLearnedPredictions
            )

            SubScreen.VOICE_PACKS -> VoicePacksScreen(
                catalog = allCatalog,
                installedIds = installedPackIds,
                downloadProgress = downloadProgress,
                settings = settings,
                strings = strings,
                onBack = { activeSubScreen = previousSubScreen },
                onDownload = viewModel::downloadNeuralPack,
                onSelectTtsPack = viewModel::selectNeuralPack,
                onTestTtsPack = viewModel::testNeuralPack,
                onSelectAsrPack = viewModel::selectAsrPack,
                onDeletePack = viewModel::deleteNeuralPack,
                onImportLocalOnnx = viewModel::importLocalOnnxVoice
            )

            SubScreen.GLOSSARY -> GlossaryScreen(
                strings = strings,
                onBack = { activeSubScreen = previousSubScreen }
            )

            SubScreen.NONE -> Scaffold(
                topBar = {
                    TopAppBar(
                        title = {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                MuteAidBrandIcon(size = 30.dp)
                                Spacer(Modifier.width(10.dp))
                                Text(
                                    text = when (currentTab) {
                                        MainTab.SPEAK -> "MuteAid"
                                        MainTab.PHRASES -> strings.titlePhrases
                                        MainTab.VOICE_PREP -> strings.titleVoicePrep
                                        MainTab.HISTORY -> strings.titleHistory
                                    },
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        },
                        actions = {
                            FilledTonalIconButton(
                                onClick = { viewModel.triggerAttentionAlert() },
                                colors = IconButtonDefaults.filledTonalIconButtonColors(
                                    containerColor = if (isAlerting) {
                                        MaterialTheme.colorScheme.tertiary
                                    } else {
                                        MaterialTheme.colorScheme.tertiaryContainer
                                    },
                                    contentColor = if (isAlerting) {
                                        MaterialTheme.colorScheme.onTertiary
                                    } else {
                                        MaterialTheme.colorScheme.onTertiaryContainer
                                    }
                                )
                            ) {
                                Icon(
                                    imageVector = Icons.Default.NotificationsActive,
                                    contentDescription = "Attention alert"
                                )
                            }

                            IconButton(onClick = { showLargeMode = true }) {
                                Icon(
                                    imageVector = Icons.Default.Fullscreen,
                                    contentDescription = "Show large text"
                                )
                            }

                            IconButton(onClick = { showDrawPad = true }) {
                                Icon(
                                    imageVector = Icons.Default.Brush,
                                    contentDescription = "Write or draw pad"
                                )
                            }

                            IconButton(onClick = { activeSubScreen = SubScreen.SETTINGS }) {
                                Icon(
                                    imageVector = Icons.Default.Settings,
                                    contentDescription = strings.titleSettings
                                )
                            }
                        }
                    )
                },
                bottomBar = {
                    NavigationBar {
                        NavigationBarItem(
                            selected = currentTab == MainTab.SPEAK,
                            onClick = { currentTab = MainTab.SPEAK },
                            icon = { Icon(Icons.AutoMirrored.Filled.Chat, contentDescription = null) },
                            label = { Text(strings.tabSpeak) }
                        )
                        NavigationBarItem(
                            selected = currentTab == MainTab.PHRASES,
                            onClick = { currentTab = MainTab.PHRASES },
                            icon = { Icon(Icons.Default.Bookmarks, contentDescription = null) },
                            label = { Text(strings.tabPhrases) }
                        )
                        NavigationBarItem(
                            selected = currentTab == MainTab.VOICE_PREP,
                            onClick = { currentTab = MainTab.VOICE_PREP },
                            icon = {
                                BadgedBox(
                                    badge = {
                                        if (isListeningMode || harvestQueue.isNotEmpty()) {
                                            Badge {
                                                Text(if (isListeningMode) "ON" else harvestQueue.size.toString())
                                            }
                                        }
                                    }
                                ) {
                                    Icon(Icons.Default.AutoAwesome, contentDescription = null)
                                }
                            },
                            label = { Text(strings.tabVoicePrep) }
                        )
                        NavigationBarItem(
                            selected = currentTab == MainTab.HISTORY,
                            onClick = { currentTab = MainTab.HISTORY },
                            icon = { Icon(Icons.Default.History, contentDescription = null) },
                            label = { Text(strings.tabHistory) }
                        )
                    }
                },
                modifier = Modifier.fillMaxSize()
            ) { innerPadding ->
                when (currentTab) {
                    MainTab.SPEAK -> SpeakScreen(
                        inputText = inputText,
                        selectedContext = selectedContext,
                        predictions = predictions,
                        transliterations = transliterations,
                        settings = settings,
                        strings = strings,
                        isSpeaking = isSpeaking,
                        isVolumeLow = isVolumeLow,
                        ttsError = ttsError,
                        loadedNeuralPackName = loadedNeuralPackName,
                        isListeningMode = isListeningMode,
                        onInputChanged = viewModel::onInputChanged,
                        onSpeakClick = viewModel::speakCurrentInput,
                        onStopClick = viewModel::stopSpeaking,
                        onBackspaceWord = viewModel::onBackspaceWord,
                        onClearClick = viewModel::onClearInput,
                        onSavePhraseClick = { viewModel.saveCurrentInputAsPhrase() },
                        onContextSelected = viewModel::selectContext,
                        onPredictionTapped = viewModel::onPredictionTapped,
                        onTransliterationTapped = viewModel::onTransliterationTapped,
                        onPunctuationTapped = viewModel::onPunctuationTapped,
                        onVoiceStyleSelected = viewModel::setVoiceStyle,
                        onOpenLanguageSheet = { showLanguageDialog = true },
                        onSwapBridgeLanguages = viewModel::swapBridgeLanguages,
                        onStopListeningMode = viewModel::stopListeningMode,
                        onBoostVolume = viewModel::boostVolume,
                        modifier = Modifier.padding(innerPadding)
                    )

                    MainTab.PHRASES -> SavedPhrasesScreen(
                        phrases = savedPhrases,
                        settings = settings,
                        strings = strings,
                        isRecordingBankClip = isRecordingBankClip,
                        recordingPhraseId = recordingPhraseId,
                        onPhraseTapped = { phrase ->
                            val switchToSpeak = viewModel.onSavedPhraseTapped(phrase)
                            if (switchToSpeak) {
                                currentTab = MainTab.SPEAK
                            }
                        },
                        onAddPhrase = { txt, cat -> viewModel.addSavedPhrase(txt, cat) },
                        onUpdatePhrase = viewModel::updateSavedPhrase,
                        onDeletePhrase = viewModel::deleteSavedPhrase,
                        onMovePhrase = viewModel::moveSavedPhrase,
                        onStartRecordBankVoice = viewModel::startRecordingBankVoice,
                        onStopRecordBankVoice = viewModel::stopRecordingBankVoice,
                        onRemoveBankVoice = viewModel::removeBankVoiceClip,
                        onImportLanguagePack = viewModel::importLanguageStarterPhrases,
                        modifier = Modifier.padding(innerPadding)
                    )

                    MainTab.VOICE_PREP -> VoicePrepScreen(
                        settings = settings,
                        strings = strings,
                        isListeningMode = isListeningMode,
                        listeningStatus = listeningStatus,
                        lastTranscript = lastListeningTranscript,
                        importedFileName = importedFileName,
                        parsedExport = parsedExport,
                        harvestQueue = harvestQueue,
                        onStartListening = viewModel::startListeningMode,
                        onStopListening = viewModel::stopListeningMode,
                        onToggleMessageBanking = { enabled ->
                            viewModel.updateSettings { it.copy(messageBankingInListeningMode = enabled) }
                        },
                        onOpenVoicePacks = {
                            previousSubScreen = SubScreen.NONE
                            activeSubScreen = SubScreen.VOICE_PACKS
                        },
                        onFilePicked = viewModel::inspectImportFile,
                        onExtractPhrases = viewModel::extractPhrasesFromParsedExport,
                        onToggleHarvestItem = viewModel::toggleHarvestItem,
                        onUpdateHarvestCategory = viewModel::updateHarvestCategory,
                        onDismissHarvestItem = viewModel::dismissHarvestItem,
                        onPreviewHarvestPhrase = { h ->
                            viewModel.speakText(h.text, recordAndLearn = false, voiceClipPath = h.audioClipPath)
                        },
                        onApproveSelected = viewModel::approveSelectedHarvestPhrases,
                        onClearQueue = viewModel::clearHarvestQueue,
                        modifier = Modifier.padding(innerPadding)
                    )

                    MainTab.HISTORY -> HistoryScreen(
                        history = history,
                        settings = settings,
                        strings = strings,
                        onReplay = { entry -> viewModel.speakText(entry.text, recordAndLearn = false) },
                        onLoadToComposer = { entry ->
                            viewModel.loadHistoryIntoInput(entry)
                            currentTab = MainTab.SPEAK
                        },
                        onSaveAsPhrase = { entry -> viewModel.addSavedPhrase(entry.text, "Essentials") },
                        onDeleteEntry = viewModel::deleteHistoryEntry,
                        onClearAll = viewModel::clearHistory,
                        modifier = Modifier.padding(innerPadding)
                    )
                }
            }
        }
        if (showLargeMode) {
            ShowLargeOverlay(
                text = inputText,
                fallbackText = history.firstOrNull()?.text.orEmpty(),
                spokenLanguage = settings.spokenLanguage,
                onSpeak = { viewModel.speakText(it, recordAndLearn = false) },
                onDismiss = { showLargeMode = false }
            )
        }

        if (showDrawPad) {
            DrawPadOverlay(
                onDismiss = { showDrawPad = false }
            )
        }

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(bottom = 12.dp)
        )
        }
        }

        if (showLanguageDialog) {
            QuickLanguageProfileDialog(
                activeLanguage = settings.spokenLanguage,
                homeLanguage = settings.homeLanguage,
                bilingualBridge = settings.bilingualBridgeMode,
                visibleLanguages = settings.visibleLanguages(),
                profiles = profiles,
                activeProfileId = settings.activeProfileId,
                onSelectLanguage = {
                    viewModel.setSpokenLanguage(it)
                    showLanguageDialog = false
                },
                onSelectHomeLanguage = viewModel::setHomeLanguage,
                onToggleBridge = viewModel::setBilingualBridgeMode,
                onSwapBridgeLanguages = viewModel::swapBridgeLanguages,
                onSelectProfile = {
                    viewModel.activateProfile(it)
                    showLanguageDialog = false
                },
                onOpenVoicePacks = {
                    showLanguageDialog = false
                    previousSubScreen = SubScreen.NONE
                    activeSubScreen = SubScreen.VOICE_PACKS
                },
                onOpenLanguageCleanup = {
                    showLanguageDialog = false
                    showLanguageCleanupDialog = true
                },
                onDismiss = { showLanguageDialog = false }
            )
        }

        if (showLanguageCleanupDialog) {
            LanguageCleanupDialog(
                settings = settings,
                phrases = savedPhrases,
                catalog = allCatalog,
                installedPackIds = installedPackIds,
                onToggleLanguage = viewModel::toggleEnabledLanguage,
                onKeepOnlyActiveAndClean = viewModel::keepOnlyActiveLanguagesAndClean,
                onTrimToThreeAndClean = viewModel::trimToMaxThreeLanguagesAndClean,
                onCleanUnchecked = viewModel::cleanUncheckedLanguagesData,
                onCleanSingleLanguage = viewModel::cleanSingleLanguage,
                onDismiss = { showLanguageCleanupDialog = false }
            )
        }
    }
}

@Composable
private fun QuickLanguageProfileDialog(
    activeLanguage: AppLanguage,
    homeLanguage: AppLanguage,
    bilingualBridge: Boolean,
    visibleLanguages: List<AppLanguage>,
    profiles: List<CommunicationProfile>,
    activeProfileId: String,
    onSelectLanguage: (AppLanguage) -> Unit,
    onSelectHomeLanguage: (AppLanguage) -> Unit,
    onToggleBridge: (Boolean) -> Unit,
    onSwapBridgeLanguages: () -> Unit,
    onSelectProfile: (CommunicationProfile) -> Unit,
    onOpenVoicePacks: () -> Unit,
    onOpenLanguageCleanup: () -> Unit,
    onDismiss: () -> Unit
) {
    val hiddenCount = AppLanguage.entries.size - visibleLanguages.size
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Language, Profiles & Bridge") },
        text = {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 420.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                item {
                    Text(
                        text = "Quick Profiles",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        profiles.forEach { prof ->
                            FilterChip(
                                selected = prof.id == activeProfileId,
                                onClick = { onSelectProfile(prof) },
                                label = { Text(prof.name) }
                            )
                        }
                    }
                    HorizontalDivider(modifier = Modifier.padding(vertical = 6.dp))
                }

                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onToggleBridge(!bilingualBridge) },
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Bilingual Bridge Mode", fontWeight = FontWeight.Medium)
                            Text(
                                text = "Read menus & subtitles in ${homeLanguage.englishName}, speak in ${activeLanguage.englishName}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(checked = bilingualBridge, onCheckedChange = onToggleBridge)
                    }
                    if (bilingualBridge) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "1. Reading Language (${homeLanguage.flag} ${homeLanguage.nativeName})",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                            TextButton(onClick = onSwapBridgeLanguages) {
                                Text("⇄ Swap", fontWeight = FontWeight.Bold)
                            }
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            visibleLanguages.forEach { lang ->
                                FilterChip(
                                    selected = homeLanguage == lang,
                                    onClick = { onSelectHomeLanguage(lang) },
                                    label = { Text(lang.shortBadge + " " + lang.englishName) }
                                )
                            }
                        }
                    }
                    HorizontalDivider(modifier = Modifier.padding(vertical = 6.dp))
                    Text(
                        text = if (bilingualBridge) "2. Speaking Language (${visibleLanguages.size} of ${AppLanguage.entries.size} Shown)" else "Spoken Language (${visibleLanguages.size} of ${AppLanguage.entries.size} Shown)",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary
                    )
                }

                items(visibleLanguages, key = { it.code }) { lang ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onSelectLanguage(lang) }
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = lang == activeLanguage,
                            onClick = { onSelectLanguage(lang) }
                        )
                        Text(lang.fullLabel, fontWeight = if (lang == activeLanguage) FontWeight.SemiBold else FontWeight.Normal)
                    }
                }

                item {
                    OutlinedButton(
                        onClick = onOpenLanguageCleanup,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            if (hiddenCount > 0) "🧹 Manage & Clean Up Languages ($hiddenCount hidden)"
                            else "🧹 Manage & Clean Up Languages (Max 3)"
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Done") }
        },
        dismissButton = {
            TextButton(onClick = onOpenVoicePacks) { Text("Offline Voice Packs") }
        }
    )
}

@Composable
private fun LanguageCleanupDialog(
    settings: AppSettings,
    phrases: List<SavedPhrase>,
    catalog: List<NeuralPackCatalogItem>,
    installedPackIds: Set<String>,
    onToggleLanguage: (AppLanguage, Boolean) -> Unit,
    onKeepOnlyActiveAndClean: () -> Unit,
    onTrimToThreeAndClean: () -> Unit,
    onCleanUnchecked: () -> Unit,
    onCleanSingleLanguage: (AppLanguage) -> Unit,
    onDismiss: () -> Unit
) {
    val enabledCodes = settings.effectiveEnabledCodes()
    val installedPacks = catalog.filter { it.id in installedPackIds }
    val uncheckedVoices = installedPacks.count { it.languageCode.lowercase() !in enabledCodes && it.languageCode != "multi" }
    val uncheckedPhrases = phrases.count {
        val c = it.languageCode.lowercase().ifBlank { "en" }
        c !in enabledCodes && !it.hasVoiceClip
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("🧹 Manage Languages (Max ${AppSettings.MAX_ACTIVE_LANGUAGES})") },
        text = {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 440.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                item {
                    Text(
                        text = "Keep up to ${AppSettings.MAX_ACTIVE_LANGUAGES} active languages at once so MuteAid stays clean, fast, and light offline. Swap any of the 13 languages anytime — 🎙️ recorded clips are always protected.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "${enabledCodes.size} of ${AppSettings.MAX_ACTIVE_LANGUAGES} max active • ${installedPacks.size} offline pack(s) installed",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        OutlinedButton(
                            onClick = onKeepOnlyActiveAndClean,
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("✨ Keep Active", maxLines = 1)
                        }
                        OutlinedButton(
                            onClick = onTrimToThreeAndClean,
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("✂️ Trim to 3", maxLines = 1)
                        }
                    }
                    Button(
                        onClick = onCleanUnchecked,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("🧹 Clean Unchecked ($uncheckedVoices voice, $uncheckedPhrases phrases)")
                    }
                    HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                }

                items(AppLanguage.entries, key = { it.code }) { lang ->
                    val isOn = lang.code in enabledCodes
                    val isProtected = lang == settings.spokenLanguage ||
                        (settings.bilingualBridgeMode && lang == settings.homeLanguage)
                    val langPhrases = phrases.filter { it.languageCode.equals(lang.code, ignoreCase = true) }
                    val clipCount = langPhrases.count { it.hasVoiceClip }
                    val langPacks = installedPacks.filter { it.languageCode.equals(lang.code, ignoreCase = true) }
                    val voiceMb = langPacks.sumOf { it.sizeMb }
                    val canClean = !isProtected && (langPacks.isNotEmpty() || (langPhrases.size - clipCount) > 0)

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(enabled = !isProtected) { onToggleLanguage(lang, !isOn) }
                            .padding(vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(
                            checked = isOn,
                            enabled = !isProtected,
                            onCheckedChange = { checked -> onToggleLanguage(lang, checked) }
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = lang.fullLabel,
                                fontWeight = if (isProtected) FontWeight.SemiBold else FontWeight.Normal,
                                style = MaterialTheme.typography.bodyMedium
                            )
                            val meta = buildList {
                                if (isProtected) add("Active")
                                else if (!isOn) add("Hidden")
                                if (langPhrases.isNotEmpty()) add("${langPhrases.size} phrases")
                                if (clipCount > 0) add("🎙️ $clipCount clips")
                                if (voiceMb > 0) add("🧠 ~${voiceMb} MB")
                            }.joinToString(" • ")
                            if (meta.isNotEmpty()) {
                                Text(
                                    text = meta,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (isProtected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        if (canClean) {
                            IconButton(onClick = { onCleanSingleLanguage(lang) }) {
                                Icon(Icons.Default.Delete, contentDescription = "Clean ${lang.englishName}")
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Done") }
        }
    )
}
