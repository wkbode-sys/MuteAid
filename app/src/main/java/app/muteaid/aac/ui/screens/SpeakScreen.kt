package app.muteaid.aac.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Backspace
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.BookmarkAdd
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.muteaid.aac.data.MultilingualData
import app.muteaid.aac.data.TransliterationCandidate
import app.muteaid.aac.model.AppLanguage
import app.muteaid.aac.model.AppSettings
import app.muteaid.aac.model.PredictedWord
import app.muteaid.aac.model.SpeakContext
import app.muteaid.aac.model.VoiceStyleTag
import app.muteaid.aac.ui.i18n.UiStrings
import app.muteaid.aac.ui.theme.fontFamilyForLanguage
import app.muteaid.aac.ui.theme.fontFamilyForText

@Composable
fun SpeakScreen(
    inputText: String,
    selectedContext: SpeakContext,
    predictions: List<PredictedWord>,
    transliterations: List<TransliterationCandidate>,
    settings: AppSettings,
    strings: UiStrings,
    isSpeaking: Boolean,
    isVolumeLow: Boolean,
    ttsError: String?,
    loadedNeuralPackName: String?,
    isListeningMode: Boolean,
    onInputChanged: (String) -> Unit,
    onSpeakClick: () -> Unit,
    onStopClick: () -> Unit,
    onBackspaceWord: () -> Unit,
    onClearClick: () -> Unit,
    onSavePhraseClick: () -> Unit,
    onContextSelected: (SpeakContext) -> Unit,
    onPredictionTapped: (PredictedWord) -> Unit,
    onTransliterationTapped: (TransliterationCandidate) -> Unit,
    onPunctuationTapped: (String) -> Unit,
    onVoiceStyleSelected: (VoiceStyleTag) -> Unit,
    onOpenLanguageSheet: () -> Unit,
    onSwapBridgeLanguages: () -> Unit,
    onStopListeningMode: () -> Unit,
    onBoostVolume: () -> Unit,
    modifier: Modifier = Modifier
) {
    val large = settings.largePrint
    val spokenLang = settings.spokenLanguage
    val homeLang = settings.homeLanguage
    val spokenFont = fontFamilyForLanguage(spokenLang)
    val homeFont = fontFamilyForLanguage(homeLang)
    val isRtl = spokenLang.isRtl
    val placeholder = MultilingualData.getPack(spokenLang).composerPlaceholder

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 12.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        if (isListeningMode) {
            Surface(
                color = MaterialTheme.colorScheme.secondaryContainer,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Icon(
                            Icons.Default.GraphicEq,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = strings.listeningBanner,
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                    }
                    TextButton(onClick = onStopListeningMode) {
                        Text(strings.btnStop, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        if (ttsError != null && loadedNeuralPackName == null) {
            Surface(
                color = MaterialTheme.colorScheme.errorContainer,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = ttsError,
                    color = MaterialTheme.colorScheme.onErrorContainer,
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.padding(10.dp)
                )
            }
        }

        if (isVolumeLow) {
            Surface(
                color = MaterialTheme.colorScheme.tertiaryContainer,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.VolumeOff,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onTertiaryContainer,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = strings.volumeLow,
                            color = MaterialTheme.colorScheme.onTertiaryContainer,
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                    TextButton(onClick = onBoostVolume) {
                        Text(strings.btnTurnUp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        // Composer Card
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
            shape = RoundedCornerShape(18.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Active Language / Bilingual Bridge / Neural Voice / Style Status Row
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        onClick = onOpenLanguageSheet,
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.primaryContainer
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        ) {
                            Icon(
                                Icons.Default.Translate,
                                contentDescription = "Switch language or profile",
                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(Modifier.width(5.dp))
                            Text(
                                text = if (settings.bilingualBridgeMode && homeLang != spokenLang) {
                                    "${homeLang.shortBadge} → ${spokenLang.shortBadge}"
                                } else {
                                    "${spokenLang.flag} ${spokenLang.nativeName}"
                                },
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                    }

                    if (settings.bilingualBridgeMode && homeLang != spokenLang) {
                        Surface(
                            onClick = onSwapBridgeLanguages,
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.secondaryContainer
                        ) {
                            Text(
                                text = "⇄",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)
                            )
                        }
                    }

                    if (loadedNeuralPackName != null) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.secondaryContainer
                        ) {
                            Text(
                                text = "Neural Offline",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
                            )
                        }
                    }

                    // Voice style tag selector (Normal / Whisper / Happy)
                    VoiceStyleTag.entries.forEach { tag ->
                        val active = settings.voiceStyleTag == tag
                        Surface(
                            onClick = { onVoiceStyleSelected(tag) },
                            shape = RoundedCornerShape(10.dp),
                            color = if (active) MaterialTheme.colorScheme.tertiaryContainer
                            else MaterialTheme.colorScheme.surfaceVariant
                        ) {
                            Text(
                                text = strings.styleLabel(tag),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = if (active) FontWeight.Bold else FontWeight.Normal,
                                color = if (active) MaterialTheme.colorScheme.onTertiaryContainer
                                else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
                            )
                        }
                    }
                }

                CompositionLocalProvider(
                    LocalLayoutDirection provides if (isRtl) LayoutDirection.Rtl else LayoutDirection.Ltr
                ) {
                    OutlinedTextField(
                        value = inputText,
                        onValueChange = onInputChanged,
                        placeholder = {
                            Text(
                                text = placeholder,
                                fontFamily = spokenFont,
                                fontSize = if (large) 19.sp else 15.sp
                            )
                        },
                        textStyle = MaterialTheme.typography.bodyLarge.copy(
                            fontFamily = fontFamilyForText(inputText, spokenLang),
                            fontSize = if (large) 24.sp else 19.sp,
                            lineHeight = if (large) 30.sp else 25.sp,
                            textDirection = if (isRtl) TextDirection.Rtl else TextDirection.ContentOrLtr
                        ),
                        maxLines = 4,
                        minLines = 2,
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                        keyboardActions = KeyboardActions(onSend = { onSpeakClick() }),
                        shape = RoundedCornerShape(14.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = MaterialTheme.colorScheme.primary,
                            unfocusedBorderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                // Live Phonetic Transliteration Bar (for Chinese, Japanese, Russian, Armenian, Amharic, Persian)
                if (transliterations.isNotEmpty()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Script:",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.SemiBold
                        )
                        transliterations.forEach { cand ->
                            Surface(
                                onClick = { onTransliterationTapped(cand) },
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.primaryContainer
                            ) {
                                Text(
                                    text = "${cand.nativeText} (${cand.latinHint})",
                                    fontFamily = spokenFont,
                                    fontSize = if (large) 18.sp else 14.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                )
                            }
                        }
                    }
                }

                // Primary Speak / Stop + Editing Controls
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = { if (isSpeaking) onStopClick() else onSpeakClick() },
                        enabled = isSpeaking || inputText.isNotBlank(),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (isSpeaking) {
                                MaterialTheme.colorScheme.error
                            } else {
                                MaterialTheme.colorScheme.primary
                            }
                        ),
                        shape = RoundedCornerShape(14.dp),
                        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(if (large) 56.dp else 48.dp)
                    ) {
                        Icon(
                            imageVector = if (isSpeaking) {
                                Icons.Default.Stop
                            } else {
                                Icons.AutoMirrored.Filled.VolumeUp
                            },
                            contentDescription = null,
                            modifier = Modifier.size(if (large) 26.dp else 22.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = if (isSpeaking) strings.btnStop else strings.btnSpeak,
                            fontSize = if (large) 20.sp else 17.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }

                    FilledTonalIconButton(
                        onClick = onBackspaceWord,
                        enabled = inputText.isNotEmpty(),
                        modifier = Modifier.size(if (large) 54.dp else 48.dp)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Backspace,
                            contentDescription = "Undo last word"
                        )
                    }

                    FilledTonalIconButton(
                        onClick = onSavePhraseClick,
                        enabled = inputText.isNotBlank(),
                        modifier = Modifier.size(if (large) 54.dp else 48.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.BookmarkAdd,
                            contentDescription = "Save as quick phrase"
                        )
                    }

                    FilledTonalIconButton(
                        onClick = onClearClick,
                        enabled = inputText.isNotEmpty(),
                        modifier = Modifier.size(if (large) 54.dp else 48.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Clear text"
                        )
                    }
                }

                // Quick punctuation strip (locale-aware for Persian/CJK!)
                val punctList = when (spokenLang) {
                    AppLanguage.PERSIAN -> listOf(".", "؟", "!", "،")
                    AppLanguage.CHINESE, AppLanguage.JAPANESE -> listOf("。", "？", "！", "、")
                    else -> listOf(".", "?", "!", ",")
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = strings.labelPunctuation,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    punctList.forEach { punct ->
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { onPunctuationTapped(punct) }
                        ) {
                            Text(
                                text = punct,
                                fontWeight = FontWeight.Bold,
                                fontSize = if (large) 20.sp else 16.sp,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
            }
        }

        // Context Selector (Everyday / Faith / Home / Medical / etc.)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            SpeakContext.entries.forEach { ctx ->
                FilterChip(
                    selected = ctx == selectedContext,
                    onClick = { onContextSelected(ctx) },
                    label = {
                        Text(
                            text = "${ctx.emoji} ${strings.contextLabel(ctx)}",
                            fontSize = if (large) 16.sp else 13.sp,
                            fontWeight = if (ctx == selectedContext) FontWeight.SemiBold else FontWeight.Normal
                        )
                    }
                )
            }
        }

        // Scrollable Predictive Word Grid (with Dual-Label Bilingual Bridge tiles!)
        LazyVerticalGrid(
            columns = GridCells.Fixed(if (large) 2 else 3),
            verticalArrangement = Arrangement.spacedBy(if (settings.wordDividers) 8.dp else 4.dp),
            horizontalArrangement = Arrangement.spacedBy(if (settings.wordDividers) 8.dp else 4.dp),
            contentPadding = PaddingValues(bottom = 12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
        ) {
            items(predictions, key = { "${it.word.lowercase()}_${it.secondaryLabel.orEmpty()}" }) { item ->
                PredictionTile(
                    predicted = item,
                    spokenLanguage = spokenLang,
                    homeLanguage = homeLang,
                    largePrint = large,
                    showIcon = settings.showPredictionIcons,
                    showDivider = settings.wordDividers,
                    onClick = { onPredictionTapped(item) }
                )
            }
        }
    }
}

@Composable
private fun PredictionTile(
    predicted: PredictedWord,
    spokenLanguage: AppLanguage,
    homeLanguage: AppLanguage,
    largePrint: Boolean,
    showIcon: Boolean,
    showDivider: Boolean,
    onClick: () -> Unit
) {
    val border = if (showDivider) {
        BorderStroke(
            width = if (predicted.isPersonal) 1.5.dp else 1.dp,
            color = if (predicted.isPersonal) {
                MaterialTheme.colorScheme.primary.copy(alpha = 0.55f)
            } else {
                MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)
            }
        )
    } else null

    val containerColor = if (predicted.isPersonal) {
        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
    } else {
        MaterialTheme.colorScheme.surface
    }

    val hasDualLabel = !predicted.secondaryLabel.isNullOrBlank()

    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        color = containerColor,
        border = border,
        tonalElevation = if (showDivider) 1.dp else 0.dp,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = if (largePrint) 72.dp else if (hasDualLabel) 62.dp else 54.dp)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 8.dp, vertical = 8.dp)
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    if (showIcon && predicted.icon != null) {
                        Text(
                            text = predicted.icon,
                            fontSize = if (largePrint) 19.sp else 15.sp
                        )
                        Spacer(Modifier.width(4.dp))
                    }
                    Text(
                        text = predicted.word,
                        fontFamily = fontFamilyForText(predicted.word, spokenLanguage),
                        fontSize = if (largePrint) 20.sp else 16.sp,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurface,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                if (hasDualLabel) {
                    Text(
                        text = predicted.secondaryLabel!!,
                        fontFamily = fontFamilyForLanguage(homeLanguage),
                        fontSize = if (largePrint) 14.sp else 11.sp,
                        color = MaterialTheme.colorScheme.primary,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            if (predicted.isPersonal) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .size(6.dp)
                        .clip(RoundedCornerShape(3.dp))
                        .background(MaterialTheme.colorScheme.primary)
                )
            }
        }
    }
}
