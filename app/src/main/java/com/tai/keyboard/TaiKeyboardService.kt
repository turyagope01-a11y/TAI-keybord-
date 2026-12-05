
package com.tai.keyboard

import android.inputmethodservice.InputMethodService
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.media.AudioManager
import android.media.ToneGenerator
import android.os.Build
import android.view.Gravity
import android.view.HapticFeedbackConstants
import android.view.View
import android.view.inputmethod.EditorInfo
import android.widget.*
import android.text.TextWatcher
import android.text.Editable
import java.text.BreakIterator
import java.util.Locale

class TaiKeyboardService : InputMethodService() {

    private lateinit var root: LinearLayout
    private var bangla = false
    private var shift = false
    private var numberMode = false
    private var page = "keyboard"
    private var emojiCategory = "Smileys"
    private var tone: ToneGenerator? = null

    private val prefs by lazy {
        getSharedPreferences("tai_keyboard_prefs", MODE_PRIVATE)
    }

    private var soundEnabled: Boolean
        get() = prefs.getBoolean("sound", false)
        set(v) { prefs.edit().putBoolean("sound", v).apply() }

    private var vibrationEnabled: Boolean
        get() = prefs.getBoolean("vibration", true)
        set(v) { prefs.edit().putBoolean("vibration", v).apply() }

    private var darkMode: Boolean
        get() = prefs.getBoolean("dark", false)
        set(v) { prefs.edit().putBoolean("dark", v).apply() }

    private val bg: Int
        get() = if (darkMode) Color.rgb(30, 32, 38) else Color.rgb(239, 241, 246)

    private val keyColor: Int
        get() = if (darkMode) Color.rgb(65, 68, 76) else Color.WHITE

    private val specialColor: Int
        get() = if (darkMode) Color.rgb(85, 91, 105) else Color.rgb(215, 220, 232)

    private val ink: Int
        get() = if (darkMode) Color.WHITE else Color.rgb(35, 39, 48)

    private val accent: Int
        get() = Color.rgb(85, 105, 190)

    private fun dp(v: Int): Int =
        (v * resources.displayMetrics.density).toInt()

    private fun shape(color: Int, radius: Int = 7): GradientDrawable {
        return GradientDrawable().apply {
            setColor(color)
            cornerRadius = dp(radius).toFloat()
        }
    }

    override fun onCreate() {
        super.onCreate()
        if (soundEnabled) initTone()
    }

    override fun onCreateInputView(): View {
        root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(3), dp(4), dp(3), dp(5))
        }
        render()
        return root
    }

    override fun onStartInput(attribute: EditorInfo?, restarting: Boolean) {
        super.onStartInput(attribute, restarting)
        page = "keyboard"
        numberMode = false
        shift = false
        render()
    }

    private fun initTone() {
        if (tone == null) {
            try {
                tone = ToneGenerator(AudioManager.STREAM_SYSTEM, 35)
            } catch (_: Exception) {
                tone = null
            }
        }
    }

    private fun feedback(view: View) {
        if (soundEnabled) {
            initTone()
            try {
                tone?.startTone(ToneGenerator.TONE_PROP_BEEP, 30)
            } catch (_: Exception) { }
        }
        if (vibrationEnabled) {
            view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
        }
    }

    private fun makeText(
        value: String,
        size: Float = 15f,
        color: Int = ink
    ): TextView {
        return TextView(this).apply {
            text = value
            textSize = size
            setTextColor(color)
            gravity = Gravity.CENTER
            typeface = Typeface.DEFAULT
            includeFontPadding = true
        }
    }

    private fun addKey(
        line: LinearLayout,
        label: String,
        weight: Float = 1f,
        special: Boolean = false,
        height: Int = 43,
        action: () -> Unit
    ) {
        val key = makeText(label, if (label.length > 2) 13f else 18f)
        key.background = shape(if (special) specialColor else keyColor, 6)
        key.elevation = dp(1).toFloat()
        key.setPadding(dp(1), 0, dp(1), 0)
        key.isClickable = true
        key.isFocusable = true
        key.setOnClickListener {
            feedback(it)
            action()
        }
        line.addView(
            key,
            LinearLayout.LayoutParams(0, dp(height), weight).apply {
                setMargins(dp(2), dp(3), dp(2), dp(3))
            }
        )
    }

    private fun addRow(
        labels: List<String>,
        height: Int = 43,
        special: Set<String> = emptySet(),
        action: (String) -> Unit
    ) {
        val line = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
        }
        labels.forEach { label ->
            addKey(line, label, special = label in special, height = height) {
                action(label)
            }
        }
        root.addView(line)
    }

    private fun addWideButton(
        label: String,
        action: () -> Unit
    ) {
        val b = makeText(label, 14f)
        b.background = shape(specialColor, 8)
        b.setOnClickListener {
            feedback(it)
            action()
        }
        root.addView(
            b,
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                dp(40)
            ).apply {
                setMargins(dp(3), dp(3), dp(3), dp(3))
            }
        )
    }

    private fun addToolbarButton(
        line: LinearLayout,
        label: String,
        action: () -> Unit
    ) {
        val b = makeText(label, 19f)
        b.background = shape(bg, 20)
        b.setOnClickListener {
            feedback(it)
            action()
        }
        line.addView(
            b,
            LinearLayout.LayoutParams(0, dp(39), 1f)
        )
    }

    private fun render() {
        if (!::root.isInitialized) return
        root.removeAllViews()
        root.setBackgroundColor(bg)

        when (page) {
            "emoji" -> emojiPage()
            "symbols" -> symbolsPage()
            "settings" -> settingsPage()
            "clipboard" -> clipboardPage()
            else -> keyboardPage()
        }
    }

    private fun toolbar() {
        val line = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
        }
        addToolbarButton(line, "⌄") { page = "keyboard"; render() }
        addToolbarButton(line, "📋") { page = "clipboard"; render() }
        addToolbarButton(line, "😀") { page = "emoji"; render() }
        addToolbarButton(line, "⚙") { page = "settings"; render() }
        addToolbarButton(line, "⋯") { page = "symbols"; render() }
        root.addView(line)
    }

    private fun keyboardPage() {
        toolbar()

        // Number row
        addRow(listOf("1","2","3","4","5","6","7","8","9","0"), 37) {
            type(it)
        }

        if (!numberMode && !bangla) {
            val first = listOf("q","w","e","r","t","y","u","i","o","p")
            val second = listOf("a","s","d","f","g","h","j","k","l")
            val third = listOf("z","x","c","v","b","n","m")

            addRow(first) { type(if (shift) it.uppercase(Locale.ROOT) else it) }
            addRow(second) { type(if (shift) it.uppercase(Locale.ROOT) else it) }

            val line = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
            }
            addKey(line, "⇧", 1.35f, true) {
                shift = !shift
                render()
            }
            third.forEach { letter ->
                addKey(line, if (shift) letter.uppercase(Locale.ROOT) else letter) {
                    type(if (shift) letter.uppercase(Locale.ROOT) else letter)
                    if (shift) { shift = false; render() }
                }
            }
            addKey(line, "⌫", 1.35f, true) { backspace() }
            root.addView(line)

        } else if (bangla && !numberMode) {
            addRow(listOf("অ","আ","ই","ঈ","উ","ঊ","এ","ঐ","ও","ঔ")) { type(it) }
            addRow(listOf("ক","খ","গ","ঘ","ঙ","চ","ছ","জ","ঝ")) { type(it) }
            addRow(listOf("ট","ঠ","ড","ঢ","ণ","ত","থ","দ","ধ")) { type(it) }

            val line = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
            }
            addKey(line, "্", 0.9f) { type("্") }
            listOf("ন","প","ফ","ব","ভ","ম","য").forEach {
                addKey(line, it) { type(it) }
            }
            addKey(line, "⌫", 1.3f, true) { backspace() }
            root.addView(line)

            addRow(listOf("র","ল","শ","ষ","স","হ","ড়","ঢ়","য়")) { type(it) }
            addRow(listOf("া","ি","ী","ু","ূ","ৃ","ে","ৈ","ো","ৌ"), 39) { type(it) }
            addRow(listOf("ং","ঃ","ঁ","ৎ","ৗ"), 38) { type(it) }

        } else {
            addRow(listOf("@","#","$","%","&","-","+","(",")","/")) { type(it) }
            addRow(listOf("*","\"",":",";","!","?","=","_","'")) { type(it) }
            addRow(listOf("~","`","|","•","√","π","÷","×","€","£")) { type(it) }
            val line = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
            }
            addKey(line, "ABC", 1.3f, true) {
                numberMode = false
                render()
            }
            addKey(line, "⌫", 1.3f, true) { backspace() }
            root.addView(line)
        }

        bottomBar()
    }

    private fun bottomBar() {
        val line = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
        }

        addKey(line, "?123", 1.15f, true) {
            numberMode = !numberMode
            render()
        }
        addKey(line, "😀", 0.9f, true) {
            page = "emoji"
            render()
        }
        addKey(line, if (bangla) "EN" else "বাংলা", 1.25f, true) {
            bangla = !bangla
            numberMode = false
            render()
        }
        addKey(line, ",", 0.7f) { type(",") }
        addKey(line, "English", 3.0f) { type(" ") }
        addKey(line, ".", 0.7f) { type(".") }
        addKey(line, "↵", 1.0f, true) { enterAction() }

        root.addView(line)
    }

    private fun emojiPage() {
        toolbar()
        val title = makeText("Emoji Library", 17f)
        root.addView(title, LinearLayout.LayoutParams(-1, dp(38)))

        val search = EditText(this).apply {
            hint = "Search emoji"
            textSize = 15f
            setSingleLine(true)
            setTextColor(ink)
            setHintTextColor(if (darkMode) Color.LTGRAY else Color.GRAY)
            setPadding(dp(12), 0, dp(12), 0)
            background = shape(keyColor, 18)
        }
        root.addView(search, LinearLayout.LayoutParams(-1, dp(42)).apply {
            setMargins(dp(5), dp(3), dp(5), dp(5))
        })

        val categories = listOf(
            "Smileys", "People", "Nature", "Food",
            "Travel", "Activities", "Objects", "Symbols", "Flags"
        )
        val categoryLine = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
        }
        categories.forEach { category ->
            val b = makeText(category.take(3), 12f)
            b.background = shape(
                if (emojiCategory == category) accent else specialColor,
                12
            )
            b.setOnClickListener {
                emojiCategory = category
                render()
            }
            categoryLine.addView(
                b,
                LinearLayout.LayoutParams(0, dp(35), 1f).apply {
                    setMargins(dp(1), dp(2), dp(1), dp(2))
                }
            )
        }
        root.addView(categoryLine)

        val scroll = ScrollView(this)
        val grid = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
        }
        val all = emojiMap[emojiCategory] ?: emojiMap["Smileys"]!!
        val filtered = all
        filtered.chunked(8).forEach { group ->
            val line = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
            }
            group.forEach { emoji ->
                addKey(line, emoji, height = 43) {
                    type(emoji)
                }
            }
            while (line.childCount < 8) {
                line.addView(View(this), LinearLayout.LayoutParams(0, dp(43), 1f))
            }
            grid.addView(line)
        }
        scroll.addView(grid)
        root.addView(scroll, LinearLayout.LayoutParams(-1, 0, 1f))

        search.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                // Emoji search filters the visible collection by matching emoji text.
                // Search text can be used to find an emoji by pasting its character.
                val query = s?.toString()?.trim().orEmpty()
                grid.removeAllViews()
                val results = if (query.isEmpty()) all else all.filter { it.contains(query) }
                results.chunked(8).forEach { group ->
                    val line = LinearLayout(this@TaiKeyboardService).apply {
                        orientation = LinearLayout.HORIZONTAL
                    }
                    group.forEach { emoji ->
                        addKey(line, emoji, height = 43) { type(emoji) }
                    }
                    grid.addView(line)
                }
            }
            override fun afterTextChanged(s: Editable?) {}
        })
        addWideButton("Back to Keyboard") { page = "keyboard"; render() }
    }

    private val emojiMap = mapOf(
        "Smileys" to listOf(
            "😀","😃","😄","😁","😆","😅","😂","🤣","😊","😇",
            "🙂","🙃","😉","😍","🥰","😘","😗","😎","🤓","🤔",
            "🫡","🤗","🤭","🤫","😐","😶","🙄","😏","😴","🥱",
            "😭","😢","😤","😡","🤯","🥳","🤩","😬","🤒","🤕"
        ),
        "People" to listOf(
            "👋","🤚","✋","🖐️","👌","🤌","🤏","✌️","🤞","🤟",
            "🤘","🤙","👈","👉","👆","👇","👍","👎","👏","🙌",
            "👐","🤲","🙏","💪","🦾","🫶","🧑","👶","👦","👧",
            "🧑‍🎓","🧑‍🏫","🧑‍💻","👨‍👩‍👧‍👦"
        ),
        "Nature" to listOf(
            "🐶","🐱","🐭","🐹","🐰","🦊","🐻","🐼","🐨","🐯",
            "🦁","🐮","🐷","🐸","🐵","🐔","🐧","🐦","🦋","🐢",
            "🌸","🌹","🌻","🌼","🌷","🌳","🌴","🍀","🌈","☀️",
            "🌤️","⛅","🌧️","⛈️","❄️","🔥","🌙","⭐","🌍","🌊"
        ),
        "Food" to listOf(
            "🍎","🍐","🍊","🍋","🍌","🍉","🍇","🍓","🫐","🍒",
            "🍑","🥭","🍍","🥥","🥝","🍅","🥑","🥦","🥕","🌽",
            "🍞","🥐","🧀","🍕","🍔","🍟","🌭","🍿","🍩","🍪",
            "🎂","🍰","🧁","🍫","🍬","☕","🧋","🥤","🍵","🍦"
        ),
        "Travel" to listOf(
            "🚗","🚕","🚌","🚎","🏎️","🚓","🚑","🚒","🚲","🛵",
            "🏍️","✈️","🚀","🚁","🚂","🚆","🚢","⛵","🚉","🗺️",
            "🏠","🏡","🏢","🏫","🏥","🏖️","🏝️","🏔️","🌋","⛺"
        ),
        "Activities" to listOf(
            "⚽","🏀","🏈","⚾","🎾","🏐","🏏","🏸","🥊","🏓",
            "🎮","🎯","🎲","🎹","🎸","🎤","🎧","🎨","🎬","🎭",
            "🏆","🥇","🎖️","🎉","🎊","🎈","🎁","🎂","🎄","🎃"
        ),
        "Objects" to listOf(
            "📱","💻","⌨️","🖥️","🖨️","📷","📹","📺","🔋","💡",
            "📚","📖","✏️","🖊️","📝","📌","📎","🔒","🔑","🔨",
            "⚙️","🧭","⏰","⌚","💰","💎","🎵","🎶","📦","🛍️"
        ),
        "Symbols" to listOf(
            "❤️","🧡","💛","💚","💙","💜","🖤","🤍","🤎","💔",
            "❣️","💕","💞","💓","💗","💖","💘","💝","💟","☮️",
            "✝️","☯️","♻️","⚠️","🚫","✅","❌","⭐","🌟","💯"
        ),
        "Flags" to listOf(
            "🇧🇩","🇮🇳","🇵🇰","🇳🇵","🇱🇰","🇯🇵","🇨🇳","🇰🇷",
            "🇺🇸","🇬🇧","🇨🇦","🇦🇺","🇧🇷","🇫🇷","🇩🇪","🇮🇹"
        )
    )

    private fun symbolsPage() {
        toolbar()
        addWideButton("Symbols") { }
        addRow(listOf("~","`","|","•","√","π","÷","×","€","£")) { type(it) }
        addRow(listOf("^","°","=","{","}","[","]","<",">","©")) { type(it) }
        addRow(listOf("®","™","✓","৳","¥","¢","§","±","∞","%")) { type(it) }
        addWideButton("Back to Keyboard") { page = "keyboard"; render() }
    }

    private fun settingsPage() {
        toolbar()
        addWideButton("Theme: ${if (darkMode) "Dark" else "Light"}") {
            darkMode = !darkMode
            render()
        }
        addWideButton("Key Sound: ${if (soundEnabled) "ON" else "OFF"}") {
            soundEnabled = !soundEnabled
            if (soundEnabled) initTone()
            render()
        }
        addWideButton("Vibration: ${if (vibrationEnabled) "ON" else "OFF"}") {
            vibrationEnabled = !vibrationEnabled
            render()
        }
        addWideButton("About TAI Keyboard 7.0") {
            Toast.makeText(this, "TAI Keyboard 7.0", Toast.LENGTH_SHORT).show()
        }
        addWideButton("Back to Keyboard") { page = "keyboard"; render() }
    }

    private fun clipboardPage() {
        toolbar()
        val manager = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        addWideButton("Paste Latest Clipboard") {
            val clip = manager.primaryClip
            if (clip != null && clip.itemCount > 0) {
                val value = clip.getItemAt(0).coerceToText(this)
                currentInputConnection?.commitText(value, 1)
            } else {
                Toast.makeText(this, "Clipboard is empty", Toast.LENGTH_SHORT).show()
            }
        }
        addWideButton("Back to Keyboard") { page = "keyboard"; render() }
    }

    private fun type(value: String) {
        currentInputConnection?.commitText(value, 1)
    }

    private fun backspace() {
        val connection = currentInputConnection ?: return
        val before = connection.getTextBeforeCursor(100, 0)?.toString().orEmpty()
        if (before.isEmpty()) {
            connection.deleteSurroundingText(1, 0)
            return
        }

        val iterator = BreakIterator.getCharacterInstance(Locale.getDefault())
        iterator.setText(before)
        val end = before.length
        var start = iterator.preceding(end)

        if (start == BreakIterator.DONE || start < 0) {
            start = end - Character.charCount(before.codePointBefore(end))
        }

        val deleteCount = end - start
        if (deleteCount > 0) {
            connection.deleteSurroundingText(deleteCount, 0)
        } else {
            connection.deleteSurroundingText(1, 0)
        }
    }

    private fun enterAction() {
        val action = currentInputEditorInfo?.imeOptions
            ?.and(EditorInfo.IME_MASK_ACTION) ?: EditorInfo.IME_ACTION_NONE

        if (action != EditorInfo.IME_ACTION_NONE &&
            action != EditorInfo.IME_ACTION_UNSPECIFIED) {
            currentInputConnection?.performEditorAction(action)
        } else {
            type("\n")
        }
    }

    override fun onDestroy() {
        try {
            tone?.release()
        } catch (_: Exception) { }
        tone = null
        super.onDestroy()
    }
}
