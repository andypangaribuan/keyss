package com.ark.keyss

import android.content.ClipboardManager
import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import org.json.JSONArray

data class ClipboardEntry(
    val id: Long,
    val text: String,
    val isPinned: Boolean = false,
    val timestampMs: Long = System.currentTimeMillis()
)

object ClipboardManagerStore {
    private const val PREFS_NAME = "keyss_clipboard_store"
    private const val KEY_PINNED = "pinned_items_json"
    private const val KEY_RECENT_EMOJIS = "recent_emojis_json"
    private const val MAX_RECENT_ITEMS = 20
    private const val MAX_RECENT_EMOJIS = 24
    private const val QUICK_PASTE_TTL_MS = 120_000L

    @Volatile
    private var prefs: SharedPreferences? = null

    private var nextId = 1L

    private val _entries = MutableStateFlow<List<ClipboardEntry>>(emptyList())
    val entries: StateFlow<List<ClipboardEntry>> = _entries

    private val _quickPasteText = MutableStateFlow<String?>(null)
    val quickPasteText: StateFlow<String?> = _quickPasteText

    private var quickPasteCapturedAtMs: Long = 0L

    private val _recentEmojis = MutableStateFlow<List<String>>(emptyList())
    val recentEmojis: StateFlow<List<String>> = _recentEmojis

    fun init(context: Context) {
        if (prefs != null) return
        synchronized(this) {
            if (prefs != null) return
            val sp = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            prefs = sp
            loadPinned(sp)
            loadRecentEmojis(sp)
        }
    }

    private fun loadPinned(sp: SharedPreferences) {
        val raw = sp.getString(KEY_PINNED, null) ?: return
        try {
            val arr = JSONArray(raw)
            val loaded = ArrayList<ClipboardEntry>(arr.length())
            for (i in 0 until arr.length()) {
                val text = arr.optString(i, "")
                if (text.isNotEmpty()) {
                    loaded.add(ClipboardEntry(id = nextId++, text = text, isPinned = true))
                }
            }
            if (loaded.isNotEmpty()) {
                _entries.value = loaded
            }
        } catch (_: Exception) {
        }
    }

    private fun savePinned() {
        val sp = prefs ?: return
        val arr = JSONArray()
        _entries.value.filter { it.isPinned }.forEach { arr.put(it.text) }
        sp.edit().putString(KEY_PINNED, arr.toString()).apply()
    }

    private fun loadRecentEmojis(sp: SharedPreferences) {
        val raw = sp.getString(KEY_RECENT_EMOJIS, null) ?: return
        try {
            val arr = JSONArray(raw)
            val list = ArrayList<String>(arr.length())
            for (i in 0 until arr.length()) {
                val e = arr.optString(i, "")
                if (e.isNotEmpty()) list.add(e)
            }
            _recentEmojis.value = list
        } catch (_: Exception) {
        }
    }

    fun recordEmojiUsed(context: Context, emoji: String) {
        init(context)
        if (emoji.isBlank()) return
        val updated = buildList {
            add(emoji)
            _recentEmojis.value.forEach { if (it != emoji && size < MAX_RECENT_EMOJIS) add(it) }
        }
        _recentEmojis.value = updated
        val arr = JSONArray()
        updated.forEach { arr.put(it) }
        prefs?.edit()?.putString(KEY_RECENT_EMOJIS, arr.toString())?.apply()
    }

    fun syncFromSystemClipboard(context: Context, markAsFreshQuickPaste: Boolean = false) {
        init(context)
        try {
            val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager ?: return
            if (!cm.hasPrimaryClip()) return
            val clip = cm.primaryClip ?: return
            if (clip.itemCount <= 0) return
            val text = clip.getItemAt(0).coerceToText(context)?.toString()?.trim()
            if (text.isNullOrEmpty()) return
            addCapturedClip(text, markAsFreshQuickPaste = markAsFreshQuickPaste)
        } catch (_: Exception) {
        }
    }

    fun addCapturedClip(rawText: String, markAsFreshQuickPaste: Boolean = true) {
        val text = rawText.trim()
        if (text.isEmpty() || text.length > 4000) return

        val current = _entries.value
        val existing = current.firstOrNull { it.text == text }
        val updated = if (existing != null) {
            val refreshed = existing.copy(timestampMs = System.currentTimeMillis())
            buildList {
                if (refreshed.isPinned) {
                    add(refreshed)
                    current.forEach { if (it.id != existing.id) add(it) }
                } else {
                    current.filter { it.isPinned }.forEach { add(it) }
                    add(refreshed)
                    current.filter { !it.isPinned && it.id != existing.id }.forEach { add(it) }
                }
            }
        } else {
            val newItem = ClipboardEntry(
                id = nextId++,
                text = text,
                isPinned = false,
                timestampMs = System.currentTimeMillis()
            )
            val pinned = current.filter { it.isPinned }
            val unpinned = (listOf(newItem) + current.filter { !it.isPinned }).take(MAX_RECENT_ITEMS)
            pinned + unpinned
        }

        _entries.value = updated
        if (markAsFreshQuickPaste) {
            _quickPasteText.value = text
            quickPasteCapturedAtMs = System.currentTimeMillis()
        }
    }

    fun getValidQuickPaste(): String? {
        val text = _quickPasteText.value ?: return null
        if (System.currentTimeMillis() - quickPasteCapturedAtMs > QUICK_PASTE_TTL_MS) {
            _quickPasteText.value = null
            return null
        }
        return text
    }

    fun dismissQuickPaste() {
        _quickPasteText.value = null
    }

    fun togglePin(id: Long) {
        val current = _entries.value
        val toggled = current.map { entry ->
            if (entry.id == id) entry.copy(isPinned = !entry.isPinned) else entry
        }
        val pinned = toggled.filter { it.isPinned }
        val unpinned = toggled.filter { !it.isPinned }.take(MAX_RECENT_ITEMS)
        _entries.value = pinned + unpinned
        savePinned()
    }

    fun deleteEntry(id: Long) {
        val removed = _entries.value.firstOrNull { it.id == id }
        _entries.value = _entries.value.filterNot { it.id == id }
        if (removed != null && removed.text == _quickPasteText.value) {
            _quickPasteText.value = null
        }
        if (removed?.isPinned == true) {
            savePinned()
        }
    }

    fun clearUnpinned() {
        _entries.value = _entries.value.filter { it.isPinned }
        _quickPasteText.value = null
    }
}
