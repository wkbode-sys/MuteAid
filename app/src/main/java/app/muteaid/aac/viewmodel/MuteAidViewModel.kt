package app.muteaid.aac.viewmodel

import android.app.Application
import android.content.Context
import androidx.lifecycle.AndroidViewModel
import app.muteaid.aac.data.PredictionEngine
import app.muteaid.aac.data.StorageRepository
import app.muteaid.aac.model.AppSettings
import app.muteaid.aac.model.AttentionSound
import app.muteaid.aac.model.HistoryEntry
import app.muteaid.aac.model.PredictedWord
import app.muteaid.aac.model.SavedPhrase
import app.muteaid.aac.model.SpeakContext
import app.muteaid.aac.model.SpeakMode
import app.muteaid.aac.model.ThemeMode
import app.muteaid.aac.model.VoiceOption
import app.muteaid.aac.speech.AttentionController
import app.muteaid.aac.speech.SpeechController
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class MuteAidViewModel(application: Application) : AndroidViewModel(application) {

    private val storage = StorageRepository(application)
    private val predictionEngine = PredictionEngine()
    private val speechController = SpeechController(application)
    private val attentionController = AttentionController(application)

    private val _inputText = MutableStateFlow("")
    val inputText: StateFlow<String> = _inputText.asStateFlow()

    private val _selectedContext = MutableStateFlow(SpeakContext.EVERYDAY)
    val selectedContext: StateFlow<SpeakContext> = _selectedContext.asStateFlow()

    private val _predictions = MutableStateFlow<List<PredictedWord>>(emptyList())
    val predictions: StateFlow<List<PredictedWord>> = _predictions.asStateFlow()

    private val _savedPhrases = MutableStateFlow<List<SavedPhrase>>(emptyList())
    val savedPhrases: StateFlow<List<SavedPhrase>> = _savedPhrases.asStateFlow()

    private val _history = MutableStateFlow<List<HistoryEntry>>(emptyList())
    val history: StateFlow<List<HistoryEntry>> = _history.asStateFlow()

    private val _settings = MutableStateFlow(AppSettings())
    val settings: StateFlow<AppSettings> = _settings.asStateFlow()

    private val _customWords = MutableStateFlow<List<String>>(emptyList())
    val customWords: StateFlow<List<String>> = _customWords.asStateFlow()

    private val _isVolumeLow = MutableStateFlow(false)
    val isVolumeLow: StateFlow<Boolean> = _isVolumeLow.asStateFlow()

    private val _snackbarMessage = MutableStateFlow<String?>(null)
    val snackbarMessage: StateFlow<String?> = _snackbarMessage.asStateFlow()

    val isTtsReady: StateFlow<Boolean> = speechController.isReady
    val isSpeaking: StateFlow<Boolean> = speechController.isSpeaking
    val availableVoices: StateFlow<List<VoiceOption>> = speechController.availableVoices
    val ttsError: StateFlow<String?> = speechController.errorMessage
    val isAlerting: StateFlow<Boolean> = attentionController.isAlerting

    init {
        predictionEngine.loadFromJsonString(storage.loadPredictionModel())
        _customWords.value = predictionEngine.getCustomWords()

        val loadedSettings = storage.loadSettings()
        _settings.value = loadedSettings
        speechController.applySettings(
            loadedSettings.selectedVoiceName,
            loadedSettings.speechRate,
            loadedSettings.pitch
        )

        _savedPhrases.value = storage.loadSavedPhrases()
        _history.value = storage.loadHistory()
        checkVolume()
        refreshPredictions()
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

    fun selectContext(context: SpeakContext) {
        _selectedContext.value = context
        refreshPredictions()
    }

    fun onInputChanged(newText: String) {
        val oldText = _inputText.value
        _inputText.value = newText
        refreshPredictions()

        // Handle speak-as-you-type modes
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
                    if (addedChar in setOf('.', '?', '!')) {
                        speakText(newText, recordAndLearn = true)
                    }
                }
                SpeakMode.MANUAL -> Unit
            }
        }
    }

    fun onPredictionTapped(predicted: PredictedWord) {
        val current = _inputText.value
        val updated = if (current.isEmpty() || current.last().isWhitespace()) {
            "$current${predicted.word} "
        } else {
            val lastSpace = current.lastIndexOfAny(charArrayOf(' ', '\n', '\t'))
            if (lastSpace == -1) {
                "${predicted.word} "
            } else {
                "${current.substring(0, lastSpace + 1)}${predicted.word} "
            }
        }
        _inputText.value = updated
        refreshPredictions()

        if (_settings.value.speakMode == SpeakMode.WORD_BY_WORD) {
            speechController.speak(predicted.word, interrupt = false)
        }
    }

    fun onPunctuationTapped(punct: String) {
        val trimmed = _inputText.value.trimEnd()
        if (trimmed.isEmpty()) return
        val updated = "$trimmed$punct "
        _inputText.value = updated
        refreshPredictions()

        if (_settings.value.speakMode == SpeakMode.ON_PUNCTUATION &&
            punct in setOf(".", "?", "!")
        ) {
            speakText(updated, recordAndLearn = true)
        }
    }

    fun onBackspaceWord() {
        val trimmed = _inputText.value.trimEnd()
        if (trimmed.isEmpty()) {
            _inputText.value = ""
        } else {
            val lastSpace = trimmed.lastIndexOfAny(charArrayOf(' ', '\n', '\t'))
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

    fun speakText(text: String, recordAndLearn: Boolean = true) {
        val cleaned = text.trim()
        if (cleaned.isEmpty()) return
        checkVolume()
        speechController.speak(cleaned, interrupt = true)

        if (recordAndLearn) {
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

    fun onSavedPhraseTapped(phrase: SavedPhrase): Boolean {
        return if (phrase.isIncompleteStarter) {
            // Spoken-style incomplete phrase: strips "..." and drops into editor ready for predictions!
            val base = phrase.text.trimEnd().removeSuffix("...").trimEnd()
            val prefix = if (_inputText.value.isBlank()) "" else "${_inputText.value.trimEnd()} "
            _inputText.value = "$prefix$base "
            refreshPredictions()
            true // Signal UI to return to composer so user can finish the sentence
        } else if (_settings.value.savedPhraseTapSpeaks) {
            speakText(phrase.text, recordAndLearn = true)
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

    fun addSavedPhrase(text: String, category: String) {
        val cleaned = text.trim()
        if (cleaned.isEmpty()) return
        val updated = listOf(SavedPhrase(text = cleaned, category = category.ifBlank { "Essentials" })) +
            _savedPhrases.value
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
        speechController.applySettings(
            updated.selectedVoiceName,
            updated.speechRate,
            updated.pitch
        )
    }

    fun selectVoiceAndPreview(voiceName: String?) {
        updateSettings { it.copy(selectedVoiceName = voiceName) }
        speechController.speak("Hi, this is how my voice sounds.", interrupt = true)
    }

    fun previewCurrentVoice() {
        speechController.speak("Hi, this is how my voice sounds.", interrupt = true)
    }

    fun refreshVoices() {
        speechController.refreshVoices()
    }

    fun openSystemVoiceInstaller(activityContext: Context) {
        speechController.openSystemVoiceInstaller(activityContext)
    }

    private fun refreshPredictions() {
        _predictions.value = predictionEngine.predict(
            input = _inputText.value,
            context = _selectedContext.value,
            limit = 24
        )
    }

    override fun onCleared() {
        super.onCleared()
        speechController.release()
        attentionController.release()
    }
}
