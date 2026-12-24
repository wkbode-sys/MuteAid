package app.muteaid.aac.speech

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import app.muteaid.aac.model.NeuralPackCatalogItem
import app.muteaid.aac.model.NeuralPackKind
import app.muteaid.aac.model.PackDownloadProgress
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import org.apache.commons.compress.archivers.tar.TarArchiveInputStream
import org.apache.commons.compress.compressors.bzip2.BZip2CompressorInputStream
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedInputStream
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL

/**
 * Manages on-device downloads, tar.bz2 extraction, local .onnx import, and storage
 * for Sherpa-ONNX offline neural TTS (Piper/VITS, Kokoro) and ASR (Whisper/SenseVoice) models.
 * Zero models are bundled in the base APK so the app stays lightweight.
 */
class NeuralModelManager(private val context: Context) {

    private val modelsRoot: File = File(context.filesDir, "sherpa_models").apply { mkdirs() }
    private val customMetaFile: File = File(modelsRoot, "custom_packs.json")

    private val _installedPackIds = MutableStateFlow<Set<String>>(emptySet())
    val installedPackIds: StateFlow<Set<String>> = _installedPackIds.asStateFlow()

    private val _customPacks = MutableStateFlow<List<NeuralPackCatalogItem>>(emptyList())
    val customPacks: StateFlow<List<NeuralPackCatalogItem>> = _customPacks.asStateFlow()

    private val _downloadProgress = MutableStateFlow<PackDownloadProgress?>(null)
    val downloadProgress: StateFlow<PackDownloadProgress?> = _downloadProgress.asStateFlow()

    init {
        refreshInstalled()
    }

    fun allCatalogItems(): List<NeuralPackCatalogItem> = BUILTIN_CATALOG + _customPacks.value

    fun findPack(packId: String?): NeuralPackCatalogItem? {
        if (packId.isNullOrBlank()) return null
        return allCatalogItems().firstOrNull { it.id == packId }
    }

    fun packDir(packId: String): File = File(modelsRoot, packId)

    fun refreshInstalled() {
        loadCustomPacks()
        val installed = allCatalogItems()
            .filter { isPackDirectoryReady(packDir(it.id), it.kind) }
            .map { it.id }
            .toSet()
        _installedPackIds.value = installed
    }

    fun isInstalled(packId: String): Boolean = packId in _installedPackIds.value

    fun installedSizeMb(packId: String): Int {
        val dir = packDir(packId)
        if (!dir.exists()) return 0
        val bytes = dir.walkTopDown().filter { it.isFile }.sumOf { it.length() }
        return (bytes / (1024 * 1024)).toInt().coerceAtLeast(1)
    }

    suspend fun downloadPack(item: NeuralPackCatalogItem): Result<File> = withContext(Dispatchers.IO) {
        runCatching {
            val targetDir = packDir(item.id)

            // Direct ONNX + tokens.txt download (used by Meta MMS VITS models like Armenian & Amharic)
            if (item.kind == NeuralPackKind.MMS_VITS && item.tokensUrl.isNotBlank()) {
                val stagingDir = File(context.cacheDir, "${item.id}_staging")
                if (stagingDir.exists()) stagingDir.deleteRecursively()
                stagingDir.mkdirs()

                _downloadProgress.value = PackDownloadProgress(
                    packId = item.id,
                    progress = 0.02f,
                    statusText = "Downloading ${item.displayName} dictionary..."
                )
                val tokConn = openRedirectableConnection(item.tokensUrl)
                tokConn.inputStream.use { input ->
                    FileOutputStream(File(stagingDir, "tokens.txt")).use { output -> input.copyTo(output) }
                }
                tokConn.disconnect()

                _downloadProgress.value = PackDownloadProgress(
                    packId = item.id,
                    progress = 0.05f,
                    statusText = "Connecting to download ${item.displayName}..."
                )
                val modelConn = openRedirectableConnection(item.downloadUrl)
                val totalBytes = modelConn.contentLengthLong.coerceAtLeast(-1L)
                var downloaded = 0L
                modelConn.inputStream.use { input ->
                    FileOutputStream(File(stagingDir, "model.onnx")).use { output ->
                        val buf = ByteArray(16 * 1024)
                        var read: Int
                        var lastEmit = 0L
                        while (input.read(buf).also { read = it } != -1) {
                            output.write(buf, 0, read)
                            downloaded += read
                            val now = System.currentTimeMillis()
                            if (now - lastEmit > 150) {
                                lastEmit = now
                                val pct = if (totalBytes > 0) {
                                    (0.05f + 0.90f * (downloaded.toFloat() / totalBytes.toFloat())).coerceIn(0.05f, 0.95f)
                                } else -1f
                                val mbDone = downloaded / (1024f * 1024f)
                                val mbLabel = if (totalBytes > 0) {
                                    String.format("%.1f / %.1f MB", mbDone, totalBytes / (1024f * 1024f))
                                } else {
                                    String.format("%.1f MB", mbDone)
                                }
                                _downloadProgress.value = PackDownloadProgress(
                                    packId = item.id,
                                    progress = pct,
                                    statusText = "Downloading ${item.displayName} ($mbLabel)..."
                                )
                            }
                        }
                    }
                }
                modelConn.disconnect()

                if (targetDir.exists()) targetDir.deleteRecursively()
                targetDir.mkdirs()
                File(stagingDir, "tokens.txt").copyTo(File(targetDir, "tokens.txt"), overwrite = true)
                File(stagingDir, "model.onnx").copyTo(File(targetDir, "model.onnx"), overwrite = true)
                stagingDir.deleteRecursively()

                if (!isPackDirectoryReady(targetDir, item.kind)) {
                    targetDir.deleteRecursively()
                    error("Downloaded ONNX voice files were incomplete.")
                }

                refreshInstalled()
                _downloadProgress.value = null
                return@runCatching targetDir
            }

            val tempArchive = File(context.cacheDir, "${item.id}.tar.bz2")
            if (tempArchive.exists()) tempArchive.delete()

            _downloadProgress.value = PackDownloadProgress(
                packId = item.id,
                progress = 0f,
                statusText = "Connecting to download ${item.displayName}..."
            )

            val connection = openRedirectableConnection(item.downloadUrl)
            val totalBytes = connection.contentLengthLong.coerceAtLeast(-1L)
            var downloaded = 0L

            connection.inputStream.use { input ->
                FileOutputStream(tempArchive).use { output ->
                    val buf = ByteArray(16 * 1024)
                    var read: Int
                    var lastEmit = 0L
                    while (input.read(buf).also { read = it } != -1) {
                        output.write(buf, 0, read)
                        downloaded += read
                        val now = System.currentTimeMillis()
                        if (now - lastEmit > 150) {
                            lastEmit = now
                            val pct = if (totalBytes > 0) {
                                (downloaded.toFloat() / totalBytes.toFloat()).coerceIn(0f, 0.85f)
                            } else -1f
                            val mbDone = downloaded / (1024f * 1024f)
                            val mbLabel = if (totalBytes > 0) {
                                String.format("%.1f / %.1f MB", mbDone, totalBytes / (1024f * 1024f))
                            } else {
                                String.format("%.1f MB", mbDone)
                            }
                            _downloadProgress.value = PackDownloadProgress(
                                packId = item.id,
                                progress = pct,
                                statusText = "Downloading ${item.displayName} ($mbLabel)..."
                            )
                        }
                    }
                }
            }
            connection.disconnect()

            _downloadProgress.value = PackDownloadProgress(
                packId = item.id,
                progress = 0.9f,
                statusText = "Extracting offline voice files..."
            )

            if (targetDir.exists()) targetDir.deleteRecursively()
            targetDir.mkdirs()

            extractTarBz2(tempArchive, targetDir)
            tempArchive.delete()

            if (!isPackDirectoryReady(targetDir, item.kind)) {
                targetDir.deleteRecursively()
                error("Downloaded archive did not contain expected ONNX model files.")
            }

            refreshInstalled()
            _downloadProgress.value = null
            targetDir
        }.onFailure {
            _downloadProgress.value = null
        }
    }

    /**
     * Imports a local .onnx voice model (or .tar.bz2 Sherpa archive) picked by the user.
     */
    suspend fun importLocalVoiceFile(
        uri: Uri,
        languageCode: String,
        displayNameOverride: String? = null
    ): Result<NeuralPackCatalogItem> = withContext(Dispatchers.IO) {
        runCatching {
            val fileName = queryFileName(uri) ?: "custom_voice.onnx"
            val id = "local_${System.currentTimeMillis()}"
            val targetDir = packDir(id).apply { mkdirs() }

            if (fileName.endsWith(".tar.bz2", ignoreCase = true) || fileName.endsWith(".tbz2", ignoreCase = true)) {
                val tmp = File(context.cacheDir, "$id.tar.bz2")
                context.contentResolver.openInputStream(uri)?.use { input ->
                    FileOutputStream(tmp).use { output -> input.copyTo(output) }
                } ?: error("Could not open selected archive")
                extractTarBz2(tmp, targetDir)
                tmp.delete()
            } else {
                val outFile = File(targetDir, fileName)
                context.contentResolver.openInputStream(uri)?.use { input ->
                    FileOutputStream(outFile).use { output -> input.copyTo(output) }
                } ?: error("Could not open selected .onnx file")
            }

            val sizeMb = installedSizeMb(id)
            val label = displayNameOverride?.takeIf { it.isNotBlank() }
                ?: fileName.removeSuffix(".tar.bz2").removeSuffix(".onnx")
            val pack = NeuralPackCatalogItem(
                id = id,
                displayName = label,
                languageCode = languageCode,
                localeTag = languageCode,
                kind = NeuralPackKind.LOCAL_ONNX,
                sizeMb = sizeMb,
                downloadUrl = "",
                description = "Imported locally from device storage"
            )
            val updated = _customPacks.value + pack
            saveCustomPacks(updated)
            refreshInstalled()
            pack
        }
    }

    fun deletePack(packId: String) {
        val dir = packDir(packId)
        if (dir.exists()) dir.deleteRecursively()
        if (_customPacks.value.any { it.id == packId }) {
            saveCustomPacks(_customPacks.value.filterNot { it.id == packId })
        }
        refreshInstalled()
    }

    private fun openRedirectableConnection(urlStr: String): HttpURLConnection {
        var current = urlStr
        repeat(6) {
            val conn = (URL(current).openConnection() as HttpURLConnection).apply {
                instanceFollowRedirects = false
                connectTimeout = 20_000
                readTimeout = 60_000
                setRequestProperty("User-Agent", "MuteAid-AAC/2.0")
            }
            val code = conn.responseCode
            if (code in 300..399) {
                val next = conn.getHeaderField("Location")
                conn.disconnect()
                if (next.isNullOrBlank()) error("Redirect without Location header")
                current = next
            } else if (code in 200..299) {
                return conn
            } else {
                conn.disconnect()
                error("Download failed with HTTP $code")
            }
        }
        error("Too many redirects while downloading voice pack")
    }

    private fun extractTarBz2(archive: File, destDir: File) {
        val canonicalDest = destDir.canonicalPath
        FileInputStream(archive).use { fis ->
            BufferedInputStream(fis).use { bis ->
                BZip2CompressorInputStream(bis, true).use { bzis ->
                    TarArchiveInputStream(bzis).use { tis ->
                        var entry = tis.nextEntry
                        while (entry != null) {
                            // Strip top-level folder inside tar so files sit cleanly in destDir
                            val rawName = entry.name.trimStart('/')
                            val stripped = rawName.substringAfter('/', rawName)
                            if (stripped.isNotBlank() && !stripped.contains("..")) {
                                val outFile = File(destDir, stripped)
                                if (outFile.canonicalPath.startsWith(canonicalDest)) {
                                    if (entry.isDirectory) {
                                        outFile.mkdirs()
                                    } else {
                                        outFile.parentFile?.mkdirs()
                                        FileOutputStream(outFile).use { fos ->
                                            tis.copyTo(fos)
                                        }
                                    }
                                }
                            }
                            entry = tis.nextEntry
                        }
                    }
                }
            }
        }
    }

    private fun isPackDirectoryReady(dir: File, kind: NeuralPackKind): Boolean {
        if (!dir.exists() || !dir.isDirectory) return false
        val files = dir.walkTopDown().filter { it.isFile }.toList()
        val hasOnnx = files.any { it.name.endsWith(".onnx", ignoreCase = true) }
        return when (kind) {
            NeuralPackKind.LOCAL_ONNX -> hasOnnx
            else -> hasOnnx && files.any { it.name.equals("tokens.txt", ignoreCase = true) }
        }
    }

    private fun queryFileName(uri: Uri): String? {
        return runCatching {
            context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
                val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (idx >= 0 && cursor.moveToFirst()) cursor.getString(idx) else null
            }
        }.getOrNull()
    }

    private fun loadCustomPacks() {
        if (!customMetaFile.exists()) {
            _customPacks.value = emptyList()
            return
        }
        _customPacks.value = runCatching {
            val arr = JSONArray(customMetaFile.readText())
            (0 until arr.length()).map { i ->
                val o = arr.getJSONObject(i)
                NeuralPackCatalogItem(
                    id = o.getString("id"),
                    displayName = o.getString("displayName"),
                    languageCode = o.optString("languageCode", "en"),
                    localeTag = o.optString("localeTag", "en"),
                    kind = NeuralPackKind.LOCAL_ONNX,
                    sizeMb = o.optInt("sizeMb", 1),
                    downloadUrl = "",
                    description = o.optString("description", "Imported local ONNX voice")
                )
            }
        }.getOrDefault(emptyList())
    }

    private fun saveCustomPacks(list: List<NeuralPackCatalogItem>) {
        val arr = JSONArray()
        list.forEach { p ->
            arr.put(
                JSONObject().apply {
                    put("id", p.id)
                    put("displayName", p.displayName)
                    put("languageCode", p.languageCode)
                    put("localeTag", p.localeTag)
                    put("sizeMb", p.sizeMb)
                    put("description", p.description)
                }
            )
        }
        customMetaFile.writeText(arr.toString())
        _customPacks.value = list
    }

    companion object {
        private const val TTS_BASE = "https://github.com/k2-fsa/sherpa-onnx/releases/download/tts-models/"
        private const val ASR_BASE = "https://github.com/k2-fsa/sherpa-onnx/releases/download/asr-models/"

        val BUILTIN_CATALOG: List<NeuralPackCatalogItem> = listOf(
            // Offline Neural TTS Voice Packs (verified k2-fsa/sherpa-onnx releases)
            NeuralPackCatalogItem(
                id = "vits-piper-nl_BE-nathalie-medium-int8",
                displayName = "Flemish (Belgium) • Nathalie",
                languageCode = "nl-be",
                localeTag = "nl-BE",
                kind = NeuralPackKind.PIPER_VITS,
                sizeMb = 20,
                downloadUrl = "${TTS_BASE}vits-piper-nl_BE-nathalie-medium-int8.tar.bz2",
                description = "Natural Belgian Flemish female Piper neural voice (compact int8)"
            ),
            NeuralPackCatalogItem(
                id = "vits-piper-nl_BE-rdh-medium",
                displayName = "Flemish (Belgium) • RDH (Male)",
                languageCode = "nl-be",
                localeTag = "nl-BE",
                kind = NeuralPackKind.PIPER_VITS,
                sizeMb = 64,
                downloadUrl = "${TTS_BASE}vits-piper-nl_BE-rdh-medium.tar.bz2",
                description = "Natural Belgian Flemish male Piper neural voice"
            ),
            NeuralPackCatalogItem(
                id = "vits-piper-nl_NL-alex-medium-int8",
                displayName = "Dutch (Netherlands) • Alex",
                languageCode = "nl",
                localeTag = "nl-NL",
                kind = NeuralPackKind.PIPER_VITS,
                sizeMb = 20,
                downloadUrl = "${TTS_BASE}vits-piper-nl_NL-alex-medium-int8.tar.bz2",
                description = "Natural Netherlands Dutch Piper neural voice"
            ),
            NeuralPackCatalogItem(
                id = "vits-piper-en_US-lessac-medium-int8",
                displayName = "English (US) • Lessac",
                languageCode = "en",
                localeTag = "en-US",
                kind = NeuralPackKind.PIPER_VITS,
                sizeMb = 20,
                downloadUrl = "${TTS_BASE}vits-piper-en_US-lessac-medium-int8.tar.bz2",
                description = "Clear, warm American English Piper neural voice"
            ),
            NeuralPackCatalogItem(
                id = "vits-piper-en_US-lessac-high-int8",
                displayName = "English (US) • Lessac HD",
                languageCode = "en",
                localeTag = "en-US",
                kind = NeuralPackKind.PIPER_VITS,
                sizeMb = 33,
                downloadUrl = "${TTS_BASE}vits-piper-en_US-lessac-high-int8.tar.bz2",
                description = "High-definition American English Piper neural voice"
            ),
            NeuralPackCatalogItem(
                id = "vits-piper-fr_FR-gilles-low-int8",
                displayName = "French (France) • Gilles",
                languageCode = "fr",
                localeTag = "fr-FR",
                kind = NeuralPackKind.PIPER_VITS,
                sizeMb = 20,
                downloadUrl = "${TTS_BASE}vits-piper-fr_FR-gilles-low-int8.tar.bz2",
                description = "Offline French Piper neural voice"
            ),
            NeuralPackCatalogItem(
                id = "vits-piper-de_DE-thorsten-medium",
                displayName = "German • Thorsten",
                languageCode = "de",
                localeTag = "de-DE",
                kind = NeuralPackKind.PIPER_VITS,
                sizeMb = 64,
                downloadUrl = "${TTS_BASE}vits-piper-de_DE-thorsten-medium.tar.bz2",
                description = "Clear, natural offline German Piper neural voice"
            ),
            NeuralPackCatalogItem(
                id = "vits-piper-pt_BR-cadu-medium-int8",
                displayName = "Portuguese (Brazil) • Cadu",
                languageCode = "pt",
                localeTag = "pt-BR",
                kind = NeuralPackKind.PIPER_VITS,
                sizeMb = 20,
                downloadUrl = "${TTS_BASE}vits-piper-pt_BR-cadu-medium-int8.tar.bz2",
                description = "Offline Portuguese Piper neural voice"
            ),
            NeuralPackCatalogItem(
                id = "vits-piper-it_IT-dii-high-int8",
                displayName = "Italian (Italy) • Dii HD",
                languageCode = "it",
                localeTag = "it-IT",
                kind = NeuralPackKind.PIPER_VITS,
                sizeMb = 20,
                downloadUrl = "${TTS_BASE}vits-piper-it_IT-dii-high-int8.tar.bz2",
                description = "Offline Italian Piper neural voice"
            ),
            NeuralPackCatalogItem(
                id = "vits-piper-ru_RU-irina-medium-int8",
                displayName = "Russian • Irina",
                languageCode = "ru",
                localeTag = "ru-RU",
                kind = NeuralPackKind.PIPER_VITS,
                sizeMb = 20,
                downloadUrl = "${TTS_BASE}vits-piper-ru_RU-irina-medium-int8.tar.bz2",
                description = "Offline Russian Piper neural voice"
            ),
            NeuralPackCatalogItem(
                id = "vits-mms-hyw",
                displayName = "Armenian (Հայերեն) • Meta MMS Neural",
                languageCode = "hy",
                localeTag = "hy-AM",
                kind = NeuralPackKind.MMS_VITS,
                sizeMb = 109,
                downloadUrl = "https://huggingface.co/willwade/mms-tts-multilingual-models-onnx/resolve/main/hyw/model.onnx",
                tokensUrl = "https://huggingface.co/willwade/mms-tts-multilingual-models-onnx/resolve/main/hyw/tokens.txt",
                description = "100% offline Armenian neural voice (Meta MMS VITS)"
            ),
            NeuralPackCatalogItem(
                id = "vits-mms-amh",
                displayName = "Amharic (አማርኛ) • Meta MMS Neural",
                languageCode = "am",
                localeTag = "am-ET",
                kind = NeuralPackKind.MMS_VITS,
                sizeMb = 109,
                downloadUrl = "https://huggingface.co/hadamard-2/mms-tts-amh-onnx/resolve/main/model.onnx",
                tokensUrl = "https://huggingface.co/hadamard-2/mms-tts-amh-onnx/resolve/main/tokens.txt",
                description = "100% offline Amharic neural voice (Meta MMS VITS)"
            ),
            NeuralPackCatalogItem(
                id = "vits-piper-fa_IR-amir-medium-int8",
                displayName = "Persian (Farsi) • Amir",
                languageCode = "fa",
                localeTag = "fa-IR",
                kind = NeuralPackKind.PIPER_VITS,
                sizeMb = 20,
                downloadUrl = "${TTS_BASE}vits-piper-fa_IR-amir-medium-int8.tar.bz2",
                description = "Offline Persian (Farsi) Piper neural voice (Amir)"
            ),
            NeuralPackCatalogItem(
                id = "vits-piper-fa_IR-reza_ibrahim-medium-int8",
                displayName = "Persian (Farsi) • Reza Ibrahim",
                languageCode = "fa",
                localeTag = "fa-IR",
                kind = NeuralPackKind.PIPER_VITS,
                sizeMb = 20,
                downloadUrl = "${TTS_BASE}vits-piper-fa_IR-reza_ibrahim-medium-int8.tar.bz2",
                description = "Alternative offline Persian (Farsi) Piper neural voice (Reza Ibrahim)"
            ),
            NeuralPackCatalogItem(
                id = "vits-piper-fa_IR-gyro-medium-int8",
                displayName = "Persian (Farsi) • Gyro",
                languageCode = "fa",
                localeTag = "fa-IR",
                kind = NeuralPackKind.PIPER_VITS,
                sizeMb = 20,
                downloadUrl = "${TTS_BASE}vits-piper-fa_IR-gyro-medium-int8.tar.bz2",
                description = "Alternative offline Persian (Farsi) Piper neural voice (Gyro)"
            ),
            NeuralPackCatalogItem(
                id = "vits-piper-tr_TR-dfki-medium-int8",
                displayName = "Turkish • DFKI",
                languageCode = "tr",
                localeTag = "tr-TR",
                kind = NeuralPackKind.PIPER_VITS,
                sizeMb = 20,
                downloadUrl = "${TTS_BASE}vits-piper-tr_TR-dfki-medium-int8.tar.bz2",
                description = "Offline Turkish Piper neural voice"
            ),
            NeuralPackCatalogItem(
                id = "vits-piper-zh_CN-huayan-medium",
                displayName = "Chinese (Mandarin) • Huayan",
                languageCode = "zh",
                localeTag = "zh-CN",
                kind = NeuralPackKind.PIPER_VITS,
                sizeMb = 64,
                downloadUrl = "${TTS_BASE}vits-piper-zh_CN-huayan-medium.tar.bz2",
                description = "Offline Mandarin Chinese Piper neural voice"
            ),
            NeuralPackCatalogItem(
                id = "kokoro-int8-multi-lang-v1_1",
                displayName = "Kokoro 82M Multilingual Pack",
                languageCode = "multi",
                localeTag = "multi",
                kind = NeuralPackKind.KOKORO,
                sizeMb = 140,
                downloadUrl = "${TTS_BASE}kokoro-int8-multi-lang-v1_1.tar.bz2",
                description = "High-naturalness Kokoro neural engine (English, Chinese, Japanese, French, Italian, Portuguese)"
            ),
            // Offline ASR Models for Opt-In Listening Mode
            NeuralPackCatalogItem(
                id = "sherpa-onnx-whisper-tiny",
                displayName = "Whisper Tiny Multilingual ASR",
                languageCode = "multi",
                localeTag = "multi",
                kind = NeuralPackKind.WHISPER_ASR,
                sizeMb = 111,
                downloadUrl = "${ASR_BASE}sherpa-onnx-whisper-tiny.tar.bz2",
                description = "100% offline speech-to-text for Listening Mode (supports 99 languages)"
            ),
            NeuralPackCatalogItem(
                id = "sherpa-onnx-sense-voice-int8",
                displayName = "SenseVoice Fast Multilingual ASR",
                languageCode = "multi",
                localeTag = "multi",
                kind = NeuralPackKind.SENSE_VOICE_ASR,
                sizeMb = 158,
                downloadUrl = "${ASR_BASE}sherpa-onnx-sense-voice-zh-en-ja-ko-yue-int8-2025-09-09.tar.bz2",
                description = "Fast offline ASR with auto punctuation (English, Chinese, Japanese)"
            )
        )
    }
}
