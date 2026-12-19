package {{PACKAGE_NAME}}.utils

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

data class NoteItem(
    val id: String,
    val text: String,
    val done: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
)

/**
 * Lightweight SharedPreferences + org.json key-value store with zero external dependencies.
 * Provides typed JSON helpers for lists and interactive notes/checklists.
 */
object LocalStore {

    private const val PREFS_NAME = "app_local_store"

    private fun prefs(context: Context) =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun getString(context: Context, key: String, defaultValue: String = ""): String =
        prefs(context).getString(key, defaultValue) ?: defaultValue

    fun putString(context: Context, key: String, value: String) {
        prefs(context).edit().putString(key, value).apply()
    }

    fun getBoolean(context: Context, key: String, defaultValue: Boolean = false): Boolean =
        prefs(context).getBoolean(key, defaultValue)

    fun putBoolean(context: Context, key: String, value: Boolean) {
        prefs(context).edit().putBoolean(key, value).apply()
    }

    fun getInt(context: Context, key: String, defaultValue: Int = 0): Int =
        prefs(context).getInt(key, defaultValue)

    fun putInt(context: Context, key: String, value: Int) {
        prefs(context).edit().putInt(key, value).apply()
    }

    fun getJsonObject(context: Context, key: String): JSONObject? {
        val raw = getString(context, key)
        if (raw.isBlank()) return null
        return runCatching { JSONObject(raw) }.getOrNull()
    }

    fun putJsonObject(context: Context, key: String, value: JSONObject) {
        putString(context, key, value.toString())
    }

    fun getJsonArray(context: Context, key: String): JSONArray {
        val raw = getString(context, key)
        if (raw.isBlank()) return JSONArray()
        return runCatching { JSONArray(raw) }.getOrElse { JSONArray() }
    }

    fun putJsonArray(context: Context, key: String, value: JSONArray) {
        putString(context, key, value.toString())
    }

    fun getNotes(context: Context, key: String = "default_notes"): List<NoteItem> {
        val array = getJsonArray(context, key)
        val items = mutableListOf<NoteItem>()
        for (i in 0 until array.length()) {
            val obj = array.optJSONObject(i) ?: continue
            val text = obj.optString("text").trim()
            if (text.isEmpty()) continue
            items.add(
                NoteItem(
                    id = obj.optString("id").ifBlank { "${i}_${System.currentTimeMillis()}" },
                    text = text,
                    done = obj.optBoolean("done", false),
                    createdAt = obj.optLong("createdAt", System.currentTimeMillis())
                )
            )
        }
        return items
    }

    fun saveNotes(context: Context, key: String = "default_notes", notes: List<NoteItem>) {
        val array = JSONArray()
        notes.forEach { note ->
            val obj = JSONObject().apply {
                put("id", note.id)
                put("text", note.text)
                put("done", note.done)
                put("createdAt", note.createdAt)
            }
            array.put(obj)
        }
        putJsonArray(context, key, array)
    }

    fun remove(context: Context, key: String) {
        prefs(context).edit().remove(key).apply()
    }

    fun clear(context: Context) {
        prefs(context).edit().clear().apply()
    }
}
