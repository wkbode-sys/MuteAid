package app.muteaid.aac.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import app.muteaid.aac.ui.components.MuteAidBrandIcon
import app.muteaid.aac.ui.i18n.UiStrings

private data class GlossaryItem(
    val term: String,
    val definition: String
)

private data class GlossarySection(
    val title: String,
    val items: List<GlossaryItem>
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GlossaryScreen(
    strings: UiStrings,
    onBack: () -> Unit
) {
    val sections = listOf(
        GlossarySection(
            title = "Core App Concepts",
            items = listOf(
                GlossaryItem(
                    "AAC (Augmentative and Alternative Communication)",
                    "Any tool, app, or method that helps a person communicate when they have temporarily or permanently lost their voice or have difficulty speaking."
                ),
                GlossaryItem(
                    "Offline Neural TTS (Text-to-Speech)",
                    "Technology that turns typed or tapped words into natural, human-sounding speech directly on your phone — without needing Wi-Fi or mobile data. Neural simply means it uses modern software modeled after real human speech patterns, so it sounds warm and natural."
                ),
                GlossaryItem(
                    "Sherpa-ONNX / Piper / Kokoro",
                    "Three popular, free, open-source voice engines that power offline speech inside MuteAid. Think of them as the \"vocal cords\" working quietly behind the scenes to read your words aloud."
                ),
                GlossaryItem(
                    "Smart Word Prediction",
                    "A feature that guesses the next word you are likely to want (just like predictive text when sending a message), saving you from having to type out every single letter."
                ),
                GlossaryItem(
                    "Full-Screen Flip (Show Large)",
                    "A mode that blows up your typed message into giant text and flips it right-side up so you can turn your phone around and show it to someone across a table or counter."
                ),
                GlossaryItem(
                    "Draw/Write Pad",
                    "A built-in digital notepad where you can quickly sketch a picture or write out a word with your finger instead of typing."
                ),
                GlossaryItem(
                    "Blink Flashlight & Chime Attention Alerts",
                    "Built-in signals to politely get someone's attention before you speak — either by flashing the phone's rear camera light (handy in noisy places) or playing a gentle chime."
                ),
                GlossaryItem(
                    "Contextual Tabs",
                    "Organized tabs (Everyday, Faith, Home, Medical, Food & Drink, Shopping, Urgent, Feelings, Work) that keep your most useful words and saved phrases grouped by situation so you can find them quickly."
                )
            )
        ),
        GlossarySection(
            title = "Learning & Prep Features",
            items = listOf(
                GlossaryItem(
                    "Phrase Harvesting",
                    "An optional setup tool that lets you import copies of your own past messages (like an exported WhatsApp chat or email text) so the app can spot the exact phrases you naturally use most often. Because it runs strictly locally, your messages stay private on your device."
                ),
                GlossaryItem(
                    "Listening Mode (Passive On-Device Phrase Prep)",
                    "An opt-in feature you can turn on while you still have your voice (for example, before a surgery or during a normal day). It listens locally on your phone with a visible notification to pick up your everyday catchphrases and idioms, and discards raw audio immediately unless Message Banking is enabled."
                ),
                GlossaryItem(
                    "Message Banking (Real Voice Clips)",
                    "Save short recordings of your actual voice alongside favorite saved phrases like \"I love you\" or \"God bless you!\". Tapping that phrase plays your own recorded voice instead of a synthetic voice."
                )
            )
        ),
        GlossarySection(
            title = "Multilingual & Accessibility Terms",
            items = listOf(
                GlossaryItem(
                    "Bilingual Bridge Mode",
                    "A setting that lets someone who is more comfortable reading one language (like Dutch, Armenian, Amharic, or Persian) tap words in their home language while the phone speaks them aloud in another language (like English)."
                ),
                GlossaryItem(
                    "Dual-Label Word Tiles",
                    "Buttons on the screen that show two languages on the same tile — the spoken word with your native home-language label right underneath — so there is no guesswork."
                ),
                GlossaryItem(
                    "RTL Support (Right-to-Left)",
                    "Proper screen layout and text alignment for languages read from right to left, such as Persian (Farsi), so sentences never appear backward or scrambled."
                ),
                GlossaryItem(
                    "Bundled Noto Fonts",
                    "Special built-in letter styles (Noto stands for \"No Tofu\", referring to blank boxes phones show when a character is missing). MuteAid bundles Noto Sans fonts for Armenian, Ethiopic (Amharic), and Arabic/Persian so scripts render clearly on any phone."
                ),
                GlossaryItem(
                    "Offline Voice Packs",
                    "Downloadable language files you add only when you need them (for instance, downloading a Flemish Dutch voice or a Persian voice). This keeps the main app lightweight while still speaking naturally without an internet connection."
                )
            )
        )
    )

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(strings.titleGlossary) },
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
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        MuteAidBrandIcon(size = 44.dp)
                        Spacer(Modifier.width(12.dp))
                        Column {
                            Text(
                                text = "MuteAid v2.0",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                            Text(
                                text = "Your voice through your device. Be heard.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                    }
                }
            }

            sections.forEach { section ->
                item {
                    Text(
                        text = section.title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(top = 6.dp)
                    )
                }
                items(section.items, key = { it.term }) { entry ->
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = entry.term,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = entry.definition,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }
}
