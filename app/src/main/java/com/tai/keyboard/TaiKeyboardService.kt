
package com.tai.keyboard

import android.inputmethodservice.InputMethodService
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.media.AudioManager
import android.media.ToneGenerator
import android.view.Gravity
import android.view.HapticFeedbackConstants
import android.view.View
import android.view.inputmethod.EditorInfo
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView

class TaiKeyboardService : InputMethodService() {

    private lateinit var root: LinearLayout

    private var bangla = false
    private var numbers = false
    private var shift = false
    private var page = "keyboard"

    private val prefs by lazy {
        getSharedPreferences("tai_keyboard_prefs", MODE_PRIVATE)
    }

    private var selectedTheme: String
        get() = prefs.getString("theme", "Dark") ?: "Dark"
        set(value) = prefs.edit().putString("theme", value).apply()

    private var selectedAccent: String
        get() = prefs.getString("accent", "Blue") ?: "Blue"
        set(value) = prefs.edit().putString("accent", value).apply()

    private var soundEnabled: Boolean
        get() = prefs.getBoolean("key_sound", false)
        set(value) = prefs.edit().putBoolean("key_sound", value).apply()

    private var vibrationEnabled: Boolean
        get() = prefs.getBoolean("key_vibration", false)
        set(value) = prefs.edit().putBoolean("key_vibration", value).apply()

    private var keyboardSize: String
        get() = prefs.getString("keyboard_height", "Normal") ?: "Normal"
        set(value) = prefs.edit().putString("keyboard_height", value).apply()

    private var toneGenerator: ToneGenerator? = null

    private data class Palette(
        val background: Int,
        val key: Int,
        val text: Int
    )

    private fun dp(value: Int): Int =
        (value * resources.displayMetrics.density).toInt()

    private fun palette(): Palette {
        return when (selectedTheme) {
            "Light" -> Palette(
                Color.rgb(242, 244, 249),
                Color.WHITE,
                Color.rgb(30, 35, 50)
            )
            "Purple" -> Palette(
                Color.rgb(35, 24, 55),
                Color.rgb(66, 45, 95),
                Color.WHITE
            )
            "Ocean" -> Palette(
                Color.rgb(10, 35, 55),
                Color.rgb(20, 65, 85),
                Color.WHITE
            )
            "Rose" -> Palette(
                Color.rgb(55, 25, 40),
                Color.rgb(95, 48, 68),
                Color.WHITE
            )
            "Green" -> Palette(
                Color.rgb(20, 42, 32),
                Color.rgb(42, 75, 55),
                Color.WHITE
            )
            "Midnight" -> Palette(
                Color.rgb(8, 12, 25),
                Color.rgb(28, 34, 52),
                Color.WHITE
            )
            "Sunset" -> Palette(
                Color.rgb(55, 32, 28),
                Color.rgb(95, 55, 45),
                Color.WHITE
            )
            else -> Palette(
                Color.rgb(18, 20, 32),
                Color.rgb(43, 46, 62),
                Color.WHITE
            )
        }
    }

    private fun accent(): Int {
        return when (selectedAccent) {
            "Purple" -> Color.rgb(170, 110, 255)
            "Green" -> Color.rgb(70, 195, 125)
            "Pink" -> Color.rgb(255, 105, 160)
            "Orange" -> Color.rgb(255, 155, 65)
            "Cyan" -> Color.rgb(40, 195, 215)
            "Red" -> Color.rgb(235, 75, 85)
            else -> Color.rgb(90, 125, 255)
        }
    }

    private fun keyHeight(): Int {
        return when (keyboardSize) {
            "Small" -> 36
            "Large" -> 50
            else -> 43
        }
    }

    private fun shape(color: Int, radius: Int = 9): GradientDrawable {
        return GradientDrawable().apply {
            setColor(color)
            cornerRadius = dp(radius).toFloat()
        }
    }

    override fun onCreate() {
        super.onCreate()
        if (soundEnabled) initializeSound()
    }

    private fun initializeSound() {
        if (toneGenerator == null) {
            try {
                toneGenerator = ToneGenerator(
                    AudioManager.STREAM_SYSTEM,
                    30
                )
            } catch (_: Exception) {
                toneGenerator = null
            }
        }
    }

    private fun feedback(view: View) {
        if (soundEnabled) {
            initializeSound()
            try {
                toneGenerator?.startTone(
                    ToneGenerator.TONE_PROP_BEEP,
                    35
                )
            } catch (_: Exception) {
            }
        }

        if (vibrationEnabled) {
            view.performHapticFeedback(
                HapticFeedbackConstants.KEYBOARD_TAP
            )
        }
    }

    override fun onCreateInputView(): View {
        root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(5), dp(5), dp(5), dp(5))
        }

        render()
        return root
    }

    override fun onStartInput(
        attribute: EditorInfo?,
        restarting: Boolean
    ) {
        super.onStartInput(attribute, restarting)
        numbers = false
        shift = false
        page = "keyboard"
    }

    private fun button(
        parent: LinearLayout,
        label: String,
        weight: Float = 1f,
        color: Int = palette().key,
        action: () -> Unit
    ) {
        val b = Button(this).apply {
            text = label
            textSize = 14f
            isAllCaps = false
            setTextColor(palette().text)
            background = shape(color)
            setPadding(dp(2), 0, dp(2), 0)

            setOnClickListener {
                feedback(this)
                action()
            }
        }

        parent.addView(
            b,
            LinearLayout.LayoutParams(
                0,
                dp(keyHeight()),
                weight
            ).apply {
                setMargins(dp(2), dp(2), dp(2), dp(2))
            }
        )
    }

    private fun panelButton(
        label: String,
        action: () -> Unit
    ) {
        val b = Button(this).apply {
            text = label
            textSize = 14f
            isAllCaps = false
            setTextColor(palette().text)
            background = shape(palette().key)

            setOnClickListener {
                feedback(this)
                action()
            }
        }

        root.addView(
            b,
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                dp(42)
            ).apply {
                setMargins(dp(4), dp(2), dp(4), dp(2))
            }
        )
    }

    private fun heading(value: String) {
        root.addView(
            TextView(this).apply {
                text = value
                textSize = 16f
                gravity = Gravity.CENTER
                setTextColor(palette().text)
                setPadding(0, dp(7), 0, dp(7))
            }
        )
    }

    private fun row(
        labels: List<String>,
        action: (String) -> Unit
    ) {
        val line = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
        }

        labels.forEach { label ->
            button(line, label) { action(label) }
        }

        root.addView(line)
    }

    private fun header() {
        val line = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }

        line.addView(
            TextView(this).apply {
                text = "TAI Keyboard"
                textSize = 17f
                setTextColor(palette().text)
                gravity = Gravity.CENTER_VERTICAL
                setPadding(dp(7), 0, 0, 0)
            },
            LinearLayout.LayoutParams(0, dp(42), 1f)
        )

        button(line, "⚙", 0.8f, accent()) {
            page = "settings"
            render()
        }

        button(line, "Themes", 1.3f) {
            page = "themes"
            render()
        }

        root.addView(line)
    }

    private fun render() {
        if (!::root.isInitialized) return

        root.removeAllViews()
        root.setBackgroundColor(palette().background)
        header()

        when (page) {
            "settings" -> settingsPage()
            "themes" -> themesPage()
            "preview" -> previewPage()
            "emoji" -> emojiPage()
            "symbols" -> symbolsPage()
            "about" -> aboutPage()
            else -> {
                if (numbers) numberPage()
                else if (bangla) banglaPage()
                else englishPage()

                bottomBar()
            }
        }
    }

    private fun themesPage() {
        heading("Choose Your Theme")

        listOf(
            "Dark", "Light", "Purple", "Ocean",
            "Rose", "Green", "Midnight", "Sunset"
        ).forEach { name ->
            panelButton(
                (if (selectedTheme == name) "✓  " else "") + name
            ) {
                selectedTheme = name
                render()
            }
        }

        panelButton("Back to Keyboard") {
            page = "keyboard"
            render()
        }
    }

    private fun settingsPage() {
        heading("Keyboard Settings")

        panelButton("Key Sound: ${if (soundEnabled) "ON" else "OFF"}") {
            soundEnabled = !soundEnabled
            if (soundEnabled) initializeSound()
            render()
        }

        panelButton("Key Vibration: ${if (vibrationEnabled) "ON" else "OFF"}") {
            vibrationEnabled = !vibrationEnabled
            render()
        }

        heading("Keyboard Height")

        listOf("Small", "Normal", "Large").forEach { size ->
            panelButton(
                (if (keyboardSize == size) "✓  " else "") + size
            ) {
                keyboardSize = size
                render()
            }
        }

        heading("Accent Color")

        listOf(
            "Blue", "Purple", "Green", "Pink",
            "Orange", "Cyan", "Red"
        ).forEach { color ->
            panelButton(
                (if (selectedAccent == color) "✓  " else "") + color
            ) {
                selectedAccent = color
                render()
            }
        }

        panelButton("Keyboard Preview") {
            page = "preview"
            render()
        }

        panelButton("About TAI Keyboard") {
            page = "about"
            render()
        }

        panelButton("Reset All Settings") {
            prefs.edit().clear().apply()
            render()
        }

        panelButton("Back to Keyboard") {
            page = "keyboard"
            render()
        }
    }

    private fun previewPage() {
        heading("Keyboard Preview")

        listOf(
            listOf("q", "w", "e", "r", "t", "y", "u", "i", "o", "p"),
            listOf("a", "s", "d", "f", "g", "h", "j", "k", "l"),
            listOf("z", "x", "c", "v", "b", "n", "m")
        ).forEach { keys ->
            val line = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
            }

            keys.forEach { key ->
                line.addView(
                    TextView(this).apply {
                        text = key
                        textSize = 14f
                        gravity = Gravity.CENTER
                        setTextColor(palette().text)
                        background = shape(palette().key)
                    },
                    LinearLayout.LayoutParams(0, dp(38), 1f).apply {
                        setMargins(dp(2), dp(2), dp(2), dp(2))
                    }
                )
            }

            root.addView(line)
        }

        panelButton("Back to Settings") {
            page = "settings"
            render()
        }
    }

    private fun aboutPage() {
        heading("About TAI Keyboard")

        heading("The World in Your Keyboard")
        heading("Version 6.0")
        heading("English & Bengali Keyboard")
        heading("Themes • Emoji • Symbols")
        heading("Customizable Keyboard Settings")
        heading("AI features are not included")

        panelButton("Back to Settings") {
            page = "settings"
            render()
        }
    }

    private fun englishPage() {
        row(listOf("q", "w", "e", "r", "t", "y", "u", "i", "o", "p")) {
            type(if (shift) it.uppercase() else it)
        }

        row(listOf("a", "s", "d", "f", "g", "h", "j", "k", "l")) {
            type(if (shift) it.uppercase() else it)
        }

        val line = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
        }

        button(line, "⇧", 1.3f, accent()) {
            shift = !shift
            render()
        }

        listOf("z", "x", "c", "v", "b", "n", "m").forEach { key ->
            button(line, if (shift) key.uppercase() else key) {
                type(if (shift) key.uppercase() else key)

                if (shift) {
                    shift = false
                    render()
                }
            }
        }

        button(line, "⌫", 1.3f, accent()) {
            backspace()
        }

        root.addView(line)
    }

    private fun banglaPage() {
        row(listOf("অ", "আ", "ই", "ঈ", "উ", "ঊ", "এ", "ঐ", "ও", "ঔ")) { type(it) }
        row(listOf("ক", "খ", "গ", "ঘ", "চ", "ছ", "জ", "ঝ", "ঞ")) { type(it) }
        row(listOf("ট", "ঠ", "ড", "ঢ", "ণ", "ত", "থ", "দ", "ধ")) { type(it) }
        row(listOf("ন", "প", "ফ", "ব", "ভ", "ম", "য", "র", "ল")) { type(it) }
        row(listOf("শ", "ষ", "স", "হ", "ড়", "ঢ়", "য়", "ং", "ঃ")) { type(it) }
        row(listOf("্", "া", "ি", "ী", "ু", "ূ", "ে", "ৈ", "ো", "ৌ")) { type(it) }
        row(listOf("ৎ", "ঁ", "ৗ", "ৠ", "ৡ")) { type(it) }
    }

    private fun numberPage() {
        row(listOf("1", "2", "3", "4", "5", "6", "7", "8", "9", "0")) { type(it) }

        row(listOf("@", "#", "$", "%", "&", "-", "+", "(", ")", "/")) { type(it) }

        row(listOf("*", "\"", "'", ":", ";", "!", "?", "=", "_", "⌫")) {
            if (it == "⌫") backspace() else type(it)
        }

        panelButton("More Symbols") {
            page = "symbols"
            render()
        }
    }

    private fun symbolsPage() {
        heading("More Symbols")

        row(listOf("~", "`", "|", "•", "√", "π", "÷", "×", "€", "£")) { type(it) }
        row(listOf("^", "°", "=", "{", "}", "[", "]", "<", ">", "©")) { type(it) }
        row(listOf("®", "™", "✓", "৳", "¥", "¢", "§", "±", "∞", "⌫")) {
            if (it == "⌫") backspace() else type(it)
        }

        panelButton("Back to Keyboard") {
            page = "keyboard"
            render()
        }
    }

    private fun emojiPage() {
        heading("Emoji Collection")

        val emojis = listOf(
            "😀", "😃", "😄", "😁", "😆", "😅", "😂", "🤣",
            "😊", "😍", "🥰", "😘", "😎", "🤔", "😭", "😴",
            "❤️", "🧡", "💛", "💚", "💙", "💜", "🖤", "🤍",
            "👍", "👎", "👏", "🙏", "🤝", "💪", "🔥", "⭐",
            "🎉", "🎂", "🌹", "🌸", "🌍", "☀️", "🌙", "⚽"
        )

        emojis.chunked(8).forEach { group ->
            row(group) { type(it) }
        }

        panelButton("Back to Keyboard") {
            page = "keyboard"
            render()
        }
    }

    private fun bottomBar() {
        val line = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
        }

        button(line, "😀", 0.9f) {
            page = "emoji"
            render()
        }

        button(line, if (numbers) "ABC" else "?123", 1.1f) {
            numbers = !numbers
            render()
        }

        button(line, if (bangla) "EN" else "বাংলা", 1.3f, accent()) {
            bangla = !bangla
            numbers = false
            render()
        }

        button(line, "Space", 2.4f) { type(" ") }
        button(line, ".", 0.7f) { type(".") }

        button(line, "↵", 0.9f, accent()) {
            enterAction()
        }

        root.addView(line)
    }

    private fun type(value: String) {
        currentInputConnection?.commitText(value, 1)
    }

    private fun backspace() {
        val connection = currentInputConnection ?: return

        val before = connection.getTextBeforeCursor(2, 0)

        if (!before.isNullOrEmpty()) {
            val last = before.last()

            val deleteLength = when {
                last.isSurrogate() && before.length >= 2 -> 2
                last.code in 0x09C1..0x09C4 -> 1
                last.code in 0x09BE..0x09C0 -> 1
                last.code == 0x09CD -> 1
                else -> 1
            }

            connection.deleteSurroundingText(deleteLength, 0)
        } else {
            connection.deleteSurroundingText(1, 0)
        }
    }

    private fun enterAction() {
        val action = currentInputEditorInfo
            ?.imeOptions
            ?.and(EditorInfo.IME_MASK_ACTION)
            ?: EditorInfo.IME_ACTION_NONE

        if (
            action != EditorInfo.IME_ACTION_NONE &&
            action != EditorInfo.IME_ACTION_UNSPECIFIED
        ) {
            currentInputConnection?.performEditorAction(action)
        } else {
            type("\n")
        }
    }

    override fun onDestroy() {
        try {
            toneGenerator?.release()
        } catch (_: Exception) {
        }

        toneGenerator = null
        super.onDestroy()
    }
}
