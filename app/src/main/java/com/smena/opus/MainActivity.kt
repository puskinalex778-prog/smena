package com.smena.opus

import android.annotation.SuppressLint
import android.app.DatePickerDialog
import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.GestureDetector
import android.view.Gravity
import android.view.Menu
import android.view.MenuItem
import android.view.MotionEvent
import android.view.View
import android.widget.EditText
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale
import kotlin.math.abs

class MainActivity : AppCompatActivity() {
    private lateinit var repo: Repo
    private var month: YearMonth = YearMonth.now()
    private val ru = Locale("ru")
    private val fmt = DateTimeFormatter.ofPattern("d MMMM", ru)

    private lateinit var root: LinearLayout
    private lateinit var todayCard: LinearLayout
    private lateinit var monthTitle: TextView
    private lateinit var grid: LinearLayout
    private lateinit var stats: TextView
    private lateinit var legend: LinearLayout

    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        repo = Repo(this)
        buildUi()
        if (!repo.configured) startActivity(Intent(this, SettingsActivity::class.java))
    }

    override fun onResume() {
        super.onResume()
        refresh()
    }

    override fun onCreateOptionsMenu(menu: Menu): Boolean {
        menu.add(0, 1, 0, "Сегодня").setShowAsAction(MenuItem.SHOW_AS_ACTION_ALWAYS)
        menu.add(0, 2, 1, "График").setShowAsAction(MenuItem.SHOW_AS_ACTION_ALWAYS)
        menu.add(0, 3, 2, "Очистить все отметки")
        menu.add(0, 4, 3, "О приложении")
        return true
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        when (item.itemId) {
            1 -> { month = YearMonth.now(); refresh() }
            2 -> startActivity(Intent(this, SettingsActivity::class.java))
            3 -> AlertDialog.Builder(this).setTitle("Стереть все отметки?")
                .setMessage("Замены, больничные и отпуска исчезнут. График останется.")
                .setPositiveButton("Стереть") { _, _ -> repo.clearAllOverrides(); changed() }
                .setNegativeButton("Передумал", null).show()
            4 -> AlertDialog.Builder(this).setTitle("Смена 1.0")
                .setMessage("Календарь для тех, кто знает, что «выходной» — понятие растяжимое.\n\n" +
                        "Нажми на день, чтобы поставить замену, больничный, отпуск или заметку.\n" +
                        "Свайп влево/вправо — листать месяцы.\n\nДобавь виджет на рабочий стол, чтобы видеть смены сразу.")
                .setPositiveButton("Понятно", null).show()
            else -> return super.onOptionsItemSelected(item)
        }
        return true
    }

    @SuppressLint("ClickableViewAccessibility")
    private fun buildUi() {
        val scroll = ScrollView(this)
        root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(12), dp(12), dp(12), dp(24))
            setBackgroundColor(0xFFF5F3FA.toInt())
        }
        scroll.addView(root)
        scroll.isFillViewport = true
        scroll.setBackgroundColor(0xFFF5F3FA.toInt())
        setContentView(scroll)

        todayCard = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
        root.addView(todayCard)

        // навигация по месяцам
        val nav = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL
            setPadding(0, dp(12), 0, dp(4))
        }
        val prev = navButton("◀") { month = month.minusMonths(1); refresh() }
        val next = navButton("▶") { month = month.plusMonths(1); refresh() }
        monthTitle = TextView(this).apply {
            textSize = 20f; setTypeface(typeface, Typeface.BOLD); gravity = Gravity.CENTER
            setTextColor(0xFF311B92.toInt())
            setOnClickListener { month = YearMonth.now(); refresh() }
        }
        nav.addView(prev)
        nav.addView(monthTitle, LinearLayout.LayoutParams(0, -2, 1f))
        nav.addView(next)
        root.addView(nav)

        // дни недели
        val wd = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        listOf("Пн", "Вт", "Ср", "Чт", "Пт", "Сб", "Вс").forEachIndexed { i, s ->
            wd.addView(TextView(this).apply {
                text = s; gravity = Gravity.CENTER; textSize = 13f
                setTextColor(if (i >= 5) 0xFFD32F2F.toInt() else 0xFF555555.toInt())
            }, LinearLayout.LayoutParams(0, -2, 1f))
        }
        root.addView(wd)

        grid = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        root.addView(grid)

        val detector = GestureDetector(this, object : GestureDetector.SimpleOnGestureListener() {
            override fun onFling(e1: MotionEvent?, e2: MotionEvent, vx: Float, vy: Float): Boolean {
                val dx = e2.x - (e1?.x ?: e2.x)
                if (abs(dx) > dp(80) && abs(vx) > abs(vy)) {
                    month = if (dx < 0) month.plusMonths(1) else month.minusMonths(1)
                    refresh(); return true
                }
                return false
            }
        })
        grid.setOnTouchListener { _, ev -> detector.onTouchEvent(ev); false }
        gridDetector = detector

        legend = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(0, dp(12), 0, 0) }
        root.addView(legend)

        stats = TextView(this).apply {
            textSize = 15f; setTextColor(0xFF333333.toInt()); setPadding(dp(14), dp(12), dp(14), dp(12))
            background = rounded(Color.WHITE, dp(16))
        }
        root.addView(stats, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(12) })
    }

    private var gridDetector: GestureDetector? = null

    private fun navButton(t: String, click: () -> Unit) = TextView(this).apply {
        text = t; textSize = 22f; setPadding(dp(18), dp(6), dp(18), dp(6))
        setTextColor(0xFF5E35B1.toInt()); setOnClickListener { click() }
    }

    private fun rounded(color: Int, r: Int, stroke: Int = 0, strokeColor: Int = 0) = GradientDrawable().apply {
        setColor(color); cornerRadius = r.toFloat()
        if (stroke > 0) setStroke(stroke, strokeColor)
    }

    private fun changed() {
        refresh()
        ShiftWidget.updateAll(this)
    }

    private fun refresh() {
        title = if (repo.userName.isBlank()) "Смена" else "Смена · ${repo.userName}"
        renderToday()
        renderGrid()
        renderLegend()
        renderStats()
    }

    private fun renderToday() {
        todayCard.removeAllViews()
        val today = LocalDate.now()
        val t = repo.shift(today)
        val ov = repo.override(today)
        todayCard.background = GradientDrawable(GradientDrawable.Orientation.TL_BR,
            intArrayOf(t.color, darker(t.color))).apply { cornerRadius = dp(20).toFloat() }
        todayCard.setPadding(dp(16), dp(14), dp(16), dp(14))

        val img = ImageView(this).apply { setImageResource(R.drawable.mascot); scaleType = ImageView.ScaleType.CENTER_CROP
            background = rounded(Color.WHITE, dp(16)); clipToOutline = true }
        todayCard.addView(img, LinearLayout.LayoutParams(dp(72), dp(72)))

        val col = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(14), 0, 0, 0) }
        col.addView(TextView(this).apply {
            text = "Сегодня, ${today.format(fmt)}"; setTextColor(0xDDFFFFFF.toInt()); textSize = 13f
        })
        col.addView(TextView(this).apply {
            text = "${t.emoji} ${t.title}" + if (ov?.swap == true) " (замена)" else ""
            setTextColor(Color.WHITE); textSize = 24f; setTypeface(typeface, Typeface.BOLD)
        })
        col.addView(TextView(this).apply {
            text = Jokes.forDay(t, today); setTextColor(Color.WHITE); textSize = 14f
        })
        val tomorrow = repo.shift(today.plusDays(1))
        col.addView(TextView(this).apply {
            text = "Завтра: ${tomorrow.emoji} ${tomorrow.title}"; setTextColor(0xDDFFFFFF.toInt()); textSize = 13f
            setPadding(0, dp(4), 0, 0)
        })
        todayCard.addView(col, LinearLayout.LayoutParams(0, -2, 1f))
        todayCard.setOnClickListener {
            Toast.makeText(this, Jokes.random(t), Toast.LENGTH_SHORT).show()
        }
    }

    private fun darker(c: Int): Int {
        val f = 0.7f
        return Color.rgb((Color.red(c) * f).toInt(), (Color.green(c) * f).toInt(), (Color.blue(c) * f).toInt())
    }

    @SuppressLint("ClickableViewAccessibility")
    private fun renderGrid() {
        grid.removeAllViews()
        monthTitle.text = month.month.getDisplayName(TextStyle.FULL_STANDALONE, ru)
            .replaceFirstChar { it.uppercase() } + " " + month.year
        val first = month.atDay(1)
        val offset = first.dayOfWeek.value - 1
        val today = LocalDate.now()
        var day = first.minusDays(offset.toLong())
        repeat(6) { row ->
            if (row == 5 && day.month != month.month) return@repeat
            val line = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
            repeat(7) {
                val d = day
                line.addView(cell(d, d.month == month.month, d == today),
                    LinearLayout.LayoutParams(0, dp(58), 1f).apply { setMargins(dp(2), dp(2), dp(2), dp(2)) })
                day = day.plusDays(1)
            }
            grid.addView(line)
        }
    }

    @SuppressLint("ClickableViewAccessibility")
    private fun cell(d: LocalDate, inMonth: Boolean, isToday: Boolean): View {
        val t = repo.shift(d)
        val ov = repo.override(d)
        val box = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER
            val bg = if (inMonth) t.color else (t.color and 0x00FFFFFF) or 0x55000000
            background = rounded(bg, dp(12), if (isToday) dp(3) else 0, 0xFF212121.toInt())
            alpha = if (inMonth) 1f else 0.45f
        }
        box.addView(TextView(this).apply {
            text = d.dayOfMonth.toString(); textSize = 16f; setTypeface(typeface, Typeface.BOLD)
            setTextColor(Color.WHITE); gravity = Gravity.CENTER
        })
        val marks = buildString {
            append(t.emoji)
            if (ov?.swap == true) append("🔁")
            if (!ov?.note.isNullOrBlank() && ov?.swap != true) append("📝")
        }
        box.addView(TextView(this).apply { text = marks; textSize = 11f; gravity = Gravity.CENTER })
        box.setOnClickListener { dayDialog(d) }
        box.setOnTouchListener { _, ev -> gridDetector?.onTouchEvent(ev); false }
        return box
    }

    private fun renderLegend() {
        legend.removeAllViews()
        val used = ShiftType.values().filter { t ->
            repo.pattern.contains(t.code) || (1..month.lengthOfMonth()).any { repo.shift(month.atDay(it)) == t }
        }
        used.chunked(3).forEach { chunk ->
            val row = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
            chunk.forEach { t ->
                val item = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
                item.addView(View(this).apply { background = rounded(t.color, dp(4)) }, LinearLayout.LayoutParams(dp(14), dp(14)))
                item.addView(TextView(this).apply { text = " ${t.title}"; textSize = 13f; setTextColor(0xFF333333.toInt()) })
                row.addView(item, LinearLayout.LayoutParams(0, -2, 1f).apply { bottomMargin = dp(4) })
            }
            repeat(3 - chunk.size) { row.addView(View(this), LinearLayout.LayoutParams(0, 1, 1f)) }
            legend.addView(row)
        }
    }

    private fun renderStats() {
        val counts = mutableMapOf<ShiftType, Int>()
        var hours = 0
        var swaps = 0
        for (i in 1..month.lengthOfMonth()) {
            val d = month.atDay(i)
            val t = repo.shift(d)
            counts[t] = (counts[t] ?: 0) + 1
            hours += t.hours
            if (repo.override(d)?.swap == true) swaps++
        }
        val work = counts.filterKeys { it.isWork }.values.sum()
        val sb = StringBuilder("📊 Итоги месяца\n")
        sb.append("Рабочих смен: $work · часов: $hours\n")
        counts.entries.sortedBy { it.key.ordinal }.forEach { (t, c) -> sb.append("${t.emoji} ${t.title}: $c   ") }
        if (swaps > 0) sb.append("\n🔁 Дней с заменами: $swaps")
        sb.append("\n\n").append(when {
            hours >= 200 -> "Вердикт: ты робот? Моргни два раза, если нужна помощь."
            hours >= 160 -> "Вердикт: трудоголик со стажем. Уважаем!"
            hours >= 100 -> "Вердикт: золотая середина. Диван доволен."
            hours > 0 -> "Вердикт: почти отпуск. Завидуем молча."
            else -> "Вердикт: работа? Не, не слышали."
        })
        stats.text = sb
    }

    // ---------- Диалоги ----------

    private fun dayDialog(d: LocalDate) {
        val cur = repo.shift(d)
        val ov = repo.override(d)
        val plan = repo.patternShift(d)
        val actions = mutableListOf<Pair<String, () -> Unit>>()
        if (cur.isWork) {
            actions += "🔁 Замена: отдать смену и выбрать день отработки" to { giveAway(d, cur) }
        } else {
            actions += "💪 Выйти на замену (за кого-то)" to { takeShift(d) }
        }
        actions += "✏️ Поставить другую смену вручную" to { pickType(d) }
        actions += "🤒 Больничный" to { period(d, ShiftType.SICK) }
        actions += "🏖️ Отпуск" to { period(d, ShiftType.VACATION) }
        actions += "🛋️ Отгул" to { repo.setOverride(d, DayOverride(ShiftType.OTGUL, note = ov?.note ?: "")); changed() }
        actions += "📝 Заметка" to { note(d) }
        if (ov != null) actions += "↩️ Вернуть как по графику" to { repo.setOverride(d, null); changed() }

        val head = buildString {
            append("${cur.emoji} ${cur.title}")
            if (ov != null) append("  (по графику: ${plan.title})")
            if (!ov?.note.isNullOrBlank()) append("\n📝 ${ov!!.note}")
            append("\n\n«${Jokes.forDay(cur, d, 7)}»")
        }
        val view = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(24), dp(20), dp(24), dp(4)) }
        view.addView(TextView(this).apply {
            text = d.format(DateTimeFormatter.ofPattern("d MMMM, EEEE", ru)); textSize = 20f
            setTypeface(typeface, Typeface.BOLD); setTextColor(cur.color)
        })
        view.addView(TextView(this).apply { text = head; textSize = 15f; setTextColor(0xFF333333.toInt()) })
        AlertDialog.Builder(this)
            .setCustomTitle(view)
            .setItems(actions.map { it.first }.toTypedArray()) { _, i -> actions[i].second() }
            .setNegativeButton("Закрыть", null)
            .show()
    }

    private fun giveAway(d: LocalDate, cur: ShiftType) {
        repo.setOverride(d, DayOverride(ShiftType.OFF, true, "Замена: смену отдал (${cur.title})"))
        changed()
        AlertDialog.Builder(this).setTitle("Смену отдал 🎉")
            .setMessage("Отлично, этот день свободен! Теперь выбери, когда отрабатываешь «${cur.title}». Долг платежом красен 😉")
            .setPositiveButton("Выбрать день") { _, _ ->
                DatePickerDialog(this, { _, y, m, dd ->
                    val target = LocalDate.of(y, m + 1, dd)
                    repo.setOverride(target, DayOverride(cur, true,
                        "Отработка за ${d.format(fmt)}"))
                    changed()
                    Toast.makeText(this, "${target.format(fmt)}: ${cur.emoji} ${cur.title}. Записал!", Toast.LENGTH_LONG).show()
                }, d.year, d.monthValue - 1, d.dayOfMonth).show()
            }
            .setNegativeButton("Потом / не нужно", null).show()
    }

    private fun takeShift(d: LocalDate) {
        val types = ShiftType.workTypes
        AlertDialog.Builder(this).setTitle("Какую смену берёшь?")
            .setItems(types.map { "${it.emoji} ${it.title}" }.toTypedArray()) { _, i ->
                askNote("За кого выходишь? (необязательно)") { who ->
                    repo.setOverride(d, DayOverride(types[i], true,
                        if (who.isBlank()) "Выход на замену" else "Замена за: $who"))
                    changed()
                    Toast.makeText(this, "Добрая душа! Карма +100 ✨", Toast.LENGTH_SHORT).show()
                }
            }.show()
    }

    private fun pickType(d: LocalDate) {
        val types = ShiftType.values()
        AlertDialog.Builder(this).setTitle("Что в этот день?")
            .setItems(types.map { "${it.emoji} ${it.title}" }.toTypedArray()) { _, i ->
                repo.setOverride(d, DayOverride(types[i], note = repo.override(d)?.note ?: ""))
                changed()
            }.show()
    }

    private fun period(start: LocalDate, type: ShiftType) {
        AlertDialog.Builder(this).setTitle("${type.emoji} ${type.title}")
            .setItems(arrayOf("Только этот день", "Период — выбрать последний день")) { _, i ->
                if (i == 0) { repo.setOverride(start, DayOverride(type)); changed() }
                else DatePickerDialog(this, { _, y, m, dd ->
                    var end = LocalDate.of(y, m + 1, dd)
                    var s = start
                    if (end.isBefore(s)) { val tmp = s; s = end; end = tmp }
                    var cur = s; var n = 0
                    while (!cur.isAfter(end) && n < 400) { repo.setOverride(cur, DayOverride(type)); cur = cur.plusDays(1); n++ }
                    changed()
                    Toast.makeText(this, "Отмечено дней: $n. " +
                            if (type == ShiftType.VACATION) "Пакуй чемодан! 🧳" else "Выздоравливай! 🍵", Toast.LENGTH_LONG).show()
                }, start.year, start.monthValue - 1, start.dayOfMonth).apply { setTitle("Последний день") }.show()
            }.show()
    }

    private fun note(d: LocalDate) {
        val ov = repo.override(d)
        askNote("Заметка на ${d.format(fmt)}", ov?.note ?: "") { text ->
            val base = ov ?: DayOverride(repo.patternShift(d))
            val newOv = base.copy(note = text)
            repo.setOverride(d, if (newOv.note.isBlank() && !newOv.swap && newOv.type == repo.patternShift(d)) null else newOv)
            changed()
        }
    }

    private fun askNote(title: String, initial: String = "", done: (String) -> Unit) {
        val et = EditText(this).apply { setText(initial); hint = "Например: поменялся с Васей" }
        val box = LinearLayout(this).apply { setPadding(dp(20), dp(8), dp(20), 0); addView(et, LinearLayout.LayoutParams(-1, -2)) }
        AlertDialog.Builder(this).setTitle(title).setView(box)
            .setPositiveButton("OK") { _, _ -> done(et.text.toString().trim()) }
            .setNegativeButton("Отмена", null).show()
    }
}
