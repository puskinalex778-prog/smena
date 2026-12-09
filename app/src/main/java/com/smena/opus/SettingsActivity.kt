package com.smena.opus

import android.app.DatePickerDialog
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.Gravity
import android.widget.Button
import android.widget.EditText
import android.widget.HorizontalScrollView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

class SettingsActivity : AppCompatActivity() {
    private lateinit var repo: Repo
    private lateinit var patternEt: EditText
    private lateinit var nameEt: EditText
    private lateinit var startBtn: Button
    private lateinit var positions: LinearLayout
    private lateinit var preview: LinearLayout
    private lateinit var presetBox: LinearLayout
    private var start: LocalDate = LocalDate.now()
    private val ru = Locale("ru")
    private val fmt = DateTimeFormatter.ofPattern("d MMMM yyyy", ru)

    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()
    private fun rounded(c: Int, r: Int = dp(12), stroke: Int = 0, sc: Int = 0) = GradientDrawable().apply {
        setColor(c); cornerRadius = r.toFloat(); if (stroke > 0) setStroke(stroke, sc)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        repo = Repo(this)
        title = "Мой график"
        supportActionBar?.setDisplayHomeAsUpEnabled(true)
        start = repo.startDate

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL; setPadding(dp(16), dp(12), dp(16), dp(32))
        }
        setContentView(ScrollView(this).apply { addView(root); setBackgroundColor(0xFFF5F3FA.toInt()) })

        root.addView(header("👋 Как тебя зовут?"))
        nameEt = EditText(this).apply { setText(repo.userName); hint = "Например: Мастер ночных смен" }
        root.addView(nameEt)

        root.addView(header("📋 Выбери готовый график"))
        presetBox = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        root.addView(presetBox)

        root.addView(header("✍️ Или напиши свой"))
        root.addView(TextView(this).apply {
            text = "Буквы: Д — день, Н — ночь, С — сутки, Е — вечер, Р — рабочий 8ч, О — отсыпной, В — выходной.\nНапример: ДДНОВВ"
            textSize = 13f; setTextColor(0xFF555555.toInt())
        })
        patternEt = EditText(this).apply {
            setText(repo.pattern); textSize = 22f; setTypeface(Typeface.MONOSPACE, Typeface.BOLD)
            hint = "ДНОВ"
        }
        root.addView(patternEt)
        val keys = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        ShiftType.patternTypes.forEach { t ->
            keys.addView(TextView(this).apply {
                text = t.code.toString(); textSize = 18f; gravity = Gravity.CENTER; setTextColor(Color.WHITE)
                setTypeface(typeface, Typeface.BOLD); background = rounded(t.color, dp(10))
                setOnClickListener { patternEt.append(t.code.toString()) }
            }, LinearLayout.LayoutParams(0, dp(44), 1f).apply { setMargins(dp(2), 0, dp(2), 0) })
        }
        keys.addView(TextView(this).apply {
            text = "⌫"; textSize = 18f; gravity = Gravity.CENTER; background = rounded(0xFFDDDDDD.toInt(), dp(10))
            setOnClickListener { val s = patternEt.text.toString(); if (s.isNotEmpty()) patternEt.setText(s.dropLast(1)) }
        }, LinearLayout.LayoutParams(0, dp(44), 1f).apply { setMargins(dp(2), 0, dp(2), 0) })
        root.addView(keys)

        root.addView(header("📍 Какой сегодня день цикла?"))
        root.addView(TextView(this).apply {
            text = "Нажми на смену, которая у тебя СЕГОДНЯ — остальное посчитаю сам."
            textSize = 13f; setTextColor(0xFF555555.toInt())
        })
        positions = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        root.addView(HorizontalScrollView(this).apply { addView(positions) })
        startBtn = Button(this).apply {
            isAllCaps = false
            setOnClickListener {
                DatePickerDialog(this@SettingsActivity, { _, y, m, d ->
                    start = LocalDate.of(y, m + 1, d); updateDynamic()
                }, start.year, start.monthValue - 1, start.dayOfMonth).show()
            }
        }
        root.addView(startBtn)

        root.addView(header("👀 Ближайшие 14 дней"))
        preview = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        root.addView(HorizontalScrollView(this).apply { addView(preview) })

        root.addView(Button(this).apply {
            text = "💾 Сохранить и поехали!"; textSize = 17f; isAllCaps = false
            setTextColor(Color.WHITE); background = rounded(0xFF5E35B1.toInt(), dp(16))
            setOnClickListener { save() }
        }, LinearLayout.LayoutParams(-1, dp(56)).apply { topMargin = dp(24) })

        patternEt.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) {}
            override fun onTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) {}
            override fun afterTextChanged(s: Editable?) {
                val clean = cleanPattern(s.toString())
                if (clean != s.toString()) { patternEt.setText(clean); patternEt.setSelection(clean.length); return }
                updateDynamic()
            }
        })
        updateDynamic()
    }

    override fun onSupportNavigateUp(): Boolean { finish(); return true }

    private fun header(t: String) = TextView(this).apply {
        text = t; textSize = 17f; setTypeface(typeface, Typeface.BOLD); setTextColor(0xFF311B92.toInt())
        setPadding(0, dp(18), 0, dp(6))
    }

    private fun currentPattern() = cleanPattern(patternEt.text.toString()).ifEmpty { "В" }

    private fun updateDynamic() {
        val p = currentPattern()
        // пресеты
        presetBox.removeAllViews()
        PRESETS.forEach { pr ->
            val selected = pr.pattern == p
            presetBox.addView(LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL; setPadding(dp(14), dp(10), dp(14), dp(10))
                background = rounded(if (selected) 0xFFEDE7F6.toInt() else Color.WHITE, dp(14),
                    dp(if (selected) 2 else 1), if (selected) 0xFF5E35B1.toInt() else 0xFFE0E0E0.toInt())
                addView(TextView(context).apply {
                    text = (if (selected) "✅ " else "") + pr.name; textSize = 15f; setTextColor(0xFF222222.toInt())
                    setTypeface(typeface, Typeface.BOLD)
                })
                addView(TextView(context).apply {
                    text = pr.pattern.map { c -> ShiftType.byCode(c)?.emoji ?: "" }.joinToString(" ") + "   — " + pr.comment
                    textSize = 13f; setTextColor(0xFF666666.toInt())
                })
                setOnClickListener { patternEt.setText(pr.pattern) }
            }, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = dp(6) })
        }
        // позиции цикла
        val today = LocalDate.now()
        val todayIdx = Math.floorMod(today.toEpochDay() - start.toEpochDay(), p.length.toLong()).toInt()
        positions.removeAllViews()
        p.forEachIndexed { i, c ->
            val t = ShiftType.byCode(c) ?: ShiftType.OFF
            positions.addView(TextView(this).apply {
                text = "${i + 1}\n${t.emoji}\n${t.title}"; gravity = Gravity.CENTER; textSize = 12f
                setTextColor(Color.WHITE); setPadding(dp(10), dp(6), dp(10), dp(6))
                background = rounded(t.color, dp(12), if (i == todayIdx) dp(3) else 0, 0xFF212121.toInt())
                setOnClickListener { start = today.minusDays(i.toLong()); updateDynamic() }
            }, LinearLayout.LayoutParams(dp(78), -2).apply { setMargins(dp(3), dp(4), dp(3), dp(4)) })
        }
        startBtn.text = "📅 Первый день цикла: ${start.format(fmt)} (изменить)"
        // превью
        preview.removeAllViews()
        for (k in 0 until 14) {
            val d = today.plusDays(k.toLong())
            val idx = Math.floorMod(d.toEpochDay() - start.toEpochDay(), p.length.toLong()).toInt()
            val t = ShiftType.byCode(p[idx]) ?: ShiftType.OFF
            preview.addView(TextView(this).apply {
                text = "${d.dayOfMonth}\n${t.emoji}"; gravity = Gravity.CENTER; textSize = 13f
                setTextColor(Color.WHITE); background = rounded(t.color, dp(10))
            }, LinearLayout.LayoutParams(dp(44), dp(54)).apply { setMargins(dp(2), dp(4), dp(2), dp(4)) })
        }
    }

    private fun save() {
        val p = cleanPattern(patternEt.text.toString())
        if (p.isEmpty()) {
            Toast.makeText(this, "Пустой график — это мечта, но не график 😅", Toast.LENGTH_LONG).show(); return
        }
        repo.pattern = p
        repo.startDate = start
        repo.userName = nameEt.text.toString().trim()
        repo.configured = true
        ShiftWidget.updateAll(this)
        val work = p.count { c -> ShiftType.byCode(c)?.isWork == true }
        Toast.makeText(this, if (work * 2 > p.length) "Сохранил. Держись, работяга! 💪"
            else "Сохранил. Неплохой график, завидую 😏", Toast.LENGTH_LONG).show()
        finish()
    }
}
