package com.smena.app.data

import com.smena.app.R
import com.smena.app.model.ResolvedDay
import com.smena.app.model.ShiftType
import com.smena.app.model.SwapRole
import kotlin.math.abs

object ShiftHumor {

    private val dayPhrases = listOf(
        "Поломойка прогрета, кофе залит — покоряем квадратные метры!",
        "Дневная смена: сияем ярче свежевымытого пола!",
        "Будильник прозвенел, герой проснулся. Вперёд за зарплатой!",
        "Сегодня режим турбо: смена пролетит быстрее, чем остынет чай.",
        "Работа не волк, но сама себя не сделает. Погнали!"
    )

    private val nightPhrases = listOf(
        "Ночной дозор на жёлтом болиде! Тишина, фары и термос кофе.",
        "Пока город спит, мы делаем его блестящим.",
        "Ночная смена: время, когда кофе становится официальным топливом.",
        "Совы завидуют нашему графику. Держимся бодрячком!",
        "Ночью начальство спит, а работа спорится вдвое быстрее."
    )

    private val full24Phrases = listOf(
        "Сутки на посту! Главное — стратегический запас кофе и печенек.",
        "24 часа стойкости, а потом целых три дня законного рая!",
        "Режим супергероя включён: и день, и ночь под контролем.",
        "Смена длинная, зато потом можно забыть, как выглядит работа."
    )

    private val sleepOffPhrases = listOf(
        "Режим «не трогать, я после ночи». Подушка — лучший начальник!",
        "Официально разрешено путать утро с вечером и спать до обеда.",
        "Отсыпной — священное время восстановления батарейки.",
        "Не будить! Идёт плановое техобслуживание организма во сне.",
        "Сегодня главная задача — дотянуться до одеяла и не двигаться."
    )

    private val dayOffPhrases = listOf(
        "Смена? Не, не слышал! Законный чилл и полная свобода!",
        "Телефон на беззвучный, будильник в отставку.",
        "Выходной! Единственный график на сегодня — диван, чай и радость.",
        "Никаких планёрок и смен — только отдых на максималках!",
        "Заряжаем батарейку на 100%, чтобы потом снова всех обогнать."
    )

    private val vacationPhrases = listOf(
        "Чемодан, пляж и никаких будильников! Отпуск в разгаре!",
        "Если работа снится в отпуске — это баг, перезагрузите сон.",
        "Пальмы, солнце и полный игнор рабочих чатов!",
        "Режим «всё включено» активирован. Рабочий график на паузе."
    )

    private val sickPhrases = listOf(
        "Чай с лимоном, тёплое одеялко и срочный техосмотр организма.",
        "Поправляйся скорее! Машина подождёт, здоровье важнее всего.",
        "Сегодня главная смена — пить тёплый чай и побеждать простуду.",
        "Официальный ремонт иммунитета. Выздоравливай!"
    )

    private val extraPhrases = listOf(
        "Копилка радостно хрюкает — подработка в деле!",
        "Дополнительная смена = дополнительный повод порадовать себя!",
        "Режим «плюс к бюджету» активирован. Монетки уже звенят!",
        "Трудовой энтузиазм 80-го уровня — кошелёк скажет спасибо!"
    )

    private val timeOffPhrases = listOf(
        "Законный отгул — заслуженная передышка вне очереди!",
        "Сегодня отдыхаем по спецпропуску. Наслаждайся днём!",
        "Отгул оформлен, совесть чиста, настроение на высоте!"
    )

    private val swapCoverPhrases = listOf(
        "Выручил коллегу — +100 к карме и законный должок!",
        "Настоящий командный игрок! Подмена засчитана.",
        "Сегодня ты спасаешь смену — зато потом отдохнёшь взамен!"
    )

    private val swapCoveredPhrases = listOf(
        "Коллега прикрыл спину — можно спокойно заняться своими делами!",
        "Удачный обмен сменами! Не забудь сказать коллеге спасибо.",
        "Сегодня за рулём напарник, а у тебя внеплановая передышка!"
    )

    fun drawableFor(resolved: ResolvedDay): Int {
        if (resolved.isSwap) {
            return R.drawable.ill_shift_swap
        }
        return drawableForType(resolved.effectiveShift)
    }

    fun drawableForType(type: ShiftType): Int = when (type) {
        ShiftType.DAY -> R.drawable.ill_day_shift
        ShiftType.NIGHT -> R.drawable.ill_night_shift
        ShiftType.FULL_24 -> R.drawable.ill_hero_scrubber
        ShiftType.SLEEP_OFF -> R.drawable.ill_sleep_off
        ShiftType.DAY_OFF -> R.drawable.ill_vacation
        ShiftType.VACATION -> R.drawable.ill_vacation
        ShiftType.SICK -> R.drawable.ill_sick_leave
        ShiftType.EXTRA -> R.drawable.ill_piggy_bank
        ShiftType.TIME_OFF -> R.drawable.ill_sleep_off
    }

    fun phraseFor(resolved: ResolvedDay, extraOffset: Int = 0): String {
        val list = when {
            resolved.override?.swapRole == SwapRole.COVERING_FOR_COLLEAGUE -> swapCoverPhrases
            resolved.override?.swapRole == SwapRole.COVERED_BY_COLLEAGUE -> swapCoveredPhrases
            else -> when (resolved.effectiveShift) {
                ShiftType.DAY -> dayPhrases
                ShiftType.NIGHT -> nightPhrases
                ShiftType.FULL_24 -> full24Phrases
                ShiftType.SLEEP_OFF -> sleepOffPhrases
                ShiftType.DAY_OFF -> dayOffPhrases
                ShiftType.VACATION -> vacationPhrases
                ShiftType.SICK -> sickPhrases
                ShiftType.EXTRA -> extraPhrases
                ShiftType.TIME_OFF -> timeOffPhrases
            }
        }
        val seed = abs(resolved.date.toEpochDay().toInt() + extraOffset)
        return list[seed % list.size]
    }
}
