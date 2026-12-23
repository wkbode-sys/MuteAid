package app.muteaid.aac.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import app.muteaid.aac.model.AppLanguage
import app.muteaid.aac.model.AppSettings
import app.muteaid.aac.model.NeuralPackCatalogItem
import app.muteaid.aac.model.NeuralPackKind
import app.muteaid.aac.model.PackDownloadProgress
import app.muteaid.aac.ui.i18n.UiStrings

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VoicePacksScreen(
    catalog: List<NeuralPackCatalogItem>,
    installedIds: Set<String>,
    downloadProgress: PackDownloadProgress?,
    settings: AppSettings,
    strings: UiStrings,
    onBack: () -> Unit,
    onDownload: (NeuralPackCatalogItem) -> Unit,
    onSelectTtsPack: (NeuralPackCatalogItem) -> Unit,
    onTestTtsPack: (NeuralPackCatalogItem) -> Unit,
    onSelectAsrPack: (String) -> Unit,
    onDeletePack: (String) -> Unit,
    onImportLocalOnnx: (Uri, AppLanguage) -> Unit
) {
    val onnxPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) onImportLocalOnnx(uri, settings.spokenLanguage)
    }

    val enabledCodes = settings.effectiveEnabledCodes()
    val ttsPacks = catalog
        .filter { it.kind != NeuralPackKind.WHISPER_ASR && it.kind != NeuralPackKind.SENSE_VOICE_ASR }
        .sortedWith(
            compareByDescending<NeuralPackCatalogItem> { it.languageCode == settings.spokenLanguage.code }
                .thenByDescending { it.languageCode in enabledCodes || it.languageCode == "multi" }
                .thenByDescending { it.id in installedIds }
        )
    val asrPacks = catalog.filter {
        it.kind == NeuralPackKind.WHISPER_ASR || it.kind == NeuralPackKind.SENSE_VOICE_ASR
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(strings.titleVoicePacks) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 14.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            contentPadding = PaddingValues(bottom = 28.dp)
        ) {
            item {
                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "Sherpa-ONNX • Piper/VITS & Kokoro-82M",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        Text(
                            text = "Download only the languages you need so MuteAid stays lightweight. Once downloaded, voices run 100% offline on your phone with zero cloud calls.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        OutlinedButton(
                            onClick = { onnxPicker.launch(arrayOf("*/*")) },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Default.UploadFile, null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Import Local .onnx or .tar.bz2 Voice (${settings.spokenLanguage.englishName})")
                        }
                    }
                }
            }

            if (downloadProgress != null) {
                item {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = downloadProgress.statusText,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold
                            )
                            if (downloadProgress.progress >= 0f) {
                                LinearProgressIndicator(
                                    progress = { downloadProgress.progress },
                                    modifier = Modifier.fillMaxWidth()
                                )
                            } else {
                                LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                            }
                        }
                    }
                }
            }

            item {
                Text(
                    text = "Offline Neural Voices (Text-to-Speech)",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            items(ttsPacks, key = { it.id }) { pack ->
                val isInstalled = pack.id in installedIds
                val isSelected = settings.selectedNeuralPackId == pack.id
                PackCard(
                    pack = pack,
                    isInstalled = isInstalled,
                    isSelected = isSelected,
                    isBusy = downloadProgress != null,
                    onDownload = { onDownload(pack) },
                    onSelect = { onSelectTtsPack(pack) },
                    onTest = { onTestTtsPack(pack) },
                    onDelete = { onDeletePack(pack.id) }
                )
            }

            item {
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "Offline Speech-to-Text Packs (Listening Mode ASR)",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            items(asrPacks, key = { it.id }) { pack ->
                val isInstalled = pack.id in installedIds
                val isSelected = settings.selectedAsrPackId == pack.id
                PackCard(
                    pack = pack,
                    isInstalled = isInstalled,
                    isSelected = isSelected,
                    isBusy = downloadProgress != null,
                    onDownload = { onDownload(pack) },
                    onSelect = { onSelectAsrPack(pack.id) },
                    onTest = null,
                    onDelete = { onDeletePack(pack.id) }
                )
            }
        }
    }
}

@Composable
private fun PackCard(
    pack: NeuralPackCatalogItem,
    isInstalled: Boolean,
    isSelected: Boolean,
    isBusy: Boolean,
    onDownload: () -> Unit,
    onSelect: () -> Unit,
    onTest: (() -> Unit)?,
    onDelete: () -> Unit
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(pack.displayName, fontWeight = FontWeight.SemiBold)
                    Text(
                        text = "${pack.kind.label} • ~${pack.sizeMb} MB",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                if (isSelected && isInstalled) {
                    Icon(
                        Icons.Default.CheckCircle,
                        contentDescription = "Active",
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            }

            Text(
                text = pack.description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (!isInstalled) {
                    Button(
                        onClick = onDownload,
                        enabled = !isBusy && pack.downloadUrl.isNotBlank(),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Default.Download, null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Download (~${pack.sizeMb} MB)")
                    }
                } else {
                    Button(
                        onClick = onSelect,
                        enabled = !isSelected,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(if (isSelected) "Active Offline Pack" else "Use This Pack")
                    }
                    if (onTest != null) {
                        OutlinedButton(onClick = onTest) {
                            Icon(Icons.AutoMirrored.Filled.VolumeUp, contentDescription = "Test voice", modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Test")
                        }
                    }
                    IconButton(onClick = onDelete) {
                        Icon(Icons.Default.Delete, contentDescription = "Delete pack")
                    }
                }
            }
        }
    }
}
