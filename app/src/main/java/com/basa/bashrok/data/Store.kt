package com.basa.bashrok.data

import android.content.Context
import androidx.compose.runtime.mutableStateListOf
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

data class Countdown(
    val id: Long,
    val title: String,
    val description: String,
    val startMillis: Long,
    val endMillis: Long,
    val emoji: String,
    val colorIdx: Int,
    val warnDays: Int,
    val createdMillis: Long,
)

data class CheckItem(val id: Long, val text: String, val done: Boolean)

data class Attachment(
    val id: Long,
    val type: String, // "audio" ili "drawing"
    val path: String,
    val durationMs: Long,
    val createdMillis: Long,
)

data class Note(
    val id: Long,
    val title: String,
    val text: String,
    val items: List<CheckItem>,
    val attachments: List<Attachment>,
    val colorIdx: Int,
    val done: Boolean,
    val createdMillis: Long,
    val updatedMillis: Long,
) {
    fun isEmpty() = title.isBlank() && text.isBlank() && items.isEmpty() && attachments.isEmpty()
}

object Store {
    val countdowns = mutableStateListOf<Countdown>()
    val notes = mutableStateListOf<Note>()

    private var file: File? = null
    private var lastId = 0L

    fun init(ctx: Context) {
        if (file != null) return
        val f = File(ctx.filesDir, "bashrok.json")
        file = f
        load(f)
    }

    fun newId(): Long {
        val t = System.currentTimeMillis()
        lastId = if (t > lastId) t else lastId + 1
        return lastId
    }

    // ---------- rokovi ----------
    fun upsertCountdown(c: Countdown) {
        val i = countdowns.indexOfFirst { it.id == c.id }
        if (i >= 0) countdowns[i] = c else countdowns.add(c)
        save()
    }

    fun deleteCountdown(id: Long) {
        countdowns.removeAll { it.id == id }
        save()
    }

    // ---------- bilješke ----------
    fun note(id: Long): Note? = notes.firstOrNull { it.id == id }

    fun upsertNote(n: Note) {
        val i = notes.indexOfFirst { it.id == n.id }
        if (i >= 0) notes[i] = n else notes.add(0, n)
        save()
    }

    fun createNote(colorIdx: Int): Note {
        val now = System.currentTimeMillis()
        val n = Note(newId(), "", "", emptyList(), emptyList(), colorIdx, false, now, now)
        notes.add(0, n)
        save()
        return n
    }

    fun deleteNote(id: Long) {
        note(id)?.attachments?.forEach { File(it.path).delete() }
        notes.removeAll { it.id == id }
        save()
    }

    fun deleteNoteIfEmpty(id: Long) {
        val n = note(id) ?: return
        if (n.isEmpty()) deleteNote(id)
    }

    // ---------- snimanje ----------
    private fun save() {
        val f = file ?: return
        try {
            val root = JSONObject()
            root.put("countdowns", JSONArray().apply { countdowns.forEach { put(it.toJson()) } })
            root.put("notes", JSONArray().apply { notes.forEach { put(it.toJson()) } })
            val tmp = File(f.parentFile, f.name + ".tmp")
            tmp.writeText(root.toString())
            if (!tmp.renameTo(f)) {
                f.writeText(root.toString())
                tmp.delete()
            }
        } catch (_: Exception) {
        }
    }

    private fun load(f: File) {
        countdowns.clear(); notes.clear()
        if (!f.exists()) return
        try {
            val root = JSONObject(f.readText())
            root.optJSONArray("countdowns")?.let { a ->
                for (i in 0 until a.length()) countdowns.add(a.getJSONObject(i).toCountdown())
            }
            root.optJSONArray("notes")?.let { a ->
                for (i in 0 until a.length()) notes.add(a.getJSONObject(i).toNote())
            }
            lastId = (countdowns.map { it.id } + notes.map { it.id }).maxOrNull() ?: 0L
        } catch (_: Exception) {
        }
    }

    private fun Countdown.toJson() = JSONObject().apply {
        put("id", id); put("title", title); put("desc", description)
        put("start", startMillis); put("end", endMillis); put("emoji", emoji)
        put("color", colorIdx); put("warn", warnDays); put("created", createdMillis)
    }

    private fun JSONObject.toCountdown() = Countdown(
        id = getLong("id"),
        title = optString("title"),
        description = optString("desc"),
        startMillis = optLong("start"),
        endMillis = optLong("end"),
        emoji = optString("emoji", "⏳"),
        colorIdx = optInt("color"),
        warnDays = optInt("warn"),
        createdMillis = optLong("created"),
    )

    private fun Note.toJson() = JSONObject().apply {
        put("id", id); put("title", title); put("text", text)
        put("color", colorIdx); put("done", done)
        put("created", createdMillis); put("updated", updatedMillis)
        put("items", JSONArray().apply {
            items.forEach { put(JSONObject().put("id", it.id).put("text", it.text).put("done", it.done)) }
        })
        put("att", JSONArray().apply {
            attachments.forEach {
                put(
                    JSONObject().put("id", it.id).put("type", it.type).put("path", it.path)
                        .put("dur", it.durationMs).put("created", it.createdMillis)
                )
            }
        })
    }

    private fun JSONObject.toNote(): Note {
        val items = mutableListOf<CheckItem>()
        optJSONArray("items")?.let { a ->
            for (i in 0 until a.length()) {
                val o = a.getJSONObject(i)
                items.add(CheckItem(o.getLong("id"), o.optString("text"), o.optBoolean("done")))
            }
        }
        val att = mutableListOf<Attachment>()
        optJSONArray("att")?.let { a ->
            for (i in 0 until a.length()) {
                val o = a.getJSONObject(i)
                att.add(
                    Attachment(
                        o.getLong("id"), o.optString("type"), o.optString("path"),
                        o.optLong("dur"), o.optLong("created")
                    )
                )
            }
        }
        return Note(
            id = getLong("id"),
            title = optString("title"),
            text = optString("text"),
            items = items,
            attachments = att,
            colorIdx = optInt("color"),
            done = optBoolean("done"),
            createdMillis = optLong("created"),
            updatedMillis = optLong("updated"),
        )
    }
}
