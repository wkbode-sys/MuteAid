package app.muteaid.aac.viewmodel

import android.app.Application
import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import app.muteaid.aac.data.MultilingualData
import app.muteaid.aac.data.ParsedExportSummary
import app.muteaid.aac.data.PhraseHarvester
import app.muteaid.aac.data.PredictionEngine
import app.muteaid.aac.data.StorageRepository
import app.muteaid.aac.data.TransliterationCandidate
import app.muteaid.aac.data.Transliterator
import app.muteaid.aac.model.AppLanguage
import app.muteaid.aac.model.AppSettings
import app.muteaid.aac.model.CommunicationProfile
import app.muteaid.aac.model.HarvestSource
import app.muteaid.aac.model.HarvestedPhrase
import app.muteaid.aac.model.HistoryEntry
import app.muteaid.aac.model.NeuralPackCatalogItem
import app.muteaid.aac.model.NeuralPackKind
import app.muteaid.aac.model.PackDownloadProgress
import app.muteaid.aac.model.PredictedWord
import app.muteaid.aac.model.PronunciationRule
import app.muteaid.aac.model.SavedPhrase
import app.muteaid.aac.model.SpeakContext
import app.muteaid.aac.model.SpeakMode
import app.muteaid.aac.model.VoiceOption
import app.muteaid.aac.model.VoiceStyleTag
import app.muteaid.aac.speech.AttentionController
import app.muteaid.aac.speech.ListeningModeBus
import app.muteaid.aac.speech.ListeningModeService
import app.muteaid.aac.speech.NeuralModelManager
import app.muteaid.aac.speech.SpeechController
import app.muteaid.aac.speech.VoiceBankController
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class MuteAidViewModel(application: Application) : AndroidViewModel(application) {

    private val storage = StorageRepository(application)
    private val predictionEngine = PredictionEngine()
    val modelManager = NeuralModelManager(application)
    val voiceBank = VoiceBankController(application)
    private val speechController = SpeechController(application, modelManager, voiceBank)
    private val attentionController = AttentionController(application)

    private val _inputText = MutableStateFlow("")
    val inputText: StateFlow<String> = _inputText.asStateFlow()

    private val _selectedContext = MutableStateFlow(SpeakContext.EVERYDAY)
    val selectedContext: StateFlow<SpeakContext> = _selectedContext.asStateFlow()

    private val _predictions = MutableStateFlow<List<PredictedWord>>(emptyList())
    val predictions: StateFlow<List<PredictedWord>> = _predictions.asStateFlow()

    private val _transliterations = MutableStateFlow<List<TransliterationCandidate>>(emptyList())
    val transliterations: StateFlow<List<TransliterationCandidate>> = _transliterations.asStateFlow()

    private val _savedPhrases = MutableStateFlow<List<SavedPhrase>>(emptyList())
    val savedPhrases: StateFlow<List<SavedPhrase>> = _savedPhrases.asStateFlow()

    private val _history = MutableStateFlow<List<HistoryEntry>>(emptyList())
    val history: StateFlow<List<HistoryEntry>> = _history.asStateFlow()

    private val _settings = MutableStateFlow(AppSettings())
    val settings: StateFlow<AppSettings> = _settings.asStateFlow()

    private val _profiles = MutableStateFlow<List<CommunicationProfile>>(emptyList())
    val profiles: StateFlow<List<CommunicationProfile>> = _profiles.asStateFlow()

    private val _customWords = MutableStateFlow<List<String>>(emptyList())
    val customWords: StateFlow<List<String>> = _customWords.asStateFlow()

    private val _isVolumeLow = MutableStateFlow(false)
    val isVolumeLow: StateFlow<Boolean> = _isVolumeLow.asStateFlow()

    private val _snackbarMessage = MutableStateFlow<String?>(null)
    val snackbarMessage: StateFlow<String?> = _snackbarMessage.asStateFlow()

    // Phrase Harvesting & Listening Mode Review Queue
    private val _harvestQueue = MutableStateFlow<List<HarvestedPhrase>>(emptyList())
    val harvestQueue: StateFlow<List<HarvestedPhrase>> = _harvestQueue.asStateFlow()

    private val _parsedExport = MutableStateFlow<ParsedExportSummary?>(null)
    val parsedExport: StateFlow<ParsedExportSummary?> = _parsedExport.asStateFlow()

    private val _importedFileName = MutableStateFlow<String?>(null)
    val importedFileName: StateFlow<String?> = _importedFileName.asStateFlow()

    // Message Banking recording state
    private val _recordingPhraseId = MutableStateFlow<String?>(null)
    val recordingPhraseId: StateFlow<String?> = _recordingPhraseId.asStateFlow()

    val isRecordingBankClip: StateFlow<Boolean> = voiceBank.isRecording
    val isTtsReady: StateFlow<Boolean> = speechController.isReady
    val isSpeaking: StateFlow<Boolean> = speechController.isSpeaking
    val availableVoices: StateFlow<List<VoiceOption>> = speechController.availableVoices
    val ttsError: StateFlow<String?> = speechController.errorMessage
    val loadedNeuralPackName: StateFlow<String?> = speechController.loadedNeuralPackName
    val isAlerting: StateFlow<Boolean> = attentionController.isAlerting

    val installedPackIds: StateFlow<Set<String>> = modelManager.installedPackIds
    val customPacks: StateFlow<List<NeuralPackCatalogItem>> = modelManager.customPacks
    val downloadProgress: StateFlow<PackDownloadProgress?> = modelManager.downloadProgress

    val isListeningMode: StateFlow<Boolean> = ListeningModeBus.isListening
    val listeningStatus: StateFlow<String> = ListeningModeBus.engineStatus
    val lastListeningTranscript: StateFlow<String> = ListeningModeBus.lastTranscript

    init {
        predictionEngine.loadFromJsonString(storage.loadPredictionModel())
        _customWords.value = predictionEngine.getCustomWords()

        val loadedSettings = storage.loadSettings()
        _settings.value = loadedSettings
        _profiles.value = storage.loadProfiles()
        applySpeechSettings(loadedSettings)

        _savedPhrases.value = storage.loadSavedPhrases()
        _history.value = storage.loadHistory()
        _harvestQueue.value = storage.loadHarvestQueue()

        checkVolume()
        refreshPredictions()

        // Surface any offline neural TTS errors immediately so nothing fails silently
        viewModelScope.launch {
            speechController.errorMessage.collect { err ->
                if (!err.isNullOrBlank()) {
                    _snackbarMessage.value = err
                }
            }
        }

        // Collect opt-in Listening Mode utterances locally into the Review & Approve queue
        viewModelScope.launch {
            ListeningModeBus.capturedUtterances.collect { captured ->
                val merged = PhraseHarvester.mergeListeningUtterance(
                    existing = _harvestQueue.value,
                    rawText = captured.text,
                    audioClipPath = captured.audioClipPath
                )
                _harvestQueue.value = merged
                storage.saveHarvestQueue(merged)
            }
        }
    }

    fun checkVolume() {
        _isVolumeLow.value = speechController.isMediaVolumeLow()
    }

    fun boostVolume() {
        speechController.boostVolumeToComfortableLevel()
        checkVolume()
    }

    fun clearSnackbar() {
        _snackbarMessage.value = null
    }

    fun showMessage(msg: String) {
        _snackbarMessage.value = msg
    }

    fun selectContext(context: SpeakContext) {
        _selectedContext.value = context
        refreshPredictions()
    }

    fun onInputChanged(newText: String) {
        val oldText = _inputText.value
        _inputText.value = newText
        refreshPredictions()

        if (newText.length > oldText.length) {
            val addedChar = newText.lastOrNull()
            when (_settings.value.speakMode) {
                SpeakMode.WORD_BY_WORD -> {
                    if (addedChar == ' ' || addedChar == '\n') {
                        val lastWord = newText.trimEnd().substringAfterLast(' ').trim()
                        if (lastWord.isNotEmpty()) {
                            speechController.speak(lastWord, interrupt = false)
                        }
                    }
                }
                SpeakMode.ON_PUNCTUATION -> {
                    if (addedChar != null && addedChar in PredictionEngine.TERMINAL_PUNCTUATION) {
                        speakText(newText, recordAndLearn = true)
                    }
                }
                SpeakMode.MANUAL -> Unit
            }
        }
    }

    fun onPredictionTapped(predicted: PredictedWord) {
        val current = _inputText.value
        val usesSpaces = _settings.value.spokenLanguage.usesSpaces
        val spacer = if (usesSpaces) " " else ""

        val updated = if (current.isEmpty() || current.last().isWhitespace()) {
            "$current${predicted.word}$spacer"
        } else if (current.trimEnd().lastOrNull() in PredictionEngine.TERMINAL_PUNCTUATION) {
            // Polish fix: after a period/question mark with no space, append cleanly with space!
            val gap = if (usesSpaces) " " else ""
            "${current.trimEnd()}$gap${predicted.word}$spacer"
        } else if (!usesSpaces) {
            "$current${predicted.word}"
        } else {
            val lastSpace = current.lastIndexOfAny(charArrayOf(' ', '\n', '\t', '፡'))
            if (lastSpace == -1) {
                "${predicted.word}$spacer"
            } else {
                "${current.substring(0, lastSpace + 1)}${predicted.word}$spacer"
            }
        }
        _inputText.value = updated
        refreshPredictions()

        if (_settings.value.speakMode == SpeakMode.WORD_BY_WORD) {
            speechController.speak(predicted.word, interrupt = false)
        }
    }

    fun onTransliterationTapped(candidate: TransliterationCandidate) {
        val current = _inputText.value
        val usesSpaces = _settings.value.spokenLanguage.usesSpaces
        val spacer = if (usesSpaces) " " else ""
        val lastSpace = current.lastIndexOfAny(charArrayOf(' ', '\n', '\t'))
        val updated = if (lastSpace == -1) {
            "${candidate.nativeText}$spacer"
        } else {
            "${current.substring(0, lastSpace + 1)}${candidate.nativeText}$spacer"
        }
        _inputText.value = updated
        refreshPredictions()
    }

    fun onPunctuationTapped(punct: String) {
        val trimmed = _inputText.value.trimEnd()
        if (trimmed.isEmpty()) return
        val spacer = if (_settings.value.spokenLanguage.usesSpaces) " " else ""
        val updated = "$trimmed$punct$spacer"
        _inputText.value = updated
        refreshPredictions()

        if (_settings.value.speakMode == SpeakMode.ON_PUNCTUATION &&
            punct.firstOrNull() in PredictionEngine.TERMINAL_PUNCTUATION
        ) {
            speakText(updated, recordAndLearn = true)
        }
    }

    fun onBackspaceWord() {
        val trimmed = _inputText.value.trimEnd()
        if (trimmed.isEmpty()) {
            _inputText.value = ""
        } else if (!_settings.value.spokenLanguage.usesSpaces) {
            _inputText.value = trimmed.dropLast(1)
        } else {
            val lastSpace = trimmed.lastIndexOfAny(charArrayOf(' ', '\n', '\t', '፡'))
            _inputText.value = if (lastSpace == -1) "" else trimmed.substring(0, lastSpace + 1)
        }
        refreshPredictions()
    }

    fun onClearInput() {
        _inputText.value = ""
        refreshPredictions()
    }

    fun speakCurrentInput() {
        val text = _inputText.value.trim()
        if (text.isEmpty()) return
        speakText(text, recordAndLearn = true)
        if (_settings.value.autoClearAfterSpeak) {
            _inputText.value = ""
            refreshPredictions()
        }
    }

    fun speakText(text: String, recordAndLearn: Boolean = true, voiceClipPath: String? = null) {
        val cleaned = text.trim()
        if (cleaned.isEmpty() && voiceClipPath.isNullOrBlank()) return
        checkVolume()
        speechController.speak(cleaned, interrupt = true, voiceClipPath = voiceClipPath)

        if (recordAndLearn && cleaned.isNotEmpty()) {
            predictionEngine.learnSentence(cleaned)
            storage.savePredictionModel(predictionEngine.toJsonString())
            addToHistory(cleaned)
            refreshPredictions()
        }
    }

    fun stopSpeaking() {
        speechController.stop()
    }

    fun triggerAttentionAlert() {
        val s = _settings.value
        attentionController.triggerAttention(s.attentionSound, s.attentionFlashlight)
    }

    /**
     * Handles Android ACTION_SEND ("Share to MuteAid") text snippets.
     */
    fun handleSharedText(shared: String) {
        val cleaned = shared.trim()
        if (cleaned.isEmpty()) return
        _inputText.value = cleaned
        val newItem = HarvestedPhrase(
            text = cleaned,
            count = 1,
            source = HarvestSource.SHARED_TEXT,
            suggestedCategory = PhraseHarvester.inferCategory(cleaned),
            selected = true
        )
        val updated = (listOf(newItem) + _harvestQueue.value).take(80)
        _harvestQueue.value = updated
        storage.saveHarvestQueue(updated)
        refreshPredictions()
        _snackbarMessage.value = "Loaded shared text & queued for Quick Phrases"
    }

    // --- Languages, Bilingual Bridge & Contextual Profiles ---

    fun setSpokenLanguage(language: AppLanguage) {
        updateSettings { current ->
            val pairedVoice = current.voiceByLanguage[language.code]
            val pairedNeural = current.neuralPackByLanguage[language.code]
                ?: findBestInstalledNeuralPack(language.code)?.id
            current.copy(
                spokenLanguage = language,
                selectedVoiceName = pairedVoice,
                selectedNeuralPackId = pairedNeural
            )
        }
        refreshPredictions()
        _snackbarMessage.value = "Switched to ${language.fullLabel}"
    }

    fun setHomeLanguage(language: AppLanguage) {
        updateSettings { it.copy(homeLanguage = language) }
        refreshPredictions()
    }

    fun setBilingualBridgeMode(enabled: Boolean) {
        updateSettings { it.copy(bilingualBridgeMode = enabled) }
        refreshPredictions()
    }

    fun swapBridgeLanguages() {
        updateSettings { current ->
            val newSpoken = current.homeLanguage
            val newHome = current.spokenLanguage
            val pairedVoice = current.voiceByLanguage[newSpoken.code]
            val pairedNeural = current.neuralPackByLanguage[newSpoken.code]
                ?: findBestInstalledNeuralPack(newSpoken.code)?.id
            current.copy(
                spokenLanguage = newSpoken,
                homeLanguage = newHome,
                bilingualBridgeMode = true,
                selectedVoiceName = pairedVoice,
                selectedNeuralPackId = pairedNeural
            )
        }
        refreshPredictions()
    }

    fun toggleEnabledLanguage(language: AppLanguage, enabled: Boolean) {
        val current = _settings.value
        val activeSet = current.effectiveEnabledCodes().toMutableSet()
        val isProtected = language == current.spokenLanguage ||
            (current.bilingualBridgeMode && language == current.homeLanguage)
        if (enabled) {
            if (activeSet.size >= AppSettings.MAX_ACTIVE_LANGUAGES && language.code !in activeSet) {
                _snackbarMessage.value = "Max ${AppSettings.MAX_ACTIVE_LANGUAGES} active languages at once — uncheck one first to swap!"
                return
            }
            activeSet.add(language.code)
        } else {
            if (isProtected) {
                _snackbarMessage.value = "${language.englishName} is currently active — switch languages first before hiding it."
                return
            }
            activeSet.remove(language.code)
        }
        updateSettings { it.copy(enabledLanguages = activeSet) }
    }

    fun keepOnlyActiveLanguagesAndClean() {
        val current = _settings.value
        val keep = mutableSetOf(current.spokenLanguage.code)
        if (current.bilingualBridgeMode) keep.add(current.homeLanguage.code)
        updateSettings { it.copy(enabledLanguages = keep) }
        val (voices, phrases) = removeLanguageDataOutside(keep)
        _snackbarMessage.value = "Kept ${keep.size} active language(s) • cleaned $voices offline voice(s) & $phrases phrase(s)"
    }

    fun trimToMaxThreeLanguagesAndClean() {
        val current = _settings.value
        val keep = linkedSetOf(current.spokenLanguage.code)
        if (current.bilingualBridgeMode) keep.add(current.homeLanguage.code)
        for (code in current.effectiveEnabledCodes()) {
            if (keep.size >= AppSettings.MAX_ACTIVE_LANGUAGES) break
            keep.add(code)
        }
        updateSettings { it.copy(enabledLanguages = keep) }
        val (voices, phrases) = removeLanguageDataOutside(keep)
        _snackbarMessage.value = "Trimmed to ${keep.size} active languages • cleaned $voices offline voice(s) & $phrases phrase(s)"
    }

    fun cleanUncheckedLanguagesData() {
        val keep = _settings.value.effectiveEnabledCodes()
        val (voices, phrases) = removeLanguageDataOutside(keep)
        _snackbarMessage.value = if (voices == 0 && phrases == 0) {
            "Already clean! Uncheck unused languages first to remove their offline voices & phrases."
        } else {
            "Cleaned $voices offline voice(s) and $phrases unused phrase(s)!"
        }
    }

    fun cleanSingleLanguage(language: AppLanguage) {
        val current = _settings.value
        val isProtected = language == current.spokenLanguage ||
            (current.bilingualBridgeMode && language == current.homeLanguage)
        val targetSet = setOf(language.code)
        val (voices, phrases) = removeLanguageDataFor(targetSet)
        if (!isProtected) {
            val next = current.effectiveEnabledCodes() - language.code
            updateSettings { it.copy(enabledLanguages = next) }
        }
        _snackbarMessage.value = "Cleaned ${language.englishName}: $voices voice(s), $phrases phrase(s)"
    }

    private fun removeLanguageDataOutside(keepCodes: Set<String>): Pair<Int, Int> {
        val toRemove = AppLanguage.entries.map { it.code }.filterNot { it in keepCodes }.toSet()
        return removeLanguageDataFor(toRemove)
    }

    private fun removeLanguageDataFor(langCodes: Set<String>): Pair<Int, Int> {
        var voicesRemoved = 0
        val installed = modelManager.installedPackIds.value
        modelManager.allCatalogItems()
            .filter { it.id in installed && it.languageCode.lowercase() in langCodes }
            .forEach { pack ->
                modelManager.deletePack(pack.id)
                voicesRemoved++
                if (_settings.value.selectedNeuralPackId == pack.id) {
                    updateSettings { it.copy(selectedNeuralPackId = null) }
                }
            }

        val currentPhrases = _savedPhrases.value
        val keptPhrases = currentPhrases.filter { p ->
            val code = p.languageCode.lowercase().ifBlank { "en" }
            code !in langCodes || p.hasVoiceClip
        }
        val phrasesRemoved = currentPhrases.size - keptPhrases.size
        if (phrasesRemoved > 0) {
            _savedPhrases.value = keptPhrases
            storage.saveSavedPhrases(keptPhrases)
        }
        return voicesRemoved to phrasesRemoved
    }

    fun setVoiceStyle(style: VoiceStyleTag) {
        updateSettings { it.copy(voiceStyleTag = style) }
    }

    fun activateProfile(profile: CommunicationProfile) {
        updateSettings { current ->
            val neuralId = profile.neuralPackId?.takeIf { modelManager.isInstalled(it) }
                ?: current.neuralPackByLanguage[profile.spokenLanguage.code]
                ?: findBestInstalledNeuralPack(profile.spokenLanguage.code)?.id
            current.copy(
                activeProfileId = profile.id,
                spokenLanguage = profile.spokenLanguage,
                homeLanguage = profile.homeLanguage,
                bilingualBridgeMode = profile.bilingualBridgeMode,
                selectedVoiceName = profile.systemVoiceName ?: current.voiceByLanguage[profile.spokenLanguage.code],
                selectedNeuralPackId = neuralId
            )
        }
        refreshPredictions()
        _snackbarMessage.value = "Profile: ${profile.name}"
    }

    fun addProfile(name: String, spoken: AppLanguage, home: AppLanguage, bridge: Boolean) {
        val cleaned = name.trim()
        if (cleaned.isEmpty()) return
        val newProfile = CommunicationProfile(
            name = cleaned,
            spokenLanguage = spoken,
            homeLanguage = home,
            bilingualBridgeMode = bridge,
            systemVoiceName = _settings.value.voiceByLanguage[spoken.code],
            neuralPackId = _settings.value.neuralPackByLanguage[spoken.code]
        )
        val updated = _profiles.value + newProfile
        _profiles.value = updated
        storage.saveProfiles(updated)
        activateProfile(newProfile)
    }

    fun deleteProfile(profileId: String) {
        if (_profiles.value.size <= 1) return
        val updated = _profiles.value.filterNot { it.id == profileId }
        _profiles.value = updated
        storage.saveProfiles(updated)
    }

    fun importLanguageStarterPhrases(language: AppLanguage) {
        val starters = MultilingualData.defaultPhrasesFor(language)
        val existing = _savedPhrases.value.map { it.text.lowercase() }.toSet()
        val toAdd = starters.filterNot { it.text.lowercase() in existing }
        if (toAdd.isEmpty()) {
            _snackbarMessage.value = "${language.englishName} starter phrases are already in Saved Phrases."
            return
        }
        val merged = toAdd + _savedPhrases.value
        _savedPhrases.value = merged
        storage.saveSavedPhrases(merged)
        _snackbarMessage.value = "Added ${toAdd.size} ${language.englishName} starter phrases"
    }

    // --- Saved Phrases & Message Banking ---

    fun onSavedPhraseTapped(phrase: SavedPhrase): Boolean {
        return if (phrase.isIncompleteStarter) {
            val base = phrase.text.trimEnd().removeSuffix("...").trimEnd()
            val prefix = if (_inputText.value.isBlank()) "" else "${_inputText.value.trimEnd()} "
            _inputText.value = "$prefix$base "
            refreshPredictions()
            true
        } else if (_settings.value.savedPhraseTapSpeaks) {
            speakText(phrase.text, recordAndLearn = true, voiceClipPath = phrase.voiceClipPath)
            !_settings.value.keepSavedPhrasesOpen
        } else {
            val prefix = if (_inputText.value.isBlank()) "" else "${_inputText.value.trimEnd()} "
            _inputText.value = "$prefix${phrase.text} "
            refreshPredictions()
            !_settings.value.keepSavedPhrasesOpen
        }
    }

    fun saveCurrentInputAsPhrase(category: String = "Essentials") {
        val cleaned = _inputText.value.trim()
        if (cleaned.isEmpty()) {
            _snackbarMessage.value = "Type a phrase first to save it."
            return
        }
        if (_savedPhrases.value.any { it.text.equals(cleaned, ignoreCase = true) }) {
            _snackbarMessage.value = "That phrase is already saved."
            return
        }
        addSavedPhrase(cleaned, category)
        _snackbarMessage.value = "Saved to Quick Phrases"
    }

    fun addSavedPhrase(text: String, category: String, voiceClipPath: String? = null) {
        val cleaned = text.trim()
        if (cleaned.isEmpty()) return
        val lang = _settings.value.spokenLanguage.code
        val updated = listOf(
            SavedPhrase(
                text = cleaned,
                category = category.ifBlank { "Essentials" },
                languageCode = lang,
                voiceClipPath = voiceClipPath
            )
        ) + _savedPhrases.value
        _savedPhrases.value = updated
        storage.saveSavedPhrases(updated)
    }

    fun updateSavedPhrase(id: String, newText: String, newCategory: String) {
        val cleaned = newText.trim()
        if (cleaned.isEmpty()) return
        val updated = _savedPhrases.value.map {
            if (it.id == id) it.copy(text = cleaned, category = newCategory.ifBlank { "Essentials" })
            else it
        }
        _savedPhrases.value = updated
        storage.saveSavedPhrases(updated)
    }

    fun deleteSavedPhrase(id: String) {
        val victim = _savedPhrases.value.firstOrNull { it.id == id }
        voiceBank.deleteClip(victim?.voiceClipPath)
        val updated = _savedPhrases.value.filterNot { it.id == id }
        _savedPhrases.value = updated
        storage.saveSavedPhrases(updated)
    }

    fun moveSavedPhrase(id: String, moveUp: Boolean) {
        val list = _savedPhrases.value.toMutableList()
        val idx = list.indexOfFirst { it.id == id }
        if (idx == -1) return
        val targetIdx = if (moveUp) idx - 1 else idx + 1
        if (targetIdx !in list.indices) return
        val item = list.removeAt(idx)
        list.add(targetIdx, item)
        _savedPhrases.value = list
        storage.saveSavedPhrases(list)
    }

    fun startRecordingBankVoice(phraseId: String) {
        _recordingPhraseId.value = phraseId
        voiceBank.startRecording { savedPath ->
            viewModelScope.launch(Dispatchers.Main) {
                _recordingPhraseId.value = null
                if (savedPath != null) {
                    val updated = _savedPhrases.value.map { p ->
                        if (p.id == phraseId) {
                            voiceBank.deleteClip(p.voiceClipPath)
                            p.copy(voiceClipPath = savedPath)
                        } else p
                    }
                    _savedPhrases.value = updated
                    storage.saveSavedPhrases(updated)
                    _snackbarMessage.value = "Real voice clip saved! Tap phrase to hear it."
                } else {
                    _snackbarMessage.value = "Recording too short or mic unavailable."
                }
            }
        }
    }

    fun stopRecordingBankVoice() {
        voiceBank.stopRecording()
    }

    fun removeBankVoiceClip(phraseId: String) {
        val updated = _savedPhrases.value.map { p ->
            if (p.id == phraseId) {
                voiceBank.deleteClip(p.voiceClipPath)
                p.copy(voiceClipPath = null)
            } else p
        }
        _savedPhrases.value = updated
        storage.saveSavedPhrases(updated)
        _snackbarMessage.value = "Removed voice clip; phrase will use TTS"
    }

    // --- Offline Neural Voice & ASR Model Downloads ---

    fun downloadNeuralPack(item: NeuralPackCatalogItem) {
        viewModelScope.launch {
            val result = modelManager.downloadPack(item)
            result.onSuccess {
                if (item.kind == NeuralPackKind.WHISPER_ASR || item.kind == NeuralPackKind.SENSE_VOICE_ASR) {
                    updateSettings { it.copy(selectedAsrPackId = item.id) }
                    _snackbarMessage.value = "Installed ${item.displayName} for offline Listening Mode!"
                } else {
                    selectNeuralPack(item)
                    _snackbarMessage.value = "Installed ${item.displayName} — ready offline!"
                }
            }.onFailure { err ->
                _snackbarMessage.value = "Download failed: ${err.message}"
            }
        }
    }

    fun selectNeuralPack(item: NeuralPackCatalogItem?) {
        updateSettings { current ->
            val updatedMap = current.neuralPackByLanguage.toMutableMap()
            val targetLang = if (item != null && item.languageCode != "multi") {
                updatedMap[item.languageCode] = item.id
                AppLanguage.fromCode(item.languageCode)
            } else {
                if (item != null) updatedMap[current.spokenLanguage.code] = item.id
                current.spokenLanguage
            }
            val nextMode = if (item != null && current.ttsEngineMode == app.muteaid.aac.model.TtsEngineMode.SYSTEM_TTS) {
                app.muteaid.aac.model.TtsEngineMode.AUTO
            } else {
                current.ttsEngineMode
            }
            current.copy(
                spokenLanguage = targetLang,
                selectedNeuralPackId = item?.id,
                neuralPackByLanguage = updatedMap,
                ttsEngineMode = nextMode
            )
        }
        refreshPredictions()
    }

    fun testNeuralPack(item: NeuralPackCatalogItem) {
        selectNeuralPack(item)
        val previewLang = if (item.languageCode != "multi") {
            AppLanguage.fromCode(item.languageCode)
        } else {
            _settings.value.spokenLanguage
        }
        val sentence = MultilingualData.getPack(previewLang).previewSentence
        speechController.speak(sentence, interrupt = true)
    }

    fun selectAsrPack(packId: String?) {
        updateSettings { it.copy(selectedAsrPackId = packId) }
    }

    fun deleteNeuralPack(packId: String) {
        modelManager.deletePack(packId)
        updateSettings { current ->
            current.copy(
                selectedNeuralPackId = if (current.selectedNeuralPackId == packId) null else current.selectedNeuralPackId,
                selectedAsrPackId = if (current.selectedAsrPackId == packId) null else current.selectedAsrPackId,
                neuralPackByLanguage = current.neuralPackByLanguage.filterValues { it != packId }
            )
        }
        _snackbarMessage.value = "Removed offline model pack"
    }

    fun importLocalOnnxVoice(uri: Uri, language: AppLanguage) {
        viewModelScope.launch {
            val result = modelManager.importLocalVoiceFile(uri, language.code)
            result.onSuccess { pack ->
                selectNeuralPack(pack)
                _snackbarMessage.value = "Imported ${pack.displayName}!"
            }.onFailure { err ->
                _snackbarMessage.value = "Import failed: ${err.message}"
            }
        }
    }

    // --- Personal Phrase Harvesting (Local Chat/Email Import + Listening Mode) ---

    fun inspectImportFile(uri: Uri) {
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) {
                runCatching {
                    val resolver = getApplication<Application>().contentResolver
                    val name = runCatching {
                        resolver.query(uri, null, null, null, null)?.use { c ->
                            val idx = c.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                            if (idx >= 0 && c.moveToFirst()) c.getString(idx) else null
                        }
                    }.getOrNull() ?: "chat_export.txt"
                    val text = resolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                        ?: error("Could not read selected file")
                    name to PhraseHarvester.inspectFileContent(name, text)
                }
            }
            result.onSuccess { (name, summary) ->
                _importedFileName.value = name
                _parsedExport.value = summary
                _snackbarMessage.value = "Parsed ${summary.totalLinesParsed} lines locally from $name"
            }.onFailure { err ->
                _snackbarMessage.value = "Could not read file: ${err.message}"
            }
        }
    }

    fun extractPhrasesFromParsedExport(senderFilter: String?, stripPrivateInfo: Boolean) {
        val parsed = _parsedExport.value ?: return
        viewModelScope.launch {
            val extracted = withContext(Dispatchers.Default) {
                PhraseHarvester.extractRecurringPhrases(
                    messages = parsed.rawMessages,
                    senderFilter = senderFilter,
                    stripPrivateInfo = stripPrivateInfo
                )
            }
            val existingTexts = _harvestQueue.value.map { it.text.lowercase() }.toSet()
            val merged = extracted.filterNot { it.text.lowercase() in existingTexts } + _harvestQueue.value
            _harvestQueue.value = merged
            storage.saveHarvestQueue(merged)
            _snackbarMessage.value = "Found ${extracted.size} recurring phrases — review below!"
        }
    }

    fun toggleHarvestItem(id: String) {
        val updated = _harvestQueue.value.map {
            if (it.id == id) it.copy(selected = !it.selected) else it
        }
        _harvestQueue.value = updated
        storage.saveHarvestQueue(updated)
    }

    fun updateHarvestCategory(id: String, category: String) {
        val updated = _harvestQueue.value.map {
            if (it.id == id) it.copy(suggestedCategory = category) else it
        }
        _harvestQueue.value = updated
        storage.saveHarvestQueue(updated)
    }

    fun dismissHarvestItem(id: String) {
        val victim = _harvestQueue.value.firstOrNull { it.id == id }
        voiceBank.deleteClip(victim?.audioClipPath)
        val updated = _harvestQueue.value.filterNot { it.id == id }
        _harvestQueue.value = updated
        storage.saveHarvestQueue(updated)
    }

    fun approveSelectedHarvestPhrases(alsoSaveToQuickPhrases: Boolean) {
        val selected = _harvestQueue.value.filter { it.selected }
        if (selected.isEmpty()) {
            _snackbarMessage.value = "Select at least one phrase to approve."
            return
        }

        // Always teach the on-device prediction engine!
        predictionEngine.learnBatch(selected.map { it.text })
        storage.savePredictionModel(predictionEngine.toJsonString())

        if (alsoSaveToQuickPhrases) {
            val existing = _savedPhrases.value.map { it.text.lowercase() }.toSet()
            val langCode = _settings.value.spokenLanguage.code
            val newPhrases = selected
                .filterNot { it.text.lowercase() in existing }
                .map { h ->
                    SavedPhrase(
                        text = h.text,
                        category = h.suggestedCategory,
                        languageCode = langCode,
                        voiceClipPath = h.audioClipPath
                    )
                }
            val updatedPhrases = newPhrases + _savedPhrases.value
            _savedPhrases.value = updatedPhrases
            storage.saveSavedPhrases(updatedPhrases)
        }

        val remaining = _harvestQueue.value.filterNot { it.selected }
        _harvestQueue.value = remaining
        storage.saveHarvestQueue(remaining)
        refreshPredictions()
        _snackbarMessage.value = if (alsoSaveToQuickPhrases) {
            "Added ${selected.size} phrases to Quick Phrases & Predictions!"
        } else {
            "Trained Predictions on ${selected.size} personal phrases!"
        }
    }

    fun clearHarvestQueue() {
        _harvestQueue.value.forEach { voiceBank.deleteClip(it.audioClipPath) }
        _harvestQueue.value = emptyList()
        storage.saveHarvestQueue(emptyList())
    }

    fun startListeningMode() {
        val s = _settings.value
        ListeningModeService.start(
            context = getApplication(),
            language = s.spokenLanguage,
            messageBanking = s.messageBankingInListeningMode,
            asrPackId = s.selectedAsrPackId
        )
    }

    fun stopListeningMode() {
        ListeningModeService.stop(getApplication())
    }

    // --- History & Custom Vocabulary ---

    private fun addToHistory(text: String) {
        val filtered = _history.value.filterNot { it.text.equals(text, ignoreCase = true) }
        val updated = (listOf(HistoryEntry(text = text)) + filtered).take(80)
        _history.value = updated
        storage.saveHistory(updated)
    }

    fun loadHistoryIntoInput(entry: HistoryEntry) {
        _inputText.value = "${entry.text} "
        refreshPredictions()
    }

    fun deleteHistoryEntry(id: String) {
        val updated = _history.value.filterNot { it.id == id }
        _history.value = updated
        storage.saveHistory(updated)
    }

    fun clearHistory() {
        _history.value = emptyList()
        storage.saveHistory(emptyList())
    }

    fun addCustomWord(word: String) {
        if (predictionEngine.addCustomWord(word)) {
            _customWords.value = predictionEngine.getCustomWords()
            storage.savePredictionModel(predictionEngine.toJsonString())
            refreshPredictions()
            _snackbarMessage.value = "Added \"$word\" to your vocabulary"
        }
    }

    fun removeCustomWord(word: String) {
        predictionEngine.removeCustomWord(word)
        _customWords.value = predictionEngine.getCustomWords()
        storage.savePredictionModel(predictionEngine.toJsonString())
        refreshPredictions()
    }

    fun resetLearnedPredictions() {
        predictionEngine.clearLearnedData()
        storage.savePredictionModel(predictionEngine.toJsonString())
        refreshPredictions()
        _snackbarMessage.value = "Learned prediction history cleared"
    }

    fun updateSettings(transform: (AppSettings) -> AppSettings) {
        val updated = transform(_settings.value)
        _settings.value = updated
        storage.saveSettings(updated)
        applySpeechSettings(updated)
    }

    fun selectVoiceAndPreview(voiceName: String?) {
        updateSettings { current ->
            val updatedMap = current.voiceByLanguage.toMutableMap()
            if (voiceName != null) {
                updatedMap[current.spokenLanguage.code] = voiceName
            } else {
                updatedMap.remove(current.spokenLanguage.code)
            }
            current.copy(
                selectedVoiceName = voiceName,
                voiceByLanguage = updatedMap
            )
        }
        previewCurrentVoice()
    }

    fun savePronunciationRule(written: String, spoken: String, slowEmphasis: Boolean, speedFactor: Float) {
        val cleanWritten = written.trim()
        if (cleanWritten.isEmpty()) return
        val cleanSpoken = spoken.trim().ifEmpty { cleanWritten }
        val clampedSpeed = speedFactor.coerceIn(0.50f, 1.0f)
        updateSettings { current ->
            val filtered = current.pronunciationRules.filterNot {
                it.written.equals(cleanWritten, ignoreCase = true)
            }
            current.copy(
                pronunciationRules = filtered + PronunciationRule(
                    written = cleanWritten,
                    spoken = cleanSpoken,
                    slowEmphasis = slowEmphasis,
                    speedFactor = clampedSpeed
                )
            )
        }
        _snackbarMessage.value = "Saved pronunciation rule for \"$cleanWritten\""
        speechController.speak(cleanWritten, interrupt = true)
    }

    fun deletePronunciationRule(id: String) {
        updateSettings { current ->
            current.copy(pronunciationRules = current.pronunciationRules.filterNot { it.id == id })
        }
    }

    fun testPronunciationRule(rule: PronunciationRule) {
        speechController.speak(rule.written, interrupt = true)
    }

    fun previewCurrentVoice() {
        val sentence = MultilingualData.getPack(_settings.value.spokenLanguage).previewSentence
        speechController.speak(sentence, interrupt = true)
    }

    fun refreshVoices() {
        speechController.refreshVoices()
    }

    fun openSystemVoiceInstaller(activityContext: Context) {
        speechController.openSystemVoiceInstaller(activityContext)
    }

    private fun applySpeechSettings(s: AppSettings) {
        val langCode = s.spokenLanguage.code
        val selectedMatchesLang = modelManager.findPack(s.selectedNeuralPackId)?.takeIf {
            modelManager.isInstalled(it.id) &&
                (it.languageCode.equals(langCode, ignoreCase = true) || it.languageCode == "multi")
        }
        val mappedForLang = modelManager.findPack(s.neuralPackByLanguage[langCode])?.takeIf {
            modelManager.isInstalled(it.id)
        }
        val activePack = selectedMatchesLang ?: mappedForLang ?: findBestInstalledNeuralPack(langCode)
        speechController.applySettings(
            voiceName = s.selectedVoiceName,
            rate = s.speechRate,
            pitch = s.pitch,
            language = s.spokenLanguage,
            engineMode = s.ttsEngineMode,
            neuralPack = activePack,
            styleTag = s.voiceStyleTag,
            pronunciationRules = s.pronunciationRules
        )
    }

    private fun findBestInstalledNeuralPack(langCode: String): NeuralPackCatalogItem? {
        val all = modelManager.allCatalogItems()
        return all.firstOrNull {
            it.languageCode.equals(langCode, ignoreCase = true) &&
                it.kind != NeuralPackKind.WHISPER_ASR &&
                it.kind != NeuralPackKind.SENSE_VOICE_ASR &&
                modelManager.isInstalled(it.id)
        } ?: all.firstOrNull {
            it.kind == NeuralPackKind.KOKORO && modelManager.isInstalled(it.id)
        }
    }

    private fun refreshPredictions() {
        val s = _settings.value
        val text = _inputText.value
        _predictions.value = predictionEngine.predict(
            input = text,
            context = _selectedContext.value,
            spokenLanguage = s.spokenLanguage,
            homeLanguage = s.homeLanguage,
            bilingualBridgeMode = s.bilingualBridgeMode,
            limit = 24
        )
        // Refresh phonetic transliteration strip for non-Latin scripts when user types Latin characters
        if (s.showTransliterationBar && s.spokenLanguage.supportsTransliteration && text.isNotEmpty() && !text.last().isWhitespace()) {
            val token = text.substringAfterLast(' ').substringAfterLast('\n')
            _transliterations.value = Transliterator.suggest(token, s.spokenLanguage)
        } else {
            _transliterations.value = emptyList()
        }
    }

    override fun onCleared() {
        super.onCleared()
        speechController.release()
        attentionController.release()
        voiceBank.release()
    }
}
