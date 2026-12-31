package com.avatar1dev.remember

import android.Manifest
import android.app.NotificationManager
import android.app.TimePickerDialog
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.res.ColorStateList
import android.content.res.Configuration
import android.graphics.Color
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import android.text.Spannable
import android.text.SpannableStringBuilder
import android.text.style.RelativeSizeSpan
import android.view.Gravity
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.text.InputType
import android.view.inputmethod.EditorInfo
import android.widget.FrameLayout
import android.widget.EditText
import android.graphics.Typeface
import android.util.TypedValue
import android.widget.ImageButton
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.bottomnavigation.BottomNavigationView
import com.google.android.material.bottomsheet.BottomSheetDialog
import com.google.android.material.button.MaterialButton
import com.google.android.material.button.MaterialButtonToggleGroup
import com.google.android.material.color.DynamicColors
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.materialswitch.MaterialSwitch
import com.google.android.material.snackbar.Snackbar
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

// Night Call main screen: Today (countdown + later today), All (by day), the Old Road and Settings.
class MainActivity : AppCompatActivity() {
    private lateinit var rootContainer: View
    private lateinit var homeContainer: View
    private lateinit var allContainer: View
    private lateinit var settingsContainer: View
    private lateinit var roadContainer: View
    private lateinit var listView: RecyclerView
    private lateinit var scheduleListView: RecyclerView
    private lateinit var adapter: ReminderAdapter
    private lateinit var allAdapter: ReminderAdapter
    private lateinit var emptyState: View
    private lateinit var emptyTitle: TextView
    private lateinit var emptySubtitle: TextView
    private lateinit var todayLabel: TextView
    private lateinit var nextEyebrow: TextView
    private lateinit var countdownText: TextView
    private lateinit var nextTitle: TextView
    private lateinit var nextMeta: TextView
    private lateinit var countLabel: TextView
    private lateinit var scheduleEmpty: View
    private lateinit var bottomNav: BottomNavigationView
    private lateinit var fabDock: View
    private lateinit var fabAdd: ImageButton
    private lateinit var fabMic: ImageButton
    private lateinit var callersContainer: View
    private lateinit var callerNowAvatar: ImageView
    private lateinit var callerNowName: TextView
    private lateinit var callerNowMeta: TextView
    private lateinit var callerNowPreview: View
    private lateinit var callerGroups: LinearLayout
    private lateinit var settingsGear: ImageButton
    private lateinit var settingsBack: ImageButton
    private lateinit var settingsEyebrow: TextView
    private lateinit var settingsTitle: TextView
    private lateinit var settingsHint: TextView
    private lateinit var settingsGrid: LinearLayout
    private lateinit var settingsDetail: View
    private lateinit var paneAlerts: View
    private lateinit var paneAppearance: View
    private lateinit var paneCaller: View
    private lateinit var paneCheckin: View
    private lateinit var paneTest: View
    private lateinit var paneAbout: View
    private lateinit var testCallButton: MaterialButton
    private lateinit var testNotifyButton: MaterialButton
    private lateinit var callerOpenButton: MaterialButton
    private lateinit var aboutVoiceSettingsButton: MaterialButton
    private var popupAllowed = false
    private var notifAllowed = false

    // Old Road
    private lateinit var trailMap: TrailMapView
    private lateinit var trailSubtitle: TextView
    private lateinit var statDays: TextView
    private lateinit var statDone: TextView
    private lateinit var statBest: TextView
    private lateinit var trailRelics: TextView
    private lateinit var trailChapter: TextView
    private lateinit var trailPrev: View
    private lateinit var trailNext: View
    private lateinit var trailDayTitle: TextView
    private lateinit var trailDayPill: TextView
    private lateinit var trailPip: PipView
    private lateinit var trailPipLine: TextView
    private lateinit var trailTasks: LinearLayout
    private lateinit var trailNoTasks: TextView
    private lateinit var trailNoteText: TextView
    private lateinit var trailNoteButton: TextView
    private lateinit var trailSealedTitle: TextView
    private lateinit var trailSealedText: TextView
    private lateinit var trailSealButton: View
    private lateinit var trailCarryBox: View
    private lateinit var trailCarryList: LinearLayout

    private var selectedTrailDay: Long = 0L
    private var trailChapterIndex: Int = 1
    private var voiceSheet: BottomSheetDialog? = null
    private var voiceHelper: VoiceHelper? = null
    private var voiceListening = false
    private var voiceReceived = false

    private lateinit var dynamicColorSwitch: MaterialSwitch
    private lateinit var dynamicColorSummary: TextView
    private lateinit var voiceStatus: TextView
    private lateinit var popupCard: ViewGroup
    private lateinit var popupStatus: TextView
    private lateinit var popupSettingsButton: MaterialButton
    private lateinit var popupNote: TextView
    private lateinit var notifStatus: TextView
    private lateinit var notifSettingsButton: MaterialButton
    private lateinit var versionLabel: TextView
    private lateinit var themeGroup: MaterialButtonToggleGroup
    private lateinit var themeAuto: MaterialButton
    private lateinit var themeLight: MaterialButton
    private lateinit var themeDark: MaterialButton
    private lateinit var voiceCheckinSwitch: MaterialSwitch
    private lateinit var voiceCheckinSummary: TextView
    private lateinit var pipSwitch: MaterialSwitch
    private lateinit var pipSummary: TextView

    private var currentTab = 0
    private var settingsOpen = false
    private var settingsPane = PANE_HOME
    private var settingsVersion = ""
    private val tileValues = HashMap<Int, TextView>()
    private var chosenAt: Long = 0L
    private var chosenRepeat: Int = Reminder.REPEAT_NONE
    private var chosenTimes: Int = 0
    private var chosenAlert: String = Reminder.ALERT_CALL
    private var editingId: Long? = null
    private var pendingSave: PendingSave? = null
    private var pendingDialog: BottomSheetDialog? = null
    private var nextTargetAt: Long = 0L

    private var tts: TextToSpeech? = null
    private var ttsReady = false
    private var realVoices: List<RealVoice> = emptyList()

    private val fmt = SimpleDateFormat("EEE, dd MMM, HH:mm", Locale.getDefault())
    private val clockFmt = SimpleDateFormat("HH:mm", Locale.getDefault())
    private val dayFullFmt = SimpleDateFormat("EEE, dd MMM", Locale.getDefault())
    private val dayShortFmt = SimpleDateFormat("EEE", Locale.getDefault())

    private val tickHandler = Handler(Looper.getMainLooper())
    private val ticker = object : Runnable {
        override fun run() {
            updateCountdown()
            tickHandler.postDelayed(this, 1000L)
        }
    }

    private data class PendingSave(
        val title: String,
        val at: Long,
        val repeat: Int,
        val alertType: String,
        val note: String,
        val editingId: Long?,
        val timesPerDay: Int = 0
    )

    private val notifPermission = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        val pending = pendingSave
        pendingSave = null
        if (pending != null) {
            commitSave(pending, notifyDenied = !granted)
        } else if (!granted) {
            showNotificationsOffSnackbar()
        }
    }

    private val micPermission = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            openVoiceSheet()
        } else {
            Toast.makeText(this, R.string.msg_mic_needed, Toast.LENGTH_LONG).show()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (AppPrefs.dynamicColor(this)) DynamicColors.applyToActivityIfAvailable(this)
        WindowCompat.setDecorFitsSystemWindows(window, false)
        setContentView(R.layout.activity_main)

        rootContainer = findViewById(R.id.rootContainer)
        homeContainer = findViewById(R.id.homeContainer)
        allContainer = findViewById(R.id.allContainer)
        settingsContainer = findViewById(R.id.settingsContainer)
        roadContainer = findViewById(R.id.roadContainer)
        listView = findViewById(R.id.listView)
        scheduleListView = findViewById(R.id.scheduleListView)
        emptyState = findViewById(R.id.emptyState)
        emptyTitle = findViewById(R.id.emptyTitle)
        emptySubtitle = findViewById(R.id.emptySubtitle)
        todayLabel = findViewById(R.id.todayLabel)
        nextEyebrow = findViewById(R.id.nextEyebrow)
        countdownText = findViewById(R.id.countdownText)
        nextTitle = findViewById(R.id.nextTitle)
        nextMeta = findViewById(R.id.nextMeta)
        countLabel = findViewById(R.id.countLabel)
        scheduleEmpty = findViewById(R.id.scheduleEmpty)
        bottomNav = findViewById(R.id.bottomNav)
        fabDock = findViewById(R.id.fabDock)
        fabAdd = findViewById(R.id.fabAdd)
        fabMic = findViewById(R.id.fabMic)
        callersContainer = findViewById(R.id.callersContainer)
        callerNowAvatar = findViewById(R.id.callerNowAvatar)
        callerNowName = findViewById(R.id.callerNowName)
        callerNowMeta = findViewById(R.id.callerNowMeta)
        callerNowPreview = findViewById(R.id.callerNowPreview)
        callerGroups = findViewById(R.id.callerGroups)
        settingsGear = findViewById(R.id.settingsGear)
        settingsBack = findViewById(R.id.settingsBack)
        settingsEyebrow = findViewById(R.id.settingsEyebrow)
        settingsTitle = findViewById(R.id.settingsTitle)
        settingsHint = findViewById(R.id.settingsHint)
        settingsGrid = findViewById(R.id.settingsGrid)
        settingsDetail = findViewById(R.id.settingsDetail)
        paneAlerts = findViewById(R.id.settingsPaneAlerts)
        paneAppearance = findViewById(R.id.settingsPaneAppearance)
        paneCaller = findViewById(R.id.settingsPaneCaller)
        paneCheckin = findViewById(R.id.settingsPaneCheckin)
        paneTest = findViewById(R.id.settingsPaneTest)
        paneAbout = findViewById(R.id.settingsPaneAbout)
        testCallButton = findViewById(R.id.testCallButton)
        testNotifyButton = findViewById(R.id.testNotifyButton)
        callerOpenButton = findViewById(R.id.callerOpenButton)
        aboutVoiceSettingsButton = findViewById(R.id.aboutVoiceSettingsButton)
        bindRoadViews()

        dynamicColorSwitch = findViewById(R.id.dynamicColorSwitch)
        dynamicColorSummary = findViewById(R.id.dynamicColorSummary)
        voiceStatus = findViewById(R.id.voiceStatus)
        popupCard = findViewById(R.id.popupCard)
        popupStatus = findViewById(R.id.popupStatus)
        popupSettingsButton = findViewById(R.id.popupSettingsButton)
        popupNote = findViewById(R.id.popupNote)
        notifStatus = findViewById(R.id.notifStatus)
        notifSettingsButton = findViewById(R.id.notifSettingsButton)
        versionLabel = findViewById(R.id.versionLabel)
        themeGroup = findViewById(R.id.themeGroup)
        themeAuto = findViewById(R.id.themeAuto)
        themeLight = findViewById(R.id.themeLight)
        themeDark = findViewById(R.id.themeDark)
        voiceCheckinSwitch = findViewById(R.id.voiceCheckinSwitch)
        voiceCheckinSummary = findViewById(R.id.voiceCheckinSummary)
        pipSwitch = findViewById(R.id.pipSwitch)
        pipSummary = findViewById(R.id.pipSummary)

        applySystemBars()
        applyEdgeToEdgeInsets()

        adapter = ReminderAdapter(
            this,
            showAlert = false,
            onEdit = { item -> showReminderSheet(item) },
            onDelete = { item -> confirmDelete(item) },
            onToggle = { item, checked -> toggleReminder(item, checked) },
            onStar = { item -> starReminder(item) }
        )
        allAdapter = ReminderAdapter(
            this,
            showAlert = true,
            onEdit = { item -> showReminderSheet(item) },
            onDelete = { item -> confirmDelete(item) },
            onToggle = { item, checked -> toggleReminder(item, checked) },
            onStar = { item -> starReminder(item) }
        )
        listView.layoutManager = LinearLayoutManager(this)
        listView.adapter = adapter
        scheduleListView.layoutManager = LinearLayoutManager(this)
        scheduleListView.adapter = allAdapter

        fabAdd.setOnClickListener { showReminderSheet(null) }
        fabMic.setOnClickListener { onMicFab() }

        // SETTINGS (gear at the top right)
        settingsGear.setOnClickListener { openSettings() }
        settingsBack.setOnClickListener { showSettingsHome() }
        callerOpenButton.setOnClickListener { openCallersTab() }
        aboutVoiceSettingsButton.setOnClickListener { openPhoneVoiceSettings() }
        testCallButton.setOnClickListener { scheduleTestRing(call = true) }
        testNotifyButton.setOnClickListener { scheduleTestRing(call = false) }
        callerNowPreview.setOnClickListener { previewSelectedCaller() }

        // VOICE CHECK-IN + PIP
        voiceCheckinSwitch.isChecked = AppPrefs.voiceCheckin(this)
        voiceCheckinSwitch.setOnCheckedChangeListener { _, on -> AppPrefs.setVoiceCheckin(this, on) }
        pipSwitch.isChecked = AppPrefs.pipEnabled(this)
        pipSwitch.setOnCheckedChangeListener { _, on ->
            AppPrefs.setPipEnabled(this, on)
            if (currentTab == 2) refreshRoad()
        }

        // ALERTS
        popupSettingsButton.setOnClickListener { openFullScreenSettings() }
        notifSettingsButton.setOnClickListener { openNotificationSettings() }

        // APPEARANCE
        val canDynamic = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
        dynamicColorSwitch.isEnabled = canDynamic
        dynamicColorSwitch.isChecked = canDynamic && AppPrefs.dynamicColor(this)
        if (!canDynamic) {
            dynamicColorSummary.setText(R.string.summary_dynamic_color_unavailable)
        }
        dynamicColorSwitch.setOnCheckedChangeListener { _, on ->
            AppPrefs.setDynamicColor(this, on)
            recreate()
        }
        when (AppPrefs.themeMode(this)) {
            AppPrefs.THEME_LIGHT -> themeGroup.check(R.id.themeLight)
            AppPrefs.THEME_DARK -> themeGroup.check(R.id.themeDark)
            else -> themeGroup.check(R.id.themeAuto)
        }
        themeGroup.addOnButtonCheckedListener { _, checkedId, isChecked ->
            if (!isChecked) return@addOnButtonCheckedListener
            val mode = when (checkedId) {
                R.id.themeLight -> AppPrefs.THEME_LIGHT
                R.id.themeDark -> AppPrefs.THEME_DARK
                else -> AppPrefs.THEME_AUTO
            }
            if (mode != AppPrefs.themeMode(this)) {
                AppPrefs.setThemeMode(this, mode)
                RememberApp.applyTheme(this)
            }
        }

        // ABOUT
        val version = try {
            packageManager.getPackageInfo(packageName, 0).versionName.orEmpty()
        } catch (_: Exception) {
            ""
        }
        versionLabel.text = version
        settingsVersion = version
        refreshCallStatus()
        buildSettingsGrid()

        bottomNav.setOnItemSelectedListener { item ->
            when (item.itemId) {
                R.id.nav_today -> showTab(0)
                R.id.nav_all -> showTab(1)
                R.id.nav_road -> showTab(2)
                R.id.nav_callers -> showTab(3)
                else -> false
            }
        }
        selectedTrailDay = TrailStore.today()
        showTab(0)

        maybeRequestInitialNotificationPermission()
    }

    private fun showTab(index: Int): Boolean {
        currentTab = index
        settingsOpen = false
        renderState()
        if (index == 2) {
            TrailStore.sync(this)
            refreshRoad()
        }
        if (index == 3) refreshCallers()
        refresh(animate = false)
        return true
    }

    // Shows the active tab, or the Settings overlay when it is open.
    private fun renderState() {
        homeContainer.visibility = if (!settingsOpen && currentTab == 0) View.VISIBLE else View.GONE
        allContainer.visibility = if (!settingsOpen && currentTab == 1) View.VISIBLE else View.GONE
        roadContainer.visibility = if (!settingsOpen && currentTab == 2) View.VISIBLE else View.GONE
        callersContainer.visibility = if (!settingsOpen && currentTab == 3) View.VISIBLE else View.GONE
        settingsContainer.visibility = if (settingsOpen) View.VISIBLE else View.GONE
        settingsGear.visibility = if (settingsOpen) View.GONE else View.VISIBLE
        bottomNav.visibility = if (settingsOpen) View.GONE else View.VISIBLE
        val showDock = !settingsOpen && (currentTab == 0 || currentTab == 1)
        fabDock.visibility = if (showDock) View.VISIBLE else View.GONE
    }

    override fun onResume() {
        super.onResume()
        applySystemBars()
        if (currentTab == 3 && tts != null) refreshCallers()
        if (currentTab == 2) {
            TrailStore.sync(this)
            refreshRoad()
        }
        refresh(animate = false)
        tickHandler.removeCallbacks(ticker)
        tickHandler.post(ticker)
    }

    override fun onPause() {
        tickHandler.removeCallbacks(ticker)
        super.onPause()
    }

    override fun onDestroy() {
        tickHandler.removeCallbacks(ticker)
        stopVoice()
        tts?.stop()
        tts?.shutdown()
        tts = null
        super.onDestroy()
    }

    private fun showReminderSheet(item: Reminder?, prefill: ParsedReminder? = null) {
        editingId = item?.id
        chosenAt = item?.at ?: prefill?.at ?: nextMinute()
        chosenRepeat = item?.repeat ?: prefill?.repeat ?: Reminder.REPEAT_NONE
        chosenTimes = item?.timesPerDay ?: prefill?.timesPerDay ?: 0
        if (chosenRepeat == Reminder.REPEAT_DAILY_TIMES && chosenTimes < 2) chosenTimes = 2
        chosenAlert = item?.alertType ?: prefill?.alertType ?: Reminder.ALERT_CALL

        val dialog = BottomSheetDialog(this)
        dialog.setContentView(R.layout.bottom_sheet_reminder)
        val titleView = dialog.findViewById<TextView>(R.id.sheetTitle)!!
        val titleInput = dialog.findViewById<EditText>(R.id.sheetTitleInput)!!
        val noteInput = dialog.findViewById<EditText>(R.id.sheetNoteInput)!!
        val timeLabel = dialog.findViewById<TextView>(R.id.sheetTimeLabel)!!
        val repeatLabel = dialog.findViewById<TextView>(R.id.sheetRepeatLabel)!!
        val timeRow = dialog.findViewById<View>(R.id.sheetTimeRow)!!
        val repeatRow = dialog.findViewById<View>(R.id.sheetRepeatRow)!!
        val saveButton = dialog.findViewById<MaterialButton>(R.id.sheetSaveButton)!!
        val cancelButton = dialog.findViewById<View>(R.id.sheetCancelButton)!!
        val alertGroup = dialog.findViewById<MaterialButtonToggleGroup>(R.id.sheetAlertGroup)!!

        titleView.setText(if (item == null) R.string.form_new_reminder else R.string.form_edit_reminder)
        titleInput.setText(item?.title ?: prefill?.title.orEmpty())
        titleInput.setSelection(titleInput.text.length)
        noteInput.setText(item?.note ?: prefill?.note.orEmpty())
        timeLabel.text = fmt.format(Date(chosenAt))
        repeatLabel.text = repeatText(chosenRepeat, chosenTimes)
        saveButton.setText(if (item == null) R.string.action_add_reminder else R.string.action_save_changes)
        alertGroup.check(
            when (chosenAlert) {
                Reminder.ALERT_ALARM -> R.id.sheetAlertAlarm
                Reminder.ALERT_NOTIFY -> R.id.sheetAlertNotify
                else -> R.id.sheetAlertCall
            }
        )
        alertGroup.addOnButtonCheckedListener { _, checkedId, isChecked ->
            if (isChecked) {
                chosenAlert = when (checkedId) {
                    R.id.sheetAlertAlarm -> Reminder.ALERT_ALARM
                    R.id.sheetAlertNotify -> Reminder.ALERT_NOTIFY
                    else -> Reminder.ALERT_CALL
                }
            }
        }

        timeRow.setOnClickListener {
            val cal = Calendar.getInstance().apply { timeInMillis = chosenAt }
            TimePickerDialog(this, { _, h, m ->
                val c = Calendar.getInstance().apply {
                    set(Calendar.HOUR_OF_DAY, h)
                    set(Calendar.MINUTE, m)
                    set(Calendar.SECOND, 0)
                    set(Calendar.MILLISECOND, 0)
                }
                if (c.timeInMillis <= System.currentTimeMillis()) c.add(Calendar.DAY_OF_YEAR, 1)
                chosenAt = c.timeInMillis
                timeLabel.text = fmt.format(Date(chosenAt))
            }, cal.get(Calendar.HOUR_OF_DAY), cal.get(Calendar.MINUTE), true).show()
        }

        // Picks how many times a day (2, 3, 4 or 6), then sets the repeat rule.
        fun pickTimesPerDay() {
            val choices = Repeats.timesChoices
            val labels = choices.map { timesText(it) }.toTypedArray()
            val start = choices.indexOf(chosenTimes).coerceAtLeast(0)
            MaterialAlertDialogBuilder(this)
                .setTitle(R.string.repeat_times_daily_pick)
                .setSingleChoiceItems(labels, start) { d, which ->
                    chosenRepeat = Reminder.REPEAT_DAILY_TIMES
                    chosenTimes = choices[which]
                    repeatLabel.text = repeatText(chosenRepeat, chosenTimes)
                    d.dismiss()
                }
                .setNegativeButton(R.string.action_cancel, null)
                .show()
        }

        repeatRow.setOnClickListener {
            val options = ArrayList<Pair<Int, String>>()
            for (v in Repeats.all) options.add(v to repeatText(v, chosenTimes))
            options.add(Reminder.REPEAT_DAILY_TIMES to getString(R.string.repeat_times_daily_pick))
            val labels = options.map { it.second }.toTypedArray()
            val checked = options.indexOfFirst { it.first == chosenRepeat }.coerceAtLeast(0)
            MaterialAlertDialogBuilder(this)
                .setTitle(R.string.label_repeat)
                .setSingleChoiceItems(labels, checked) { d, which ->
                    d.dismiss()
                    val picked = options[which].first
                    if (picked == Reminder.REPEAT_DAILY_TIMES) {
                        pickTimesPerDay()
                    } else {
                        chosenRepeat = picked
                        chosenTimes = 0
                        repeatLabel.text = repeatText(chosenRepeat, chosenTimes)
                    }
                }
                .setNegativeButton(R.string.action_cancel, null)
                .show()
        }

        titleInput.setOnEditorActionListener { _, actionId, _ ->
            if (actionId == EditorInfo.IME_ACTION_DONE) {
                saveFromSheet(titleInput, noteInput, dialog)
                true
            } else false
        }

        saveButton.setOnClickListener { saveFromSheet(titleInput, noteInput, dialog) }
        cancelButton.setOnClickListener { dialog.dismiss() }

        dialog.setOnDismissListener {
            editingId = null
        }

        dialog.show()
    }

    private fun saveFromSheet(titleInput: EditText, noteInput: EditText, dialog: BottomSheetDialog) {
        val title = titleInput.text.toString().trim()
        if (title.isEmpty()) {
            Toast.makeText(this, R.string.msg_type_reminder_first, Toast.LENGTH_SHORT).show()
            return
        }
        if (chosenAt <= System.currentTimeMillis()) {
            chosenAt = nextMinute()
        }
        val draft = PendingSave(
            title, chosenAt, chosenRepeat, chosenAlert, noteInput.text.toString().trim(), editingId,
            timesPerDay = if (chosenRepeat == Reminder.REPEAT_DAILY_TIMES) chosenTimes.coerceAtLeast(2) else 0
        )

        if (needsNotificationPermission()) {
            val prefs = getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            val alreadyAsked = prefs.getBoolean(KEY_ASKED_NOTIF, false)
            if (!alreadyAsked) {
                prefs.edit().putBoolean(KEY_ASKED_NOTIF, true).apply()
                pendingSave = draft
                pendingDialog = dialog
                notifPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
                return
            }
            if (ActivityCompat.shouldShowRequestPermissionRationale(this, Manifest.permission.POST_NOTIFICATIONS)) {
                MaterialAlertDialogBuilder(this)
                    .setTitle(R.string.notif_rationale_title)
                    .setMessage(R.string.notif_rationale_message)
                    .setPositiveButton(R.string.action_allow) { _, _ ->
                        pendingSave = draft
                        pendingDialog = dialog
                        notifPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
                    }
                    .setNegativeButton(R.string.action_save_anyway) { _, _ ->
                        commitSave(draft, notifyDenied = true)
                        dialog.dismiss()
                    }
                    .show()
                return
            }
            commitSave(draft, notifyDenied = true)
            dialog.dismiss()
            return
        }

        commitSave(draft, notifyDenied = false)
        dialog.dismiss()
    }

    private fun commitSave(draft: PendingSave, notifyDenied: Boolean) {
        val id = draft.editingId
        if (id != null) {
            val old = ReminderStore.find(this, id)
            if (old != null) {
                AlarmScheduler.cancel(this, id)
                val updated = old.copy(
                    title = draft.title,
                    at = draft.at,
                    repeat = draft.repeat,
                    alertType = draft.alertType,
                    snoozeAt = 0L,
                    note = draft.note,
                    timesPerDay = draft.timesPerDay
                )
                ReminderStore.update(this, updated)
                AlarmScheduler.schedule(this, updated)
                if (!notifyDenied) {
                    Toast.makeText(this, R.string.msg_reminder_saved, Toast.LENGTH_SHORT).show()
                }
            }
        } else {
            val r = ReminderStore.add(this, draft.title, draft.at, draft.repeat, draft.alertType, draft.note, draft.timesPerDay)
            AlarmScheduler.schedule(this, r)
            if (!notifyDenied) {
                Toast.makeText(this, R.string.msg_reminder_set, Toast.LENGTH_SHORT).show()
            }
        }
        refresh(animate = true)
        if (notifyDenied) {
            showNotificationsOffSnackbar(R.string.msg_reminder_saved_no_notif)
        }
        pendingDialog?.dismiss()
        pendingDialog = null
    }

    private fun confirmDelete(item: Reminder) {
        MaterialAlertDialogBuilder(this)
            .setTitle(R.string.dialog_delete_title)
            .setMessage(item.title)
            .setPositiveButton(R.string.action_delete) { _, _ ->
                AlarmScheduler.cancel(this, item.id)
                ReminderStore.remove(this, item.id)
                refresh(animate = true)
            }
            .setNegativeButton(R.string.action_cancel, null)
            .show()
    }

    private fun toggleReminder(item: Reminder, checked: Boolean) {
        val old = ReminderStore.find(this, item.id) ?: return
        val updated = old.copy(enabled = checked)
        ReminderStore.update(this, updated)
        if (checked) AlarmScheduler.schedule(this, updated) else AlarmScheduler.cancel(this, updated.id)
        refresh(animate = true)
    }

    private fun starReminder(item: Reminder) {
        val old = ReminderStore.find(this, item.id) ?: return
        ReminderStore.update(this, old.copy(starred = !old.starred))
        refresh(animate = true)
    }

    private fun refresh(animate: Boolean) {
        val all = ReminderStore.load(this).sortedBy { it.at }
        val now = System.currentTimeMillis()
        val cal = Calendar.getInstance()
        val todayStart = (cal.clone() as Calendar).apply {
            set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0); set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
        }.timeInMillis
        val todayEnd = todayStart + DAY_MILLIS

        val next = all.firstOrNull { it.enabled && it.at >= now }
        nextTargetAt = next?.at ?: 0L

        // TODAY: countdown header + reminders later today (without the next one).
        if (next != null) {
            nextEyebrow.setText(
                when (next.alertType) {
                    Reminder.ALERT_ALARM -> R.string.label_next_alarm
                    Reminder.ALERT_NOTIFY -> R.string.label_next_notify
                    else -> R.string.label_next_call
                }
            )
            countdownText.visibility = View.VISIBLE
            nextTitle.text = next.title
            val prefix = if (next.at >= todayEnd) dayShortFmt.format(Date(next.at)) + " · " else ""
            nextMeta.text = prefix + metaFor(next)
        } else {
            nextEyebrow.setText(R.string.label_next_call)
            countdownText.visibility = View.GONE
            nextTitle.setText(R.string.empty_title)
            nextMeta.setText(R.string.empty_subtitle)
        }
        updateCountdown()

        val laterToday = all.filter { it.at >= now && it.at < todayEnd && it.id != next?.id }
        adapter.submitFlat(laterToday)
        todayLabel.visibility = if (laterToday.isEmpty()) View.GONE else View.VISIBLE
        emptyState.visibility = if (laterToday.isEmpty()) View.VISIBLE else View.GONE
        if (laterToday.isEmpty()) {
            if (all.isEmpty()) {
                emptyTitle.setText(R.string.empty_title)
                emptySubtitle.setText(R.string.empty_subtitle)
            } else {
                emptyTitle.setText(R.string.today_empty_title)
                emptySubtitle.setText(R.string.today_empty_subtitle)
            }
        }

        // ALL: grouped by day.
        allAdapter.submitSectioned(all)
        scheduleEmpty.visibility = if (all.isEmpty()) View.VISIBLE else View.GONE
        countLabel.text = when {
            all.isEmpty() -> ""
            all.size == 1 -> getString(R.string.count_one_reminder)
            else -> getString(R.string.count_reminders, all.size)
        }

        // Note: never set bottomNav.selectedItemId here. This runs from the nav item listener,
        // and setSelectedItemId performs the item action again before the new id is stored,
        // which recursed until the All and Settings tabs crashed with a StackOverflowError.
    }

    private fun updateCountdown() {
        val target = nextTargetAt
        if (target <= 0L) return
        val diff = target - System.currentTimeMillis()
        val totalMin = ((diff + 59_999L) / 60_000L).coerceAtLeast(0L)
        val h = totalMin / 60
        val m = totalMin % 60
        val main = if (h > 0) "$h h $m m" else "$m m"
        val text = SpannableStringBuilder(main)
        text.append(" ")
        val start = text.length
        text.append(getString(R.string.countdown_until, clockFmt.format(Date(target))))
        text.setSpan(RelativeSizeSpan(0.42f), start, text.length, Spannable.SPAN_EXCLUSIVE_EXCLUSIVE)
        countdownText.text = text
    }

    private fun metaFor(r: Reminder): String {
        val repeat = when (r.repeat) {
            Reminder.REPEAT_DAILY -> getString(R.string.repeat_daily)
            Reminder.REPEAT_WEEKDAYS -> getString(R.string.repeat_weekdays_short)
            Reminder.REPEAT_WEEKLY -> getString(R.string.repeat_weekly)
            Reminder.REPEAT_DAILY_TIMES -> timesText(r.timesPerDay)
            else -> getString(R.string.repeat_once)
        }
        val alert = getString(
            when (r.alertType) {
                Reminder.ALERT_ALARM -> R.string.alert_alarm
                Reminder.ALERT_NOTIFY -> R.string.alert_notify
                else -> R.string.alert_call
            }
        )
        return repeat + " · " + alert
    }

    private fun nextMinute(): Long {
        val c = Calendar.getInstance()
        c.add(Calendar.MINUTE, 1)
        c.set(Calendar.SECOND, 0)
        c.set(Calendar.MILLISECOND, 0)
        return c.timeInMillis
    }

    private fun repeatText(value: Int, times: Int = 0): String = when (value) {
        Reminder.REPEAT_DAILY -> getString(R.string.repeat_daily)
        Reminder.REPEAT_WEEKDAYS -> getString(R.string.repeat_weekdays)
        Reminder.REPEAT_WEEKLY -> getString(R.string.repeat_weekly)
        Reminder.REPEAT_DAILY_TIMES -> timesText(times)
        else -> getString(R.string.repeat_once)
    }

    private fun timesText(times: Int): String {
        val n = times.coerceIn(2, 6)
        return if (n == 2) getString(R.string.repeat_twice_daily) else getString(R.string.repeat_times_daily_fmt, n)
    }

    // ---- Settings: alerts ----

    private fun refreshCallStatus() {
        val newPopupOk: Boolean
        if (Build.VERSION.SDK_INT >= 34) {
            val nm = getSystemService(NotificationManager::class.java)
            newPopupOk = nm?.canUseFullScreenIntent() == true
        } else {
            newPopupOk = true
        }
        val granted = Build.VERSION.SDK_INT < 33 || ContextCompat.checkSelfPermission(
            this, Manifest.permission.POST_NOTIFICATIONS
        ) == PackageManager.PERMISSION_GRANTED
        popupStatus.setText(if (newPopupOk) R.string.status_on else R.string.status_off)
        popupStatus.setTextColor(
            ContextCompat.getColor(this, if (newPopupOk) R.color.brand_primary else R.color.call_red)
        )
        popupAllowed = newPopupOk
        notifAllowed = granted
        popupSettingsButton.visibility = if (newPopupOk) View.GONE else View.VISIBLE
        popupNote.setText(if (newPopupOk) R.string.popup_note_on else R.string.popup_note_off)
        notifStatus.setText(if (granted) R.string.status_on else R.string.status_off)
        notifStatus.setTextColor(
            ContextCompat.getColor(this, if (granted) R.color.brand_primary else R.color.call_red)
        )
        notifSettingsButton.visibility = if (granted) View.GONE else View.VISIBLE
    }

    private fun openFullScreenSettings() {
        if (Build.VERSION.SDK_INT >= 34) {
            try {
                startActivity(
                    Intent(
                        Settings.ACTION_MANAGE_APP_USE_FULL_SCREEN_INTENT,
                        Uri.parse("package:$packageName")
                    )
                )
            } catch (_: Exception) {
            }
        }
    }

    private fun openNotificationSettings() {
        try {
            startActivity(
                Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                    .putExtra(Settings.EXTRA_APP_PACKAGE, packageName)
            )
        } catch (_: Exception) {
        }
    }

    // ---- Settings: tile grid + panes ----

    private data class SettingsTile(
        val pane: Int,
        val iconRes: Int,
        val titleRes: Int,
        val descRes: Int
    )

    private fun settingsTiles(): List<SettingsTile> = listOf(
        SettingsTile(PANE_ALERTS, R.drawable.ic_bell, R.string.settings_tile_alerts, R.string.settings_tile_alerts_desc),
        SettingsTile(PANE_APPEARANCE, R.drawable.ic_palette, R.string.settings_tile_appearance, R.string.settings_tile_appearance_desc),
        SettingsTile(PANE_CALLER, R.drawable.ic_call, R.string.settings_tile_caller, R.string.settings_tile_caller_desc),
        SettingsTile(PANE_CHECKIN, R.drawable.ic_mic, R.string.settings_tile_checkin, R.string.settings_tile_checkin_desc),
        SettingsTile(PANE_TEST, R.drawable.ic_play, R.string.settings_tile_test, R.string.settings_tile_test_desc),
        SettingsTile(PANE_ABOUT, R.drawable.ic_info, R.string.settings_tile_about, R.string.settings_tile_about_desc)
    )

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density + 0.5f).toInt()

    // Two-column grid of tiles: Alerts, Appearance, Caller voice, Check-in & Pip, Test call, About.
    private fun buildSettingsGrid() {
        settingsGrid.removeAllViews()
        tileValues.clear()
        val inflater = LayoutInflater.from(this)
        val gap = dp(10)
        val tiles = settingsTiles()
        var i = 0
        while (i < tiles.size) {
            val row = LinearLayout(this)
            row.orientation = LinearLayout.HORIZONTAL
            row.setBaselineAligned(false)
            row.layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            )
            for (col in 0 until 2) {
                val tile = tiles.getOrNull(i + col)
                val cell = inflater.inflate(R.layout.item_settings_tile, row, false)
                val lp = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1f)
                if (col == 0) lp.marginEnd = gap / 2 else lp.marginStart = gap / 2
                if (i + 2 < tiles.size) lp.bottomMargin = gap
                cell.layoutParams = lp
                if (tile != null) {
                    cell.findViewById<ImageView>(R.id.tileIcon).setImageResource(tile.iconRes)
                    cell.findViewById<TextView>(R.id.tileTitle).setText(tile.titleRes)
                    cell.findViewById<TextView>(R.id.tileSub).setText(tile.descRes)
                    tileValues[tile.pane] = cell.findViewById(R.id.tileValue)
                    cell.setOnClickListener { showSettingsPane(tile.pane) }
                } else {
                    cell.visibility = View.INVISIBLE
                    cell.isClickable = false
                }
                row.addView(cell)
            }
            settingsGrid.addView(row)
            i += 2
        }
        refreshSettingsTiles()
    }

    private fun refreshSettingsTiles() {
        tileValues[PANE_ALERTS]?.text =
            if (popupAllowed && notifAllowed) getString(R.string.status_on) else getString(R.string.status_off)
        tileValues[PANE_APPEARANCE]?.text = when (AppPrefs.themeMode(this)) {
            AppPrefs.THEME_LIGHT -> getString(R.string.theme_light)
            AppPrefs.THEME_DARK -> getString(R.string.theme_dark)
            else -> getString(R.string.theme_auto)
        }
        val selectedName = AppPrefs.voiceName(this)
        val selected = realVoices.firstOrNull { it.name == selectedName } ?: realVoices.firstOrNull()
        tileValues[PANE_CALLER]?.text = selected?.let {
            getString(R.string.caller_voice_value_fmt, it.label, realVoices.size)
        } ?: getString(R.string.voice_status_loading)
        val checkin = AppPrefs.voiceCheckin(this)
        val pip = AppPrefs.pipEnabled(this)
        tileValues[PANE_CHECKIN]?.text = when {
            checkin && pip -> getString(R.string.checkin_value_on_pip)
            checkin -> getString(R.string.checkin_value_on)
            pip -> getString(R.string.checkin_value_pip)
            else -> getString(R.string.status_off)
        }
        tileValues[PANE_TEST]?.text = getString(R.string.settings_tile_try)
        tileValues[PANE_ABOUT]?.text = settingsVersion
    }

    private fun openSettings() {
        refreshCallStatus()
        settingsOpen = true
        showSettingsHome()
        renderState()
    }

    private fun closeSettings() {
        settingsOpen = false
        renderState()
    }

    private fun showSettingsHome() {
        settingsPane = PANE_HOME
        settingsBack.visibility = View.GONE
        settingsEyebrow.setText(R.string.app_name)
        settingsTitle.setText(R.string.tab_settings)
        settingsHint.visibility = View.VISIBLE
        settingsGrid.visibility = View.VISIBLE
        settingsDetail.visibility = View.GONE
        for (pane in listOf(paneAlerts, paneAppearance, paneCaller, paneCheckin, paneTest, paneAbout)) {
            pane.visibility = View.GONE
        }
        refreshCallStatus()
        refreshSettingsTiles()
    }

    private fun showSettingsPane(pane: Int) {
        settingsPane = pane
        settingsBack.visibility = View.VISIBLE
        settingsEyebrow.setText(R.string.tab_settings)
        settingsTitle.setText(
            when (pane) {
                PANE_ALERTS -> R.string.settings_tile_alerts
                PANE_APPEARANCE -> R.string.settings_tile_appearance
                PANE_CALLER -> R.string.settings_tile_caller
                PANE_CHECKIN -> R.string.settings_tile_checkin
                PANE_TEST -> R.string.settings_tile_test
                else -> R.string.settings_tile_about
            }
        )
        settingsHint.visibility = View.GONE
        settingsGrid.visibility = View.GONE
        settingsDetail.visibility = View.VISIBLE
        paneAlerts.visibility = if (pane == PANE_ALERTS) View.VISIBLE else View.GONE
        paneAppearance.visibility = if (pane == PANE_APPEARANCE) View.VISIBLE else View.GONE
        paneCaller.visibility = if (pane == PANE_CALLER) View.VISIBLE else View.GONE
        paneCheckin.visibility = if (pane == PANE_CHECKIN) View.VISIBLE else View.GONE
        paneTest.visibility = if (pane == PANE_TEST) View.VISIBLE else View.GONE
        paneAbout.visibility = if (pane == PANE_ABOUT) View.VISIBLE else View.GONE
        if (pane == PANE_ALERTS) refreshCallStatus()
    }

    private fun openCallersTab() {
        settingsOpen = false
        renderState()
        bottomNav.selectedItemId = R.id.nav_callers
        if (currentTab != 3) showTab(3)
    }

    // Test call / test notification: adds a one-time reminder 5 seconds from now and schedules it,
    // so the real alarm, call screen and notification path is tested.
    private fun scheduleTestRing(call: Boolean) {
        if (needsNotificationPermission()) {
            notifPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
            Toast.makeText(this, R.string.msg_notif_needed_test, Toast.LENGTH_LONG).show()
            return
        }
        val title = getString(R.string.test_call_title)
        val r = ReminderStore.add(
            this,
            title = title,
            at = System.currentTimeMillis() + TEST_RING_DELAY_MS,
            repeat = Reminder.REPEAT_NONE,
            alertType = if (call) Reminder.ALERT_CALL else Reminder.ALERT_NOTIFY
        )
        AlarmScheduler.schedule(this, r)
        Toast.makeText(
            this,
            if (call) R.string.msg_test_call_soon else R.string.msg_test_notify_soon,
            Toast.LENGTH_SHORT
        ).show()
        refresh(animate = false)
    }

    // ---- Settings: voice ----

    private fun initTts() {
        if (tts != null) return
        voiceStatus.setText(R.string.voice_status_loading)
        tts = TextToSpeech(this) { status ->
            if (status == TextToSpeech.SUCCESS) {
                ttsReady = true
                runOnUiThread {
                    populateVoices()
                }
            } else {
                runOnUiThread { voiceStatus.setText(R.string.voice_status_engine_failed) }
            }
        }
    }

    // ---- Callers tab: who rings you ----

    private fun refreshCallers() {
        if (tts == null) {
            initTts()
            return
        }
        if (ttsReady) {
            updateCallerNow()
            updateVoiceSelection()
        }
        refreshSettingsTiles()
    }

    private fun populateVoices() {
        val engine = tts ?: return
        realVoices = Voices.available(engine, Locale.getDefault())
        if (realVoices.isEmpty()) {
            voiceStatus.setText(R.string.voice_status_empty)
            callerGroups.removeAllViews()
            updateCallerNow()
            return
        }

        val males = realVoices.count { it.gender == "Male" }
        val females = realVoices.count { it.gender == "Female" }
        voiceStatus.text = if (males + females > 0) {
            getString(R.string.voice_status_count_gender, realVoices.size, males, females)
        } else {
            getString(R.string.voice_status_count, realVoices.size)
        }

        if (realVoices.none { it.name == AppPrefs.voiceName(this) }) {
            val first = realVoices.first()
            AppPrefs.setVoice(this, first.name, first.isFemale)
        }

        // Groups: Studio (only when the phone lists those voices), the phone's own accent, other accents.
        val here = Voices.localeLabel(Locale.getDefault())
        val studio = realVoices.filter { it.studio }
        val local = realVoices.filter { !it.studio && it.localeLabel == here }
        val other = realVoices.filter { !it.studio && it.localeLabel != here }
        callerGroups.removeAllViews()
        if (studio.isNotEmpty()) {
            addCallerGroup(getString(R.string.caller_group_studio), getString(R.string.caller_group_studio_tag), studio)
        }
        if (local.isNotEmpty()) {
            addCallerGroup(getString(R.string.caller_group_local_fmt, here), null, local)
        }
        if (other.isNotEmpty()) {
            addCallerGroup(getString(R.string.caller_group_other), null, other)
        }
        updateCallerNow()
        updateVoiceSelection()
        refreshSettingsTiles()
    }

    // Section label (with an optional tag) and a two-column grid of caller tiles with avatars.
    private fun addCallerGroup(title: String, tag: String?, voices: List<RealVoice>) {
        val pad = dp(10)
        val header = LinearLayout(this)
        header.orientation = LinearLayout.HORIZONTAL
        header.gravity = Gravity.CENTER_VERTICAL
        val lpHeader = LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
        )
        lpHeader.topMargin = dp(16)
        lpHeader.bottomMargin = dp(8)
        header.layoutParams = lpHeader

        val label = TextView(this)
        label.text = title.uppercase(Locale.getDefault())
        label.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11f)
        label.letterSpacing = 0.12f
        label.setTextColor(ContextCompat.getColor(this, R.color.text_muted))
        label.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL))
        header.addView(label)

        if (tag != null) {
            val chip = TextView(this)
            chip.text = tag
            chip.setTextSize(TypedValue.COMPLEX_UNIT_SP, 10f)
            chip.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL))
            chip.setTextColor(ContextCompat.getColor(this, R.color.brand_on_primary_container))
            chip.setBackgroundResource(R.drawable.bg_chip_accent)
            chip.setPadding(dp(8), dp(3), dp(8), dp(3))
            val lpChip = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT
            )
            lpChip.marginStart = dp(8)
            header.addView(chip, lpChip)
        }
        callerGroups.addView(header)

        val inflater = LayoutInflater.from(this)
        var i = 0
        while (i < voices.size) {
            val row = LinearLayout(this)
            row.orientation = LinearLayout.HORIZONTAL
            row.setBaselineAligned(false)
            val lpRow = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
            )
            lpRow.bottomMargin = pad
            row.layoutParams = lpRow
            for (col in 0 until 2) {
                val voice = voices.getOrNull(i + col)
                if (voice == null) {
                    val spacer = View(this)
                    val lpSpacer = LinearLayout.LayoutParams(0, 1, 1f)
                    if (col == 0) lpSpacer.marginEnd = pad / 2 else lpSpacer.marginStart = pad / 2
                    row.addView(spacer, lpSpacer)
                    continue
                }
                val tile = inflater.inflate(R.layout.item_caller_tile, row, false)
                tile.tag = voice
                val lpTile = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1f)
                if (col == 0) lpTile.marginEnd = pad / 2 else lpTile.marginStart = pad / 2
                tile.layoutParams = lpTile
                tile.findViewById<TextView>(R.id.callerName).text = voice.label
                tile.findViewById<TextView>(R.id.callerMeta).text = voiceMeta(voice)
                tile.findViewById<ImageView>(R.id.callerAvatar).setImageBitmap(
                    Avatars.bitmap(this, voice.isFemale, voice.name.hashCode(), 160)
                )
                tile.setOnClickListener { selectVoice(voice) }
                tile.findViewById<ImageButton>(R.id.callerPlay).setOnClickListener { previewVoice(voice) }
                row.addView(tile)
            }
            callerGroups.addView(row)
            i += 2
        }
    }

    private fun updateCallerNow() {
        val selectedName = AppPrefs.voiceName(this)
        val voice = realVoices.firstOrNull { it.name == selectedName } ?: realVoices.firstOrNull()
        if (voice == null) {
            callerNowName.setText(R.string.caller_your)
            callerNowMeta.setText(R.string.voice_status_loading)
            callerNowAvatar.setImageResource(R.drawable.ic_avatar_male)
            return
        }
        callerNowName.text = voice.label
        callerNowMeta.text = callerMeta(voice)
        callerNowAvatar.setImageBitmap(Avatars.bitmap(this, voice.isFemale, voice.name.hashCode(), 180))
    }

    private fun previewSelectedCaller() {
        val selectedName = AppPrefs.voiceName(this)
        val voice = realVoices.firstOrNull { it.name == selectedName } ?: realVoices.firstOrNull()
        if (voice != null) previewVoice(voice)
    }

    private fun voiceGender(voice: RealVoice): String = when (voice.gender) {
        "Male" -> getString(R.string.voice_gender_male)
        "Female" -> getString(R.string.voice_gender_female)
        else -> getString(R.string.voice_gender_other)
    }

    // Tile meta: "Male · On-device" or "Female · Studio".
    private fun voiceMeta(voice: RealVoice): String {
        val mode = when {
            voice.studio -> getString(R.string.voice_studio)
            voice.online -> getString(R.string.voice_online)
            else -> getString(R.string.voice_offline)
        }
        return voiceGender(voice) + " · " + mode
    }

    // Featured card meta: "Male · English (India) · On-device".
    private fun callerMeta(voice: RealVoice): String {
        val mode = if (voice.online) getString(R.string.voice_online) else getString(R.string.voice_offline)
        return if (voice.localeLabel.isEmpty()) {
            voiceGender(voice) + " · " + mode
        } else {
            voiceGender(voice) + " · " + voice.localeLabel + " · " + mode
        }
    }

    private fun selectVoice(voice: RealVoice) {
        AppPrefs.setVoice(this, voice.name, voice.isFemale)
        updateVoiceSelection()
        updateCallerNow()
        refreshSettingsTiles()
    }

    // Plays a short sample with the tapped voice without changing the chosen caller voice.
    private fun previewVoice(voice: RealVoice) {
        val engine = tts ?: return
        if (!ttsReady) return
        Voices.apply(engine, voice.name, voice.isFemale)
        engine.speak(getString(R.string.voice_test_sample), TextToSpeech.QUEUE_FLUSH, null, "voice_preview_" + System.currentTimeMillis())
    }

    private fun updateVoiceSelection() {
        val selected = AppPrefs.voiceName(this)
        for (g in 0 until callerGroups.childCount) {
            val group = callerGroups.getChildAt(g) as? ViewGroup ?: continue
            for (r in 0 until group.childCount) {
                val row = group.getChildAt(r) as? ViewGroup ?: continue
                for (c in 0 until row.childCount) {
                    val tile = row.getChildAt(c)
                    val voice = tile.tag as? RealVoice ?: continue
                    val isSelected = voice.name == selected
                    tile.setBackgroundResource(
                        if (isSelected) R.drawable.bg_caller_tile_selected else R.drawable.bg_caller_tile
                    )
                    tile.findViewById<View>(R.id.callerCheck).visibility =
                        if (isSelected) View.VISIBLE else View.GONE
                }
            }
        }
    }

    private fun openPhoneVoiceSettings() {
        try {
            startActivity(Intent("com.android.settings.TTS_SETTINGS"))
        } catch (_: Exception) {
            try {
                startActivity(Intent(Settings.ACTION_SETTINGS))
            } catch (_: Exception) {
            }
        }
    }

    // ---- Voice add ----

    private fun onMicFab() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO) ==
            PackageManager.PERMISSION_GRANTED
        ) {
            openVoiceSheet()
        } else {
            micPermission.launch(Manifest.permission.RECORD_AUDIO)
        }
    }

    private fun openVoiceSheet() {
        voiceSheet?.let { old ->
            voiceSheet = null
            old.dismiss()
        }
        stopVoice()
        voiceReceived = false
        val dialog = BottomSheetDialog(this)
        dialog.setContentView(R.layout.bottom_sheet_voice)
        val micButton = dialog.findViewById<ImageButton>(R.id.voiceMicButton)!!
        val state = dialog.findViewById<TextView>(R.id.voiceState)!!
        val transcript = dialog.findViewById<TextView>(R.id.voiceTranscript)!!
        val hint = dialog.findViewById<TextView>(R.id.voiceHint)!!
        val cancel = dialog.findViewById<View>(R.id.voiceCancelButton)!!

        voiceHelper = VoiceHelper(
            this,
            onPartial = { text ->
                if (voiceSheet === dialog) {
                    transcript.text = text
                    state.setText(R.string.voice_state_hearing)
                }
            },
            onFinal = { text ->
                if (voiceSheet === dialog) {
                    voiceReceived = true
                    voiceListening = false
                    transcript.text = text
                    state.setText(R.string.voice_state_got_it)
                    dialog.dismiss()
                    openSheetFromVoice(text)
                }
            },
            onUnavailable = {
                if (voiceSheet === dialog) {
                    voiceListening = false
                    state.setText(R.string.voice_state_unavailable)
                    hint.setText(R.string.voice_hint_unavailable)
                }
            },
            onError = { code ->
                if (voiceSheet === dialog) {
                    voiceListening = false
                    when (code) {
                        SpeechRecognizer.ERROR_NO_MATCH, SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> {
                            state.setText(R.string.voice_state_no_match)
                            hint.setText(R.string.voice_hint_retry)
                        }
                        SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> {
                            state.setText(R.string.voice_state_no_permission)
                        }
                        else -> {
                            state.setText(R.string.voice_state_error)
                            hint.setText(R.string.voice_hint_retry)
                        }
                    }
                }
            },
            onState = { s ->
                if (voiceSheet === dialog) {
                    when (s) {
                        VoiceHelper.State.LISTENING -> {
                            voiceListening = true
                            state.setText(R.string.voice_state_listening)
                        }
                        VoiceHelper.State.PROCESSING -> {
                            voiceListening = true
                            state.setText(R.string.voice_state_thinking)
                        }
                        VoiceHelper.State.IDLE -> voiceListening = false
                    }
                }
            }
        )

        micButton.setOnClickListener {
            if (voiceListening) {
                voiceHelper?.stop()
                state.setText(R.string.voice_state_paused)
                hint.setText(R.string.voice_hint_retry)
            } else if (!voiceReceived) {
                transcript.text = ""
                state.setText(R.string.voice_state_starting)
                hint.setText(R.string.voice_hint_default)
                voiceHelper?.start()
            }
        }
        cancel.setOnClickListener { dialog.dismiss() }
        dialog.setOnShowListener {
            state.setText(R.string.voice_state_starting)
            voiceHelper?.start()
        }
        dialog.setOnDismissListener {
            if (voiceSheet === dialog) voiceSheet = null
            stopVoice()
        }
        voiceSheet = dialog
        dialog.show()
    }

    private fun stopVoice() {
        voiceHelper?.destroy()
        voiceHelper = null
        voiceListening = false
    }

    private fun openSheetFromVoice(text: String) {
        val parsed = ReminderParser.parse(text)
        showReminderSheet(null, parsed)
        if (!parsed.hasTime) {
            Toast.makeText(this, R.string.msg_voice_no_time, Toast.LENGTH_LONG).show()
        }
    }

    // ---- The Old Road ----

    private fun isNight(): Boolean =
        (resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES

    private fun tintPill(view: TextView, bg: Int, fg: Int) {
        view.backgroundTintList = ColorStateList.valueOf(bg)
        view.setTextColor(fg)
    }

    private fun bindRoadViews() {
        trailMap = findViewById(R.id.trailMap)
        trailSubtitle = findViewById(R.id.trailSubtitle)
        statDays = findViewById(R.id.statDays)
        statDone = findViewById(R.id.statDone)
        statBest = findViewById(R.id.statBest)
        trailRelics = findViewById(R.id.trailRelics)
        trailChapter = findViewById(R.id.trailChapter)
        trailPrev = findViewById(R.id.trailPrev)
        trailNext = findViewById(R.id.trailNext)
        trailDayTitle = findViewById(R.id.trailDayTitle)
        trailDayPill = findViewById(R.id.trailDayPill)
        trailPip = findViewById(R.id.trailPip)
        trailPipLine = findViewById(R.id.trailPipLine)
        trailTasks = findViewById(R.id.trailTasks)
        trailNoTasks = findViewById(R.id.trailNoTasks)
        trailNoteText = findViewById(R.id.trailNoteText)
        trailNoteButton = findViewById(R.id.trailNoteButton)
        trailSealedTitle = findViewById(R.id.trailSealedTitle)
        trailSealedText = findViewById(R.id.trailSealedText)
        trailSealButton = findViewById(R.id.trailSealButton)
        trailCarryBox = findViewById(R.id.trailCarryBox)
        trailCarryList = findViewById(R.id.trailCarryList)

        trailMap.onStoneTap = { day -> selectTrailDay(day) }
        trailPrev.setOnClickListener {
            if (trailChapterIndex > 1) {
                trailChapterIndex--
                refreshRoad(keepChapter = true)
            }
        }
        trailNext.setOnClickListener {
            val current = TrailStore.chapterIndex(TrailStore.dayNumber(this))
            if (trailChapterIndex < current) {
                trailChapterIndex++
                refreshRoad(keepChapter = true)
            }
        }
        trailNoteButton.setOnClickListener { editDayNote() }
        trailSealButton.setOnClickListener { sealNoteDialog() }
    }

    private fun selectTrailDay(day: Long) {
        selectedTrailDay = day
        trailChapterIndex = 1
        refreshRoad(keepChapter = false)
    }

    private fun refreshRoad(keepChapter: Boolean = false) {
        val today = TrailStore.today()
        val start = TrailStore.startDay(this)
        val todayNo = TrailStore.dayNumber(this, today)
        val currentChapter = TrailStore.chapterIndex(todayNo)
        if (selectedTrailDay <= 0L) selectedTrailDay = today
        val lastDay = start + currentChapter.toLong() * TrailStore.CHAPTER_DAYS - 1L
        selectedTrailDay = selectedTrailDay.coerceIn(start, lastDay)
        if (!keepChapter || trailChapterIndex <= 0) {
            trailChapterIndex = TrailStore.chapterIndex(TrailStore.dayNumber(this, selectedTrailDay))
        }
        trailChapterIndex = trailChapterIndex.coerceIn(1, currentChapter)

        val chapter = TrailStore.chapterFor(trailChapterIndex)
        trailChapter.text = getString(R.string.trail_chapter_fmt, trailChapterIndex, chapter.name)
        trailPrev.alpha = if (trailChapterIndex > 1) 1f else 0.3f
        trailNext.alpha = if (trailChapterIndex < currentChapter) 1f else 0.3f

        val stats = TrailStore.stats(this)
        statDays.text = todayNo.toString()
        statDone.text = stats.totalDone.toString()
        statBest.text = stats.longestRun.toString()
        val daysToGate = TrailStore.CHAPTER_DAYS - TrailStore.dayInChapter(todayNo)
        trailSubtitle.text = if (daysToGate == 0) {
            getString(R.string.trail_subtitle_gate_fmt, todayNo, chapter.name)
        } else {
            getString(R.string.trail_subtitle_fmt, todayNo, chapter.name, daysToGate)
        }

        val relics = TrailStore.relics(this)
        trailRelics.text = if (relics.isEmpty()) {
            getString(R.string.trail_relics_none)
        } else {
            getString(R.string.trail_relics_fmt, relics.joinToString(" · "))
        }

        // Stones of the chapter that is on screen.
        val logs = TrailStore.loadLog(this).associateBy { it.day }
        val chapterStart = start + (trailChapterIndex - 1).toLong() * TrailStore.CHAPTER_DAYS
        val stones = ArrayList<TrailStone>()
        for (i in 0 until TrailStore.CHAPTER_DAYS) {
            val day = chapterStart + i
            val entries = logs[day]?.entries.orEmpty()
            val total = entries.size
            val done = entries.count { it.status == TrailStore.DONE }
            val state = when {
                day > today -> TrailMapView.STATE_FUTURE
                day == today -> TrailMapView.STATE_TODAY
                total == 0 -> TrailMapView.STATE_REST
                done == total -> TrailMapView.STATE_DONE
                else -> TrailMapView.STATE_PARTIAL
            }
            stones.add(TrailStone(day, (day - start + 1).toInt(), state, done, total, i == TrailStore.CHAPTER_DAYS - 1))
        }
        trailMap.chapterTitle = getString(R.string.trail_map_title_fmt, trailChapterIndex, chapter.name)
        trailMap.todayDay = today
        trailMap.selectedDay = selectedTrailDay
        trailMap.setStones(stones)

        showTrailDay(selectedTrailDay, today, start, logs)
        bindCarryOver(today, logs)
    }

    private fun showTrailDay(day: Long, today: Long, start: Long, logs: Map<Long, DayLog>) {
        val dayNo = (day - start + 1).toInt()
        trailDayTitle.text = getString(
            R.string.trail_day_title_fmt, dayNo, dayFullFmt.format(Date(TrailStore.startOfDay(day)))
        )
        val log = logs[day]
        val entries = log?.entries?.sortedBy { it.at }.orEmpty()
        val total = entries.size
        val done = entries.count { it.status == TrailStore.DONE }
        val missed = entries.count { it.status == TrailStore.MISSED }
        val pending = entries.count { it.status == TrailStore.PENDING }
        val future = day > today
        val night = isNight()
        val green = if (night) 0xFF3DDC84.toInt() else 0xFF128A48.toInt()
        val amber = if (night) 0xFFFFB547.toInt() else 0xFFB36A00.toInt()
        val grey = ContextCompat.getColor(this, R.color.text_muted)

        // Pill
        when {
            future -> {
                trailDayPill.setText(R.string.trail_pill_ahead)
                tintPill(trailDayPill, 0x338B90A0, grey)
            }
            total == 0 -> {
                trailDayPill.setText(R.string.trail_pill_rest)
                tintPill(trailDayPill, 0x338B90A0, grey)
            }
            missed == 0 && done == total -> {
                trailDayPill.setText(R.string.trail_pill_all_done)
                tintPill(trailDayPill, 0x333DDC84, green)
            }
            else -> {
                trailDayPill.text = getString(R.string.trail_pill_progress, done, total)
                tintPill(trailDayPill, 0x33FFB547, amber)
            }
        }

        // Tasks of the day.
        trailTasks.removeAllViews()
        val now = System.currentTimeMillis()
        val inflater = LayoutInflater.from(this)
        for (e in entries) {
            val row = inflater.inflate(R.layout.item_trail_task, trailTasks, false)
            val mark = row.findViewById<TextView>(R.id.taskMark)
            val titleView = row.findViewById<TextView>(R.id.taskTitle)
            val meta = row.findViewById<TextView>(R.id.taskMeta)
            val time = row.findViewById<TextView>(R.id.taskTime)
            titleView.text = e.title
            time.text = clockFmt.format(Date(e.at))
            val status: String
            when {
                e.status == TrailStore.DONE -> {
                    mark.text = "✓"
                    mark.setTextColor(green)
                    status = if (e.how == TrailStore.HOW_VOICE) {
                        getString(R.string.trail_status_done_voice)
                    } else {
                        getString(R.string.trail_status_done)
                    }
                }
                e.status == TrailStore.MISSED -> {
                    mark.text = "✕"
                    mark.setTextColor(amber)
                    status = getString(R.string.trail_status_missed)
                }
                e.at > now -> {
                    mark.text = "○"
                    mark.setTextColor(grey)
                    status = getString(R.string.trail_status_upcoming)
                }
                else -> {
                    mark.text = "!"
                    mark.setTextColor(amber)
                    status = getString(R.string.trail_status_late)
                }
            }
            meta.text = if (e.note.isNotBlank()) status + " · " + e.note else status
            trailTasks.addView(row)
        }
        trailNoTasks.visibility = if (entries.isEmpty()) View.VISIBLE else View.GONE
        if (entries.isEmpty()) {
            trailNoTasks.setText(if (future) R.string.trail_no_tasks_future else R.string.trail_no_tasks)
        }

        // Pip
        val mood: Int
        val pipLine: String
        when {
            future -> {
                mood = PipArt.MOOD_SLEEP
                pipLine = getString(R.string.pip_future)
            }
            total == 0 -> {
                mood = PipArt.MOOD_SLEEP
                pipLine = getString(R.string.pip_rest)
            }
            done == total -> {
                mood = PipArt.MOOD_HAPPY
                pipLine = getString(R.string.pip_all_done)
            }
            pending > 0 -> {
                mood = PipArt.MOOD_WAITING
                pipLine = getString(R.string.pip_waiting, total - done)
            }
            missed == 1 -> {
                mood = PipArt.MOOD_SHRUG
                pipLine = getString(R.string.pip_missed_one)
            }
            else -> {
                mood = PipArt.MOOD_SHRUG
                pipLine = getString(R.string.pip_missed_many, missed)
            }
        }
        val showPip = AppPrefs.pipEnabled(this)
        trailPip.visibility = if (showPip) View.VISIBLE else View.GONE
        trailPipLine.visibility = if (showPip) View.VISIBLE else View.GONE
        trailPip.mood = mood
        trailPipLine.text = pipLine

        // Day note.
        val note = log?.dayNote.orEmpty()
        trailNoteText.text = if (note.isBlank()) getString(R.string.trail_no_note) else note
        trailNoteButton.visibility = if (future) View.GONE else View.VISIBLE
        trailNoteButton.setText(if (note.isBlank()) R.string.action_add_note else R.string.action_edit_note)

        // Sealed notes: this day's own note and notes from earlier days that are open now.
        val parts = ArrayList<String>()
        val own = log?.sealedNote.orEmpty()
        val ownOpenDay = log?.sealedOpenDay ?: 0L
        val sealing = !future && own.isNotBlank() && ownOpenDay > 0L
        if (sealing) {
            if (ownOpenDay > today) {
                val left = (ownOpenDay - today).coerceAtLeast(1L).toInt()
                parts.add(
                    if (left == 1) getString(R.string.trail_sealed_wait_one)
                    else getString(R.string.trail_sealed_wait_many, left)
                )
            } else {
                parts.add(getString(R.string.trail_sealed_own_open, own))
            }
        }
        val opened = ArrayList<String>()
        for (l in logs.values.sortedBy { it.day }) {
            if (l.day == day) continue
            if (l.sealedNote.isNotBlank() && l.sealedOpenDay in 1..today && l.day < today) {
                opened.add(getString(R.string.trail_sealed_item, (l.day - start + 1).toInt(), l.sealedNote))
            }
        }
        parts.addAll(opened)
        trailSealedTitle.visibility = if (parts.isEmpty()) View.GONE else View.VISIBLE
        trailSealedText.visibility = if (parts.isEmpty()) View.GONE else View.VISIBLE
        trailSealedText.text = parts.joinToString("\n\n")
        trailSealButton.visibility = if (!future && !sealing) View.VISIBLE else View.GONE
    }

    private fun bindCarryOver(today: Long, logs: Map<Long, DayLog>) {
        trailCarryList.removeAllViews()
        val yesterday = logs[today - 1]
        val carried = TrailStore.carriedKeys(this)
        val list = yesterday?.entries?.filter {
            it.status == TrailStore.MISSED &&
                !carried.contains(it.reminderId.toString() + ":" + yesterday.day + ":" + today)
        }.orEmpty()
        trailCarryBox.visibility = if (list.isEmpty()) View.GONE else View.VISIBLE
        val inflater = LayoutInflater.from(this)
        for (e in list) {
            val row = inflater.inflate(R.layout.item_carry, trailCarryList, false)
            row.findViewById<TextView>(R.id.carryTitle).text = e.title
            row.findViewById<MaterialButton>(R.id.carryButton).setOnClickListener { bringOver(e, today) }
            trailCarryList.addView(row)
        }
    }

    // Puts a task missed yesterday back on today's list at its old time (or in an hour if that passed).
    private fun bringOver(e: LogEntry, today: Long) {
        val cal = Calendar.getInstance()
        val old = Calendar.getInstance().apply { timeInMillis = e.at }
        cal.set(Calendar.HOUR_OF_DAY, old.get(Calendar.HOUR_OF_DAY))
        cal.set(Calendar.MINUTE, old.get(Calendar.MINUTE))
        cal.set(Calendar.SECOND, 0)
        cal.set(Calendar.MILLISECOND, 0)
        if (cal.timeInMillis <= System.currentTimeMillis() + 60_000L) {
            cal.timeInMillis = System.currentTimeMillis() + 3_600_000L
            cal.set(Calendar.SECOND, 0)
            cal.set(Calendar.MILLISECOND, 0)
        }
        val r = ReminderStore.add(this, e.title, cal.timeInMillis, Reminder.REPEAT_NONE, Reminder.ALERT_CALL, e.note)
        AlarmScheduler.schedule(this, r)
        TrailStore.markCarried(this, e.reminderId.toString() + ":" + TrailStore.epochDay(e.at) + ":" + today)
        TrailStore.sync(this)
        Toast.makeText(this, getString(R.string.msg_carried_over, clockFmt.format(Date(r.at))), Toast.LENGTH_SHORT).show()
        refreshRoad(keepChapter = true)
        refresh(animate = true)
    }

    private fun editDayNote() {
        val day = selectedTrailDay
        if (day > TrailStore.today() || day <= 0L) return
        val existing = TrailStore.logFor(this, day)?.dayNote.orEmpty()
        val input = EditText(this)
        input.inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_CAP_SENTENCES or
            InputType.TYPE_TEXT_FLAG_MULTI_LINE
        input.minLines = 3
        input.maxLines = 6
        input.gravity = Gravity.TOP or Gravity.START
        input.setText(existing)
        input.setSelection(input.text.length)
        input.setHint(R.string.hint_day_note)
        val pad = (20 * resources.displayMetrics.density).toInt()
        val wrap = FrameLayout(this)
        wrap.setPadding(pad, pad / 2, pad, 0)
        wrap.addView(
            input,
            FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
        )
        MaterialAlertDialogBuilder(this)
            .setTitle(R.string.dialog_day_note_title)
            .setView(wrap)
            .setPositiveButton(R.string.action_save) { _, _ ->
                TrailStore.setDayNote(this, day, input.text.toString())
                refreshRoad(keepChapter = true)
            }
            .setNegativeButton(R.string.action_cancel, null)
            .show()
    }

    // A note for your future self. It stays sealed for the next 15 days (one chapter).
    private fun sealNoteDialog() {
        val day = selectedTrailDay
        if (day > TrailStore.today() || day <= 0L) return
        val input = EditText(this)
        input.inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_CAP_SENTENCES or
            InputType.TYPE_TEXT_FLAG_MULTI_LINE
        input.minLines = 3
        input.maxLines = 6
        input.gravity = Gravity.TOP or Gravity.START
        input.setHint(R.string.hint_day_note)
        val pad = (20 * resources.displayMetrics.density).toInt()
        val column = LinearLayout(this)
        column.orientation = LinearLayout.VERTICAL
        column.setPadding(pad, pad / 2, pad, 0)
        val explain = TextView(this)
        explain.setText(R.string.seal_note_explain)
        explain.setTextSize(13f)
        explain.setTextColor(ContextCompat.getColor(this, R.color.text_muted))
        column.addView(explain)
        column.addView(
            input,
            LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
        )
        MaterialAlertDialogBuilder(this)
            .setTitle(R.string.dialog_seal_note_title)
            .setView(column)
            .setPositiveButton(R.string.action_seal) { _, _ ->
                val text = input.text.toString().trim()
                if (text.isEmpty()) {
                    Toast.makeText(this, R.string.msg_seal_empty, Toast.LENGTH_SHORT).show()
                } else {
                    TrailStore.sealNote(this, day, text, day + TrailStore.CHAPTER_DAYS)
                    Toast.makeText(this, R.string.msg_note_sealed, Toast.LENGTH_SHORT).show()
                    refreshRoad(keepChapter = true)
                }
            }
            .setNegativeButton(R.string.action_cancel, null)
            .show()
    }

    override fun onBackPressed() {
        if (settingsOpen) {
            if (settingsPane != PANE_HOME) showSettingsHome() else closeSettings()
            return
        }
        super.onBackPressed()
    }

    // ---- System bars / insets ----

    private fun applySystemBars() {
        window.statusBarColor = Color.TRANSPARENT
        window.navigationBarColor = Color.TRANSPARENT
        val night = (resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES
        val controller = WindowCompat.getInsetsController(window, window.decorView)
        controller.isAppearanceLightStatusBars = !night
        controller.isAppearanceLightNavigationBars = !night
    }

    private fun applyEdgeToEdgeInsets() {
        val baseTop = rootContainer.paddingTop
        ViewCompat.setOnApplyWindowInsetsListener(rootContainer) { _, insets ->
            val bars = insets.getInsets(
                WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.displayCutout()
            )
            rootContainer.setPadding(
                bars.left,
                baseTop + bars.top,
                bars.right,
                0
            )
            bottomNav.setPadding(
                bottomNav.paddingLeft,
                bottomNav.paddingTop,
                bottomNav.paddingRight,
                bars.bottom
            )
            insets
        }
    }

    private fun needsNotificationPermission(): Boolean =
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.POST_NOTIFICATIONS
            ) != PackageManager.PERMISSION_GRANTED

    private fun maybeRequestInitialNotificationPermission() {
        if (!needsNotificationPermission()) return
        val prefs = getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        if (!prefs.getBoolean(KEY_ASKED_NOTIF, false)) {
            prefs.edit().putBoolean(KEY_ASKED_NOTIF, true).apply()
            notifPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    private fun showNotificationsOffSnackbar(messageRes: Int = R.string.msg_notif_needed_snackbar) {
        Snackbar.make(rootContainer, messageRes, Snackbar.LENGTH_LONG)
            .setAction(R.string.action_open_settings) { openNotificationSettings() }
            .show()
    }

    companion object {
        private const val PREFS_NAME = "remember_prefs"
        private const val KEY_ASKED_NOTIF = "asked_notif"
        private const val DAY_MILLIS = 24 * 60 * 60 * 1000L
        private const val TEST_RING_DELAY_MS = 5000L
        private const val PANE_HOME = 0
        private const val PANE_ALERTS = 1
        private const val PANE_APPEARANCE = 2
        private const val PANE_CALLER = 3
        private const val PANE_CHECKIN = 4
        private const val PANE_TEST = 5
        private const val PANE_ABOUT = 6
    }
}
