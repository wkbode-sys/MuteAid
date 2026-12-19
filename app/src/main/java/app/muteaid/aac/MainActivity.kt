package app.muteaid.aac

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.filled.Bookmarks
import androidx.compose.material.icons.filled.Brush
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.lifecycle.viewmodel.compose.viewModel
import app.muteaid.aac.ui.screens.DrawPadOverlay
import app.muteaid.aac.ui.screens.HistoryScreen
import app.muteaid.aac.ui.screens.SavedPhrasesScreen
import app.muteaid.aac.ui.screens.SettingsScreen
import app.muteaid.aac.ui.screens.ShowLargeOverlay
import app.muteaid.aac.ui.screens.SpeakScreen
import app.muteaid.aac.ui.theme.MuteAidTheme
import app.muteaid.aac.viewmodel.MuteAidViewModel

private enum class MainTab(val label: String) {
    SPEAK("Speak"),
    PHRASES("Phrases"),
    HISTORY("History")
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MuteAidApp()
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MuteAidApp(viewModel: MuteAidViewModel = viewModel()) {
    val inputText by viewModel.inputText.collectAsState()
    val selectedContext by viewModel.selectedContext.collectAsState()
    val predictions by viewModel.predictions.collectAsState()
    val savedPhrases by viewModel.savedPhrases.collectAsState()
    val history by viewModel.history.collectAsState()
    val settings by viewModel.settings.collectAsState()
    val customWords by viewModel.customWords.collectAsState()
    val isSpeaking by viewModel.isSpeaking.collectAsState()
    val isVolumeLow by viewModel.isVolumeLow.collectAsState()
    val availableVoices by viewModel.availableVoices.collectAsState()
    val ttsError by viewModel.ttsError.collectAsState()
    val isAlerting by viewModel.isAlerting.collectAsState()
    val snackbarMessage by viewModel.snackbarMessage.collectAsState()

    var currentTab by remember { mutableStateOf(MainTab.SPEAK) }
    var showSettings by remember { mutableStateOf(false) }
    var showLargeMode by remember { mutableStateOf(false) }
    var showDrawPad by remember { mutableStateOf(false) }

    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(snackbarMessage) {
        snackbarMessage?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            viewModel.clearSnackbar()
        }
    }

    MuteAidTheme(themeMode = settings.themeMode) {
        if (showSettings) {
            SettingsScreen(
                settings = settings,
                availableVoices = availableVoices,
                customWords = customWords,
                onBack = { showSettings = false },
                onUpdateSettings = viewModel::updateSettings,
                onSelectVoiceAndPreview = viewModel::selectVoiceAndPreview,
                onPreviewVoice = viewModel::previewCurrentVoice,
                onRefreshVoices = viewModel::refreshVoices,
                onOpenVoiceInstaller = viewModel::openSystemVoiceInstaller,
                onTestAttention = viewModel::triggerAttentionAlert,
                onAddCustomWord = viewModel::addCustomWord,
                onRemoveCustomWord = viewModel::removeCustomWord,
                onResetLearned = viewModel::resetLearnedPredictions
            )
        } else {
            Scaffold(
                snackbarHost = { SnackbarHost(snackbarHostState) },
                topBar = {
                    TopAppBar(
                        title = {
                            Text(
                                text = when (currentTab) {
                                    MainTab.SPEAK -> "MuteAid"
                                    MainTab.PHRASES -> "Saved Phrases"
                                    MainTab.HISTORY -> "Recent History"
                                },
                                fontWeight = FontWeight.SemiBold
                            )
                        },
                        actions = {
                            // Spoken-style Attention Alert button (chime + flashlight blink)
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

                            IconButton(onClick = { showSettings = true }) {
                                Icon(
                                    imageVector = Icons.Default.Settings,
                                    contentDescription = "Settings"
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
                            label = { Text(MainTab.SPEAK.label) }
                        )
                        NavigationBarItem(
                            selected = currentTab == MainTab.PHRASES,
                            onClick = { currentTab = MainTab.PHRASES },
                            icon = { Icon(Icons.Default.Bookmarks, contentDescription = null) },
                            label = { Text(MainTab.PHRASES.label) }
                        )
                        NavigationBarItem(
                            selected = currentTab == MainTab.HISTORY,
                            onClick = { currentTab = MainTab.HISTORY },
                            icon = { Icon(Icons.Default.History, contentDescription = null) },
                            label = { Text(MainTab.HISTORY.label) }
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
                        settings = settings,
                        isSpeaking = isSpeaking,
                        isVolumeLow = isVolumeLow,
                        ttsError = ttsError,
                        onInputChanged = viewModel::onInputChanged,
                        onSpeakClick = viewModel::speakCurrentInput,
                        onStopClick = viewModel::stopSpeaking,
                        onBackspaceWord = viewModel::onBackspaceWord,
                        onClearClick = viewModel::onClearInput,
                        onSavePhraseClick = { viewModel.saveCurrentInputAsPhrase() },
                        onContextSelected = viewModel::selectContext,
                        onPredictionTapped = viewModel::onPredictionTapped,
                        onPunctuationTapped = viewModel::onPunctuationTapped,
                        onBoostVolume = viewModel::boostVolume,
                        modifier = Modifier.padding(innerPadding)
                    )

                    MainTab.PHRASES -> SavedPhrasesScreen(
                        phrases = savedPhrases,
                        settings = settings,
                        onPhraseTapped = { phrase ->
                            val switchToSpeak = viewModel.onSavedPhraseTapped(phrase)
                            if (switchToSpeak) {
                                currentTab = MainTab.SPEAK
                            }
                        },
                        onAddPhrase = viewModel::addSavedPhrase,
                        onUpdatePhrase = viewModel::updateSavedPhrase,
                        onDeletePhrase = viewModel::deleteSavedPhrase,
                        onMovePhrase = viewModel::moveSavedPhrase,
                        modifier = Modifier.padding(innerPadding)
                    )

                    MainTab.HISTORY -> HistoryScreen(
                        history = history,
                        settings = settings,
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
                onSpeak = { viewModel.speakText(it, recordAndLearn = false) },
                onDismiss = { showLargeMode = false }
            )
        }

        if (showDrawPad) {
            DrawPadOverlay(
                onDismiss = { showDrawPad = false }
            )
        }
    }
}
