package com.avatar1dev.remember

import java.util.Calendar
import java.util.Locale

// What the voice sheet heard, before the reminder sheet opens.
data class ParsedReminder(
    val title: String,
    val at: Long,
    val repeat: Int,
    val alertType: String,
    val hasTime: Boolean
)

// Turns "remind me to call mom tomorrow at 7 pm" into a reminder, and understands
// "done" / "not yet" on the call screen. Pure Kotlin, no Android imports.
object ReminderParser {
    const val CHECK_DONE = "done"
    const val CHECK_NOT_YET = "not_yet"
    const val CHECK_SNOOZE = "snooze"

    private val NUMBER_WORDS = mapOf(
        "a" to 1, "an" to 1, "one" to 1, "two" to 2, "three" to 3, "four" to 4, "five" to 5,
        "six" to 6, "seven" to 7, "eight" to 8, "nine" to 9, "ten" to 10, "fifteen" to 15,
        "twenty" to 20, "thirty" to 30, "forty" to 40, "fifty" to 50, "sixty" to 60
    )

    private val WEEKDAYS = mapOf(
        "sunday" to Calendar.SUNDAY, "sun" to Calendar.SUNDAY,
        "monday" to Calendar.MONDAY, "mon" to Calendar.MONDAY,
        "tuesday" to Calendar.TUESDAY, "tue" to Calendar.TUESDAY, "tues" to Calendar.TUESDAY,
        "wednesday" to Calendar.WEDNESDAY, "wed" to Calendar.WEDNESDAY,
        "thursday" to Calendar.THURSDAY, "thu" to Calendar.THURSDAY, "thur" to Calendar.THURSDAY,
        "thurs" to Calendar.THURSDAY,
        "friday" to Calendar.FRIDAY, "fri" to Calendar.FRIDAY,
        "saturday" to Calendar.SATURDAY, "sat" to Calendar.SATURDAY
    )

    private val WD = "sunday|sun|monday|mon|tuesday|tues|tue|wednesday|wed|thursday|thurs|thur|thu|friday|fri|saturday|sat"
    private val NUM = "(?:\\d+|a|an|one|two|three|four|five|six|seven|eight|nine|ten|fifteen|twenty|thirty|forty|fifty|sixty)"

    private val RE_EVERY_DAY = Regex("\\b(?:every\\s*day|everyday|each\\s+day|daily)\\b")
    private val RE_EVERY_WEEKDAY = Regex("\\b(?:every\\s+weekday|weekdays|every\\s+week\\s*day|on\\s+weekdays|each\\s+weekday)\\b")
    private val RE_EVERY_WEEK = Regex("\\b(?:every\\s+week|each\\s+week|weekly|once\\s+a\\s+week)\\b")
    private val RE_EVERY_WD = Regex("\\b(?:every|each)\\s+(" + WD + ")\\b")
    private val RE_ON_WD = Regex("\\b(?:on|next|this|coming)\\s+(" + WD + ")\\b")
    private val RE_IN_HOURS = Regex("\\bin\\s+(" + NUM + ")\\s*(?:hours?|hrs?|h)\\b")
    private val RE_IN_MINUTES = Regex("\\bin\\s+(" + NUM + ")\\s*(?:minutes?|mins?|m)\\b")
    private val RE_IN_SECONDS = Regex("\\bin\\s+(" + NUM + ")\\s*(?:seconds?|secs?|s)\\b")
    private val RE_HALF_HOUR = Regex("\\bin\\s+half\\s+an?\\s+hour\\b")
    private val RE_AMPM = Regex("\\b(?:at\\s+)?(\\d{1,2})(?:[:.](\\d{2}))?\\s*(a\\.?m\\.?|p\\.?m\\.?)\\b")
    private val RE_AT_HM = Regex("\\b(?:at\\s+)?(\\d{1,2})[:.](\\d{2})\\b")
    private val RE_AT_H = Regex("\\bat\\s+(\\d{1,2})\\b")
    private val RE_TOMORROW = Regex("\\b(?:tomorrow|tmrw|tmr)\\b")
    private val RE_TODAY = Regex("\\b(?:today)\\b")
    private val RE_TONIGHT = Regex("\\b(?:tonight|this\\s+evening)\\b")
    private val RE_THIS_MORNING = Regex("\\b(?:this\\s+morning)\\b")
    private val RE_THIS_AFTERNOON = Regex("\\b(?:this\\s+afternoon)\\b")
    private val RE_NOON = Regex("\\b(?:at\\s+)?noon\\b")
    private val RE_MIDNIGHT = Regex("\\b(?:at\\s+)?midnight\\b")
    private val RE_ALARM = Regex("\\b(?:alarm|wake\\s+me(?:\\s+up)?|wake\\s+up)\\b")
    private val RE_NOTIFY = Regex("\\b(?:notify|notification)\\b")

    private val FILLERS = listOf(
        Regex("^\\s*(?:please|hey|ok|okay|remember|remember\\s+to)\\s+"),
        Regex("^\\s*(?:can\\s+you|could\\s+you|would\\s+you|i\\s+want\\s+you\\s+to|i\\s+need\\s+you\\s+to)\\s+"),
        Regex("^\\s*(?:remind\\s+me(?:\\s+(?:to|that|about))?|set\\s+(?:a|an|up)?\\s*(?:a|an)?\\s*(?:reminder|alarm)(?:\\s+(?:to|for|about))?|add\\s+(?:a|an)?\\s*(?:reminder|alarm)(?:\\s+(?:to|for|about))?|create\\s+(?:a|an)?\\s*(?:reminder|alarm)(?:\\s+(?:to|for|about))?|new\\s+(?:reminder|alarm)(?:\\s+(?:to|for))?|put\\s+(?:a|an)?\\s*(?:reminder|alarm)(?:\\s+(?:to|for))?)\\s+")
    )

    fun parse(text: String, now: Long = System.currentTimeMillis()): ParsedReminder {
        val raw = text.trim()
        val s = raw.lowercase(Locale.ROOT)
        var work = s

        fun cut(re: Regex): MatchResult? {
            val m = re.find(work) ?: return null
            work = work.replaceRange(m.range, " ")
            return m
        }

        fun cutAll(re: Regex) {
            work = re.replace(work, " ")
        }

        fun numberOf(word: String): Int = word.toIntOrNull() ?: NUMBER_WORDS[word] ?: 0

        // ---- alert type ----
        var alert = Reminder.ALERT_CALL
        if (RE_ALARM.containsMatchIn(work)) {
            alert = Reminder.ALERT_ALARM
            cutAll(RE_ALARM)
        } else if (RE_NOTIFY.containsMatchIn(work)) {
            alert = Reminder.ALERT_NOTIFY
            cutAll(RE_NOTIFY)
        }

        // ---- repeat + weekday ----
        var repeat = Reminder.REPEAT_NONE
        var targetWeekday: Int? = null
        if (cut(RE_EVERY_WEEKDAY) != null) {
            repeat = Reminder.REPEAT_WEEKDAYS
        } else if (cut(RE_EVERY_DAY) != null) {
            repeat = Reminder.REPEAT_DAILY
        } else {
            val mWd = cut(RE_EVERY_WD)
            if (mWd != null) {
                repeat = Reminder.REPEAT_WEEKLY
                targetWeekday = WEEKDAYS[mWd.groupValues[1]]
            } else if (cut(RE_EVERY_WEEK) != null) {
                repeat = Reminder.REPEAT_WEEKLY
            }
        }
        if (targetWeekday == null) {
            val mOn = cut(RE_ON_WD)
            if (mOn != null) targetWeekday = WEEKDAYS[mOn.groupValues[1]]
        }

        // ---- time ----
        var hasTime = false
        var relativeMs = 0L
        var hour = -1
        var minute = 0
        var explicitMeridiem = 0 // 0 none, 1 am, 2 pm

        // relative: "in 10 minutes", "in an hour", "in 1 hour 30 minutes"
        var rel = false
        if (cut(RE_HALF_HOUR) != null) {
            relativeMs += 30L * 60_000L
            rel = true
        }
        cut(RE_IN_HOURS)?.let {
            relativeMs += numberOf(it.groupValues[1]) * 3_600_000L
            rel = true
        }
        cut(RE_IN_MINUTES)?.let {
            relativeMs += numberOf(it.groupValues[1]) * 60_000L
            rel = true
        }
        cut(RE_IN_SECONDS)?.let {
            relativeMs += numberOf(it.groupValues[1]) * 1000L
            rel = true
        }
        if (rel) hasTime = true

        val mAmPm = RE_AMPM.find(work)
        if (mAmPm != null) {
            val h = mAmPm.groupValues[1].toIntOrNull() ?: 0
            val m = mAmPm.groupValues[2].toIntOrNull() ?: 0
            if (relativeMs == 0L && h in 1..12 && m in 0..59) {
                hour = h
                minute = m
                explicitMeridiem = if (mAmPm.groupValues[3].startsWith("p")) 2 else 1
                hasTime = true
            }
            work = work.replaceRange(mAmPm.range, " ")
        }
        if (hour < 0) {
            val mHm = cut(RE_AT_HM)
            if (mHm != null) {
                val h = mHm.groupValues[1].toIntOrNull() ?: -1
                val m = mHm.groupValues[2].toIntOrNull() ?: 0
                if (relativeMs == 0L && h in 0..23 && m in 0..59) {
                    hour = h
                    minute = m
                    hasTime = true
                }
            }
        }
        if (hour < 0) {
            val mH = cut(RE_AT_H)
            if (mH != null) {
                val h = mH.groupValues[1].toIntOrNull() ?: -1
                if (relativeMs == 0L && h in 1..24) {
                    hour = if (h == 24) 0 else h
                    minute = 0
                    hasTime = true
                }
            }
        }
        if (cut(RE_TONIGHT) != null) {
            if (!hasTime) {
                hour = 20
                minute = 0
                hasTime = true
            } else if (explicitMeridiem == 0 && hour in 1..11) {
                explicitMeridiem = 2
            }
        }
        if (cut(RE_THIS_MORNING) != null && !hasTime) {
            hour = 8; minute = 0; hasTime = true
        }
        if (cut(RE_THIS_AFTERNOON) != null) {
            if (!hasTime) {
                hour = 14; minute = 0; hasTime = true
            } else if (explicitMeridiem == 0 && hour in 1..11) {
                explicitMeridiem = 2
            }
        }
        if (cut(RE_NOON) != null && !hasTime) {
            hour = 12; minute = 0; hasTime = true
        }
        if (cut(RE_MIDNIGHT) != null && !hasTime) {
            hour = 0; minute = 0; hasTime = true
        }

        // ---- day words ----
        var dayOffset = 0
        var midnightTonight = false
        if (cut(RE_TOMORROW) != null) dayOffset = 1
        if (cut(RE_TODAY) != null && dayOffset == 0) dayOffset = 0

        // ---- compute the time ----
        val nowCal = Calendar.getInstance().apply { timeInMillis = now }
        val at: Long
        if (relativeMs > 0L) {
            at = now + relativeMs
        } else {
            val cal = Calendar.getInstance().apply {
                timeInMillis = now
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }
            if (hasTime) {
                cal.add(Calendar.DAY_OF_YEAR, dayOffset)
                if (explicitMeridiem == 1 && hour == 12) hour = 0
                if (explicitMeridiem == 2 && hour in 1..11) hour += 12
                cal.set(Calendar.HOUR_OF_DAY, hour.coerceIn(0, 23))
                cal.set(Calendar.MINUTE, minute.coerceIn(0, 59))

                if (targetWeekday != null) {
                    // Move to the next matching weekday (today only if the time is still ahead).
                    var guard = 0
                    while ((cal.get(Calendar.DAY_OF_WEEK) != targetWeekday || cal.timeInMillis <= now + 30_000L) && guard < 400) {
                        cal.add(Calendar.DAY_OF_YEAR, 1)
                        guard++
                    }
                } else if (repeat == Reminder.REPEAT_WEEKDAYS) {
                    while (cal.get(Calendar.DAY_OF_WEEK) == Calendar.SATURDAY ||
                        cal.get(Calendar.DAY_OF_WEEK) == Calendar.SUNDAY ||
                        cal.timeInMillis <= now + 30_000L
                    ) {
                        cal.add(Calendar.DAY_OF_YEAR, 1)
                    }
                } else if (explicitMeridiem == 0 && hour in 1..11 && dayOffset == 0) {
                    // "at 7" with no am/pm: today at 7 if still ahead, else 19:00 if still ahead, else 7 tomorrow.
                    if (cal.timeInMillis <= now + 30_000L) {
                        val evening = (cal.clone() as Calendar).apply { add(Calendar.HOUR_OF_DAY, 12) }
                        if (evening.timeInMillis > now + 30_000L) {
                            cal.timeInMillis = evening.timeInMillis
                        } else {
                            val nextMorning = (cal.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, 1) }
                            cal.timeInMillis = nextMorning.timeInMillis
                        }
                    }
                } else if (cal.timeInMillis <= now + 30_000L) {
                    cal.add(Calendar.DAY_OF_YEAR, if (repeat == Reminder.REPEAT_WEEKLY) 7 else 1)
                    if (repeat == Reminder.REPEAT_WEEKDAYS) {
                        while (cal.get(Calendar.DAY_OF_WEEK) == Calendar.SATURDAY ||
                            cal.get(Calendar.DAY_OF_WEEK) == Calendar.SUNDAY
                        ) {
                            cal.add(Calendar.DAY_OF_YEAR, 1)
                        }
                    }
                }
                at = cal.timeInMillis
            } else {
                // No time heard: round up to the next minute.
                val next = (now / 60_000L + 1L) * 60_000L
                at = next
            }
        }

        // ---- title ----
        var title = work
        for (re in FILLERS) {
            var guard = 0
            while (guard < 4 && re.containsMatchIn(title)) {
                title = re.replace(title, "")
                guard++
            }
        }
        title = title
            .replace(Regex("\\b(?:please|kindly|for me|ok|okay|hey)\\b"), " ")
            .replace(Regex("[\\s,.;:!?]+"), " ")
            .trim()
        title = title.replace(Regex("^(?:at|on|for|to|by|in|about|that|and|the)\\s+"), "")
        title = title.replace(Regex("\\s+(?:at|on|for|to|by|in|and|the)$"), "")
        title = title.trim().trim(',', '.', ';', ':', '-', ' ')
        if (title.isEmpty()) title = "Reminder"
        title = title.substring(0, 1).uppercase(Locale.ROOT) + title.substring(1)

        return ParsedReminder(title, at, repeat, alert, hasTime)
    }

    // Understands what the user said on the call screen after the reminder was read out.
    // Returns CHECK_DONE, CHECK_NOT_YET (snooze), CHECK_SNOOZE (snooze), or null when unsure.
    fun matchCheckIn(text: String): String? {
        val s = text.lowercase(Locale.ROOT).trim()
        if (s.isEmpty()) return null
        val words = Regex("[a-z']+").findAll(s).map { it.value }.toList()
        if (words.isEmpty()) return null

        // Negatives first, so "not done" never counts as "done".
        val softNo = listOf(
            "not yet", "not done", "not now", "not complete", "not completed", "not finished",
            "haven't", "havent", "have not", "didn't", "didnt", "did not", "no", "nope", "nah",
            "later", "wait", "remind me", "in a while", "in a bit", "not right now", "hold on",
            "after", "busy", "can't", "cant", "cannot"
        )
        for (p in softNo) {
            if (p.contains(" ")) {
                if (s.contains(p)) return CHECK_NOT_YET
            } else if (words.contains(p)) {
                return CHECK_NOT_YET
            }
        }
        if (s.contains("snooze") || s.contains("snoozed")) return CHECK_SNOOZE

        val yes = listOf(
            "done", "did", "finished", "complete", "completed", "yes", "yep", "yeah", "yup",
            "yup", "alright", "sure", "ok", "okay", "dun", "already", "checked"
        )
        for (w in words) {
            if (yes.contains(w)) return CHECK_DONE
        }
        if (s.contains("did it") || s.contains("all done") || s.contains("taken care")) return CHECK_DONE
        return null
    }
}
