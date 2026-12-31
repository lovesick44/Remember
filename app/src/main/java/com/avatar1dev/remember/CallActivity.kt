package com.avatar1dev.remember

import android.Manifest
import android.animation.ObjectAnimator
import android.animation.PropertyValuesHolder
import android.animation.ValueAnimator
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.res.ColorStateList
import android.content.res.Configuration
import android.graphics.Color
import android.media.Ringtone
import android.media.RingtoneManager
import android.os.Build
import android.os.Bundle
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.view.View
import android.view.WindowManager
import android.view.animation.AccelerateDecelerateInterpolator
import android.widget.ImageView
import android.widget.TextView
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.app.NotificationCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import java.util.Locale

// Incoming reminder call screen. Reminder.ALERT_CALL rings like a phone call and speaks after Answer.
// After speaking, it listens for "Done" or "Not yet" (when Voice check-in is on), and logs the
// answer on today's stone in the Old Road. Reminder.ALERT_ALARM shows Dismiss / Snooze right away.
class CallActivity : AppCompatActivity() {
    private var ringtone: Ringtone? = null
    private var vibrator: Vibrator? = null
    private var glowAnim: ObjectAnimator? = null
    private var outerGlowAnim: ObjectAnimator? = null
    private var tts: TextToSpeech? = null
    private var ttsReady = false
    private var pendingSpeak: String? = null
    private var reminderId: Long = 0L
    private var title: String = ""
    private var voiceName: String = ""
    private var voiceFemale: Boolean = false
    private var alarmMode: Boolean = false
    private var fired: Reminder? = null

    private var bound = false

    // Spoken check-in after the reminder was read out.
    private var answered = false
    private var checkinActive = false
    private var checkinRetries = 0
    private var micAsked = false
    private var checkinHelper: VoiceHelper? = null

    private val micPermission = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (answered && !alarmMode && !isFinishing) {
            if (granted) {
                startCheckIn()
            } else if (!checkinActive) {
                setStatus(R.string.call_status_tap_buttons)
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        applyEdgeToEdgeFullscreen()
        setContentView(R.layout.activity_call)
        applyContentInsets()

        // The reminder has fired. Move a repeating reminder to its next time,
        // or remove a one-time reminder. If it was already handled, close.
        if (!bindIntent(intent)) {
            cancelNotificationById(intent.getLongExtra(EXTRA_ID, 0L))
            finish()
            return
        }
        bound = true
        if (intent.getBooleanExtra(EXTRA_DECLINE, false)) {
            // Declined straight from the notification: no call screen, no ringtone.
            cancelNotification()
            finish()
            return
        }
        updateCallUi()

        tts = TextToSpeech(this) { status ->
            if (status == TextToSpeech.SUCCESS) {
                ttsReady = true
                tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                    override fun onStart(utteranceId: String?) {}

                    override fun onDone(utteranceId: String?) {
                        if (isPartialSpeech(utteranceId)) return
                        runOnUiThread { onReminderSpoken() }
                    }

                    @Deprecated("Deprecated in Java")
                    override fun onError(utteranceId: String?) {
                        if (isPartialSpeech(utteranceId)) return
                        runOnUiThread { onReminderSpoken() }
                    }

                    override fun onError(utteranceId: String?, errorCode: Int) {
                        if (isPartialSpeech(utteranceId)) return
                        runOnUiThread { onReminderSpoken() }
                    }
                })
                runOnUiThread {
                    // First call and no voice picked yet: use the first real voice on the phone.
                    if (voiceName.isEmpty()) {
                        val first = Voices.available(tts!!, Locale.getDefault()).firstOrNull()
                        if (first != null) {
                            voiceName = first.name
                            voiceFemale = first.isFemale
                            AppPrefs.setVoice(this, voiceName, voiceFemale)
                            updateCallUi()
                        }
                    }
                    pendingSpeak?.let {
                        speakNow(it)
                        pendingSpeak = null
                    }
                }
            }
        }

        findViewById<View>(R.id.answerButton).setOnClickListener { answer() }
        findViewById<View>(R.id.declineButton).setOnClickListener {
            cancelNotification()
            stopRinging()
            finish()
        }
        findViewById<View>(R.id.doneButton).setOnClickListener { completeDone(TrailStore.HOW_BUTTON) }
        findViewById<View>(R.id.snoozeButton).setOnClickListener { snooze() }

        if (alarmMode) {
            enterAlarmMode()
            startRinging()
        } else if (intent.getBooleanExtra(EXTRA_ANSWER, false)) {
            answer(animate = false)
        } else {
            startRinging()
        }
    }

    override fun onStart() {
        super.onStart()
        // The call screen is on show, so the notification is removed: the same reminder
        // must not appear as a banner on top of the call screen.
        if (bound) cancelNotification()
    }

    override fun onStop() {
        super.onStop()
        // The user left the call screen while it is still ringing: leave one notification in the bar
        // so the call can be answered or declined from there. onStart removes it again.
        if (bound && !isFinishing && !answered) postNotification()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        val newId = intent.getLongExtra(EXTRA_ID, 0L)
        // Notification taps and buttons for the call that is already on this screen.
        if (bound && newId == reminderId) {
            if (intent.getBooleanExtra(EXTRA_DECLINE, false)) {
                cancelNotification()
                stopRinging()
                finish()
            } else if (intent.getBooleanExtra(EXTRA_ANSWER, false) && !answered && !alarmMode) {
                cancelNotification()
                answer(animate = false)
            } else {
                cancelNotification()
            }
            return
        }
        if (!bindIntent(intent)) return
        stopRinging()
        tts?.stop()
        resetToIncoming()
        if (intent.getBooleanExtra(EXTRA_DECLINE, false)) {
            cancelNotification()
            finish()
            return
        }
        updateCallUi()
        if (alarmMode) {
            enterAlarmMode()
            startRinging()
        } else if (intent.getBooleanExtra(EXTRA_ANSWER, false)) {
            answer(animate = false)
        } else {
            startRinging()
        }
    }

    private fun applyEdgeToEdgeFullscreen() {
        WindowCompat.setDecorFitsSystemWindows(window, false)
        window.statusBarColor = Color.TRANSPARENT
        window.navigationBarColor = Color.TRANSPARENT
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            window.attributes = window.attributes.apply {
                layoutInDisplayCutoutMode =
                    WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
            }
        }
        val night = (resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) ==
            Configuration.UI_MODE_NIGHT_YES
        val controller = WindowCompat.getInsetsController(window, window.decorView)
        controller.isAppearanceLightStatusBars = !night
        controller.isAppearanceLightNavigationBars = !night
    }

    private fun applyContentInsets() {
        val content = findViewById<View>(R.id.callContent)
        val baseStart = content.paddingStart
        val baseTop = content.paddingTop
        val baseEnd = content.paddingEnd
        val baseBottom = content.paddingBottom

        ViewCompat.setOnApplyWindowInsetsListener(content) { _, insets ->
            val bars = insets.getInsets(
                WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.displayCutout()
            )
            content.setPaddingRelative(
                baseStart + bars.left,
                baseTop + bars.top,
                baseEnd + bars.right,
                baseBottom + bars.bottom
            )
            insets
        }
    }

    private fun bindIntent(intent: Intent): Boolean {
        reminderId = intent.getLongExtra(EXTRA_ID, 0L)
        title = intent.getStringExtra(EXTRA_TITLE) ?: getString(R.string.default_reminder_title)
        // Read the alert type before consume() removes or advances the reminder.
        val found = ReminderStore.find(this, reminderId)
        fired = found
        val alert = found?.alertType
            ?: intent.getStringExtra(EXTRA_ALERT)
            ?: Reminder.ALERT_CALL
        alarmMode = alert == Reminder.ALERT_ALARM
        if (!ReminderFire.consume(this, reminderId)) return false

        // Put this occurrence on today's stone in the Old Road.
        TrailStore.sync(this)
        val ringing = found
        if (ringing != null) {
            val snoozed = ringing.snoozeAt > 0L
            val at = if (snoozed && TrailStore.epochDay(ringing.at) != TrailStore.today()) {
                System.currentTimeMillis()
            } else {
                ringing.at
            }
            TrailStore.logOccurrence(this, ringing, at)
        } else {
            TrailStore.logOccurrence(
                this,
                Reminder(reminderId, title, System.currentTimeMillis(), alertType = alert)
            )
        }
        return true
    }

    private fun updateCallUi() {
        voiceName = AppPrefs.voiceName(this)
        voiceFemale = AppPrefs.voiceFemale(this)
        val avatar = findViewById<ImageView>(R.id.callerAvatar)
        avatar.setImageResource(Avatars.iconFor(voiceFemale))
        avatar.backgroundTintList = ColorStateList.valueOf(
            Avatars.colorFor(voiceFemale, Avatars.seedFor(title, reminderId))
        )
        findViewById<TextView>(R.id.callerName).setText(R.string.app_name)
        findViewById<TextView>(R.id.reminderText).text = title
        findViewById<TextView>(R.id.callSubtitle).setText(
            if (alarmMode) R.string.alarm_subtitle else R.string.call_subtitle
        )
        findViewById<TextView>(R.id.doneButton).setText(
            if (alarmMode) R.string.action_dismiss else R.string.action_done
        )
    }

    // Alarms do not need to be answered: show Dismiss / Snooze 10 min straight away.
    private fun enterAlarmMode() {
        findViewById<View>(R.id.incomingButtons).visibility = View.GONE
        val after = findViewById<View>(R.id.afterAnswerButtons)
        after.animate().cancel()
        after.alpha = 1f
        after.translationY = 0f
        after.visibility = View.VISIBLE
        findViewById<TextView>(R.id.statusText).text = ""
        hidePip()
    }

    private fun resetToIncoming() {
        answered = false
        stopCheckIn()
        hidePip()
        val incoming = findViewById<View>(R.id.incomingButtons)
        val after = findViewById<View>(R.id.afterAnswerButtons)
        incoming.animate().cancel()
        after.animate().cancel()
        incoming.alpha = 1f
        incoming.translationY = 0f
        incoming.visibility = View.VISIBLE
        after.visibility = View.GONE
        findViewById<TextView>(R.id.statusText).text = ""
    }

    private fun answer(animate: Boolean = true) {
        cancelNotification()
        stopRinging()
        answered = true
        showPip(PipArt.MOOD_WAITING, getString(R.string.call_pip_speaking))
        val incoming = findViewById<View>(R.id.incomingButtons)
        val after = findViewById<View>(R.id.afterAnswerButtons)
        val statusText = findViewById<TextView>(R.id.statusText)
        statusText.setText(R.string.call_status_speaking)

        if (animate && ValueAnimator.areAnimatorsEnabled() && incoming.visibility == View.VISIBLE) {
            incoming.animate()
                .alpha(0f)
                .translationY(12f)
                .setDuration(160L)
                .withEndAction {
                    incoming.visibility = View.GONE
                    incoming.alpha = 1f
                    incoming.translationY = 0f
                    after.alpha = 0f
                    after.translationY = 14f
                    after.visibility = View.VISIBLE
                    after.animate()
                        .alpha(1f)
                        .translationY(0f)
                        .setDuration(220L)
                        .start()
                }
                .start()
        } else {
            incoming.visibility = View.GONE
            after.alpha = 1f
            after.translationY = 0f
            after.visibility = View.VISIBLE
        }
        speak(speechText())
    }

    // What the call reads out: the reminder title, then the note if there is one.
    private fun speechText(): String {
        val n = fired?.note.orEmpty().trim()
        if (n.isEmpty()) return title.trim()
        val head = title.trim().trimEnd('.', '!', '?')
        return if (head.isEmpty()) n else head + ". " + n
    }

    // Snooze rings the same reminder again in 10 minutes instead of adding a new one.
    private fun snooze() {
        cancelNotification()
        stopRinging()
        TrailStore.markMissed(this, reminderId)
        ReminderFire.snooze(this, reminderId, fired)
        finish()
    }

    // Puts one notification back in the bar for the call that is still ringing on this screen.
    private fun postNotification() {
        val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        ensureChannel(this, nm)
        val flags = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        val alert = if (alarmMode) Reminder.ALERT_ALARM else Reminder.ALERT_CALL
        val pi = PendingIntent.getActivity(
            this, notifyId(reminderId), callIntent(this, reminderId, title, alert), flags
        )
        val declinePi = PendingIntent.getActivity(
            this, actionCode(reminderId, 2),
            callIntent(this, reminderId, title, alert).apply { putExtra(EXTRA_DECLINE, true) }, flags
        )
        val builder = NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_reminder_call)
            .setLargeIcon(Avatars.bitmap(this, voiceFemale, Avatars.seedFor(title, reminderId)))
            .setContentTitle(getString(R.string.app_name))
            .setContentText(title)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(if (alarmMode) NotificationCompat.CATEGORY_ALARM else NotificationCompat.CATEGORY_CALL)
            .setOngoing(true)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setContentIntent(pi)
        if (alarmMode) {
            builder.addAction(0, getString(R.string.action_dismiss), declinePi)
        } else {
            builder.addAction(0, getString(R.string.action_decline), declinePi)
            val answerPi = PendingIntent.getActivity(
                this, actionCode(reminderId, 1),
                callIntent(this, reminderId, title, alert).apply { putExtra(EXTRA_ANSWER, true) }, flags
            )
            builder.addAction(0, getString(R.string.action_answer), answerPi)
        }
        addFullScreen(builder, nm, pi)
        try {
            nm.notify(notifyId(reminderId), builder.build())
        } catch (_: SecurityException) {
        }
    }

    private fun speak(text: String) {
        if (ttsReady) speakNow(text) else pendingSpeak = text
    }

    // A partial chunk of a long reminder: more chunks are queued after it.
    private fun isPartialSpeech(utteranceId: String?): Boolean =
        utteranceId != null && utteranceId.startsWith(TTS_ID_PREFIX) && !utteranceId.endsWith(TTS_ID_LAST)

    private fun speakNow(text: String) {
        val engine = tts ?: return
        Voices.apply(engine, voiceName, voiceFemale)
        val spoken = text.trim().ifEmpty { getString(R.string.default_reminder_title) }
        val chunks = splitForSpeech(spoken)
        val base = TTS_ID_PREFIX + System.currentTimeMillis() + "_"
        for ((i, chunk) in chunks.withIndex()) {
            val mode = if (i == 0) TextToSpeech.QUEUE_FLUSH else TextToSpeech.QUEUE_ADD
            val id = base + if (i == chunks.lastIndex) TTS_ID_LAST else "part" + i
            engine.speak(chunk, mode, null, id)
        }
    }

    // Text-to-speech engines only read a limited length per call (about 4000 characters), and some
    // cut long text short. Long reminders are split at sentence ends, then at spaces, and queued.
    private fun splitForSpeech(text: String): List<String> {
        val max = (TextToSpeech.getMaxSpeechInputLength() - 100).coerceAtLeast(500)
        if (text.length <= max) return listOf(text)
        val out = ArrayList<String>()
        var rest = text.trim()
        while (rest.length > max) {
            val window = rest.substring(0, max)
            val sentence = maxOf(
                window.lastIndexOf(". "), window.lastIndexOf("! "), window.lastIndexOf("? "),
                window.lastIndexOf("."), window.lastIndexOf("\n")
            )
            val cut = when {
                sentence > max / 2 -> sentence + 1
                window.lastIndexOf(' ') > max / 2 -> window.lastIndexOf(' ')
                else -> max
            }
            val piece = rest.substring(0, cut).trim()
            if (piece.isNotEmpty()) out.add(piece)
            rest = rest.substring(cut).trim()
        }
        if (rest.isNotEmpty()) out.add(rest)
        return out
    }

    // ---- Done / Not yet ----

    private fun setStatus(res: Int) {
        findViewById<TextView>(R.id.statusText).setText(res)
    }

    private fun completeDone(how: String) {
        stopCheckIn()
        TrailStore.markDone(this, reminderId, how, title, 0L)
        cancelNotification()
        stopRinging()
        finish()
    }

    private fun showPip(mood: Int, line: String) {
        if (!AppPrefs.pipEnabled(this)) return
        val row = findViewById<View>(R.id.pipRow) ?: return
        row.visibility = View.VISIBLE
        findViewById<PipView>(R.id.callPip)?.mood = mood
        findViewById<TextView>(R.id.callPipLine)?.text = line
    }

    private fun hidePip() {
        findViewById<View>(R.id.pipRow)?.visibility = View.GONE
    }

    // Called when the text-to-speech engine finished reading the reminder.
    private fun onReminderSpoken() {
        if (!answered || alarmMode || isFinishing) return
        if (!AppPrefs.voiceCheckin(this)) {
            setStatus(R.string.call_status_tap_buttons)
            return
        }
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO) !=
            PackageManager.PERMISSION_GRANTED
        ) {
            setStatus(R.string.call_status_tap_buttons)
            if (!micAsked) {
                micAsked = true
                micPermission.launch(Manifest.permission.RECORD_AUDIO)
            }
            return
        }
        startCheckIn()
    }

    private fun startCheckIn() {
        if (checkinActive || !answered || alarmMode || isFinishing) return
        checkinActive = true
        checkinRetries = 0
        setStatus(R.string.checkin_listening)
        showPip(PipArt.MOOD_WAITING, getString(R.string.call_pip_listening))
        checkinHelper?.destroy()
        checkinHelper = VoiceHelper(
            this,
            onPartial = { },
            onFinal = { text -> onCheckInHeard(text) },
            onUnavailable = { onCheckInFailed(R.string.checkin_unavailable) },
            onError = { code -> onCheckInError(code) },
            onState = { }
        )
        checkinHelper?.start()
    }

    private fun stopCheckIn() {
        checkinActive = false
        checkinHelper?.destroy()
        checkinHelper = null
    }

    private fun onCheckInFailed(messageRes: Int) {
        if (!checkinActive) return
        stopCheckIn()
        setStatus(messageRes)
        if (AppPrefs.pipEnabled(this)) {
            findViewById<PipView>(R.id.callPip)?.mood = PipArt.MOOD_SHRUG
            findViewById<TextView>(R.id.callPipLine)?.text = getString(R.string.call_pip_shrug)
        }
    }

    private fun onCheckInHeard(text: String) {
        if (!checkinActive) return
        val result = ReminderParser.matchCheckIn(text)
        if (result == ReminderParser.CHECK_DONE) {
            stopCheckIn()
            completeDone(TrailStore.HOW_VOICE)
            return
        }
        if (result == ReminderParser.CHECK_NOT_YET || result == ReminderParser.CHECK_SNOOZE) {
            stopCheckIn()
            snooze()
            return
        }
        // Not sure what was said: show it and listen once more.
        findViewById<TextView>(R.id.statusText).text = getString(R.string.checkin_heard_fmt, text)
        if (checkinRetries < 2) {
            checkinRetries++
            checkinHelper?.start()
        } else {
            stopCheckIn()
            setStatus(R.string.checkin_tap_buttons)
        }
    }

    private fun onCheckInError(code: Int) {
        if (!checkinActive) return
        if ((code == SpeechRecognizer.ERROR_NO_MATCH || code == SpeechRecognizer.ERROR_SPEECH_TIMEOUT) &&
            checkinRetries < 2
        ) {
            checkinRetries++
            setStatus(R.string.checkin_didnt_hear)
            checkinHelper?.start()
            return
        }
        stopCheckIn()
        if (code == SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS) {
            setStatus(R.string.checkin_no_permission)
        } else {
            setStatus(R.string.checkin_tap_buttons)
        }
    }

    private fun startRinging() {
        startPulse()
        try {
            val kind = if (alarmMode) RingtoneManager.TYPE_ALARM else RingtoneManager.TYPE_RINGTONE
            ringtone = RingtoneManager.getRingtone(
                applicationContext,
                RingtoneManager.getDefaultUri(kind)
            )
            ringtone?.play()
        } catch (_: Exception) {
        }
        try {
            vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                (getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as VibratorManager).defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                (getSystemService(Context.VIBRATOR_SERVICE) as Vibrator)
            }
            val pattern = if (alarmMode) longArrayOf(0, 700, 500, 700, 900) else longArrayOf(0, 1000, 1000)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vibrator?.vibrate(VibrationEffect.createWaveform(pattern, 0))
            } else {
                @Suppress("DEPRECATION")
                vibrator?.vibrate(pattern, 0)
            }
        } catch (_: Exception) {
        }
    }

    private fun startPulse() {
        if (!ValueAnimator.areAnimatorsEnabled()) return
        val glow = findViewById<View>(R.id.callerGlow) ?: return
        val outer = findViewById<View>(R.id.callerGlowOuter)
        glowAnim?.cancel()
        outerGlowAnim?.cancel()

        glow.scaleX = 0.94f
        glow.scaleY = 0.94f
        glow.alpha = 0.95f
        glowAnim = ObjectAnimator.ofPropertyValuesHolder(
            glow,
            PropertyValuesHolder.ofFloat(View.SCALE_X, 0.94f, 1.16f),
            PropertyValuesHolder.ofFloat(View.SCALE_Y, 0.94f, 1.16f),
            PropertyValuesHolder.ofFloat(View.ALPHA, 0.95f, 0.3f)
        ).apply {
            duration = 1150L
            interpolator = AccelerateDecelerateInterpolator()
            repeatCount = ValueAnimator.INFINITE
            repeatMode = ValueAnimator.REVERSE
            start()
        }

        if (outer != null) {
            outer.scaleX = 0.9f
            outer.scaleY = 0.9f
            outer.alpha = 0.65f
            outerGlowAnim = ObjectAnimator.ofPropertyValuesHolder(
                outer,
                PropertyValuesHolder.ofFloat(View.SCALE_X, 0.9f, 1.32f),
                PropertyValuesHolder.ofFloat(View.SCALE_Y, 0.9f, 1.32f),
                PropertyValuesHolder.ofFloat(View.ALPHA, 0.65f, 0f)
            ).apply {
                duration = 1600L
                startDelay = 250L
                interpolator = AccelerateDecelerateInterpolator()
                repeatCount = ValueAnimator.INFINITE
                repeatMode = ValueAnimator.RESTART
                start()
            }
        }
    }

    private fun stopPulse() {
        glowAnim?.cancel()
        glowAnim = null
        outerGlowAnim?.cancel()
        outerGlowAnim = null
        findViewById<View>(R.id.callerGlow)?.apply {
            scaleX = 1f
            scaleY = 1f
            alpha = 0.8f
        }
        findViewById<View>(R.id.callerGlowOuter)?.apply {
            scaleX = 1f
            scaleY = 1f
            alpha = 0.45f
        }
    }

    private fun stopRinging() {
        stopPulse()
        try {
            ringtone?.stop()
        } catch (_: Exception) {
        }
        ringtone = null
        try {
            vibrator?.cancel()
        } catch (_: Exception) {
        }
    }

    private fun cancelNotification() {
        cancelNotificationById(reminderId)
    }

    private fun cancelNotificationById(id: Long) {
        try {
            val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            nm.cancel(notifyId(id))
        } catch (_: Exception) {
        }
    }

    override fun onDestroy() {
        checkinActive = false
        checkinHelper?.destroy()
        checkinHelper = null
        stopRinging()
        tts?.stop()
        tts?.shutdown()
        tts = null
        super.onDestroy()
    }

    companion object {
        const val EXTRA_ID = "id"
        const val EXTRA_TITLE = "title"
        const val EXTRA_ANSWER = "answer"
        const val EXTRA_DECLINE = "decline"
        const val EXTRA_ALERT = "alert"
        private const val CHANNEL_ID = "reminder_calls_v2"
        private const val TTS_ID_PREFIX = "remember_tts_"
        private const val TTS_ID_LAST = "last"

        fun notifyId(id: Long): Int = (id % Int.MAX_VALUE).toInt()

        fun actionCode(id: Long, slot: Int): Int = (notifyId(id) % 100_000_000) * 10 + slot

        private fun callIntent(context: Context, id: Long, title: String, alertType: String): Intent =
            Intent(context, CallActivity::class.java).apply {
                putExtra(EXTRA_ID, id)
                putExtra(EXTRA_TITLE, title)
                putExtra(EXTRA_ALERT, alertType)
                addFlags(
                    Intent.FLAG_ACTIVITY_NEW_TASK or
                        Intent.FLAG_ACTIVITY_CLEAR_TOP or
                        Intent.FLAG_ACTIVITY_SINGLE_TOP
                )
            }

        private fun ensureChannel(context: Context, nm: NotificationManager) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && nm.getNotificationChannel(CHANNEL_ID) == null) {
                val ch = NotificationChannel(
                    CHANNEL_ID,
                    context.getString(R.string.channel_calls_name),
                    NotificationManager.IMPORTANCE_HIGH
                )
                ch.description = context.getString(R.string.channel_calls_description)
                ch.lockscreenVisibility = Notification.VISIBILITY_PUBLIC
                // The call / alarm screen plays the ringtone and the vibration itself.
                ch.setSound(null, null)
                ch.enableVibration(false)
                nm.createNotificationChannel(ch)
            }
        }

        private fun addFullScreen(builder: NotificationCompat.Builder, nm: NotificationManager, pi: PendingIntent) {
            // Guard full-screen intent on Android 14+ when user has not granted it.
            val canFullScreen = Build.VERSION.SDK_INT < Build.VERSION_CODES.UPSIDE_DOWN_CAKE ||
                nm.canUseFullScreenIntent()
            if (canFullScreen) builder.setFullScreenIntent(pi, true)
        }

        fun start(
            context: Context,
            id: Long,
            title: String,
            alertType: String = Reminder.ALERT_CALL
        ) {
            val isAlarm = alertType == Reminder.ALERT_ALARM
            val female = AppPrefs.voiceFemale(context)
            val seed = Avatars.seedFor(title, id)
            val flags = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            val intent = callIntent(context, id, title, alertType)
            val pi = PendingIntent.getActivity(context, notifyId(id), intent, flags)
            val answerPi = PendingIntent.getActivity(
                context, actionCode(id, 1),
                callIntent(context, id, title, alertType).apply { putExtra(EXTRA_ANSWER, true) }, flags
            )
            val declinePi = PendingIntent.getActivity(
                context, actionCode(id, 2),
                callIntent(context, id, title, alertType).apply { putExtra(EXTRA_DECLINE, true) }, flags
            )

            val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            ensureChannel(context, nm)

            val builder = NotificationCompat.Builder(context, CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_stat_reminder_call)
                .setLargeIcon(Avatars.bitmap(context, female, seed))
                .setContentTitle(context.getString(R.string.app_name))
                .setContentText(title)
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setCategory(if (isAlarm) NotificationCompat.CATEGORY_ALARM else NotificationCompat.CATEGORY_CALL)
                .setOngoing(true)
                .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
                .setContentIntent(pi)

            if (isAlarm) {
                builder.addAction(0, context.getString(R.string.action_dismiss), declinePi)
            } else {
                builder.addAction(0, context.getString(R.string.action_decline), declinePi)
                builder.addAction(0, context.getString(R.string.action_answer), answerPi)
            }
            addFullScreen(builder, nm, pi)

            try {
                nm.notify(notifyId(id), builder.build())
            } catch (_: SecurityException) {
            }

            // Also try to open the call screen directly when the app is in use.
            // CallActivity.onStart removes the notification again so the reminder does not show twice.
            try {
                context.startActivity(intent)
            } catch (_: Exception) {
            }
        }
    }
}
