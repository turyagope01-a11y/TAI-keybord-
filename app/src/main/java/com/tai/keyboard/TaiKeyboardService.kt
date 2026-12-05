
package com.tai.keyboard

import android.inputmethodservice.InputMethodService
import android.view.View
import android.view.Gravity
import android.view.HapticFeedbackConstants
import android.view.inputmethod.EditorInfo
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.media.AudioManager
import android.media.ToneGenerator
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView

class TaiKeyboardService : InputMethodService() {

    private lateinit var root: LinearLayout

    private var isBangla = false
    private var isNumber = false
    private var isShift = false
    private var showThemes = false
    private var showSettings = false
    private var showEmoji = false

    private val prefs by lazy {
        getSharedPreferences("tai_keyboard_prefs", MODE_PRIVATE)
    }

    private var currentTheme: String
        get() = prefs.getString("theme", "Dark") ?: "Dark"
        set(value) {
            prefs.edit().putString("theme", value).apply()
        }

    private var keySound: Boolean
        get() = prefs.getBoolean("key_sound", false)
        set(value) {
            prefs.edit().putBoolean("key_sound", value).apply()
        }

    private var keyVibration: Boolean
        get() = prefs.getBoolean("key_vibration", false)
        set(value) {
            prefs.edit().putBoolean("key_vibration", value).apply()
        }

    private var keyboardHeight: String
        get() = prefs.getString("keyboard_height", "Normal") ?: "Normal"
        set(value) {
            prefs.edit().putString("keyboard_height", value).apply()
        }

    private data class Theme(
        val background: Int,
        val key: Int,
        val text: Int,
        val accent: Int
    )

    private fun theme(): Theme {
        return when (currentTheme) {
            "Light" -> Theme(
                Color.rgb(242, 244, 248),
                Color.WHITE,
                Color.rgb(30, 35, 50),
                Color.rgb(70, 100, 220)
            )

            "Purple" -> Theme(
                Color.rgb(35, 24, 55),
                Color.rgb(66, 45, 95),
                Color.WHITE,
                Color.rgb(180, 120, 255)
            )

            "Ocean" -> Theme(
                Color.rgb(10, 35, 55),
                Color.rgb(20, 65, 85),
                Color.WHITE,
                Color.rgb(40, 190, 210)
            )

            "Rose" -> Theme(
                Color.rgb(55, 25, 40),
                Color.rgb(95, 48, 68),
                Color.WHITE,
                Color.rgb(255, 115, 160)
            )

            "Green" -> Theme(
                Color.rgb(20, 42, 32),
                Color.rgb(42, 75, 55),
                Color.WHITE,
                Color.rgb(90, 200, 130)
            )

            else -> Theme(
                Color.rgb(18, 20, 32),
                Color.rgb(43, 46, 62),
                Color.WHITE,
                Color.rgb(100, 125, 255)
            )
        }
    }

    private fun dp(value: Int): Int =
        (value * resources.displayMetrics.density).toInt()

    private fun heightValue(): Int {
        return when (keyboardHeight) {
            "Small" -> 230
            "Large" -> 330
            else -> 280
        }
    }

    override fun onCreateInputView(): View {
        root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(5), dp(5), dp(5), dp(5))
        }

        renderKeyboard()
        return root
    }

    private fun makeBackground(
        color: Int,
        radius: Int = 9
    ): GradientDrawable {
        return GradientDrawable().apply {
            setColor(color)
            cornerRadius = dp(radius).toFloat()
        }
    }

    private fun playKeyFeedback(view: View) {
        if (keySound) {
            try {
                val tone = ToneGenerator(AudioManager.STREAM_SYSTEM, 35)
                tone.startTone(ToneGenerator.TONE_PROP_BEEP, 35)
                view.postDelayed({ tone.release() }, 100)
            } catch (_: Exception) {
            }
        }

        if (keyVibration) {
            view.performHapticFeedback(
                HapticFeedbackConstants.KEYBOARD_TAP
            )
        }
    }

    private fun addButton(
        parent: LinearLayout,
        label: String,
        weight: Float = 1f,
        color: Int = theme().key,
        action: () -> Unit
    ) {
        val button = Button(this).apply {
            text = label
            textSize = 15f
            setTextColor(theme().text)
            isAllCaps = false
            this.background = makeBackground(color)
            setPadding(dp(2), 0, dp(2), 0)

            setOnClickListener {
                playKeyFeedback(this)
                action()
            }
        }

        val params = LinearLayout.LayoutParams(
            0,
            dp(43),
            weight
        ).apply {
            setMargins(dp(2), dp(2), dp(2), dp(2))
        }

        parent.addView(button, params)
    }

    private fun addRow(
        labels: List<String>,
        action: (String) -> Unit
    ) {
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
        }

        labels.forEach { label ->
            addButton(row, label) {
                action(label)
            }
        }

        root.addView(row)
    }

    private fun addPanelButton(
        label: String,
        action: () -> Unit
    ) {
        val button = Button(this).apply {
            text = label
            textSize = 15f
            isAllCaps = false
            setTextColor(theme().text)
            this.background = makeBackground(theme().key)
            setOnClickListener {
                action()
            }
        }

        root.addView(
            button,
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                dp(43)
            ).apply {
                setMargins(dp(5), dp(3), dp(5), dp(3))
            }
        )
    }

    private fun addHeading(textValue: String) {
        val heading = TextView(this).apply {
            text = textValue
            textSize = 17f
            gravity = Gravity.CENTER
            setTextColor(theme().text)
            setPadding(0, dp(8), 0, dp(8))
        }

        root.addView(heading)
    }

    private fun renderKeyboard() {
        root.removeAllViews()
        root.setBackgroundColor(theme().background)

        root.minimumHeight = dp(heightValue())

        val header = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }

        val title = TextView(this).apply {
            text = "TAI Keyboard"
            textSize = 17f
            setTextColor(theme().text)
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(8), 0, 0, 0)
        }

        header.addView(
            title,
            LinearLayout.LayoutParams(0, dp(40), 1f)
        )

        addButton(header, "⚙", 0.8f, theme().accent) {
            showSettings = true
            showThemes = false
            showEmoji = false
            renderKeyboard()
        }

        addButton(header, "Themes", 1.3f) {
            showThemes = true
            showSettings = false
            showEmoji = false
            renderKeyboard()
        }

        root.addView(header)

        when {
            showSettings -> renderSettings()
            showThemes -> renderThemePanel()
            showEmoji -> renderEmojiPanel()
            isNumber -> renderNumberKeyboard()
            isBangla -> renderBanglaKeyboard()
            else -> renderEnglishKeyboard()
        }

        if (!showSettings && !showThemes) {
            renderBottomBar()
        }
    }

    private fun renderThemePanel() {
        addHeading("Choose Your Theme")

        listOf(
            "Dark", "Light", "Purple",
            "Ocean", "Rose", "Green"
        ).forEach { name ->

            val selected = currentTheme == name

            addPanelButton(
                (if (selected) "✓  " else "") + name
            ) {
                currentTheme = name
                renderKeyboard()
            }
        }

        addPanelButton("Back to Keyboard") {
            showThemes = false
            renderKeyboard()
        }
    }

    private fun renderSettings() {
        addHeading("Keyboard Settings")

        addPanelButton(
            "Key Sound: " + if (keySound) "ON" else "OFF"
        ) {
            keySound = !keySound
            renderKeyboard()
        }

        addPanelButton(
            "Key Vibration: " + if (keyVibration) "ON" else "OFF"
        ) {
            keyVibration = !keyVibration
            renderKeyboard()
        }

        addHeading("Keyboard Height")

        listOf("Small", "Normal", "Large").forEach { size ->
            addPanelButton(
                (if (keyboardHeight == size) "✓  " else "") + size
            ) {
                keyboardHeight = size
                renderKeyboard()
            }
        }

        addPanelButton("Back to Keyboard") {
            showSettings = false
            renderKeyboard()
        }
    }

    private fun renderEnglishKeyboard() {
        addRow(
            listOf("q", "w", "e", "r", "t", "y", "u", "i", "o", "p")
        ) {
            typeText(if (isShift) it.uppercase() else it)
        }

        addRow(
            listOf("a", "s", "d", "f", "g", "h", "j", "k", "l")
        ) {
            typeText(if (isShift) it.uppercase() else it)
        }

        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
        }

        addButton(row, "⇧", 1.3f, theme().accent) {
            isShift = !isShift
            renderKeyboard()
        }

        listOf("z", "x", "c", "v", "b", "n", "m").forEach {
            addButton(row, if (isShift) it.uppercase() else it) {
                typeText(if (isShift) it.uppercase() else it)

                if (isShift) {
                    isShift = false
                    renderKeyboard()
                }
            }
        }

        addButton(row, "⌫", 1.3f, theme().accent) {
            backspace()
        }

        root.addView(row)
    }

    private fun renderBanglaKeyboard() {
        addRow(
            listOf("অ", "আ", "ই", "ঈ", "উ", "ঊ", "এ", "ঐ", "ও", "ঔ")
        ) {
            typeText(it)
        }

        addRow(
            listOf("ক", "খ", "গ", "ঘ", "চ", "ছ", "জ", "ঝ", "ঞ")
        ) {
            typeText(it)
        }

        addRow(
            listOf("ট", "ঠ", "ড", "ঢ", "ণ", "ত", "থ", "দ", "ধ")
        ) {
            typeText(it)
        }

        addRow(
            listOf("ন", "প", "ফ", "ব", "ভ", "ম", "য", "র", "ল")
        ) {
            typeText(it)
        }

        addRow(
            listOf("শ", "ষ", "স", "হ", "ড়", "ঢ়", "য়", "ং", "ঃ")
        ) {
            typeText(it)
        }

        addRow(
            listOf("্", "া", "ি", "ী", "ু", "ূ", "ে", "ৈ", "ো", "ৌ")
        ) {
            typeText(it)
        }
    }

    private fun renderNumberKeyboard() {
        addRow(
            listOf("1", "2", "3", "4", "5", "6", "7", "8", "9", "0")
        ) {
            typeText(it)
        }

        addRow(
            listOf("@", "#", "$", "%", "&", "-", "+", "(", ")", "/")
        ) {
            typeText(it)
        }

        addRow(
            listOf("*", "\"", "'", ":", ";", "!", "?", "=", "_", "⌫")
        ) {
            if (it == "⌫") backspace() else typeText(it)
        }

        addPanelButton("More Symbols") {
            renderSymbols()
        }
    }

    private fun renderSymbols() {
        root.removeAllViews()
        root.setBackgroundColor(theme().background)

        addHeading("Symbols")

        addRow(
            listOf("~", "`", "|", "•", "√", "π", "÷", "×", "€", "£")
        ) {
            typeText(it)
        }

        addRow(
            listOf("^", "°", "=", "{", "}", "[", "]", "<", ">", "©")
        ) {
            typeText(it)
        }

        addRow(
            listOf("®", "™", "✓", "٪", "৳", "¥", "¢", "§", "±", "∞")
        ) {
            typeText(it)
        }

        addPanelButton("Back to Keyboard") {
            renderKeyboard()
        }
    }

    private fun renderEmojiPanel() {
        addHeading("Emoji Collection")

        val emojis = listOf(
            "😀", "😃", "😄", "😁", "😆", "😅", "😂", "🤣",
            "😊", "😍", "🥰", "😘", "😎", "🤔", "😭", "😴",
            "❤️", "🧡", "💛", "💚", "💙", "💜", "🖤", "🤍",
            "👍", "👎", "👏", "🙏", "🤝", "💪", "🔥", "⭐",
            "🎉", "🎂", "🌹", "🌸", "🌍", "☀️", "🌙", "⚽"
        )

        emojis.chunked(8).forEach { group ->
            addRow(group) {
                typeText(it)
            }
        }

        addPanelButton("Back to Keyboard") {
            showEmoji = false
            renderKeyboard()
        }
    }

    private fun renderBottomBar() {
        val bottom = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
        }

        addButton(bottom, "😀", 0.9f) {
            showEmoji = true
            renderKeyboard()
        }

        addButton(
            bottom,
            if (isNumber) "ABC" else "?123",
            1.1f
        ) {
            isNumber = !isNumber
            renderKeyboard()
        }

        addButton(
            bottom,
            if (isBangla) "EN" else "বাংলা",
            1.3f,
            theme().accent
        ) {
            isBangla = !isBangla
            isNumber = false
            renderKeyboard()
        }

        addButton(bottom, "Space", 2.4f) {
            typeText(" ")
        }

        addButton(bottom, ".", 0.7f) {
            typeText(".")
        }

        addButton(bottom, "↵", 0.9f, theme().accent) {
            enterAction()
        }

        root.addView(bottom)
    }

    private fun typeText(value: String) {
        currentInputConnection?.commitText(value, 1)
    }

    private fun backspace() {
        currentInputConnection?.deleteSurroundingText(1, 0)
    }

    private fun enterAction() {
        val info = currentInputEditorInfo

        val action = info?.imeOptions
            ?.and(EditorInfo.IME_MASK_ACTION)
            ?: EditorInfo.IME_ACTION_NONE

        if (
            action != EditorInfo.IME_ACTION_NONE &&
            action != EditorInfo.IME_ACTION_UNSPECIFIED
        ) {
            currentInputConnection?.performEditorAction(action)
        } else {
            typeText("\n")
        }
    }
}
