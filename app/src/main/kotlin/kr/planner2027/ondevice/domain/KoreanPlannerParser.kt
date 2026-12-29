package kr.planner2027.ondevice.domain

import kr.planner2027.ondevice.model.GoalItem
import kr.planner2027.ondevice.model.ParsedSummaryRow
import kr.planner2027.ondevice.model.ScheduleItem
import java.time.LocalDate
import java.util.UUID
import kotlin.math.ceil

data class ParseResult(
    val addedItems: List<ScheduleItem>,
    val addedGoals: List<GoalItem>,
    val summaryRows: List<ParsedSummaryRow>
)

object KoreanPlannerParser {

    private val clauseSplitRegex = Regex(
        """(?:\r?\n|[;/]+|,\s*|\s+(?:그리고|하고|이랑)\s+)"""
    )

    private val monthlyDayRegex = Regex("""(?:매달|매월)\s*(\d{1,2})\s*일""")
    private val monthDateRegex = Regex("""(?<!매달\s)(?<!매월\s)(\d{1,2})\s*월(?:\s*(\d{1,2})\s*일)?""")
    private val durationHourMinRegex = Regex("""(\d{1,2})\s*시간(?:\s*(\d{1,2})\s*분)?""")
    private val durationMinOnlyRegex = Regex("""(?<!시\s)(\d{2,3})\s*분(?:\s*동안)?""")
    private val clockTimeRegex = Regex(
        """(?:(새벽|아침|오전|낮|점심|오후|저녁|밤)\s*)?(\d{1,2})\s*시(?!간)(?:\s*(반|(\d{1,2})\s*분))?(?:\s*에)?"""
    )
    private val periodOnlyRegex = Regex("""\b(새벽|아침|오전|점심|오후|저녁|밤)(?:에)?\b""")

    private val moneyGoalRegex = Regex(
        """(\d[\d,]*)\s*(천만\s*원|천만원|만\s*원|만원|억)\s*(모으\S*|저축\S*|적금\S*|만들\S*)?"""
    )
    private val countGoalRegex = Regex(
        """(.+?)?\s*(\d[\d,]*)\s*(권|편|번|회|개|km|KM|kg|KG|곡|장|곳)\s*(.*)"""
    )

    private val fullWeekdayRegex = Regex("""([월화수목금토일])요일""")
    private val compactWeekdayGroupRegex = Regex(
        """(?:매주\s*)?(?<![가-힣])([월화수목금토일](?:[·,\s]*[월화수목금토일])+)(?:요일)?(?:마다|에)?(?![가-힣])"""
    )

    private val dayCharMap = mapOf(
        '월' to 0, '화' to 1, '수' to 2, '목' to 3, '금' to 4, '토' to 5, '일' to 6
    )

    fun parse(input: String, idProvider: () -> String = { UUID.randomUUID().toString().take(8) }): ParseResult {
        val clauses = splitClauses(input)
        val items = mutableListOf<ScheduleItem>()
        val goals = mutableListOf<GoalItem>()
        val rows = mutableListOf<ParsedSummaryRow>()

        for (rawClause in clauses) {
            val clause = rawClause.trim()
            if (clause.isEmpty()) continue

            // 1. Money saving yearly goal (e.g. "500만 원 모으기")
            val moneyMatch = moneyGoalRegex.find(clause)
            if (moneyMatch != null && !monthDateRegex.containsMatchIn(clause)) {
                val rawAmount = moneyMatch.groupValues[1].replace(",", "").toIntOrNull()
                if (rawAmount != null && rawAmount > 0) {
                    val rawUnit = moneyMatch.groupValues[2].replace("\\s+".toRegex(), "")
                    val displayUnit = when (rawUnit) {
                        "만원" -> "만 원"
                        "천만원" -> "천만 원"
                        else -> rawUnit
                    }
                    val goalTitle = cleanGoalTitle(clause).ifEmpty { "${rawAmount}${displayUnit} 모으기" }
                    val step = when {
                        rawAmount >= 200 -> 10
                        rawAmount >= 50 -> 5
                        else -> 1
                    }
                    val goal = GoalItem(
                        id = idProvider(),
                        title = goalTitle,
                        current = 0,
                        target = rawAmount,
                        unit = displayUnit,
                        step = step,
                        cat = "cash"
                    )
                    goals += goal

                    val perMonth = ceil(rawAmount / 12.0).toInt().coerceAtLeast(1)
                    val monthlyTask = ScheduleItem(
                        id = idProvider(),
                        title = "${perMonth}${displayUnit} 옮겨 두기",
                        type = "month",
                        cat = "cash",
                        dom = 25,
                        start = 21 * 60, // 21:00
                        dur = 10,
                        auto = true
                    )
                    items += monthlyTask
                    rows += ParsedSummaryRow(
                        title = goal.title,
                        whenLabel = "올해 목표",
                        timeLabel = "월 ${perMonth}${displayUnit}",
                        cat = "cash"
                    )
                    rows += ParsedSummaryRow(
                        title = monthlyTask.title,
                        whenLabel = "매월 25일",
                        timeLabel = "21:00",
                        cat = "cash"
                    )
                    continue
                }
            }

            // 2. Cumulative numeric yearly goal (e.g. "책 24권 읽기", "영화 30편 보기")
            val countMatch = countGoalRegex.find(clause)
            val explicitDays = extractWeekdays(clause)
            val hasExplicitClock = clockTimeRegex.containsMatchIn(clause)
            if (countMatch != null &&
                explicitDays.isEmpty() &&
                !hasExplicitClock &&
                !monthDateRegex.containsMatchIn(clause)
            ) {
                val targetNum = countMatch.groupValues[2].replace(",", "").toIntOrNull()
                if (targetNum != null && targetNum > 0) {
                    val unit = countMatch.groupValues[3]
                    val cat = classifyCategory(clause)
                    val goalTitle = cleanGoalTitle(clause)
                    val step = if (targetNum >= 100) 10 else 1
                    val goal = GoalItem(
                        id = idProvider(),
                        title = goalTitle,
                        current = 0,
                        target = targetNum,
                        unit = unit,
                        step = step,
                        cat = cat
                    )
                    goals += goal

                    val actionTitle = buildRoutineTitleForGoal(countMatch.groupValues[1], unit, countMatch.groupValues[4], goalTitle)
                    val routineDays = if (unit == "권" || cat == "brain") listOf(0, 2, 4) else listOf(1, 3, 5)
                    val routineStart = if (unit == "권") 22 * 60 else 20 * 60
                    val routineItem = ScheduleItem(
                        id = idProvider(),
                        title = actionTitle,
                        type = "week",
                        cat = cat,
                        days = routineDays,
                        start = routineStart,
                        dur = 30,
                        auto = true
                    )
                    items += routineItem
                    val perMonth = ceil(targetNum / 12.0).toInt().coerceAtLeast(1)
                    rows += ParsedSummaryRow(
                        title = goal.title,
                        whenLabel = "올해 목표",
                        timeLabel = "월 ${perMonth}${unit}",
                        cat = cat
                    )
                    rows += ParsedSummaryRow(
                        title = routineItem.title,
                        whenLabel = KoreanHolidays2027.formatDaysCompact(routineDays),
                        timeLabel = KoreanHolidays2027.formatMinutes(routineStart),
                        cat = cat
                    )
                    continue
                }
            }

            // 3. Monthly recurring schedule (e.g. "매월 15일 가계부 정리")
            val monthlyMatch = monthlyDayRegex.find(clause)
            if (monthlyMatch != null) {
                val dom = (monthlyMatch.groupValues[1].toIntOrNull() ?: 1).coerceIn(1, 31)
                val startMin = extractStartMinutes(clause) ?: (21 * 60)
                val durMin = extractDurationMinutes(clause) ?: 30
                val cat = classifyCategory(clause)
                val title = stripScheduleTokens(clause).ifEmpty { clause }
                val item = ScheduleItem(
                    id = idProvider(),
                    title = title,
                    type = "month",
                    cat = cat,
                    dom = dom,
                    start = startMin,
                    dur = durMin
                )
                items += item
                rows += ParsedSummaryRow(
                    title = title,
                    whenLabel = "매월 ${dom}일",
                    timeLabel = KoreanHolidays2027.formatMinutes(startMin),
                    cat = cat
                )
                continue
            }

            // 4. Dated or month-based 2027 event (e.g. "3월에 제주도 가고 싶어", "10월 15일 건강검진")
            val dateMatch = monthDateRegex.find(clause)
            if (dateMatch != null) {
                val month = dateMatch.groupValues[1].toIntOrNull()?.coerceIn(1, 12) ?: 1
                val dayPart = dateMatch.groupValues[2].toIntOrNull()
                val eventDate = if (dayPart != null) {
                    val maxDay = LocalDate.of(KoreanHolidays2027.TARGET_YEAR, month, 1).lengthOfMonth()
                    LocalDate.of(KoreanHolidays2027.TARGET_YEAR, month, dayPart.coerceIn(1, maxDay))
                } else {
                    KoreanHolidays2027.firstSaturdayOfMonth(KoreanHolidays2027.TARGET_YEAR, month)
                }

                val startMin = extractStartMinutes(clause)
                val durMin = extractDurationMinutes(clause) ?: if (startMin == null) 120 else 60
                val cat = classifyCategory(clause)
                val cleanTitle = normalizeEventTitle(stripScheduleTokens(clause)).ifEmpty { clause }
                val parentId = idProvider()
                val mainItem = ScheduleItem(
                    id = parentId,
                    title = cleanTitle,
                    type = "date",
                    cat = cat,
                    date = eventDate.toString(),
                    start = startMin,
                    dur = durMin,
                    dday = true
                )
                items += mainItem
                rows += ParsedSummaryRow(
                    title = cleanTitle,
                    whenLabel = "${eventDate.monthValue}월 ${eventDate.dayOfMonth}일",
                    timeLabel = startMin?.let { KoreanHolidays2027.formatMinutes(it) } ?: "디데이·종일",
                    cat = cat
                )

                val subtasks = generatePrepSubtasks(clause, cleanTitle, eventDate, cat, parentId, idProvider)
                for (sub in subtasks) {
                    items += sub
                    val subDate = LocalDate.parse(sub.date!!)
                    rows += ParsedSummaryRow(
                        title = sub.title,
                        whenLabel = "${subDate.monthValue}월 ${subDate.dayOfMonth}일",
                        timeLabel = "미리 준비",
                        cat = sub.cat
                    )
                }
                continue
            }

            // 5. Weekly recurring routine or fallback auto-scheduled habit
            val startMin = extractStartMinutes(clause)
            val durMin = extractDurationMinutes(clause)
            val cat = classifyCategory(clause)
            val title = normalizeRoutineTitle(stripScheduleTokens(clause)).ifEmpty { clause }

            if (explicitDays.isNotEmpty() || startMin != null) {
                val resolvedDays = explicitDays.ifEmpty { listOf(0, 1, 2, 3, 4, 5, 6) }
                val resolvedStart = startMin ?: defaultStartForCategory(cat)
                val resolvedDur = durMin ?: 60
                val item = ScheduleItem(
                    id = idProvider(),
                    title = title,
                    type = "week",
                    cat = cat,
                    days = resolvedDays,
                    start = resolvedStart,
                    dur = resolvedDur,
                    auto = startMin == null,
                    autoDay = explicitDays.isEmpty()
                )
                items += item
                rows += ParsedSummaryRow(
                    title = title,
                    whenLabel = KoreanHolidays2027.formatDaysCompact(resolvedDays),
                    timeLabel = "${KoreanHolidays2027.formatMinutes(resolvedStart)} (${resolvedDur}분)",
                    cat = cat
                )
            } else {
                // Unscheduled goal/habit fallback (e.g. "토익 900점 넘기")
                val fallbackDays = listOf(1, 3) // Tue, Thu
                val fallbackStart = 21 * 60 + 30 // 21:30
                val fallbackDur = durMin ?: 30
                val item = ScheduleItem(
                    id = idProvider(),
                    title = title,
                    type = "week",
                    cat = cat,
                    days = fallbackDays,
                    start = fallbackStart,
                    dur = fallbackDur,
                    auto = true,
                    autoDay = true
                )
                items += item
                rows += ParsedSummaryRow(
                    title = title,
                    whenLabel = "${KoreanHolidays2027.formatDaysCompact(fallbackDays)} (자동)",
                    timeLabel = "${KoreanHolidays2027.formatMinutes(fallbackStart)} (${fallbackDur}분)",
                    cat = cat
                )
            }
        }

        return ParseResult(
            addedItems = items,
            addedGoals = goals,
            summaryRows = rows
        )
    }

    fun classifyCategory(text: String): String {
        val t = text.lowercase()
        return when {
            listOf(
                "러닝", "달리기", "조깅", "헬스", "운동", "요가", "필라테스", "수영",
                "스트레칭", "산책", "등산", "자전거", "테니스", "배드민턴", "스쿼트",
                "클라이밍", "걷기", "체육", "풋살", "축구", "농구"
            ).any { t.contains(it) } -> "move"

            listOf(
                "모으", "저축", "적금", "투자", "주식", "가계부", "만 원", "만원",
                "천만원", "천만 원", "용돈", "절약", "청약", "재테크", "월급"
            ).any { t.contains(it) } -> "cash"

            listOf(
                "공부", "영어", "토익", "토플", "오픽", "자격증", "책", "독서", "읽기",
                "강의", "인강", "코딩", "개발", "시험", "단어", "회화", "논문", "글쓰기", "수학"
            ).any { t.contains(it) } -> "brain"

            listOf(
                "생일", "생신", "엄마", "아빠", "부모님", "친구", "모임", "약속",
                "데이트", "연락", "안부", "결혼식", "가족", "동창"
            ).any { t.contains(it) } -> "folk"

            listOf(
                "여행", "제주", "해외", "캠핑", "호캉스", "영화", "콘서트", "전시",
                "게임", "휴가", "놀러", "가고 싶", "가고싶", "바다", "뮤지컬", "페스티벌",
                "부산", "강릉", "일본", "유럽"
            ).any { t.contains(it) } -> "rest"

            else -> "life"
        }
    }

    private fun splitClauses(input: String): List<String> =
        clauseSplitRegex.split(input)
            .map { it.trim() }
            .filter { it.isNotEmpty() }

    private fun extractWeekdays(clause: String): List<Int> {
        val days = sortedSetOf<Int>()
        if (clause.contains("매일") || clause.contains("날마다")) {
            days.addAll(0..6)
        }
        if (clause.contains("평일") || clause.contains("주중")) {
            days.addAll(0..4)
        }
        if (clause.contains("주말")) {
            days.addAll(listOf(5, 6))
        }

        for (m in fullWeekdayRegex.findAll(clause)) {
            val ch = m.groupValues[1].firstOrNull() ?: continue
            dayCharMap[ch]?.let { days.add(it) }
        }

        for (m in compactWeekdayGroupRegex.findAll(clause)) {
            val group = m.groupValues[1]
            for (ch in group) {
                dayCharMap[ch]?.let { days.add(it) }
            }
        }
        return days.toList()
    }

    private fun extractDurationMinutes(clause: String): Int? {
        durationHourMinRegex.find(clause)?.let { m ->
            val h = m.groupValues[1].toIntOrNull() ?: 0
            val min = m.groupValues[2].toIntOrNull() ?: 0
            val total = h * 60 + min
            if (total > 0) return total.coerceIn(10, 720)
        }
        // Avoid matching clock minutes like "7시 30분" by removing clock matches first
        val withoutClock = clockTimeRegex.replace(clause, " ")
        durationMinOnlyRegex.find(withoutClock)?.let { m ->
            val min = m.groupValues[1].toIntOrNull() ?: return null
            return min.coerceIn(10, 720)
        }
        return null
    }

    private fun extractStartMinutes(clause: String): Int? {
        val match = clockTimeRegex.find(clause)
        if (match != null) {
            val period = match.groupValues[1].ifEmpty {
                periodOnlyRegex.find(clause)?.groupValues?.getOrNull(1).orEmpty()
            }
            var hour = match.groupValues[2].toIntOrNull() ?: return null
            val minute = when {
                match.groupValues[3] == "반" -> 30
                match.groupValues[4].isNotEmpty() -> match.groupValues[4].toIntOrNull() ?: 0
                else -> 0
            }

            when (period) {
                "오후", "저녁", "밤" -> if (hour in 1..11) hour += 12
                "낮", "점심" -> if (hour in 1..5) hour += 12
                "새벽", "아침", "오전" -> if (hour == 12) hour = 0
                else -> {
                    // Heuristic when AM/PM omitted: 1..6 defaults to afternoon
                    if (hour in 1..6) hour += 12
                }
            }
            return (hour.coerceIn(0, 23) * 60 + minute.coerceIn(0, 59))
        }

        // Period keyword without explicit hour (e.g. "매일 아침 스트레칭")
        val periodOnly = periodOnlyRegex.find(clause)?.groupValues?.getOrNull(1) ?: return null
        return when (periodOnly) {
            "새벽" -> 6 * 60
            "아침" -> 7 * 60
            "오전" -> 10 * 60
            "점심", "낮" -> 12 * 60 + 30
            "오후" -> 15 * 60
            "저녁" -> 19 * 60
            "밤" -> 22 * 60
            else -> null
        }
    }

    private fun defaultStartForCategory(cat: String): Int = when (cat) {
        "move" -> 7 * 60
        "brain" -> 21 * 60
        "cash" -> 21 * 60
        else -> 20 * 60
    }

    private fun stripScheduleTokens(clause: String): String {
        var s = clause
        s = monthlyDayRegex.replace(s, " ")
        s = Regex("""(?:\d{1,2}\s*월(?:\s*\d{1,2}\s*일)?\s*(?:에|쯤)?)""").replace(s, " ")
        s = durationHourMinRegex.replace(s, " ")
        s = clockTimeRegex.replace(s, " ")
        s = durationMinOnlyRegex.replace(s, " ")
        s = fullWeekdayRegex.replace(s, " ")
        s = compactWeekdayGroupRegex.replace(s, " ")
        s = Regex("""\b(매일|날마다|평일|주중|주말|매주|매달|매월|새벽|아침|오전|점심|오후|저녁|밤)(?:마다|에)?\b""").replace(s, " ")
        s = Regex("""^\s*(에|마다|동안)\s+""").replace(s, "")
        return s.replace("\\s+".toRegex(), " ").trim()
    }

    private fun normalizeEventTitle(raw: String): String {
        var s = raw.trim()
        s = Regex("""(가고\s*싶어(?:요)?|가고\s*싶다|갈래(?:요)?|갈\s*거야)""").replace(s, "가기")
        s = Regex("""(하고\s*싶어(?:요)?|하고\s*싶다|할래(?:요)?|할\s*거야)""").replace(s, "하기")
        s = Regex("""(보고\s*싶어(?:요)?|보고\s*싶다|볼\s*거야)""").replace(s, "보기")
        s = Regex("""^(에|에서)\s+""").replace(s, "")
        return s.replace("\\s+".toRegex(), " ").trim()
    }

    private fun normalizeRoutineTitle(raw: String): String {
        var s = raw.trim()
        s = Regex("""(하고\s*싶어(?:요)?|할\s*거야|해야지)$""").replace(s, "하기")
        s = Regex("""(하고)$""").replace(s, "")
        s = Regex("""^(에|에서)\s+""").replace(s, "")
        return s.replace("\\s+".toRegex(), " ").trim()
    }

    private fun cleanGoalTitle(raw: String): String {
        var s = raw.trim()
        s = Regex("""(하고\s*싶어(?:요)?|할\s*거야|해야지)$""").replace(s, "하기")
        s = Regex("""(모으고\s*싶어(?:요)?|모을\s*거야)$""").replace(s, "모으기")
        s = Regex("""(읽고\s*싶어(?:요)?|읽을\s*거야)$""").replace(s, "읽기")
        return s.replace("\\s+".toRegex(), " ").trim()
    }

    private fun buildRoutineTitleForGoal(prefix: String, unit: String, suffix: String, fallback: String): String {
        val p = prefix.trim()
        val sf = suffix.trim()
        if (unit == "권" || p.contains("책") || sf.contains("읽")) return "책 읽기"
        val combined = "$p $sf".replace("\\s+".toRegex(), " ").trim()
        return combined.ifEmpty { fallback }
    }

    private fun clamp2027Start(date: LocalDate): LocalDate {
        val jan1 = LocalDate.of(KoreanHolidays2027.TARGET_YEAR, 1, 1)
        return if (date.isBefore(jan1)) jan1 else date
    }

    private fun generatePrepSubtasks(
        rawClause: String,
        cleanTitle: String,
        eventDate: LocalDate,
        cat: String,
        parentId: String,
        idProvider: () -> String
    ): List<ScheduleItem> {
        val list = mutableListOf<ScheduleItem>()
        val isTrip = cat == "rest" && listOf(
            "여행", "제주", "해외", "캠핑", "호캉스", "휴가", "가기", "가고", "바다", "부산", "강릉", "일본", "유럽"
        ).any { rawClause.contains(it) || cleanTitle.contains(it) }

        val isReservation = listOf(
            "검진", "병원", "치과", "안과", "피부과", "상담", "미용실", "레스토랑", "식당"
        ).any { rawClause.contains(it) || cleanTitle.contains(it) }

        val isExam = listOf(
            "시험", "토익", "오픽", "자격증", "면접", "발표"
        ).any { rawClause.contains(it) || cleanTitle.contains(it) }

        val isCelebration = listOf(
            "생일", "생신", "기념일", "결혼식", "어버이날"
        ).any { rawClause.contains(it) || cleanTitle.contains(it) }

        when {
            isTrip -> {
                val d1 = clamp2027Start(eventDate.minusWeeks(6))
                val d2 = clamp2027Start(eventDate.minusWeeks(5))
                val d3 = clamp2027Start(eventDate.minusDays(1))
                list += ScheduleItem(
                    id = idProvider(),
                    title = "교통편 알아보기",
                    type = "date",
                    cat = cat,
                    date = d1.toString(),
                    start = null,
                    dur = 60,
                    parentId = parentId,
                    auto = true
                )
                list += ScheduleItem(
                    id = idProvider(),
                    title = "숙소 잡기",
                    type = "date",
                    cat = cat,
                    date = d2.toString(),
                    start = null,
                    dur = 60,
                    parentId = parentId,
                    auto = true
                )
                list += ScheduleItem(
                    id = idProvider(),
                    title = "짐 싸기",
                    type = "date",
                    cat = cat,
                    date = d3.toString(),
                    start = null,
                    dur = 60,
                    parentId = parentId,
                    auto = true
                )
            }
            isReservation -> {
                val d1 = clamp2027Start(eventDate.minusWeeks(2))
                list += ScheduleItem(
                    id = idProvider(),
                    title = "예약하기",
                    type = "date",
                    cat = cat,
                    date = d1.toString(),
                    start = null,
                    dur = 30,
                    parentId = parentId,
                    auto = true
                )
            }
            isExam -> {
                val d1 = clamp2027Start(eventDate.minusWeeks(3))
                list += ScheduleItem(
                    id = idProvider(),
                    title = "접수·준비물 챙기기",
                    type = "date",
                    cat = cat,
                    date = d1.toString(),
                    start = null,
                    dur = 30,
                    parentId = parentId,
                    auto = true
                )
            }
            isCelebration -> {
                val d1 = clamp2027Start(eventDate.minusWeeks(1))
                list += ScheduleItem(
                    id = idProvider(),
                    title = "선물·축하 준비하기",
                    type = "date",
                    cat = "folk",
                    date = d1.toString(),
                    start = null,
                    dur = 30,
                    parentId = parentId,
                    auto = true
                )
            }
        }
        return list
    }
}
