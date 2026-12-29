package kr.planner2027.ondevice.model

import kotlinx.serialization.Serializable
import kr.planner2027.ondevice.domain.KoreanHolidays2027
import java.time.LocalDate
import java.time.temporal.ChronoUnit

@Serializable
data class PlannerState(
    val v: Int = 1,
    val items: List<ScheduleItem> = emptyList(),
    val goals: List<GoalItem> = emptyList(),
    val done: Map<String, Boolean> = emptyMap(),
    val base: BaseRoutine = BaseRoutine(),
    val care: CareConfig = CareConfig(),
    val log: Map<String, DailyCareLog> = emptyMap(),
    val ten: List<TopTenEntry> = List(10) { TopTenEntry() },
    val folk: List<PreciousPerson> = emptyList(),
    val grade: Map<String, Map<String, String>> = emptyMap()
)

@Serializable
data class ScheduleItem(
    val id: String,
    val title: String,
    /** "date" (single date), "week" (weekly recurring), or "month" (monthly recurring) */
    val type: String = "date",
    /** Category key: move, rest, folk, cash, brain, life */
    val cat: String = "life",
    /** ISO "YYYY-MM-DD" when type == "date" */
    val date: String? = null,
    /** 0 = Mon .. 6 = Sun when type == "week" */
    val days: List<Int> = emptyList(),
    /** Day of month 1..31 when type == "month" */
    val dom: Int? = null,
    /** Minutes from 00:00 (0..1439); null means all-day */
    val start: Int? = null,
    /** Duration in minutes */
    val dur: Int = 60,
    /** Show in D-Day list when true */
    val dday: Boolean = false,
    /** Optional parent event ID for auto-generated prep subtasks */
    val parentId: String? = null,
    val auto: Boolean = false,
    val autoDay: Boolean = false
) {
    fun occursOn(target: LocalDate): Boolean {
        return when (type) {
            "date" -> date == target.toString()
            "week" -> days.contains(KoreanHolidays2027.dayIndexMon0(target))
            "month" -> {
                val targetDom = dom ?: return false
                val clampedDom = targetDom.coerceAtMost(target.lengthOfMonth())
                target.dayOfMonth == clampedDom
            }
            else -> false
        }
    }

    fun doneKeyFor(target: LocalDate): String = "${target}:$id"
}

@Serializable
data class GoalItem(
    val id: String,
    val title: String,
    val current: Int = 0,
    val target: Int,
    val unit: String,
    val step: Int = 1,
    val cat: String = "brain"
) {
    fun monthlyPaceText(): String {
        val perMonth = kotlin.math.ceil(target / 12.0).toInt().coerceAtLeast(1)
        val unitSpace = if (unit.startsWith("만")) unit else unit
        return "한 달에 ${perMonth}${unitSpace}이면 돼요"
    }
}

@Serializable
data class BaseRoutine(
    val sleep: SleepBlock = SleepBlock(),
    val work: WorkBlock = WorkBlock()
)

@Serializable
data class SleepBlock(
    /** Default 00:00 -> 07:00 (supports overnight e.g. 23:30 -> 07:00) */
    val start: Int = 0,
    val end: Int = 420
)

@Serializable
data class WorkBlock(
    val enabled: Boolean = true,
    val label: String = "일·학교",
    val start: Int = 540, // 09:00
    val end: Int = 1080,  // 18:00
    val days: List<Int> = listOf(0, 1, 2, 3, 4) // Mon..Fri
)

@Serializable
data class CareConfig(
    val water: Int = 8,
    val read: Int = 20,
    val pills: List<String> = listOf("비타민", "오메가3", "유산균")
)

@Serializable
data class DailyCareLog(
    val water: Int = 0,
    val pill: List<Boolean> = emptyList(),
    val mood: String? = null,
    val line: String = "",
    val sleep: Float? = null,
    val read: Int = 0
)

@Serializable
data class TopTenEntry(
    val text: String = "",
    val done: Boolean = false
)

@Serializable
data class PreciousPerson(
    val id: String,
    val name: String,
    val memo: String = "",
    val lastContactDate: String? = null
)

data class DDayEntry(
    val id: String,
    val title: String,
    val date: LocalDate,
    val cat: String,
    val daysDiff: Long
) {
    val badgeText: String
        get() = when {
            daysDiff == 0L -> "D-Day"
            daysDiff > 0L -> "D-$daysDiff"
            else -> "D+${-daysDiff}"
        }
}

data class ParsedSummaryRow(
    val title: String,
    val whenLabel: String,
    val timeLabel: String,
    val cat: String
)

enum class PlannerTab(val label: String) {
    DAY("오늘"),
    CARE("챙기기"),
    WEEK("이번 주"),
    YEAR("올해")
}

object DDayExtractor {
    private val memoDateRegex = Regex("""(\d{1,2})\s*월\s*(\d{1,2})\s*일(?:\s*(.*))?""")

    fun computeDDays(state: PlannerState, referenceDate: LocalDate): List<DDayEntry> {
        val list = mutableListOf<DDayEntry>()

        for (item in state.items) {
            if (item.type == "date" && item.dday && item.date != null) {
                val parsed = runCatching { LocalDate.parse(item.date) }.getOrNull() ?: continue
                val diff = ChronoUnit.DAYS.between(referenceDate, parsed)
                list += DDayEntry(
                    id = "item:${item.id}",
                    title = item.title,
                    date = parsed,
                    cat = item.cat,
                    daysDiff = diff
                )
            }
        }

        for (person in state.folk) {
            val match = memoDateRegex.find(person.memo) ?: continue
            val m = match.groupValues[1].toIntOrNull() ?: continue
            val d = match.groupValues[2].toIntOrNull() ?: continue
            val date = runCatching { LocalDate.of(KoreanHolidays2027.TARGET_YEAR, m, d) }.getOrNull()
                ?: continue
            val suffix = match.groupValues[3].trim().ifEmpty { "기념일" }
            val label = "${person.name} $suffix".trim()
            val diff = ChronoUnit.DAYS.between(referenceDate, date)
            list += DDayEntry(
                id = "folk:${person.id}",
                title = label,
                date = date,
                cat = "folk",
                daysDiff = diff
            )
        }

        return list.sortedWith(
            compareBy<DDayEntry> { it.daysDiff < 0 }
                .thenBy { kotlin.math.abs(it.daysDiff) }
                .thenBy { it.date }
        )
    }
}
