package com.smena.app.export

import android.content.Context
import android.content.Intent
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.widget.Toast
import androidx.core.content.FileProvider
import com.smena.app.data.ShiftRepository
import com.smena.app.model.AppState
import com.smena.app.ui.DateFormatters
import java.io.File
import java.io.FileOutputStream
import java.time.YearMonth

object PdfScheduleExporter {

    fun exportAndShareMonth(
        context: Context,
        state: AppState,
        month: YearMonth
    ) {
        val pageWidth = 842
        val pageHeight = 595
        val document = PdfDocument()
        val pageInfo = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, 1).create()
        val page = document.startPage(pageInfo)
        val canvas: Canvas = page.canvas

        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#0F172A")
            textSize = 20f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val subtitlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#475569")
            textSize = 12f
        }
        val headerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#1E40AF")
            textSize = 12f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        val cellBgPaint = Paint(Paint.ANTI_ALIAS_FLAG)
        val cellBorderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 1f
            color = Color.parseColor("#CBD5E1")
        }
        val dayNumPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textSize = 12f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val shiftLabelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textSize = 11f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val smallPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textSize = 9f
            color = Color.parseColor("#334155")
        }

        val margin = 28f
        val monthTitle = DateFormatters.formatMonthYear(month)
        val activeSchedule = ShiftRepository.activeSchedule(state)
        canvas.drawText("СменаОК — График смен: $monthTitle", margin, 36f, titlePaint)

        val partnerSuffix = if (state.partnerEnabled) {
            "  |  Напарник (${state.partnerName}): ${ShiftRepository.partnerSchedule(state).name}"
        } else {
            ""
        }
        canvas.drawText("График: ${activeSchedule.name}$partnerSuffix", margin, 54f, subtitlePaint)

        val gridTop = 76f
        val gridWidth = pageWidth - margin * 2
        val colWidth = gridWidth / 7f

        // Weekday headers
        DateFormatters.weekDayHeaders.forEachIndexed { idx, dow ->
            val cx = margin + idx * colWidth + colWidth / 2f
            canvas.drawText(dow, cx, gridTop, headerPaint)
        }

        val firstDay = month.atDay(1)
        val leadingBlanks = firstDay.dayOfWeek.value - 1
        val totalDays = month.lengthOfMonth()
        val rows = (leadingBlanks + totalDays + 6) / 7
        val footerHeight = 46f
        val gridStartY = gridTop + 10f
        val gridHeight = pageHeight - gridStartY - footerHeight - 16f
        val rowHeight = gridHeight / rows.toFloat()

        for (r in 0 until rows) {
            for (c in 0 until 7) {
                val dayNum = r * 7 + c - leadingBlanks + 1
                val left = margin + c * colWidth + 2f
                val top = gridStartY + r * rowHeight + 2f
                val right = margin + (c + 1) * colWidth - 2f
                val bottom = gridStartY + (r + 1) * rowHeight - 2f
                val rect = RectF(left, top, right, bottom)

                if (dayNum in 1..totalDays) {
                    val date = month.atDay(dayNum)
                    val res = ShiftRepository.resolveDay(state, date)
                    val shift = res.effectiveShift
                    val partnerShift = ShiftRepository.partnerShiftFor(state, date)

                    cellBgPaint.color = shift.lightBgHex.toInt()
                    canvas.drawRoundRect(rect, 6f, 6f, cellBgPaint)
                    if (shift.isWork) {
                        cellBorderPaint.color = shift.colorHex.toInt()
                        cellBorderPaint.strokeWidth = 1.6f
                    } else {
                        cellBorderPaint.color = Color.parseColor("#CBD5E1")
                        cellBorderPaint.strokeWidth = 0.8f
                    }
                    canvas.drawRoundRect(rect, 6f, 6f, cellBorderPaint)

                    dayNumPaint.color = Color.parseColor("#0F172A")
                    val swapMark = if (res.isSwap) " ⇄" else ""
                    canvas.drawText("$dayNum$swapMark", left + 6f, top + 15f, dayNumPaint)

                    shiftLabelPaint.color = shift.textColorHex.toInt()
                    canvas.drawText(shift.title, left + 6f, top + 30f, shiftLabelPaint)

                    var yPos = top + 43f
                    if (partnerShift != null) {
                        smallPaint.color = partnerShift.textColorHex.toInt()
                        canvas.drawText(
                            "${state.partnerName.take(8)}: ${partnerShift.shortLabel}",
                            left + 6f,
                            yPos,
                            smallPaint
                        )
                        yPos += 11f
                    }
                    val note = res.override?.note?.trim().orEmpty()
                    if (note.isNotEmpty() && yPos < bottom - 4f) {
                        smallPaint.color = Color.parseColor("#475569")
                        canvas.drawText(note.take(16), left + 6f, yPos, smallPaint)
                    }
                } else {
                    cellBgPaint.color = Color.parseColor("#F8FAFC")
                    canvas.drawRoundRect(rect, 6f, 6f, cellBgPaint)
                }
            }
        }

        // Summary footer
        val stats = ShiftRepository.computeMonthStats(state, month)
        val footerY = pageHeight - 24f
        val footerText =
            "Итого за $monthTitle: рабочих смен — ${stats.totalWorkShifts} (${stats.totalHours} ч.)  |  " +
                "Дневных: ${stats.dayShifts}, Ночных: ${stats.nightShifts}, Суток: ${stats.full24Shifts}, " +
                "Подработок: ${stats.extraShifts}  |  Отпуск: ${stats.vacationDays}, Больничный: ${stats.sickDays}"
        canvas.drawText(footerText, margin, footerY, subtitlePaint)

        document.finishPage(page)

        val file = File(context.cacheDir, "Smena_$month.pdf")
        runCatching {
            FileOutputStream(file).use { out ->
                document.writeTo(out)
            }
        }.onFailure {
            document.close()
            Toast.makeText(context, "Ошибка сохранения PDF", Toast.LENGTH_SHORT).show()
            return
        }
        document.close()

        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "application/pdf"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, "График смен — $monthTitle")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(shareIntent, "Отправить или сохранить PDF"))
    }
}
