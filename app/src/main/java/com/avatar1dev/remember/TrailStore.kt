package com.avatar1dev.remember

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

// One occurrence of a reminder on a day. status = pending / done / missed.
data class LogEntry(
    val reminderId: Long,
    val title: String,
    val at: Long,
    val repeat: Int,
    val alertType: String,
    var status: String,
    var how: String = "",
    var note: String = ""
)

// Everything that happened on one day of the Road.
data class DayLog(
    val day: Long,
    val entries: MutableList<LogEntry> = mutableListOf(),
    var dayNote: String = "",
    var sealedNote: String = "",
    var sealedOpenDay: Long = 0L
)

data class TrailStats(
    val daysWalked: Int,
    val totalDone: Int,
    val totalMissed: Int,
    val longestRun: Int,
    val allDoneDays: Int
)

data class TrailChapter(
    val index: Int,
    val name: String,
    val stops: List<String>,
    val gateName: String,
    val relic: String
)

// The Old Road: one stone per real day. Every 15 days is a chapter that ends at a gate.
object TrailStore {
    const val CHAPTER_DAYS = 15
    const val PENDING = "pending"
    const val DONE = "done"
    const val MISSED = "missed"
    const val HOW_BUTTON = "button"
    const val HOW_VOICE = "voice"

    private const val PREFS = "remember_prefs"
    private const val KEY_LOG = "trail_log"
    private const val KEY_START = "trail_start"
    private const val KEY_RELICS = "trail_relics"
    private const val KEY_CARRIED = "trail_carried"

    private val RELICS = listOf("Firefly lantern", "Lotus bell", "Moss cloak", "Moon compass", "Bamboo flute")

    private val GENERIC_STOPS = listOf(
        "Quiet moss", "Old milestone", "Bamboo bridge", "Stone well", "Mossy steps", "Fig roots",
        "Dragonfly marsh", "Fallen log", "Fern hollow", "Turtle creek", "Shade of the banyan",
        "Rain drums", "Stone lanterns", "Quiet ridge", "Waygate"
    )

    private val CHAPTERS = listOf(
        TrailChapter(
            1, "Fig Roots",
            listOf(
                "The road begins", "Bamboo bridge", "Old stone well", "Mossy steps", "Camp by the fig roots",
                "Dragonfly marsh", "Fallen log", "Fern hollow", "Turtle creek", "Clay pots",
                "Shade of the banyan", "Rain drums", "Stone lanterns", "Quiet ridge", "Ancient Gate"
            ),
            "Ancient Gate", "Firefly lantern"
        ),
        TrailChapter(
            2, "Lotus Marsh",
            listOf(
                "Marsh edge", "Reed crossing", "Frog stones", "Lotus pool", "Old boat",
                "Mist bank", "Heron rock", "Sunken pillar", "Turtle island", "Water palms",
                "Drifting lanterns", "Night herons", "Deep reeds", "Moon bridge", "Moon Temple"
            ),
            "Moon Temple", "Lotus bell"
        ),
        TrailChapter(
            3, "Canopy Walk",
            listOf(
                "First branch", "Rope bridge", "Monkey figs", "Hanging vines", "Orchid roof",
                "Wind gap", "Hornbill nest", "Mist ladder", "Great bough", "Butterfly hall",
                "Fig canopy", "Sky pool", "Eagle perch", "Cloud stair", "Sky Shrine"
            ),
            "Sky Shrine", "Moss cloak"
        ),
        TrailChapter(
            4, "Moon Highlands",
            listOf(
                "High pass", "Cold spring", "Pine gate", "Stone cairn", "Moon grass",
                "Old watchtower", "Wind valley", "Star meadow", "Silver creek", "Herdsman's rest",
                "Cloud ridge", "Frost bridge", "High lantern", "Last steps", "Cloud Gate"
            ),
            "Cloud Gate", "Moon compass"
        )
    )

    fun epochDay(time: Long): Long =
        Instant.ofEpochMilli(time).atZone(ZoneId.systemDefault()).toLocalDate().toEpochDay()

    fun today(): Long = LocalDate.now().toEpochDay()

    fun startOfDay(day: Long): Long =
        LocalDate.ofEpochDay(day).atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()

    fun startDay(context: Context): Long {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        var s = prefs.getLong(KEY_START, 0L)
        if (s <= 0L) {
            s = today()
            prefs.edit().putLong(KEY_START, s).apply()
        }
        return s
    }

    fun dayNumber(context: Context, day: Long = today()): Int =
        (day - startDay(context) + 1).toInt().coerceAtLeast(1)

    fun chapterIndex(dayNumber: Int): Int = ((dayNumber - 1).coerceAtLeast(0)) / CHAPTER_DAYS + 1

    fun dayInChapter(dayNumber: Int): Int = ((dayNumber - 1).coerceAtLeast(0)) % CHAPTER_DAYS + 1

    fun chapterFor(index: Int): TrailChapter =
        CHAPTERS.firstOrNull { it.index == index }
            ?: TrailChapter(index, "Chapter " + index, GENERIC_STOPS, "Waygate", RELICS[((index - 1) % RELICS.size + RELICS.size) % RELICS.size])

    // ---- storage ----

    fun loadLog(context: Context): MutableList<DayLog> {
        val raw = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY_LOG, "[]") ?: "[]"
        val log = mutableListOf<DayLog>()
        try {
            val arr = JSONArray(raw)
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                val d = DayLog(
                    o.getLong("day"),
                    mutableListOf(),
                    o.optString("dayNote", ""),
                    o.optString("sealedNote", ""),
                    o.optLong("sealedOpenDay", 0L)
                )
                val ea = o.optJSONArray("entries") ?: JSONArray()
                for (j in 0 until ea.length()) {
                    val e = ea.getJSONObject(j)
                    d.entries.add(
                        LogEntry(
                            e.optLong("reminderId", 0L),
                            e.optString("title", "Reminder"),
                            e.optLong("at", 0L),
                            e.optInt("repeat", Reminder.REPEAT_NONE),
                            e.optString("alertType", Reminder.ALERT_CALL),
                            e.optString("status", PENDING),
                            e.optString("how", ""),
                            e.optString("note", "")
                        )
                    )
                }
                log.add(d)
            }
        } catch (_: Exception) {
        }
        return log
    }

    fun saveLog(context: Context, log: List<DayLog>) {
        val arr = JSONArray()
        log.sortedBy { it.day }.forEach { d ->
            val ea = JSONArray()
            d.entries.sortedBy { it.at }.forEach { e ->
                ea.put(
                    JSONObject()
                        .put("reminderId", e.reminderId)
                        .put("title", e.title)
                        .put("at", e.at)
                        .put("repeat", e.repeat)
                        .put("alertType", e.alertType)
                        .put("status", e.status)
                        .put("how", e.how)
                        .put("note", e.note)
                )
            }
            arr.put(
                JSONObject()
                    .put("day", d.day)
                    .put("entries", ea)
                    .put("dayNote", d.dayNote)
                    .put("sealedNote", d.sealedNote)
                    .put("sealedOpenDay", d.sealedOpenDay)
            )
        }
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putString(KEY_LOG, arr.toString()).apply()
    }

    // ---- day to day ----

    // Closes old days (pending -> missed) and puts today's reminders on today's stone.
    fun sync(context: Context) {
        startDay(context)
        val today = today()
        val log = loadLog(context)
        var changed = false
        for (d in log) {
            if (d.day < today) {
                for (e in d.entries) {
                    if (e.status == PENDING) {
                        e.status = MISSED
                        changed = true
                    }
                }
            }
        }
        val reminders = ReminderStore.load(context)
        val todayLog = log.firstOrNull { it.day == today } ?: DayLog(today).also {
            log.add(it)
            changed = true
        }
        for (r in reminders) {
            if (r.enabled && epochDay(r.at) == today && todayLog.entries.none { it.reminderId == r.id && it.at == r.at }) {
                todayLog.entries.add(LogEntry(r.id, r.title, r.at, r.repeat, r.alertType, PENDING, note = r.note))
                changed = true
            }
        }
        if (changed) saveLog(context, log)
        // Every finished chapter (15, 30, 45... days) earns its relic at the gate.
        val dayNo = dayNumber(context, today)
        var gate = CHAPTER_DAYS
        while (gate <= dayNo) {
            claimGateRelic(context, gate)
            gate += CHAPTER_DAYS
        }
    }

    // Called when a reminder rings. Remembers the occurrence as pending on its day.
    fun logOccurrence(context: Context, r: Reminder, at: Long = r.at) {
        val day = epochDay(at)
        val log = loadLog(context)
        val d = log.firstOrNull { it.day == day } ?: DayLog(day).also { log.add(it) }
        if (d.entries.none { it.reminderId == r.id && it.at == at }) {
            d.entries.add(LogEntry(r.id, r.title, at, r.repeat, r.alertType, PENDING, note = r.note))
            saveLog(context, log)
        }
    }

    // Marks the reminder's open occurrence as done (voice or button).
    // Also rescues an occurrence that was already marked missed when the user answers late.
    fun markDone(context: Context, reminderId: Long, how: String, fallbackTitle: String = "", fallbackAt: Long = 0L) {
        val log = loadLog(context)
        val now = System.currentTimeMillis()
        var target: LogEntry? = null
        var bestAt = Long.MIN_VALUE
        for (d in log) {
            for (e in d.entries) {
                if (e.reminderId != reminderId || e.status == DONE) continue
                if (e.at > now + 120_000L || e.at < now - 2L * 86_400_000L) continue
                // Prefer a pending entry; a missed one only wins when no pending entry is found.
                val better = target == null ||
                    (e.status == PENDING && target.status != PENDING) ||
                    (e.status == target.status && e.at > bestAt)
                if (better) {
                    target = e
                    bestAt = e.at
                }
            }
        }
        if (target == null) {
            val at = if (fallbackAt > 0L) fallbackAt else now
            val day = epochDay(at)
            val d = log.firstOrNull { it.day == day } ?: DayLog(day).also { log.add(it) }
            val e = LogEntry(reminderId, fallbackTitle.ifEmpty { "Reminder" }, at, Reminder.REPEAT_NONE, Reminder.ALERT_CALL, PENDING)
            d.entries.add(e)
            target = e
        }
        target.status = DONE
        target.how = how
        saveLog(context, log)
    }

    // Marks the open occurrence as missed (user said "not yet" and snoozed).
    fun markMissed(context: Context, reminderId: Long) {
        val log = loadLog(context)
        val now = System.currentTimeMillis()
        var target: LogEntry? = null
        for (d in log) {
            for (e in d.entries) {
                if (e.reminderId != reminderId || e.status != PENDING) continue
                if (e.at > now + 120_000L || e.at < now - 2L * 86_400_000L) continue
                if (target == null || e.at > target.at) target = e
            }
        }
        if (target != null) {
            target.status = MISSED
            target.how = HOW_VOICE
            saveLog(context, log)
        }
    }

    // Keys ("reminderId:day") of missed entries already brought over to today.
    fun carriedKeys(context: Context): Set<String> {
        val raw = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY_CARRIED, "") ?: ""
        return raw.split("|").filter { it.isNotEmpty() }.toSet()
    }

    fun markCarried(context: Context, key: String) {
        val current = carriedKeys(context)
        if (current.contains(key)) return
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putString(KEY_CARRIED, (current + key).joinToString("|"))
            .apply()
    }

    fun entriesFor(context: Context, day: Long): List<LogEntry> {
        sync(context)
        val today = today()
        return when {
            day > today -> ReminderStore.load(context)
                .filter { it.enabled && epochDay(it.at) == day }
                .sortedBy { it.at }
                .map { LogEntry(it.id, it.title, it.at, it.repeat, it.alertType, PENDING, note = it.note) }
            else -> loadLog(context).firstOrNull { it.day == day }?.entries?.sortedBy { it.at } ?: emptyList()
        }
    }

    fun logFor(context: Context, day: Long): DayLog? {
        sync(context)
        return loadLog(context).firstOrNull { it.day == day }
    }

    fun setDayNote(context: Context, day: Long, note: String) {
        val log = loadLog(context)
        val d = log.firstOrNull { it.day == day } ?: DayLog(day).also { log.add(it) }
        d.dayNote = note.trim()
        saveLog(context, log)
    }

    fun sealNote(context: Context, fromDay: Long, text: String, openDay: Long) {
        val log = loadLog(context)
        val d = log.firstOrNull { it.day == fromDay } ?: DayLog(fromDay).also { log.add(it) }
        d.sealedNote = text.trim()
        d.sealedOpenDay = openDay
        saveLog(context, log)
    }

    // ---- chapters, relics, stats ----

    fun relics(context: Context): List<String> {
        val raw = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY_RELICS, "") ?: ""
        return raw.split("|").filter { it.isNotEmpty() }
    }

    fun addRelic(context: Context, name: String) {
        if (name.isEmpty()) return
        val current = relics(context)
        if (current.contains(name)) return
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putString(KEY_RELICS, (current + name).joinToString("|"))
            .apply()
    }

    fun stats(context: Context): TrailStats {
        sync(context)
        val start = startDay(context)
        val today = today()
        val byDay = loadLog(context).associateBy { it.day }
        var done = 0
        var missed = 0
        var run = 0
        var best = 0
        var allDone = 0
        var d = start
        while (d <= today) {
            val entries = byDay[d]?.entries.orEmpty()
            done += entries.count { it.status == DONE }
            missed += entries.count { it.status == MISSED }
            val ok = entries.isNotEmpty() && entries.all { it.status == DONE }
            if (ok) {
                allDone++
                run++
                if (run > best) best = run
            } else if (entries.any { it.status == MISSED }) {
                run = 0
            }
            d++
        }
        return TrailStats((today - start + 1).toInt().coerceAtLeast(1), done, missed, best, allDone)
    }

    // Adds the chapter's relic when its gate day is reached (day 15, 30, 45...).
    fun claimGateRelic(context: Context, dayNumber: Int) {
        if (dayNumber <= 0 || dayNumber % CHAPTER_DAYS != 0) return
        val chapter = chapterFor(chapterIndex(dayNumber))
        addRelic(context, chapter.relic)
    }
}
