package kr.planner2027.ondevice.domain

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.temporal.ChronoUnit

object KoreanHolidays2027 {
    const val TARGET_YEAR = 2027

    private val holidays: Map<LocalDate, String> = mapOf(
        LocalDate.of(2027, 1, 1) to "새해 첫날",
        LocalDate.of(2027, 2, 6) to "설날 연휴",
        LocalDate.of(2027, 2, 7) to "설날",
        LocalDate.of(2027, 2, 8) to "설날 연휴",
        LocalDate.of(2027, 2, 9) to "대체공휴일(설날)",
        LocalDate.of(2027, 3, 1) to "삼일절",
        LocalDate.of(2027, 5, 5) to "어린이날",
        LocalDate.of(2027, 5, 13) to "부처님오신날",
        LocalDate.of(2027, 6, 6) to "현충일",
        LocalDate.of(2027, 8, 15) to "광복절",
        LocalDate.of(2027, 8, 16) to "대체공휴일(광복절)",
        LocalDate.of(2027, 9, 14) to "추석 연휴",
        LocalDate.of(2027, 9, 15) to "추석",
        LocalDate.of(2027, 9, 16) to "추석 연휴",
        LocalDate.of(2027, 10, 3) to "개천절",
        LocalDate.of(2027, 10, 4) to "대체공휴일(개천절)",
        LocalDate.of(2027, 10, 9) to "한글날",
        LocalDate.of(2027, 10, 11) to "대체공휴일(한글날)",
        LocalDate.of(2027, 12, 25) to "크리스마스"
    )

    val dayLabels: List<String> = listOf("월", "화", "수", "목", "금", "토", "일")

    fun holidayName(date: LocalDate): String? = holidays[date]

    fun isHoliday(date: LocalDate): Boolean = holidays.containsKey(date)

    fun holidaysInMonth(month: Int): List<Pair<LocalDate, String>> =
        holidays.entries
            .filter { it.key.year == TARGET_YEAR && it.key.monthValue == month }
            .sortedBy { it.key }
            .map { it.key to it.value }

    fun defaultPlannerDate(today: LocalDate = LocalDate.now()): LocalDate =
        if (today.year == TARGET_YEAR) today else LocalDate.of(TARGET_YEAR, 1, 1)

    fun clampTo2027(date: LocalDate): LocalDate = when {
        date.year < TARGET_YEAR -> LocalDate.of(TARGET_YEAR, 1, 1)
        date.year > TARGET_YEAR -> LocalDate.of(TARGET_YEAR, 12, 31)
        else -> date
    }

    /** 0 = Monday .. 6 = Sunday */
    fun dayIndexMon0(date: LocalDate): Int = date.dayOfWeek.value - 1

    fun koreanDayShort(date: LocalDate): String = dayLabels[dayIndexMon0(date)]

    fun remainingDaysIn2027(date: LocalDate): Long {
        val endOfYear = LocalDate.of(TARGET_YEAR, 12, 31)
        return ChronoUnit.DAYS.between(date, endOfYear).coerceAtLeast(0L)
    }

    fun startOfWeekMonday(date: LocalDate): LocalDate {
        val shift = dayIndexMon0(date).toLong()
        return date.minusDays(shift)
    }

    fun firstSaturdayOfMonth(year: Int, month: Int): LocalDate {
        var cursor = LocalDate.of(year, month, 1)
        while (cursor.dayOfWeek != DayOfWeek.SATURDAY) {
            cursor = cursor.plusDays(1)
        }
        return cursor
    }

    fun formatMinutes(minutes: Int): String {
        val normalized = ((minutes % 1440) + 1440) % 1440
        val h = normalized / 60
        val m = normalized % 60
        return "%02d:%02d".format(h, m)
    }

    fun formatDaysCompact(days: List<Int>): String {
        val sorted = days.distinct().sorted()
        return when {
            sorted.size == 7 -> "매일"
            sorted == listOf(0, 1, 2, 3, 4) -> "평일"
            sorted == listOf(5, 6) -> "주말"
            else -> sorted.joinToString("·") { dayLabels.getOrElse(it) { "" } }
        }
    }
}
