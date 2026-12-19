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
import androidx.compose.material.icons.filled.Stop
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.muteaid.aac.model.AppSettings
import app.muteaid.aac.model.PredictedWord
import app.muteaid.aac.model.SpeakContext

@Composable
fun SpeakScreen(
    inputText: String,
    selectedContext: SpeakContext,
    predictions: List<PredictedWord>,
    settings: AppSettings,
    isSpeaking: Boolean,
    isVolumeLow: Boolean,
    ttsError: String?,
    onInputChanged: (String) -> Unit,
    onSpeakClick: () -> Unit,
    onStopClick: () -> Unit,
    onBackspaceWord: () -> Unit,
    onClearClick: () -> Unit,
    onSavePhraseClick: () -> Unit,
    onContextSelected: (SpeakContext) -> Unit,
    onPredictionTapped: (PredictedWord) -> Unit,
    onPunctuationTapped: (String) -> Unit,
    onBoostVolume: () -> Unit,
    modifier: Modifier = Modifier
) {
    val large = settings.largePrint

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        if (ttsError != null) {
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
                            text = "Media volume is low or muted",
                            color = MaterialTheme.colorScheme.onTertiaryContainer,
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                    TextButton(onClick = onBoostVolume) {
                        Text("Turn Up", fontWeight = FontWeight.Bold)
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
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = inputText,
                    onValueChange = onInputChanged,
                    placeholder = {
                        Text(
                            text = "Tap predicted words below or type here...",
                            fontSize = if (large) 20.sp else 16.sp
                        )
                    },
                    textStyle = MaterialTheme.typography.bodyLarge.copy(
                        fontSize = if (large) 24.sp else 19.sp,
                        lineHeight = if (large) 30.sp else 25.sp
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
                            text = if (isSpeaking) "Stop" else "Speak",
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

                // Quick punctuation strip
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Punctuation:",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    listOf(".", "?", "!", ",").forEach { punct ->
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

        // Context Selector (Spoken-style situational vocabulary switch)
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
                            text = "${ctx.emoji} ${ctx.displayName}",
                            fontSize = if (large) 16.sp else 13.sp,
                            fontWeight = if (ctx == selectedContext) FontWeight.SemiBold else FontWeight.Normal
                        )
                    }
                )
            }
        }

        // Scrollable Predictive Word Grid
        LazyVerticalGrid(
            columns = GridCells.Fixed(if (large) 2 else 3),
            verticalArrangement = Arrangement.spacedBy(if (settings.wordDividers) 8.dp else 4.dp),
            horizontalArrangement = Arrangement.spacedBy(if (settings.wordDividers) 8.dp else 4.dp),
            contentPadding = PaddingValues(bottom = 12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
        ) {
            items(predictions, key = { it.word.lowercase() }) { item ->
                PredictionTile(
                    predicted = item,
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

    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        color = containerColor,
        border = border,
        tonalElevation = if (showDivider) 1.dp else 0.dp,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = if (largePrint) 66.dp else 54.dp)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 8.dp, vertical = 10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                if (showIcon && predicted.icon != null) {
                    Text(
                        text = predicted.icon,
                        fontSize = if (largePrint) 20.sp else 16.sp
                    )
                    Spacer(Modifier.width(5.dp))
                }
                Text(
                    text = predicted.word,
                    fontSize = if (largePrint) 21.sp else 16.sp,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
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
