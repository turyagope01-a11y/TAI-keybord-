package com.tai.keyboard

import android.inputmethodservice.InputMethodService
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.view.inputmethod.InputConnection
import android.widget.Button
import android.widget.LinearLayout
import android.widget.Toast

class TaiKeyboardService : InputMethodService() {

    private var isShift = false
    private var isBangla = false
    private var isNumbers = false
    private var isDark = true

    private val englishRows = listOf(
        listOf("q","w","e","r","t","y","u","i","o","p"),
        listOf("a","s","d","f","g","h","j","k","l"),
        listOf("⇧","z","x","c","v","b","n","m","⌫"),
        listOf("?123",",","🌐","বাংলা",".","↵")
    )

    private val banglaRows = listOf(
        listOf("অ","আ","ই","ঈ","উ","ঊ","এ","ঐ","ও"),
        listOf("ক","খ","গ","ঘ","চ","ছ","জ","ঝ","ট"),
        listOf("⇧","ত","থ","দ","ধ","ন","প","ব","⌫"),
        listOf("?123",",","🌐","English",".","↵")
    )

    private val numberRows = listOf(
        listOf("1","2","3","4","5","6","7","8","9","0"),
        listOf("@","#","$","%","&","-","+","(",")","/"),
        listOf("=","*","\"","'",":",";","!","?","⌫"),
        listOf("ABC",",","🌐","বাংলা",".","↵")
    )

    override fun onCreateInputView(): View = createKeyboard()

    private fun makeBackground(color: Int): GradientDrawable {
        return GradientDrawable().apply {
            setColor(color)
            cornerRadius = 14f
        }
    }

    private fun createKeyboard(): View {
        val background = if (isDark) Color.rgb(18,22,39) else Color.rgb(238,242,250)
        val keyColor = if (isDark) Color.rgb(43,52,77) else Color.WHITE
        val textColor = if (isDark) Color.WHITE else Color.rgb(28,35,55)
        val accent = Color.rgb(102,91,230)

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(5,7,5,7)
            setBackgroundColor(background)
        }

        val toolbar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
        }

        fun toolbarButton(label: String, action: () -> Unit) {
            val button = Button(this).apply {
                text = label
                textSize = 12f
                isAllCaps = false
                setTextColor(textColor)
               this.background = makeBackground(keyColor)
                setOnClickListener { action() }
            }
            toolbar.addView(button, LinearLayout.LayoutParams(0,42,1f).apply {
                setMargins(3,2,3,5)
            })
        }

        toolbarButton("TAI Keyboard") {
            Toast.makeText(this,"The World in Your Keyboard",Toast.LENGTH_SHORT).show()
        }

        toolbarButton("AI") {
            Toast.makeText(this,"AI features coming soon",Toast.LENGTH_SHORT).show()
        }

        toolbarButton(if (isDark) "☀ Theme" else "☾ Theme") {
            isDark = !isDark
            refreshKeyboard()
        }

        root.addView(toolbar)

        val emojiRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
        }

        listOf("😀","😂","🥰","😍","👍","❤️","🔥","🙏").forEach { emoji ->
            val button = Button(this).apply {
                text = emoji
                textSize = 18f
                setPadding(0,0,0,0)
               this.background = makeBackground(keyColor)
                setOnClickListener {
                    currentInputConnection?.commitText(emoji,1)
                }
            }
            emojiRow.addView(button,LinearLayout.LayoutParams(0,42,1f).apply {
                setMargins(2,2,2,4)
            })
        }

        root.addView(emojiRow)

        val rows = when {
            isNumbers -> numberRows
            isBangla -> banglaRows
            else -> englishRows
        }

        rows.forEach { row ->
            val line = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER
            }

            row.forEach { key ->
                val label = if (isShift && !isBangla && key.length == 1 && key[0].isLetter()) {
                    key.uppercase()
                } else key

                val button = Button(this).apply {
                    text = label
                    textSize = if (key.length > 2) 11f else 17f
                    setTextColor(Color.WHITE)
                    isAllCaps = false
                    setPadding(0,0,0,0)
                    typeface = Typeface.DEFAULT_BOLD

                    this.background = makeBackground(
                        when (key) {
                            "⇧","⌫","↵","?123","ABC","বাংলা","English" -> accent
                            else -> keyColor
                        }
                    )

                    setOnClickListener { handleKey(key) }
                }

                val weight = when (key) {
                    "বাংলা","English","?123","ABC","🌐" -> 1.35f
                    "⇧","⌫","↵" -> 1.25f
                    else -> 1f
                }

                line.addView(button,LinearLayout.LayoutParams(0,49,weight).apply {
                    setMargins(2,3,2,3)
                })
            }

            root.addView(line,LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ))
        }

        val bottom = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
        }

        fun bottomButton(label: String, weight: Float, action: () -> Unit) {
            val button = Button(this).apply {
                text = label
                textSize = 12f
                isAllCaps = false
                setTextColor(textColor)
                this.background = makeBackground(keyColor)
                setOnClickListener { action() }
            }
            bottom.addView(button,LinearLayout.LayoutParams(0,45,weight).apply {
                setMargins(2,3,2,2)
            })
        }

        bottomButton("123",1f) {
            isNumbers = !isNumbers
            refreshKeyboard()
        }

        bottomButton("বাংলা / EN",1.7f) {
            isBangla = !isBangla
            isNumbers = false
            refreshKeyboard()
        }

        bottomButton("SPACE",3f) {
            currentInputConnection?.commitText(" ",1)
        }

        bottomButton(".",1f) {
            currentInputConnection?.commitText(".",1)
        }

        root.addView(bottom)
        return root
    }

    private fun refreshKeyboard() {
        setInputView(createKeyboard())
    }

    private fun handleKey(key: String) {
        val connection: InputConnection = currentInputConnection ?: return

        when (key) {
            "⇧" -> {
                isShift = !isShift
                refreshKeyboard()
            }

            "⌫" -> connection.deleteSurroundingText(1,0)

            "↵" -> connection.commitText("\n",1)

            "🌐" -> switchToNextInputMethod(false)

            "বাংলা" -> {
                isBangla = true
                isNumbers = false
                refreshKeyboard()
            }

            "English" -> {
                isBangla = false
                isNumbers = false
                refreshKeyboard()
            }

            "?123" -> {
                isNumbers = true
                refreshKeyboard()
            }

            "ABC" -> {
                isNumbers = false
                refreshKeyboard()
            }

            ",","." -> connection.commitText(key,1)

            else -> {
                val output = if (isShift && !isBangla) key.uppercase() else key
                connection.commitText(output,1)

                if (isShift) {
                    isShift = false
                    refreshKeyboard()
                }
            }
        }
    }
}
