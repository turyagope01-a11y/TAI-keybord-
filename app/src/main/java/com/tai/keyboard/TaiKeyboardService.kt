
package com.tai.keyboard

import android.inputmethodservice.InputMethodService
import android.view.View
import android.view.Gravity
import android.view.inputmethod.EditorInfo
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView

class TaiKeyboardService : InputMethodService() {

    private lateinit var root: LinearLayout

    private var isBangla = false
    private var isNumber = false
    private var isShift = false
    private var showThemes = false

    private val prefs by lazy {
        getSharedPreferences("tai_keyboard_prefs", MODE_PRIVATE)
    }

    private var currentTheme: String
        get() = prefs.getString("theme", "Dark") ?: "Dark"
        set(value) {
            prefs.edit().putString("theme", value).apply()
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

    override fun onCreateInputView(): View {
        root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(5), dp(5), dp(5), dp(5))
        }

        renderKeyboard()
        return root
    }

    private fun makeBackground(color: Int, radius: Int = 9): GradientDrawable {
        return GradientDrawable().apply {
            setColor(color)
            cornerRadius = dp(radius).toFloat()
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
            setOnClickListener { action() }
        }

        val params = LinearLayout.LayoutParams(
            0,
            dp(47),
            weight
        ).apply {
            setMargins(dp(2), dp(3), dp(2), dp(3))
        }

        parent.addView(button, params)
    }

    private fun addTextButton(
        parent: LinearLayout,
        label: String,
        action: () -> Unit
    ) {
        val button = TextView(this).apply {
            text = label
            textSize = 15f
            gravity = Gravity.CENTER
            setTextColor(theme().text)
            background = makeBackground(theme().key)
            setOnClickListener { action() }
        }

        val params = LinearLayout.LayoutParams(
            0,
            dp(40),
            1f
        ).apply {
            setMargins(dp(3), dp(3), dp(3), dp(3))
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

    private fun renderKeyboard() {
        root.removeAllViews()

        root.setBackgroundColor(theme().background)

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
            LinearLayout.LayoutParams(0, dp(42), 1f)
        )

        addButton(
            header,
            "Themes",
            1f,
            theme().accent
        ) {
            showThemes = !showThemes
            renderKeyboard()
        }

        root.addView(header)

        if (showThemes) {
            renderThemePanel()
            return
        }

        if (isNumber) {
            renderNumberKeyboard()
        } else if (isBangla) {
            renderBanglaKeyboard()
        } else {
            renderEnglishKeyboard()
        }

        renderBottomBar()
    }

    private fun renderThemePanel() {
        val heading = TextView(this).apply {
            text = "Choose Your Theme"
            textSize = 17f
            setTextColor(theme().text)
            gravity = Gravity.CENTER
            setPadding(0, dp(12), 0, dp(12))
        }

        root.addView(heading)

        listOf("Dark", "Light", "Purple", "Ocean").forEach { name ->
            val selected = currentTheme == name

            val button = Button(this).apply {
                text = if (selected) "✓  $name" else name
                textSize = 16f
                isAllCaps = false
                setTextColor(Color.WHITE)
                this.background = makeBackground(
                    when (name) {
                        "Light" -> Color.rgb(80, 100, 190)
                        "Purple" -> Color.rgb(110, 65, 160)
                        "Ocean" -> Color.rgb(20, 125, 155)
                        else -> Color.rgb(45, 50, 75)
                    }
                )
                setOnClickListener {
                    currentTheme = name
                    renderKeyboard()
                }
            }

            root.addView(
                button,
                LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    dp(45)
                ).apply {
                    setMargins(dp(8), dp(4), dp(8), dp(4))
                }
            )
        }

        val back = Button(this).apply {
            text = "Back to Keyboard"
            isAllCaps = false
            setOnClickListener {
                showThemes = false
                renderKeyboard()
            }
        }

        root.addView(
            back,
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                dp(45)
            )
        )
    }

    private fun renderEnglishKeyboard() {
        addRow(listOf("q", "w", "e", "r", "t", "y", "u", "i", "o", "p")) {
            typeText(if (isShift) it.uppercase() else it)
        }

        addRow(listOf("a", "s", "d", "f", "g", "h", "j", "k", "l")) {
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
        addRow(listOf("অ", "আ", "ই", "ঈ", "উ", "ঊ", "এ", "ঐ", "ও", "ঔ")) {
            typeText(it)
        }

        addRow(listOf("ক", "খ", "গ", "ঘ", "চ", "ছ", "জ", "ঝ", "ঞ")) {
            typeText(it)
        }

        addRow(listOf("ট", "ঠ", "ড", "ঢ", "ণ", "ত", "থ", "দ", "ধ")) {
            typeText(it)
        }

        addRow(listOf("ন", "প", "ফ", "ব", "ভ", "ম", "য", "র", "ল")) {
            typeText(it)
        }

        addRow(listOf("শ", "ষ", "স", "হ", "ড়", "ঢ়", "য়", "ং", "ঃ")) {
            typeText(it)
        }

        addRow(listOf("্", "া", "ি", "ী", "ু", "ূ", "ে", "ৈ", "ো", "ৌ")) {
            typeText(it)
        }
    }

    private fun renderNumberKeyboard() {
        addRow(listOf("1", "2", "3", "4", "5", "6", "7", "8", "9", "0")) {
            typeText(it)
        }

        addRow(listOf("@", "#", "$", "%", "&", "-", "+", "(", ")", "/")) {
            typeText(it)
        }

        addRow(listOf("*", "\"", "'", ":", ";", "!", "?", "=", "_", "⌫")) {
            if (it == "⌫") backspace() else typeText(it)
        }
    }

    private fun renderBottomBar() {
        val emojiRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
        }

        listOf("😀", "😂", "❤️", "👍", "🙏", "🔥").forEach {
            addButton(emojiRow, it) {
                typeText(it)
            }
        }

        root.addView(emojiRow)

        val bottom = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
        }

        addButton(bottom, if (isNumber) "ABC" else "?123", 1.1f) {
            isNumber = !isNumber
            renderKeyboard()
        }

        addButton(
            bottom,
            if (isBangla) "EN" else "বাংলা",
            1.4f,
            theme().accent
        ) {
            isBangla = !isBangla
            isNumber = false
            renderKeyboard()
        }

        addButton(bottom, "Space", 3f) {
            typeText(" ")
        }

        addButton(bottom, ".", 0.8f) {
            typeText(".")
        }

        addButton(bottom, "↵", 1f, theme().accent) {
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
        val action = info?.imeOptions?.and(EditorInfo.IME_MASK_ACTION)
            ?: EditorInfo.IME_ACTION_NONE

        if (action != EditorInfo.IME_ACTION_NONE &&
            action != EditorInfo.IME_ACTION_UNSPECIFIED
        ) {
            currentInputConnection?.performEditorAction(action)
        } else {
            typeText("\n")
        }
    }
}
