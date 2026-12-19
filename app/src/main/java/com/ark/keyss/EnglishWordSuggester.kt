package com.ark.keyss

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import java.io.BufferedReader
import java.io.InputStreamReader
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.CopyOnWriteArrayList
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.math.abs

object EnglishWordSuggester {

    private const val LEARNED_PREFS_NAME = "keyss_learned_words"
    private const val MAX_LEARNED_WORDS = 800

    private val isInitStarted = AtomicBoolean(false)
    private val pendingLoadedCallbacks = CopyOnWriteArrayList<() -> Unit>()

    @Volatile
    private var learnedPrefs: SharedPreferences? = null

    private val learnedCounts = ConcurrentHashMap<String, Int>()
    private val learnedDisplay = ConcurrentHashMap<String, String>()

    private val _learnedWordCount = MutableStateFlow(0)
    val learnedWordCount: StateFlow<Int> = _learnedWordCount

    @Volatile
    private var words: Array<String> = emptyArray()

    @Volatile
    private var wordSet: HashSet<String> = HashSet()

    @Volatile
    private var prefix1Index: HashMap<Char, IntArray> = HashMap()

    @Volatile
    private var prefix2Index: HashMap<String, IntArray> = HashMap()

    @Volatile
    private var isReady: Boolean = false

    private val contractionShortcuts: Map<String, String> = mapOf(
        "i" to "I",
        "im" to "I'm",
        "ive" to "I've",
        "ill" to "I'll",
        "id" to "I'd",
        "dont" to "don't",
        "doesnt" to "doesn't",
        "didnt" to "didn't",
        "cant" to "can't",
        "wont" to "won't",
        "isnt" to "isn't",
        "arent" to "aren't",
        "wasnt" to "wasn't",
        "werent" to "weren't",
        "havent" to "haven't",
        "hasnt" to "hasn't",
        "hadnt" to "hadn't",
        "wouldnt" to "wouldn't",
        "couldnt" to "couldn't",
        "shouldnt" to "shouldn't",
        "youre" to "you're",
        "youve" to "you've",
        "youll" to "you'll",
        "youd" to "you'd",
        "weve" to "we've",
        "theyre" to "they're",
        "theyve" to "they've",
        "theyll" to "they'll",
        "theyd" to "they'd",
        "hes" to "he's",
        "shes" to "she's",
        "its" to "it's",
        "thats" to "that's",
        "theres" to "there's",
        "heres" to "here's",
        "whats" to "what's",
        "whos" to "who's",
        "wheres" to "where's",
        "whens" to "when's",
        "whys" to "why's",
        "hows" to "how's",
        "lets" to "let's"
    )

    private val allContractionsLower: List<Pair<String, String>> = listOf(
        "I'm", "I've", "I'll", "I'd",
        "don't", "can't", "won't", "didn't", "doesn't",
        "it's", "that's", "there's", "what's", "let's",
        "you're", "you've", "you'll", "you'd",
        "we're", "we've", "we'll", "we'd",
        "they're", "they've", "they'll", "they'd",
        "isn't", "aren't", "wasn't", "weren't",
        "haven't", "hasn't", "hadn't",
        "wouldn't", "couldn't", "shouldn't",
        "he's", "she's", "here's", "who's", "where's", "when's", "why's", "how's"
    ).map { it.lowercase(Locale.ROOT) to it }

    private val nextWordBigrams: Map<String, List<String>> = mapOf(
        "i" to listOf("am", "have", "think"),
        "i'm" to listOf("not", "going", "sorry"),
        "you" to listOf("can", "are", "have"),
        "we" to listOf("can", "are", "need"),
        "they" to listOf("are", "have", "will"),
        "it" to listOf("is", "was", "will"),
        "it's" to listOf("a", "not", "great"),
        "that" to listOf("is", "was", "the"),
        "that's" to listOf("great", "a", "why"),
        "this" to listOf("is", "will", "was"),
        "is" to listOf("the", "a", "not"),
        "are" to listOf("you", "we", "the"),
        "was" to listOf("a", "the", "not"),
        "can" to listOf("you", "I", "we"),
        "could" to listOf("you", "be", "not"),
        "would" to listOf("be", "like", "you"),
        "should" to listOf("be", "we", "not"),
        "don't" to listOf("know", "think", "worry"),
        "do" to listOf("you", "not", "it"),
        "did" to listOf("you", "not", "it"),
        "have" to listOf("a", "to", "the"),
        "want" to listOf("to", "a", "the"),
        "need" to listOf("to", "a", "the"),
        "going" to listOf("to", "on", "out"),
        "thank" to listOf("you", "everyone", "goodness"),
        "thanks" to listOf("for", "a", "again"),
        "please" to listOf("let", "check", "help"),
        "how" to listOf("are", "to", "about"),
        "what" to listOf("is", "do", "about"),
        "where" to listOf("is", "are", "can"),
        "when" to listOf("you", "we", "it"),
        "good" to listOf("morning", "luck", "idea"),
        "let's" to listOf("go", "do", "check"),
        "in" to listOf("the", "a", "this"),
        "on" to listOf("the", "my", "this"),
        "for" to listOf("the", "you", "a"),
        "to" to listOf("the", "be", "do"),
        "with" to listOf("the", "a", "you"),
        "from" to listOf("the", "my", "a"),
        "at" to listOf("the", "least", "all"),
        "not" to listOf("sure", "working", "a"),
        "if" to listOf("you", "it", "we"),
        "and" to listOf("the", "I", "then"),
        "but" to listOf("I", "it", "the"),
        "see" to listOf("you", "the", "if"),
        "let" to listOf("me", "us", "know")
    )

    fun init(context: Context, onLoaded: (() -> Unit)? = null) {
        val appContext = context.applicationContext
        ensureLearnedPrefsLoaded(appContext)
        if (isReady) {
            onLoaded?.invoke()
            return
        }
        if (onLoaded != null) {
            pendingLoadedCallbacks.add(onLoaded)
            // Re-check after registering in case the background thread finished concurrently
            if (isReady) {
                drainLoadedCallbacks()
                return
            }
        }
        if (!isInitStarted.compareAndSet(false, true)) return
        Thread({
            try {
                val list = ArrayList<String>(16500)
                val set = HashSet<String>(24000)
                val p1Buckets = HashMap<Char, ArrayList<Int>>(32)
                val p2Buckets = HashMap<String, ArrayList<Int>>(700)

                appContext.assets.open("en_words.txt").use { stream ->
                    BufferedReader(InputStreamReader(stream, Charsets.UTF_8)).use { reader ->
                        var line = reader.readLine()
                        while (line != null) {
                            val w = line.trim()
                            if (w.isNotEmpty()) {
                                val idx = list.size
                                list.add(w)
                                set.add(w)
                                val c0 = w[0]
                                p1Buckets.getOrPut(c0) { ArrayList() }.add(idx)
                                if (w.length >= 2) {
                                    val p2 = w.substring(0, 2)
                                    p2Buckets.getOrPut(p2) { ArrayList() }.add(idx)
                                }
                            }
                            line = reader.readLine()
                        }
                    }
                }

                val p1Arr = HashMap<Char, IntArray>(p1Buckets.size)
                p1Buckets.forEach { (k, v) -> p1Arr[k] = v.toIntArray() }

                val p2Arr = HashMap<String, IntArray>(p2Buckets.size)
                p2Buckets.forEach { (k, v) -> p2Arr[k] = v.toIntArray() }

                words = list.toTypedArray()
                wordSet = set
                prefix1Index = p1Arr
                prefix2Index = p2Arr
                isReady = true
                drainLoadedCallbacks()
            } catch (_: Exception) {
                isInitStarted.set(false)
            }
        }, "keyss-en-dict").apply {
            isDaemon = true
            start()
        }
    }

    private fun drainLoadedCallbacks() {
        val snapshot = pendingLoadedCallbacks.toList()
        if (snapshot.isEmpty()) return
        pendingLoadedCallbacks.removeAll(snapshot.toSet())
        snapshot.forEach { cb ->
            try {
                cb()
            } catch (_: Exception) {
            }
        }
    }

    private fun ensureLearnedPrefsLoaded(context: Context) {
        if (learnedPrefs != null) return
        synchronized(this) {
            if (learnedPrefs != null) return
            val sp = context.applicationContext.getSharedPreferences(LEARNED_PREFS_NAME, Context.MODE_PRIVATE)
            learnedPrefs = sp
            sp.all.forEach { (key, value) ->
                val raw = value as? String ?: return@forEach
                val parts = raw.split('|', limit = 2)
                val count = parts.getOrNull(0)?.toIntOrNull() ?: return@forEach
                val display = parts.getOrNull(1)?.takeIf { it.isNotEmpty() } ?: key
                learnedCounts[key] = count
                learnedDisplay[key] = display
            }
            _learnedWordCount.value = learnedCounts.size
        }
    }

    fun recordTypedWord(context: Context, rawWord: String) {
        if (!KeyssSettings.config.value.learnTypedWords) return
        ensureLearnedPrefsLoaded(context)
        val trimmed = rawWord.trim().trim('\'')
        if (trimmed.length !in 2..32) return
        if (!trimmed.all { (it in 'a'..'z') || (it in 'A'..'Z') || it == '\'' || it == '_' }) return
        if (trimmed.none { it.isLetter() }) return

        val key = trimmed.lowercase(Locale.ROOT)
        val prevCount = learnedCounts[key] ?: 0
        if (prevCount == 0 && learnedCounts.size >= MAX_LEARNED_WORDS) {
            // Evict least-used entry to keep personal dictionary lean
            val lowest = learnedCounts.entries.minByOrNull { it.value }?.key
            if (lowest != null) {
                learnedCounts.remove(lowest)
                learnedDisplay.remove(lowest)
                learnedPrefs?.edit()?.remove(lowest)?.apply()
            }
        }
        val nextCount = (prevCount + 1).coerceAtMost(9999)
        // Preserve display casing for genuine mixed/camelCase identifiers (not ALL-CAPS words like SELECT)
        val hasLower = trimmed.any { it in 'a'..'z' }
        val hasInnerUpper = trimmed.drop(1).any { it in 'A'..'Z' }
        val display = if (hasLower && hasInnerUpper) trimmed else key
        learnedCounts[key] = nextCount
        learnedDisplay[key] = display
        _learnedWordCount.value = learnedCounts.size
        learnedPrefs?.edit()?.putString(key, "$nextCount|$display")?.apply()
    }

    fun clearLearnedWords(context: Context) {
        ensureLearnedPrefsLoaded(context)
        learnedCounts.clear()
        learnedDisplay.clear()
        _learnedWordCount.value = 0
        learnedPrefs?.edit()?.clear()?.apply()
    }

    fun suggest(
        currentWord: String,
        previousWord: String = "",
        limit: Int = 3
    ): List<String> {
        if (!isReady || limit <= 0) return emptyList()

        val raw = currentWord.trim()
        if (raw.isEmpty()) {
            val prev = previousWord.trim().lowercase(Locale.ROOT)
            if (prev.isEmpty()) return emptyList()
            return nextWordBigrams[prev]?.take(limit) ?: emptyList()
        }

        // Pure English letters, apostrophe, and learned underscore terms
        if (!raw.all { (it in 'a'..'z') || (it in 'A'..'Z') || it == '\'' || it == '_' }) {
            return emptyList()
        }

        val lower = raw.lowercase(Locale.ROOT)
        val results = ArrayList<String>(limit)
        val seenLower = HashSet<String>(limit * 2)

        fun addCandidate(word: String) {
            if (results.size >= limit) return
            val formatted = applyCasing(word, raw)
            val key = formatted.lowercase(Locale.ROOT)
            if (seenLower.add(key)) {
                results.add(formatted)
            }
        }

        // 0) Personal learned words that match this prefix (top-K selection without full sort)
        if (KeyssSettings.config.value.learnTypedWords && lower.length >= 2 && learnedCounts.isNotEmpty()) {
            val topKeys = arrayOfNulls<String>(limit)
            val topCounts = IntArray(limit) { -1 }
            var matchedCount = 0
            val knownDict = wordSet
            for ((k, count) in learnedCounts) {
                if (!k.startsWith(lower)) continue
                if (count < 2 && k in knownDict) continue
                // Insert into tiny sorted top-K array (higher count first, then shorter length)
                var pos = matchedCount.coerceAtMost(limit)
                while (pos > 0) {
                    val prevKey = topKeys[pos - 1]!!
                    val prevCnt = topCounts[pos - 1]
                    val better = count > prevCnt || (count == prevCnt && k.length < prevKey.length)
                    if (!better) break
                    if (pos < limit) {
                        topKeys[pos] = prevKey
                        topCounts[pos] = prevCnt
                    }
                    pos--
                }
                if (pos < limit) {
                    topKeys[pos] = k
                    topCounts[pos] = count
                    if (matchedCount < limit) matchedCount++
                }
            }
            for (i in 0 until matchedCount) {
                val key = topKeys[i] ?: continue
                val disp = learnedDisplay[key] ?: key
                addCandidate(disp)
                if (results.size >= limit) return results
            }
        }

        // 1) Direct contraction shortcut (e.g. "dont" -> "don't", "im" -> "I'm", "i" -> "I")
        val shortcut = contractionShortcuts[lower]
        if (shortcut != null) {
            addCandidate(shortcut)
        }

        // 2) Apostrophe prefix contractions (e.g. "don'" -> "don't", "i'" -> "I'm", "I've", "I'll")
        if ('\'' in lower) {
            for ((cLower, cDisplay) in allContractionsLower) {
                if (cLower.startsWith(lower)) {
                    addCandidate(cDisplay)
                    if (results.size >= limit) return results
                }
            }
        }

        val dict = words
        // 3) Frequency-ordered prefix matches
        if ('\'' !in lower && '_' !in lower) {
            val bucket = if (lower.length == 1) {
                prefix1Index[lower[0]]
            } else {
                prefix2Index[lower.substring(0, 2)]
            }

            if (bucket != null) {
                for (idx in bucket) {
                    val candidate = dict[idx]
                    if (candidate.startsWith(lower)) {
                        addCandidate(candidate)
                        if (results.size >= limit) break
                    }
                }
            }
        }

        // 4) Fast 1-edit typo / transposition correction fallback when prefix matches < limit
        if (results.size < limit && lower.length >= 3 && '\'' !in lower && '_' !in lower) {
            val searchLimit = minOf(dict.size, 6500)
            val qLen = lower.length
            val qFirst = lower[0]
            val qSecond = lower[1]
            for (i in 0 until searchLimit) {
                val candidate = dict[i]
                val cLen = candidate.length
                if (abs(cLen - qLen) > 1) continue
                val cFirst = candidate[0]
                if (cFirst != qFirst && cFirst != qSecond) continue
                if (isEditDistanceOne(lower, candidate)) {
                    addCandidate(candidate)
                    if (results.size >= limit) break
                }
            }
        }

        return results
    }

    private fun applyCasing(candidate: String, typed: String): String {
        var letterCount = 0
        var firstLetterUpper = false
        var allUpper = true
        for (i in 0 until typed.length) {
            val ch = typed[i]
            val isUpper = ch in 'A'..'Z'
            val isLower = ch in 'a'..'z'
            if (isUpper || isLower) {
                if (letterCount == 0) {
                    firstLetterUpper = isUpper
                }
                if (isLower) {
                    allUpper = false
                }
                letterCount++
            }
        }

        // Preserve canonical "I" / "I'm" / "I've" / "I'll" / "I'd"
        if (candidate == "I" || candidate.startsWith("I'")) {
            return if (letterCount >= 2 && allUpper) {
                candidate.uppercase(Locale.ROOT)
            } else {
                candidate
            }
        }
        if (letterCount == 0) return candidate
        if (letterCount >= 2 && allUpper) return candidate.uppercase(Locale.ROOT)
        if (firstLetterUpper) {
            return candidate.replaceFirstChar { it.uppercaseChar() }
        }
        return candidate
    }

    /**
     * Fast O(n) check for Damerau-Levenshtein distance == 1
     * (1 substitution, 1 insertion, 1 deletion, or 1 adjacent transposition).
     */
    private fun isEditDistanceOne(a: String, b: String): Boolean {
        val lenA = a.length
        val lenB = b.length
        if (abs(lenA - lenB) > 1) return false

        if (lenA == lenB) {
            var firstDiff = -1
            for (i in 0 until lenA) {
                if (a[i] != b[i]) {
                    if (firstDiff == -1) {
                        firstDiff = i
                    } else if (i == firstDiff + 1 && a[firstDiff] == b[i] && a[i] == b[firstDiff]) {
                        // Adjacent transposition (e.g. "teh" <-> "the", "keybaord" <-> "keyboard")
                        for (j in i + 1 until lenA) {
                            if (a[j] != b[j]) return false
                        }
                        return true
                    } else {
                        return false
                    }
                }
            }
            return firstDiff != -1
        }

        // One insertion or one deletion
        val shorter = if (lenA < lenB) a else b
        val longer = if (lenA < lenB) b else a
        var i = 0
        var j = 0
        var skipped = false
        while (i < shorter.length && j < longer.length) {
            if (shorter[i] == longer[j]) {
                i++
                j++
            } else {
                if (skipped) return false
                skipped = true
                j++
            }
        }
        return true
    }
}
