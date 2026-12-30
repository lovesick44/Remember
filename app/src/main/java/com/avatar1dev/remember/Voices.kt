package com.avatar1dev.remember

import android.speech.tts.TextToSpeech
import android.speech.tts.Voice
import java.util.Locale

// One real voice of the text-to-speech engine on the phone.
// studio = one of the Android 17 GenAI (ML Kit) voices, shown only when the engine lists them.
data class RealVoice(
    val name: String,
    val gender: String,
    val label: String,
    val online: Boolean,
    val studio: Boolean = false,
    val localeLabel: String = ""
) {
    val isFemale: Boolean get() = gender == "Female"
}

// Real caller voices from the text-to-speech engine on the phone.
// Android has no gender field on a voice, so the voice name tells the gender.
// Google does not publish official persona names, so a friendly caller name is mapped
// from the engine's speaker code. A voice is never made by changing pitch or speed.
object Voices {

    // Friendly caller names for real Google Speech Services speaker codes.
    // Key: speaker code + "|" + gender.
    private val PERSONAS: Map<String, String> = mapOf(
        // en-US
        "iob|Female" to "Bella",
        "iog|Female" to "Amanda",
        "iol|Male" to "David",
        "iom|Male" to "Ethan",
        "sfg|Female" to "Fiona",
        "sfg|Male" to "Finn",
        "tpc|Female" to "Grace",
        "tpd|Male" to "Henry",
        "tpf|Female" to "Ivy",
        // en-GB
        "gba|Female" to "Alice",
        "gbb|Male" to "Arthur",
        "gbc|Female" to "Beatrice",
        "gbd|Male" to "Charles",
        "rjs|Male" to "Edward",
        // en-IN
        "ena|Female" to "Ananya",
        "enb|Male" to "Arjun",
        "enc|Female" to "Diya",
        "end|Male" to "Rohan",
        "ene|Male" to "Vivaan",
        // en-CA / en-IE
        "cae|Male" to "Connor",
        "ieb|Male" to "Liam"
    )

    // Android 17 GenAI Studio voices (ML Kit GenAI Text to Speech). Key: starNN.
    // Studio voices are only listed by the engine on supported phones.
    private val STUDIO: Map<String, Pair<String, String>> = mapOf(
        "star02" to ("Meera" to "Female"),
        "star04" to ("Kabir" to "Male"),
        "star05" to ("Raghav" to "Male"),
        "star08" to ("Sana" to "Female"),
        "star11" to ("Dev" to "Male"),
        "star12" to ("Tara" to "Female"),
        "star13" to ("Aditya" to "Male"),
        "star16" to ("Nisha" to "Female")
    )

    // Speaker codes of Google Speech Services voices.
    private val MALE_CODES = setOf(
        "end", "ene", "gbb", "gbd", "rjs", "iol", "iom", "tpd", "hid", "hie", "ptd", "ieb", "cae"
    )
    private val FEMALE_CODES = setOf(
        "ena", "enc", "gba", "gbc", "gbg", "fis", "sfg", "iob", "iog", "tpc", "tpf", "hia", "hic",
        "cfn", "afs", "pte"
    )

    // Fallback caller names for real voices whose speaker code is not in the persona list.
    private val MALE_NAMES = listOf(
        "Aarav", "Vikram", "Ishaan", "Karan", "Veer", "Siddharth", "Nikhil", "Yash", "Manav", "Dhruv",
        "Aryan", "Rudra", "Om", "Kunal", "Rehan", "Samar", "Kiaan", "Madhav", "Nakul", "Pranav"
    )
    private val FEMALE_NAMES = listOf(
        "Meera", "Kavya", "Priya", "Riya", "Aisha", "Ishita", "Sneha", "Anika", "Pooja", "Neha",
        "Shruti", "Mira", "Lavanya", "Zoya", "Divya", "Avni", "Charu", "Ira", "Myra", "Ruhi"
    )
    private val OTHER_NAMES = listOf(
        "Ari", "Kai", "Zara", "Rey", "Nova", "Ira", "Neel", "Ovi", "Sia", "Rumi",
        "Taj", "Indie", "Lumi", "Noor", "Veda", "Kiran", "Avi", "Sami", "Rae", "Juno"
    )

    private val CODE_REGEX = Regex("-x-([a-z]{3})")
    private val STUDIO_REGEX = Regex("star(\\d{2})")

    // "English (India)" style label for a voice locale.
    fun localeLabel(locale: Locale): String {
        val lang = locale.displayLanguage.ifEmpty { locale.language }
        val country = locale.displayCountry.ifEmpty { locale.country }
        return if (country.isNotEmpty()) lang + " (" + country + ")" else lang
    }

    // Studio voice code ("star04") of a voice name, or null.
    private fun studioCodeOf(name: String): String? {
        val m = STUDIO_REGEX.find(name.lowercase(Locale.ROOT)) ?: return null
        return "star" + m.groupValues[1]
    }

    // Speaker code like "ena" from a voice name such as "en-in-x-ena-local".
    private fun speakerCodeOf(name: String): String? =
        CODE_REGEX.find(name.lowercase(Locale.ROOT))?.groupValues?.get(1)

    // "Male", "Female", or null when the name does not tell.
    fun genderOf(name: String): String? {
        val n = name.lowercase(Locale.ROOT)
        // Names like "en-us-x-sfg#male_1-local" state the gender in the name.
        if (n.contains("female") || n.contains("woman")) return "Female"
        if (n.contains("male") || n.contains("man")) return "Male"
        // Android 17 Studio voices.
        studioCodeOf(n)?.let { code -> STUDIO[code]?.let { return it.second } }
        // Samsung voices look like "en-IN-SMTm00" and "en-IN-SMTf00".
        if (Regex("smtf\\d").containsMatchIn(n)) return "Female"
        if (Regex("smtm\\d").containsMatchIn(n)) return "Male"
        val code = speakerCodeOf(n)
        if (code in MALE_CODES) return "Male"
        if (code in FEMALE_CODES) return "Female"
        return null
    }

    // Lists the real voices of the phone's engine for the current language.
    // Studio voices come first, then voices for the same country, then other accents.
    fun available(tts: TextToSpeech, locale: Locale = Locale.getDefault()): List<RealVoice> {
        val all = try {
            tts.voices?.toList().orEmpty()
        } catch (_: Exception) {
            emptyList()
        }
        val sameLanguage = all.filter { v ->
            v.locale.language.equals(locale.language, true) &&
                !v.name.contains("language", true)
        }
        if (sameLanguage.isEmpty()) return emptyList()

        // The engine can list the same speaker as "-local" and "-network".
        // Keep one copy and prefer the copy that works without internet.
        val bySpeaker = LinkedHashMap<String, Voice>()
        for (v in sameLanguage) {
            val base = v.name.lowercase(Locale.ROOT)
                .replace("-local", "")
                .replace("-network", "")
            val studio = studioCodeOf(v.name)
            val key = base + "|" + (studio?.let { STUDIO[it]?.second } ?: genderOf(v.name))
            val old = bySpeaker[key]
            if (old == null) {
                bySpeaker[key] = v
            } else if (old.isNetworkConnectionRequired && !v.isNetworkConnectionRequired) {
                bySpeaker[key] = v
            } else if (old.isNetworkConnectionRequired == v.isNetworkConnectionRequired &&
                v.quality > old.quality
            ) {
                bySpeaker[key] = v
            }
        }

        val targetLabel = localeLabel(locale)
        val usedNames = HashSet<String>()
        val poolIndex = HashMap<String, Int>()
        val result = ArrayList<RealVoice>()

        fun fallbackName(gender: String): String {
            val pool = when (gender) {
                "Male" -> MALE_NAMES
                "Female" -> FEMALE_NAMES
                else -> OTHER_NAMES
            }
            var i = poolIndex[gender] ?: 0
            while (i < pool.size * 4) {
                val base = pool[i % pool.size]
                val round = i / pool.size
                val candidate = if (round == 0) base else base + " " + (round + 1)
                i++
                if (usedNames.add(candidate)) {
                    poolIndex[gender] = i
                    return candidate
                }
            }
            poolIndex[gender] = i
            val other = "Caller " + (result.size + 1)
            usedNames.add(other)
            return other
        }

        // Known personas and Studio voices first so fallback names never take them.
        val pending = bySpeaker.values.sortedWith(
            compareBy<Voice> { if (studioCodeOf(it.name) != null) 0 else 1 }
                .thenBy { if (localeLabel(it.locale) == targetLabel) 0 else 1 }
                .thenBy { it.isNetworkConnectionRequired }
                .thenByDescending { it.quality }
                .thenBy { it.name.lowercase(Locale.ROOT) }
        )
        val mapped = ArrayList<Pair<Voice, RealVoice>>()
        val unmapped = ArrayList<Voice>()
        for (v in pending) {
            val studio = studioCodeOf(v.name)?.let { STUDIO[it] }
            if (studio != null) {
                usedNames.add(studio.first)
                mapped += v to RealVoice(v.name, studio.second, studio.first, v.isNetworkConnectionRequired, true, localeLabel(v.locale))
                continue
            }
            val gender = genderOf(v.name) ?: ""
            val code = speakerCodeOf(v.name)
            val persona = if (code != null && gender.isNotEmpty()) PERSONAS[code + "|" + gender] else null
            if (persona != null) {
                usedNames.add(persona)
                mapped += v to RealVoice(v.name, gender, persona, v.isNetworkConnectionRequired, false, localeLabel(v.locale))
            } else {
                unmapped += v
            }
        }
        for (v in unmapped) {
            val gender = genderOf(v.name) ?: ""
            val name = fallbackName(gender)
            mapped += v to RealVoice(v.name, gender, name, v.isNetworkConnectionRequired, false, localeLabel(v.locale))
        }

        // Studio voices, then voices for the phone's country, then other accents.
        val ordered = mapped.sortedWith(
            compareBy<Pair<Voice, RealVoice>> { if (it.second.studio) 0 else 1 }
                .thenBy { if (it.second.studio) 0 else if (it.second.localeLabel == targetLabel) 1 else 2 }
                .thenBy { it.second.online }
                .thenBy { it.second.label.lowercase(Locale.ROOT) }
        )
        for (p in ordered) result += p.second
        return result
    }

    // Sets the chosen real voice on the engine. Returns false when the voice is not
    // on this phone and the engine used its default voice instead.
    fun apply(tts: TextToSpeech, voiceName: String, isFemale: Boolean): Boolean {
        try {
            val voices = try {
                tts.voices?.toList().orEmpty()
            } catch (_: Exception) {
                emptyList()
            }
            val wanted = voiceName.takeIf { it.isNotEmpty() }
                ?.let { name -> voices.firstOrNull { it.name == name } }
            val locale = Locale.getDefault()
            val sameGender = if (wanted == null) {
                val gender = if (isFemale) "Female" else "Male"
                voices.filter {
                    it.locale.language.equals(locale.language, true) && genderOf(it.name) == gender
                }.sortedBy { it.isNetworkConnectionRequired }.firstOrNull()
            } else {
                null
            }
            val chosen = wanted ?: sameGender
            // No pitch or speed change: every voice keeps its real sound.
            tts.setPitch(1f)
            tts.setSpeechRate(1f)
            if (chosen != null) {
                return tts.setVoice(chosen) == TextToSpeech.SUCCESS
            }
            tts.language = locale
        } catch (_: Exception) {
        }
        return false
    }

}
