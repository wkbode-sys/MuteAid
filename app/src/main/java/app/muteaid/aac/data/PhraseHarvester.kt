package app.muteaid.aac.data

import app.muteaid.aac.model.HarvestSource
import app.muteaid.aac.model.HarvestedPhrase

data class ParsedExportSummary(
    val detectedSenders: List<String>,
    val totalLinesParsed: Int,
    val rawMessages: List<Pair<String?, String>>
)

/**
 * 100% on-device Personal Phrase Harvester for WhatsApp .txt exports, .csv, .eml, .mbox,
 * and plain text files, as well as Listening Mode utterance grouping.
 * Strictly zero network access, zero NotificationListenerService, zero AccessibilityService.
 */
object PhraseHarvester {

    // Matches standard WhatsApp Android & iOS export lines:
    // "12/19/26, 21:30 - William: On my way!"
    // "[19/12/2026, 21:30:12] William: On my way!"
    private val WHATSAPP_LINE = Regex(
        "^\\[?\\d{1,4}[/.-]\\d{1,2}[/.-]\\d{1,4},?\\s+\\d{1,2}:\\d{2}(?::\\d{2})?(?:\\s?[APap][Mm])?\\]?\\s*(?:-\\s*)?([^:]{1,45}):\\s+(.+)$"
    )
    private val URL_REGEX = Regex("https?://\\S+|www\\.\\S+", RegexOption.IGNORE_CASE)
    private val EMAIL_REGEX = Regex("[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}")
    private val PHONE_REGEX = Regex("(?:\\+?\\d[\\d\\s().-]{6,}\\d)")
    private val MEDIA_OMITTED = Regex(
        "(<Media omitted>|image omitted|video omitted|audio omitted|sticker omitted|document omitted|This message was deleted|You deleted this message|Media weggelaten)",
        RegexOption.IGNORE_CASE
    )

    fun inspectFileContent(fileName: String, content: String): ParsedExportSummary {
        val lower = fileName.lowercase()
        val messages = when {
            lower.endsWith(".eml") || lower.endsWith(".mbox") -> parseEmailContent(content)
            lower.endsWith(".csv") -> parseCsvContent(content)
            else -> parseChatOrPlainText(content)
        }
        val senderCounts = mutableMapOf<String, Int>()
        messages.forEach { (sender, _) ->
            if (!sender.isNullOrBlank()) {
                senderCounts[sender] = (senderCounts[sender] ?: 0) + 1
            }
        }
        val topSenders = senderCounts.entries
            .sortedByDescending { it.value }
            .take(12)
            .map { it.key }

        return ParsedExportSummary(
            detectedSenders = topSenders,
            totalLinesParsed = messages.size,
            rawMessages = messages
        )
    }

    /**
     * Extracts recurring 2-7 word personal phrases (or CJK segments) ranked by frequency.
     */
    fun extractRecurringPhrases(
        messages: List<Pair<String?, String>>,
        senderFilter: String?,
        stripPrivateInfo: Boolean = true,
        minCount: Int = 2,
        maxResults: Int = 40
    ): List<HarvestedPhrase> {
        val filtered = messages.filter { (sender, _) ->
            senderFilter.isNullOrBlank() || sender.equals(senderFilter, ignoreCase = true)
        }.map { it.second }

        val phraseCounts = mutableMapOf<String, Int>()
        val canonicalDisplay = mutableMapOf<String, String>()

        for (raw in filtered) {
            val cleaned = sanitizeMessage(raw, stripPrivateInfo)
            if (cleaned.length < 3) continue

            // Split into natural sentence/clause segments
            val segments = cleaned.split(Regex("[.!?\n;؟。？！։።]+"))
                .map { it.trim() }
                .filter { it.length >= 3 }

            for (seg in segments) {
                if (isMostlyCjk(seg)) {
                    // Character-based phrase window for Chinese & Japanese
                    val compact = seg.replace(Regex("\\s+"), "")
                    if (compact.length in 2..14) {
                        recordCandidate(compact, phraseCounts, canonicalDisplay, weight = 2)
                    }
                    if (compact.length > 4) {
                        for (len in 3..minOf(8, compact.length)) {
                            for (start in 0..(compact.length - len)) {
                                recordCandidate(compact.substring(start, start + len), phraseCounts, canonicalDisplay, weight = 1)
                            }
                        }
                    }
                } else {
                    val words = seg.replace('፡', ' ')
                        .split(Regex("\\s+"))
                        .map { it.trim(',', '"', '(', ')', '[', ']', ':') }
                        .filter { it.isNotBlank() }

                    if (words.size in 2..7) {
                        recordCandidate(words.joinToString(" "), phraseCounts, canonicalDisplay, weight = 2)
                    } else if (words.size > 7) {
                        // Sliding 2..5-word n-grams for longer messages
                        for (n in 2..5) {
                            for (i in 0..(words.size - n)) {
                                val sub = words.subList(i, i + n).joinToString(" ")
                                recordCandidate(sub, phraseCounts, canonicalDisplay, weight = 1)
                            }
                        }
                    }
                }
            }
        }

        // Rank and deduplicate substrings that are dominated by a longer high-frequency phrase
        val effectiveMin = if (phraseCounts.values.any { it >= minCount }) minCount else 1
        val sorted = phraseCounts.entries
            .filter { it.value >= effectiveMin }
            .sortedWith(compareByDescending<Map.Entry<String, Int>> { it.value }.thenByDescending { it.key.length })

        val kept = mutableListOf<HarvestedPhrase>()
        val keptKeys = mutableListOf<String>()

        for ((normKey, count) in sorted) {
            if (kept.size >= maxResults) break
            val display = canonicalDisplay[normKey] ?: continue
            // Avoid keeping a shorter sub-phrase already covered by a stronger kept phrase
            val redundant = keptKeys.any { existing ->
                existing.contains(normKey) && (phraseCounts[existing] ?: 0) >= (count * 0.7)
            }
            if (!redundant) {
                keptKeys.add(normKey)
                kept.add(
                    HarvestedPhrase(
                        text = formatPhrase(display),
                        count = count,
                        source = HarvestSource.CHAT_IMPORT,
                        suggestedCategory = inferCategory(display),
                        selected = true
                    )
                )
            }
        }

        return kept
    }

    /**
     * Merges a newly captured Listening Mode utterance into an existing review queue,
     * grouping near-identical repeated phrases together and incrementing their frequency count.
     */
    fun mergeListeningUtterance(
        existing: List<HarvestedPhrase>,
        rawText: String,
        audioClipPath: String?
    ): List<HarvestedPhrase> {
        val cleaned = sanitizeMessage(rawText, stripPrivateInfo = false)
        if (cleaned.length < 2) return existing
        val norm = normalizeForDedup(cleaned)
        if (norm.isEmpty()) return existing

        val matchIdx = existing.indexOfFirst { item ->
            val itemNorm = normalizeForDedup(item.text)
            itemNorm == norm || jaccardSimilarity(itemNorm, norm) >= 0.82
        }

        return if (matchIdx >= 0) {
            val current = existing[matchIdx]
            val updatedItem = current.copy(
                count = current.count + 1,
                audioClipPath = audioClipPath ?: current.audioClipPath
            )
            existing.toMutableList().apply {
                set(matchIdx, updatedItem)
                sortByDescending { it.count }
            }
        } else {
            val newItem = HarvestedPhrase(
                text = formatPhrase(cleaned),
                count = 1,
                source = HarvestSource.LISTENING_MODE,
                suggestedCategory = inferCategory(cleaned),
                audioClipPath = audioClipPath,
                selected = true
            )
            (listOf(newItem) + existing).sortedByDescending { it.count }.take(80)
        }
    }

    fun inferCategory(text: String): String {
        val lower = text.lowercase()
        return when {
            listOf("god", "pray", "amen", "bible", "church", "lord", "bless", "jesus", "bid", "bijbel", "kerk", "خدا", "دعا", "աստված", "እግዚአብሔር")
                .any { lower.contains(it) } -> "Faith"
            listOf("doctor", "pain", "throat", "medicine", "pharmacy", "hospital", "appointment", "dokter", "pijn", "keel", "medicijn", "دکتر", "دارو")
                .any { lower.contains(it) } -> "Medical"
            listOf("water", "tea", "coffee", "honey", "food", "check", "dinner", "lunch", "thee", "koffie", "eten", "rekening", "آب", "چای")
                .any { lower.contains(it) } -> "Food & Drink"
            listOf("home", "house", "family", "sleep", "door", "light", "thuis", "familie", "خانه")
                .any { lower.contains(it) } -> "Home"
            else -> "Everyday"
        }
    }

    private fun parseChatOrPlainText(content: String): List<Pair<String?, String>> {
        val result = mutableListOf<Pair<String?, String>>()
        var lastSender: String? = null
        content.lineSequence().forEach { line ->
            val trimmed = line.trim()
            if (trimmed.isEmpty()) return@forEach
            val match = WHATSAPP_LINE.find(trimmed)
            if (match != null) {
                val sender = match.groupValues[1].trim()
                val body = match.groupValues[2].trim()
                lastSender = sender
                result.add(sender to body)
            } else {
                result.add(lastSender to trimmed)
            }
        }
        return result
    }

    private fun parseCsvContent(content: String): List<Pair<String?, String>> {
        val result = mutableListOf<Pair<String?, String>>()
        content.lineSequence().drop(1).forEach { line ->
            val cols = line.split(",")
            if (cols.size >= 2) {
                val sender = cols.first().trim('"', ' ')
                val body = cols.drop(1).joinToString(",").trim('"', ' ')
                if (body.isNotBlank()) result.add(sender to body)
            } else if (line.isNotBlank()) {
                result.add(null to line.trim('"', ' '))
            }
        }
        return result
    }

    private fun parseEmailContent(content: String): List<Pair<String?, String>> {
        val result = mutableListOf<Pair<String?, String>>()
        var currentSender: String? = null
        var inBody = false
        content.lineSequence().forEach { line ->
            val trimmed = line.trim()
            if (trimmed.startsWith("From:", ignoreCase = true)) {
                currentSender = trimmed.substringAfter(":").trim().take(48)
                inBody = false
            } else if (trimmed.isEmpty() && !inBody) {
                inBody = true
            } else if (inBody) {
                // Skip quoted replies and email headers
                if (!trimmed.startsWith(">") && !trimmed.startsWith("On ") &&
                    !trimmed.startsWith("Content-") && !trimmed.startsWith("--") &&
                    trimmed.length in 4..200
                ) {
                    result.add(currentSender to trimmed)
                }
            }
        }
        return result
    }

    private fun sanitizeMessage(raw: String, stripPrivateInfo: Boolean): String {
        var s = raw
            .replace(MEDIA_OMITTED, "")
            .replace(URL_REGEX, "")
            .replace(EMAIL_REGEX, "")
        if (stripPrivateInfo) {
            s = s.replace(PHONE_REGEX, "")
            // Remove @mentions and standalone long digit sequences
            s = s.replace(Regex("@\\S+"), "")
            s = s.replace(Regex("\\b\\d{4,}\\b"), "")
        }
        return s.replace(Regex("\\s+"), " ").trim()
    }

    private fun recordCandidate(
        rawPhrase: String,
        counts: MutableMap<String, Int>,
        displayMap: MutableMap<String, String>,
        weight: Int
    ) {
        val norm = normalizeForDedup(rawPhrase)
        if (norm.length < 3) return
        counts[norm] = (counts[norm] ?: 0) + weight
        displayMap.putIfAbsent(norm, rawPhrase.trim())
    }

    private fun normalizeForDedup(text: String): String =
        PredictionEngine.tokenizeUnicode(text).joinToString(" ")

    private fun formatPhrase(raw: String): String {
        val trimmed = raw.trim()
        return trimmed.replaceFirstChar { if (it.isLowerCase()) it.titlecase() else it.toString() }
    }

    private fun isMostlyCjk(text: String): Boolean {
        val cjk = text.count { it.code in 0x4E00..0x9FFF || it.code in 0x3040..0x30FF }
        return cjk > text.length / 3
    }

    private fun jaccardSimilarity(a: String, b: String): Double {
        val setA = a.split(" ").filter { it.isNotBlank() }.toSet()
        val setB = b.split(" ").filter { it.isNotBlank() }.toSet()
        if (setA.isEmpty() || setB.isEmpty()) return 0.0
        val inter = setA.intersect(setB).size.toDouble()
        val union = setA.union(setB).size.toDouble()
        return inter / union
    }
}
