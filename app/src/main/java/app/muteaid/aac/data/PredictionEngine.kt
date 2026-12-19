package app.muteaid.aac.data

import app.muteaid.aac.model.PredictedWord
import app.muteaid.aac.model.SpeakContext
import org.json.JSONArray
import org.json.JSONObject

/**
 * Adaptive on-device predictive text engine modeled after Spoken AAC.
 * Combines curated conversational transitions, context-aware vocabulary,
 * minimalistic visual cue icons, custom user words, and real-time n-gram learning.
 */
class PredictionEngine {

    private val userWordFreq = mutableMapOf<String, Int>()
    private val userBigrams = mutableMapOf<String, MutableMap<String, Int>>()
    private val userTrigrams = mutableMapOf<String, MutableMap<String, Int>>()
    private val customWords = linkedSetOf<String>()

    fun getCustomWords(): List<String> = customWords.toList().sortedBy { it.lowercase() }

    fun addCustomWord(raw: String): Boolean {
        val cleaned = raw.trim()
        if (cleaned.isEmpty()) return false
        val added = customWords.add(cleaned)
        if (added) {
            val key = cleaned.lowercase()
            userWordFreq[key] = (userWordFreq[key] ?: 0) + 5
        }
        return added
    }

    fun removeCustomWord(word: String) {
        customWords.remove(word)
    }

    /**
     * Learns unigrams, bigrams, and trigrams from any sentence the user speaks.
     */
    fun learnSentence(sentence: String) {
        val tokens = tokenize(sentence)
        if (tokens.isEmpty()) return

        for (i in tokens.indices) {
            val w = tokens[i]
            userWordFreq[w] = (userWordFreq[w] ?: 0) + 1

            if (i > 0) {
                val prev = tokens[i - 1]
                val map = userBigrams.getOrPut(prev) { mutableMapOf() }
                map[w] = (map[w] ?: 0) + 1
            }
            if (i > 1) {
                val prevTwo = "${tokens[i - 2]} ${tokens[i - 1]}"
                val map = userTrigrams.getOrPut(prevTwo) { mutableMapOf() }
                map[w] = (map[w] ?: 0) + 1
            }
        }
    }

    fun clearLearnedData() {
        userWordFreq.clear()
        userBigrams.clear()
        userTrigrams.clear()
    }

    /**
     * Returns up to [limit] ranked next-word or prefix-completion suggestions.
     */
    fun predict(
        input: String,
        context: SpeakContext,
        limit: Int = 24
    ): List<PredictedWord> {
        val trimmedStart = input.trimStart()
        val endsWithSpace = input.isEmpty() || input.last().isWhitespace()
        val endsWithSentencePunctuation = trimmedStart.isNotEmpty() &&
            trimmedStart.trimEnd().lastOrNull() in setOf('.', '?', '!') &&
            endsWithSpace

        val shouldCapitalize = trimmedStart.isEmpty() || endsWithSentencePunctuation

        return if (endsWithSpace) {
            predictNextWord(trimmedStart, context, shouldCapitalize, limit)
        } else {
            predictCompletion(trimmedStart, context, limit)
        }
    }

    private fun predictNextWord(
        text: String,
        context: SpeakContext,
        capitalize: Boolean,
        limit: Int
    ): List<PredictedWord> {
        val scores = linkedMapOf<String, Double>()
        val personalHits = mutableSetOf<String>()

        fun addScore(word: String, score: Double, personal: Boolean = false) {
            val key = word.lowercase()
            scores[key] = (scores[key] ?: 0.0) + score
            if (personal) personalHits.add(key)
        }

        val tokens = if (capitalize) emptyList() else tokenize(text)

        if (tokens.isEmpty()) {
            // Sentence starters: prioritize context starters + everyday starters + learned starters
            CONTEXT_STARTERS[context].orEmpty().forEachIndexed { idx, w ->
                addScore(w, 80.0 - idx * 2.5)
            }
            EVERYDAY_STARTERS.forEachIndexed { idx, w ->
                addScore(w, 60.0 - idx * 1.5)
            }
            customWords.forEach { cw ->
                addScore(cw, 45.0, personal = true)
            }
            userWordFreq.entries
                .sortedByDescending { it.value }
                .take(15)
                .forEach { (w, freq) ->
                    addScore(w, 25.0 + minOf(freq * 4.0, 40.0), personal = true)
                }
        } else {
            val last = tokens.last()
            val prevTwo = if (tokens.size >= 2) "${tokens[tokens.size - 2]} $last" else null

            // 1. Personal trigrams (strongest signal!)
            if (prevTwo != null) {
                userTrigrams[prevTwo]?.forEach { (w, count) ->
                    addScore(w, 160.0 + minOf(count * 15.0, 90.0), personal = true)
                }
                // 2. Built-in trigrams
                BUILTIN_TRIGRAMS[prevTwo]?.forEachIndexed { idx, w ->
                    addScore(w, 130.0 - idx * 4.0)
                }
            }

            // 3. Personal bigrams
            userBigrams[last]?.forEach { (w, count) ->
                addScore(w, 110.0 + minOf(count * 12.0, 80.0), personal = true)
            }

            // 4. Built-in bigrams
            BUILTIN_BIGRAMS[last]?.forEachIndexed { idx, w ->
                addScore(w, 95.0 - idx * 3.0)
            }

            // 5. Context vocabulary
            CONTEXT_VOCAB[context].orEmpty().forEachIndexed { idx, w ->
                if (w.lowercase() != last) {
                    addScore(w, 38.0 - idx * 0.8)
                }
            }

            // 6. Custom words
            customWords.forEach { cw ->
                if (cw.lowercase() != last) {
                    addScore(cw, 30.0, personal = true)
                }
            }

            // 7. Everyday connectors and frequent words
            COMMON_FOLLOWUPS.forEachIndexed { idx, w ->
                if (w.lowercase() != last) {
                    addScore(w, 22.0 - idx * 0.5)
                }
            }
        }

        // Avoid immediate repetition of the exact same word
        val lastToken = tokens.lastOrNull()
        if (lastToken != null) {
            scores.remove(lastToken)
        }

        return scores.entries
            .sortedByDescending { it.value }
            .take(limit)
            .map { (rawKey, _) ->
                val display = formatDisplayWord(rawKey, capitalize)
                PredictedWord(
                    word = display,
                    icon = WORD_ICONS[rawKey],
                    isPersonal = personalHits.contains(rawKey)
                )
            }
    }

    private fun predictCompletion(
        text: String,
        context: SpeakContext,
        limit: Int
    ): List<PredictedWord> {
        val lastSpaceIdx = text.lastIndexOfAny(charArrayOf(' ', '\n', '\t'))
        val prefixRaw = if (lastSpaceIdx == -1) text else text.substring(lastSpaceIdx + 1)
        val prefix = prefixRaw.lowercase().trimStart { !it.isLetterOrDigit() && it != '\'' }
        val precedingText = if (lastSpaceIdx == -1) "" else text.substring(0, lastSpaceIdx).trimEnd()
        val capitalize = lastSpaceIdx == -1 ||
            precedingText.lastOrNull() in setOf('.', '?', '!') ||
            (prefixRaw.firstOrNull()?.isUpperCase() == true)

        if (prefix.isEmpty()) {
            return predictNextWord(precedingText, context, capitalize, limit)
        }

        val scores = linkedMapOf<String, Double>()
        val personalHits = mutableSetOf<String>()

        fun consider(candidate: String, score: Double, personal: Boolean = false) {
            val key = candidate.lowercase()
            if (key.startsWith(prefix)) {
                val exactBonus = if (key == prefix) 5.0 else 0.0
                scores[key] = (scores[key] ?: 0.0) + score + exactBonus
                if (personal) personalHits.add(key)
            }
        }

        // Context-aware next-word candidates that also match the typed prefix
        val nextCandidates = predictNextWord(precedingText, context, capitalize, 60)
        nextCandidates.forEachIndexed { idx, pw ->
            consider(pw.word, 120.0 - idx * 1.5, pw.isPersonal)
        }

        // Custom words
        customWords.forEach { cw ->
            consider(cw, 95.0, personal = true)
        }

        // Learned user words
        userWordFreq.forEach { (w, freq) ->
            consider(w, 70.0 + minOf(freq * 6.0, 50.0), personal = true)
        }

        // Context vocab
        CONTEXT_VOCAB[context].orEmpty().forEachIndexed { idx, w ->
            consider(w, 60.0 - idx * 0.4)
        }

        // Master dictionary
        MASTER_LEXICON.forEachIndexed { idx, w ->
            consider(w, 45.0 - idx * 0.04)
        }

        return scores.entries
            .sortedByDescending { it.value }
            .take(limit)
            .map { (rawKey, _) ->
                PredictedWord(
                    word = formatDisplayWord(rawKey, capitalize),
                    icon = WORD_ICONS[rawKey],
                    isPersonal = personalHits.contains(rawKey)
                )
            }
    }

    private fun formatDisplayWord(lowerKey: String, capitalizeSentenceStart: Boolean): String {
        // Preserve custom word casing if user added a proper noun (e.g. "Sarah", "Dr. Patel")
        val customMatch = customWords.firstOrNull { it.equals(lowerKey, ignoreCase = true) }
        if (customMatch != null) return customMatch

        // Always capitalize pronoun "I", its contractions, and sacred proper nouns
        if (lowerKey == "i" || lowerKey.startsWith("i'")) {
            return lowerKey.replaceFirstChar { it.uppercaseChar() }
        }
        if (lowerKey in PROPER_NOUNS) {
            return lowerKey.replaceFirstChar { it.uppercaseChar() }
        }
        return if (capitalizeSentenceStart) {
            lowerKey.replaceFirstChar { it.uppercaseChar() }
        } else {
            lowerKey
        }
    }

    private fun tokenize(text: String): List<String> {
        return text.lowercase()
            .replace(Regex("[^a-z0-9'\\s]"), " ")
            .split(Regex("\\s+"))
            .filter { it.isNotBlank() }
    }

    fun toJsonString(): String {
        val root = JSONObject()
        val freqObj = JSONObject()
        userWordFreq.forEach { (k, v) -> freqObj.put(k, v) }
        root.put("freq", freqObj)

        val biObj = JSONObject()
        userBigrams.forEach { (prev, nextMap) ->
            val inner = JSONObject()
            nextMap.forEach { (w, c) -> inner.put(w, c) }
            biObj.put(prev, inner)
        }
        root.put("bigrams", biObj)

        val triObj = JSONObject()
        userTrigrams.forEach { (prev, nextMap) ->
            val inner = JSONObject()
            nextMap.forEach { (w, c) -> inner.put(w, c) }
            triObj.put(prev, inner)
        }
        root.put("trigrams", triObj)

        val customArr = JSONArray()
        customWords.forEach { customArr.put(it) }
        root.put("customWords", customArr)

        return root.toString()
    }

    fun loadFromJsonString(jsonStr: String) {
        if (jsonStr.isBlank()) return
        try {
            val root = JSONObject(jsonStr)
            root.optJSONObject("freq")?.let { obj ->
                obj.keys().forEach { k -> userWordFreq[k] = obj.optInt(k, 1) }
            }
            root.optJSONObject("bigrams")?.let { obj ->
                obj.keys().forEach { prev ->
                    val inner = obj.optJSONObject(prev) ?: return@forEach
                    val map = userBigrams.getOrPut(prev) { mutableMapOf() }
                    inner.keys().forEach { w -> map[w] = inner.optInt(w, 1) }
                }
            }
            root.optJSONObject("trigrams")?.let { obj ->
                obj.keys().forEach { prev ->
                    val inner = obj.optJSONObject(prev) ?: return@forEach
                    val map = userTrigrams.getOrPut(prev) { mutableMapOf() }
                    inner.keys().forEach { w -> map[w] = inner.optInt(w, 1) }
                }
            }
            root.optJSONArray("customWords")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val w = arr.optString(i).trim()
                    if (w.isNotEmpty()) customWords.add(w)
                }
            }
        } catch (_: Exception) {
            // Ignore corrupted data gracefully
        }
    }

    companion object {
        private val EVERYDAY_STARTERS = listOf(
            "I", "Can", "Please", "Thank", "Yes", "No", "Could", "Sorry",
            "Excuse", "Wait", "Hello", "Hi", "My", "Do", "Where", "What",
            "When", "How", "It", "That", "This", "We", "You", "Hold"
        )

        private val CONTEXT_STARTERS: Map<SpeakContext, List<String>> = mapOf(
            SpeakContext.EVERYDAY to listOf(
                "I", "Can", "Yes", "No", "Thank", "Please", "Sorry", "Excuse",
                "Wait", "Could", "Hello", "Hold", "My", "That", "Where", "What"
            ),
            SpeakContext.FAITH to listOf(
                "Praise", "God", "Let's", "Pray", "Thank", "Read", "Go", "Amen",
                "Lord", "Bless", "Bible", "Church", "Trust", "Jesus", "Faith", "Grace"
            ),
            SpeakContext.HOME to listOf(
                "I", "Can", "Could", "Where", "Please", "Dinner", "Water", "Help",
                "Thanks", "Let's", "Did", "Are", "Turn", "Open", "Close", "Time"
            ),
            SpeakContext.MEDICAL to listOf(
                "I", "My", "Doctor", "Nurse", "Pain", "Throat", "Prescription", "Appointment",
                "Medicine", "Allergic", "Fever", "Cough", "Swallow", "Need", "Pharmacy", "Symptoms"
            ),
            SpeakContext.RESTAURANT to listOf(
                "I", "Could", "Can", "Water", "Coffee", "Tea", "Menu", "Check",
                "Please", "Thank", "No", "Yes", "Without", "Extra", "Hot", "To-go"
            ),
            SpeakContext.SHOPPING to listOf(
                "Where", "How", "I", "Excuse", "Do", "Card", "Cash", "Receipt",
                "Bag", "Size", "Return", "Help", "Looking", "Thank", "Price", "Need"
            ),
            SpeakContext.EMERGENCY to listOf(
                "Help", "Please", "Call", "I", "Emergency", "Doctor", "Ambulance", "Police",
                "Stop", "Pain", "Allergic", "Breathe", "Wait", "Contact", "Medicine", "Now"
            ),
            SpeakContext.FEELINGS to listOf(
                "I", "Feeling", "Tired", "Better", "Worse", "Happy", "Frustrated", "Grateful",
                "Sore", "Rest", "Okay", "Good", "Anxious", "Hungry", "Thirsty", "Cold"
            ),
            SpeakContext.WORK to listOf(
                "I", "Let's", "Can", "Could", "Meeting", "Email", "Message", "Thanks",
                "Agree", "Question", "Update", "Schedule", "Later", "Ready", "Done", "Working"
            )
        )

        private val CONTEXT_VOCAB: Map<SpeakContext, List<String>> = mapOf(
            SpeakContext.EVERYDAY to listOf(
                "voice", "lost", "typing", "moment", "help", "please", "thank", "water",
                "phone", "today", "tomorrow", "now", "later", "good", "okay", "sure",
                "understand", "repeat", "slowly", "write", "read", "listen", "here", "there"
            ),
            SpeakContext.FAITH to listOf(
                "God", "Lord", "Jesus", "Bible", "pray", "praying", "prayer", "church",
                "praise", "bless", "blessed", "amen", "faith", "grace", "peace", "Scripture",
                "worship", "fellowship", "thankful", "trust", "service", "pastor", "sermon",
                "study", "verse", "psalm", "gospel", "hope", "love", "joy", "healing", "strength"
            ),
            SpeakContext.HOME to listOf(
                "water", "tea", "coffee", "food", "hungry", "thirsty", "tired", "rest",
                "bed", "couch", "blanket", "light", "lights", "door", "window", "phone",
                "charger", "glasses", "keys", "bathroom", "shower", "kitchen", "dinner", "lunch",
                "breakfast", "tv", "volume", "quiet", "warm", "cold", "honey", "lozenge"
            ),
            SpeakContext.MEDICAL to listOf(
                "voice", "throat", "sore", "pain", "swallow", "cough", "fever", "headache",
                "doctor", "nurse", "appointment", "prescription", "pharmacy", "medicine", "pills",
                "allergic", "insurance", "card", "name", "birthday", "days", "yesterday",
                "today", "better", "worse", "breathe", "laryngitis", "cold", "flu", "rest"
            ),
            SpeakContext.RESTAURANT to listOf(
                "water", "warm", "hot", "tea", "honey", "lemon", "coffee", "soup",
                "menu", "order", "check", "bill", "receipt", "table", "napkin", "straw",
                "ice", "no", "please", "thank", "delicious", "allergy", "dairy", "gluten",
                "vegetarian", "to-go", "box", "cup", "glass", "refill", "decaf", "milk"
            ),
            SpeakContext.SHOPPING to listOf(
                "find", "looking", "aisle", "price", "cost", "much", "size", "color",
                "card", "cash", "tap", "receipt", "bag", "return", "exchange", "help",
                "checkout", "stock", "another", "one", "two", "please", "thank", "discount"
            ),
            SpeakContext.EMERGENCY to listOf(
                "help", "call", "911", "112", "ambulance", "doctor", "hospital", "family",
                "breathe", "chest", "pain", "dizzy", "allergic", "epipen", "inhaler",
                "medicine", "phone", "contact", "address", "name", "cannot", "speak", "now"
            ),
            SpeakContext.FEELINGS to listOf(
                "fine", "okay", "good", "great", "better", "worse", "tired", "exhausted",
                "sore", "uncomfortable", "frustrated", "stressed", "calm", "happy", "glad",
                "grateful", "sorry", "worried", "anxious", "hungry", "thirsty", "cold", "hot", "sleepy"
            ),
            SpeakContext.WORK to listOf(
                "meeting", "call", "chat", "email", "message", "slack", "teams", "mute",
                "typing", "voice", "agree", "sounds", "good", "question", "update", "project",
                "deadline", "today", "tomorrow", "later", "break", "lunch", "done", "ready"
            )
        )

        private val COMMON_FOLLOWUPS = listOf(
            "you", "to", "a", "the", "my", "please", "for", "it", "this", "that",
            "me", "is", "in", "on", "with", "not", "now", "here", "and", "but"
        )

        private val BUILTIN_TRIGRAMS: Map<String, List<String>> = mapOf(
            "i have" to listOf("lost", "a", "to", "some", "been", "no", "an", "already"),
            "have lost" to listOf("my", "it"),
            "lost my" to listOf("voice", "phone", "keys", "wallet", "glasses"),
            "i lost" to listOf("my", "it"),
            "i am" to listOf("using", "fine", "okay", "sorry", "tired", "here", "looking", "feeling", "not", "going", "ready", "waiting"),
            "i'm using" to listOf("this", "an", "my"),
            "using this" to listOf("app", "phone", "to"),
            "this app" to listOf("to", "because", "for"),
            "app to" to listOf("talk", "speak", "communicate"),
            "i would" to listOf("like", "love", "prefer", "appreciate", "rather"),
            "would like" to listOf("a", "some", "to", "the", "water", "tea", "coffee", "help"),
            "i need" to listOf("to", "a", "some", "help", "water", "more", "rest", "my", "the"),
            "i want" to listOf("to", "a", "some", "water", "tea", "coffee", "the", "this", "that"),
            "i can't" to listOf("speak", "talk", "hear", "find", "sleep", "swallow", "go", "make"),
            "i don't" to listOf("know", "think", "need", "want", "have", "mind", "understand", "feel"),
            "i feel" to listOf("better", "worse", "tired", "sick", "okay", "fine", "good", "dizzy", "cold", "hot"),
            "can you" to listOf("please", "help", "repeat", "wait", "give", "tell", "hear", "call", "show", "bring", "open", "write"),
            "could you" to listOf("please", "help", "repeat", "wait", "give", "tell", "show", "bring", "check"),
            "could i" to listOf("please", "have", "get", "borrow", "use", "see", "sit"),
            "can i" to listOf("please", "have", "get", "use", "sit", "see", "pay", "ask"),
            "do you" to listOf("have", "know", "need", "want", "mind", "understand", "take"),
            "thank you" to listOf("so", "very", "for", "again"),
            "you so" to listOf("much"),
            "you very" to listOf("much"),
            "excuse me" to listOf("please", "could", "can", "do", "where"),
            "hold on" to listOf("a", "please", "one", "just"),
            "on a" to listOf("second", "moment", "minute"),
            "give me" to listOf("a", "one", "some", "the"),
            "where is" to listOf("the", "my", "it"),
            "how much" to listOf("is", "does", "time", "longer"),
            "my throat" to listOf("is", "hurts", "feels"),
            "it is" to listOf("okay", "fine", "good", "not", "here", "very", "too", "a"),
            "no thank" to listOf("you"),
            "yes please" to listOf("thank", "that"),
            "i'm sorry" to listOf("i", "about", "for", "to", "can"),
            "let's pray" to listOf("about", "for", "together", "now"),
            "pray about" to listOf("that", "it", "this"),
            "pray for" to listOf("you", "us", "your", "healing", "peace", "strength", "our"),
            "read your" to listOf("Bible", "Scripture"),
            "go to" to listOf("church", "service", "Bible", "home", "sleep", "rest"),
            "god bless" to listOf("you", "us", "your", "our"),
            "the lord" to listOf("is", "bless", "will", "be"),
            "trust in" to listOf("the", "God", "him")
        )

        private val BUILTIN_BIGRAMS: Map<String, List<String>> = mapOf(
            "i" to listOf("need", "have", "am", "want", "would", "lost", "can't", "don't", "feel", "think", "like", "know", "just", "will", "was"),
            "i'm" to listOf("using", "sorry", "fine", "okay", "tired", "here", "looking", "feeling", "not", "good", "ready", "waiting", "sick"),
            "i'd" to listOf("like", "love", "prefer", "rather"),
            "can" to listOf("you", "i", "we", "please", "help", "wait"),
            "could" to listOf("you", "i", "we", "please"),
            "would" to listOf("like", "you", "love", "prefer", "be"),
            "please" to listOf("wait", "help", "repeat", "give", "call", "excuse", "bear", "speak", "let", "thank"),
            "thank" to listOf("you"),
            "thanks" to listOf("so", "a", "for", "again"),
            "yes" to listOf("please", "thank", "i", "that's", "of"),
            "no" to listOf("thank", "thanks", "problem", "worries", "i", "not"),
            "sorry" to listOf("i", "about", "for", "to", "can", "could"),
            "excuse" to listOf("me"),
            "wait" to listOf("a", "one", "please", "just", "for"),
            "hold" to listOf("on", "please", "this"),
            "hello" to listOf("i", "how", "there", "can", "could", "nice"),
            "hi" to listOf("i", "how", "there", "can", "could"),
            "my" to listOf("voice", "throat", "name", "phone", "head", "doctor", "prescription", "appointment", "order", "card", "home"),
            "need" to listOf("to", "a", "some", "help", "water", "rest", "more", "the", "my", "medicine"),
            "want" to listOf("to", "a", "some", "water", "tea", "coffee", "the", "this", "that"),
            "have" to listOf("lost", "a", "to", "some", "no", "an", "been", "water", "tea", "coffee", "the"),
            "lost" to listOf("my", "it", "the"),
            "voice" to listOf("so", "today", "yesterday", "and", "please", "right"),
            "water" to listOf("please", "with", "without", "warm", "hot", "cold"),
            "tea" to listOf("please", "with", "hot", "warm", "and"),
            "coffee" to listOf("please", "with", "black", "decaf", "hot", "iced"),
            "help" to listOf("me", "please", "with", "find", "call"),
            "where" to listOf("is", "are", "can", "do", "should"),
            "what" to listOf("is", "are", "time", "do", "did", "would", "about"),
            "when" to listOf("is", "are", "will", "do", "can"),
            "how" to listOf("are", "much", "many", "long", "do", "can", "is"),
            "do" to listOf("you", "we", "not", "this", "that", "it"),
            "are" to listOf("you", "we", "they", "there", "ready", "okay"),
            "is" to listOf("it", "this", "that", "there", "the", "not", "okay", "good", "fine", "ready"),
            "it" to listOf("is", "was", "will", "hurts", "feels", "works", "takes"),
            "that" to listOf("is", "was", "sounds", "works", "would", "one"),
            "this" to listOf("app", "is", "one", "way", "morning", "afternoon", "evening"),
            "for" to listOf("me", "a", "the", "you", "my", "help", "your", "waiting", "now"),
            "to" to listOf("talk", "speak", "rest", "eat", "drink", "go", "get", "see", "find", "pay", "ask", "say", "tell", "wait", "sleep"),
            "a" to listOf("moment", "second", "minute", "glass", "cup", "little", "lot", "sore", "cold", "question", "prescription", "break", "napkin", "bag", "receipt"),
            "some" to listOf("water", "tea", "rest", "help", "time", "medicine", "honey", "soup", "food", "more"),
            "the" to listOf("bathroom", "restroom", "check", "bill", "menu", "doctor", "pharmacy", "door", "light", "phone", "water", "time", "price"),
            "with" to listOf("this", "that", "me", "you", "my", "honey", "lemon", "milk", "ice", "no"),
            "not" to listOf("now", "yet", "sure", "really", "feeling", "good", "okay", "too"),
            "very" to listOf("much", "good", "tired", "sore", "kind", "helpful", "nice"),
            "so" to listOf("much", "sorry", "i", "tired", "good"),
            "just" to listOf("a", "one", "need", "want", "waiting", "resting", "typing"),
            "call" to listOf("my", "the", "a", "911", "112", "doctor", "help"),
            "feeling" to listOf("better", "worse", "tired", "okay", "good", "sick", "sore", "cold", "hot"),
            "looking" to listOf("for", "at"),
            "sounds" to listOf("good", "great", "fine", "like"),
            "praise" to listOf("God", "the", "him"),
            "god" to listOf("bless", "is", "loves", "will", "be", "knows"),
            "pray" to listOf("about", "for", "with", "together", "now"),
            "praying" to listOf("for", "about", "with"),
            "read" to listOf("your", "the", "this", "Bible", "Scripture"),
            "let's" to listOf("pray", "read", "go", "talk", "rest"),
            "bless" to listOf("you", "us", "this", "your"),
            "church" to listOf("today", "Sunday", "service", "family", "together")
        )

        private val WORD_ICONS: Map<String, String> = mapOf(
            "yes" to "✅",
            "no" to "❌",
            "please" to "🙏",
            "thank" to "🙏",
            "thanks" to "🙏",
            "sorry" to "😔",
            "hello" to "👋",
            "hi" to "👋",
            "bye" to "👋",
            "goodbye" to "👋",
            "help" to "🆘",
            "emergency" to "🚨",
            "wait" to "✋",
            "hold" to "✋",
            "stop" to "🛑",
            "voice" to "🗣️",
            "talk" to "💬",
            "speak" to "🔊",
            "typing" to "⌨️",
            "water" to "💧",
            "tea" to "🍵",
            "coffee" to "☕",
            "food" to "🍽️",
            "soup" to "🍲",
            "honey" to "🍯",
            "hungry" to "🍽️",
            "thirsty" to "💧",
            "doctor" to "🩺",
            "nurse" to "🩺",
            "medicine" to "💊",
            "prescription" to "💊",
            "pharmacy" to "🏥",
            "hospital" to "🏥",
            "pain" to "😣",
            "sore" to "😣",
            "throat" to "🧣",
            "fever" to "🌡️",
            "tired" to "😴",
            "rest" to "🛌",
            "sleep" to "😴",
            "home" to "🏠",
            "bathroom" to "🚻",
            "restroom" to "🚻",
            "phone" to "📱",
            "call" to "📞",
            "email" to "✉️",
            "message" to "💬",
            "time" to "⏰",
            "today" to "📅",
            "tomorrow" to "📅",
            "card" to "💳",
            "cash" to "💵",
            "receipt" to "🧾",
            "check" to "🧾",
            "bill" to "🧾",
            "bag" to "🛍️",
            "good" to "👍",
            "great" to "👍",
            "okay" to "👌",
            "fine" to "👌",
            "happy" to "😊",
            "cold" to "🥶",
            "hot" to "🥵",
            "warm" to "☀️",
            "repeat" to "🔁",
            "question" to "❓",
            "where" to "📍",
            "pray" to "🙏",
            "praying" to "🙏",
            "prayer" to "🙏",
            "praise" to "🙌",
            "amen" to "🙏",
            "bible" to "📖",
            "scripture" to "📖",
            "church" to "⛪",
            "bless" to "✨",
            "blessed" to "✨",
            "grace" to "🕊️",
            "peace" to "🕊️"
        )

        private val PROPER_NOUNS = setOf(
            "god", "lord", "jesus", "christ", "bible", "scripture", "sunday"
        )

        private val MASTER_LEXICON: List<String> = (
            listOf(
                "i", "i'm", "i'd", "i'll", "i've", "you", "you're", "we", "they", "he", "she", "it",
                "my", "your", "our", "their", "his", "her", "this", "that", "these", "those",
                "the", "a", "an", "and", "or", "but", "so", "because", "if", "when", "while",
                "is", "am", "are", "was", "were", "be", "been", "being", "have", "has", "had",
                "do", "does", "did", "don't", "doesn't", "didn't", "can", "can't", "cannot",
                "could", "couldn't", "would", "wouldn't", "should", "shouldn't", "will", "won't",
                "need", "want", "like", "love", "prefer", "know", "think", "feel", "feeling",
                "understand", "remember", "forget", "believe", "hope", "wish", "mean",
                "yes", "no", "maybe", "okay", "ok", "fine", "good", "great", "nice", "sure",
                "please", "thank", "thanks", "sorry", "excuse", "pardon", "welcome",
                "hello", "hi", "hey", "bye", "goodbye", "morning", "afternoon", "evening", "night",
                "wait", "hold", "stop", "start", "go", "come", "stay", "leave", "sit", "stand",
                "give", "take", "get", "bring", "put", "keep", "let", "make", "use", "try",
                "help", "call", "text", "email", "message", "write", "read", "show", "look",
                "see", "hear", "listen", "speak", "talk", "say", "tell", "ask", "answer", "repeat",
                "voice", "lost", "throat", "sore", "hoarse", "whisper", "quiet", "loud", "volume",
                "app", "phone", "screen", "typing", "typed", "sentence", "word", "words",
                "water", "tea", "coffee", "juice", "milk", "ice", "warm", "hot", "cold",
                "honey", "lemon", "soup", "bread", "toast", "food", "eat", "drink", "swallow",
                "breakfast", "lunch", "dinner", "snack", "hungry", "thirsty", "full",
                "menu", "order", "check", "bill", "tip", "receipt", "table", "chair", "napkin",
                "straw", "cup", "glass", "plate", "spoon", "fork", "knife", "box", "to-go",
                "doctor", "nurse", "dentist", "pharmacist", "pharmacy", "hospital", "clinic",
                "appointment", "prescription", "medicine", "medication", "pills", "drops", "lozenge",
                "pain", "hurt", "hurts", "ache", "headache", "cough", "fever", "chills", "dizzy",
                "nausea", "allergic", "allergy", "asthma", "inhaler", "breathe", "breathing",
                "laryngitis", "infection", "virus", "flu", "sick", "ill", "better", "worse",
                "insurance", "name", "address", "birthday", "number", "emergency", "ambulance", "police",
                "home", "house", "room", "bedroom", "kitchen", "bathroom", "restroom", "door", "window",
                "bed", "couch", "pillow", "blanket", "light", "lights", "fan", "heater", "air",
                "glasses", "keys", "wallet", "bag", "coat", "shoes", "charger", "battery",
                "tired", "exhausted", "sleepy", "sleep", "rest", "nap", "awake",
                "happy", "glad", "grateful", "calm", "relaxed", "worried", "anxious", "stressed",
                "frustrated", "upset", "sad", "angry", "scared", "bored", "confused",
                "work", "office", "meeting", "schedule", "calendar", "project", "report", "update",
                "agree", "disagree", "question", "idea", "plan", "ready", "done", "finished", "busy",
                "store", "shop", "aisle", "price", "cost", "much", "many", "size", "color",
                "pay", "card", "cash", "credit", "debit", "change", "return", "exchange", "discount",
                "now", "later", "soon", "today", "tonight", "tomorrow", "yesterday",
                "second", "minute", "moment", "hour", "day", "week", "month", "year",
                "here", "there", "inside", "outside", "up", "down", "left", "right", "near", "far",
                "one", "two", "three", "four", "five", "six", "seven", "eight", "nine", "ten",
                "first", "second", "next", "last", "more", "less", "little", "lot", "very", "too",
                "much", "enough", "just", "only", "also", "again", "still", "already", "yet", "never", "always",
                "about", "with", "without", "for", "from", "to", "in", "on", "at", "by", "of",
                "who", "what", "where", "when", "why", "how", "which", "whose",
                "everyone", "someone", "anyone", "nobody", "everything", "something", "anything", "nothing",
                "friend", "family", "mom", "dad", "husband", "wife", "partner", "son", "daughter", "brother", "sister"
            ) +
            CONTEXT_VOCAB.values.flatten() +
            BUILTIN_BIGRAMS.keys +
            BUILTIN_BIGRAMS.values.flatten() +
            BUILTIN_TRIGRAMS.values.flatten()
        ).map { it.lowercase() }.distinct()
    }
}
