package kr.planner2027.ondevice.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kr.planner2027.ondevice.data.PlannerCodec
import kr.planner2027.ondevice.data.PlannerStorage
import kr.planner2027.ondevice.domain.KoreanHolidays2027
import kr.planner2027.ondevice.domain.KoreanPlannerParser
import kr.planner2027.ondevice.model.BaseRoutine
import kr.planner2027.ondevice.model.CareConfig
import kr.planner2027.ondevice.model.DailyCareLog
import kr.planner2027.ondevice.model.GoalItem
import kr.planner2027.ondevice.model.ParsedSummaryRow
import kr.planner2027.ondevice.model.PlannerState
import kr.planner2027.ondevice.model.PlannerTab
import kr.planner2027.ondevice.model.PreciousPerson
import kr.planner2027.ondevice.model.ScheduleItem
import kr.planner2027.ondevice.model.TopTenEntry
import java.time.LocalDate
import java.util.UUID

data class PlannerUiState(
    val planner: PlannerState = PlannerState(),
    val selectedDate: LocalDate = KoreanHolidays2027.defaultPlannerDate(),
    val calendarMonth: Int = KoreanHolidays2027.defaultPlannerDate().monthValue,
    val activeTab: PlannerTab = PlannerTab.DAY,
    val nlInput: String = "",
    val lastParsedSummary: List<ParsedSummaryRow> = emptyList(),
    val canUndoParse: Boolean = false,
    val statusBanner: String? = null
)

class PlannerViewModel(application: Application) : AndroidViewModel(application) {
    private val storage = PlannerStorage(application)
    private var undoSnapshot: PlannerState? = null
    private var lastInputBeforeParse: String = ""

    private val _uiState = MutableStateFlow(
        PlannerUiState(
            planner = storage.load(),
            selectedDate = KoreanHolidays2027.defaultPlannerDate(),
            calendarMonth = KoreanHolidays2027.defaultPlannerDate().monthValue
        )
    )
    val uiState: StateFlow<PlannerUiState> = _uiState.asStateFlow()

    private fun updatePlanner(transform: (PlannerState) -> PlannerState) {
        val updated = PlannerCodec.normalize(transform(_uiState.value.planner))
        storage.save(updated)
        _uiState.value = _uiState.value.copy(planner = updated)
    }

    fun selectTab(tab: PlannerTab) {
        _uiState.value = _uiState.value.copy(activeTab = tab)
    }

    fun selectDate(date: LocalDate, switchToTab: PlannerTab? = null) {
        val clamped = KoreanHolidays2027.clampTo2027(date)
        _uiState.value = _uiState.value.copy(
            selectedDate = clamped,
            calendarMonth = clamped.monthValue,
            activeTab = switchToTab ?: _uiState.value.activeTab
        )
    }

    fun jumpToToday() {
        val target = KoreanHolidays2027.defaultPlannerDate()
        selectDate(target)
    }

    fun shiftDateDays(deltaDays: Long) {
        selectDate(_uiState.value.selectedDate.plusDays(deltaDays))
    }

    fun setCalendarMonth(month: Int) {
        _uiState.value = _uiState.value.copy(calendarMonth = month.coerceIn(1, 12))
    }

    fun updateNlInput(text: String) {
        _uiState.value = _uiState.value.copy(nlInput = text)
    }

    fun appendDictatedSpeech(spoken: String) {
        if (spoken.isBlank()) return
        val current = _uiState.value.nlInput
        val joined = if (current.isBlank()) spoken.trim() else "${current.trim()}, ${spoken.trim()}"
        _uiState.value = _uiState.value.copy(
            nlInput = joined,
            lastParsedSummary = emptyList()
        )
    }

    fun parseNaturalLanguage() {
        val raw = _uiState.value.nlInput.trim()
        if (raw.isEmpty()) {
            showBanner("먼저 할 일이나 목표를 적어 주세요.")
            return
        }
        val result = KoreanPlannerParser.parse(raw)
        if (result.addedItems.isEmpty() && result.addedGoals.isEmpty()) {
            showBanner("나눌 수 있는 문장을 찾지 못했어요.")
            return
        }
        undoSnapshot = _uiState.value.planner
        lastInputBeforeParse = raw
        val nextPlanner = PlannerCodec.normalize(
            _uiState.value.planner.copy(
                items = _uiState.value.planner.items + result.addedItems,
                goals = _uiState.value.planner.goals + result.addedGoals
            )
        )
        storage.save(nextPlanner)
        _uiState.value = _uiState.value.copy(
            planner = nextPlanner,
            nlInput = "",
            lastParsedSummary = result.summaryRows,
            canUndoParse = true,
            statusBanner = "${result.summaryRows.size}개 항목으로 알아서 나눴어요."
        )
    }

    fun undoLastParse() {
        val snapshot = undoSnapshot ?: return
        storage.save(snapshot)
        _uiState.value = _uiState.value.copy(
            planner = snapshot,
            nlInput = lastInputBeforeParse,
            lastParsedSummary = emptyList(),
            canUndoParse = false,
            statusBanner = "방금 나눈 일정을 되돌렸어요."
        )
        undoSnapshot = null
    }

    fun dismissParsedSummary() {
        _uiState.value = _uiState.value.copy(
            lastParsedSummary = emptyList(),
            canUndoParse = false
        )
    }

    fun toggleItemDone(date: LocalDate, itemId: String) {
        val key = "${date}:$itemId"
        updatePlanner { state ->
            val mutable = state.done.toMutableMap()
            if (mutable[key] == true) mutable.remove(key) else mutable[key] = true
            state.copy(done = mutable)
        }
    }

    fun upsertScheduleItem(item: ScheduleItem) {
        val finalItem = if (item.id.isBlank()) item.copy(id = newId()) else item
        updatePlanner { state ->
            val idx = state.items.indexOfFirst { it.id == finalItem.id }
            val next = if (idx >= 0) {
                state.items.toMutableList().also { it[idx] = finalItem }
            } else {
                state.items + finalItem
            }
            state.copy(items = next)
        }
    }

    fun deleteScheduleItem(itemId: String) {
        updatePlanner { state ->
            state.copy(
                items = state.items.filterNot { it.id == itemId || it.parentId == itemId },
                done = state.done.filterKeys { !it.endsWith(":$itemId") }
            )
        }
    }

    fun moveScheduleItemInWeek(item: ScheduleItem, targetDate: LocalDate, newStartMinutes: Int) {
        val clampedStart = newStartMinutes.coerceIn(0, 23 * 60 + 50)
        val targetDow = KoreanHolidays2027.dayIndexMon0(targetDate)
        updatePlanner { state ->
            val updatedItems = state.items.map { existing ->
                if (existing.id != item.id) existing
                else when (existing.type) {
                    "date" -> existing.copy(date = targetDate.toString(), start = clampedStart)
                    "week" -> {
                        val currentDow = KoreanHolidays2027.dayIndexMon0(_uiState.value.selectedDate)
                        val updatedDays = if (existing.days.size <= 1) {
                            listOf(targetDow)
                        } else {
                            (existing.days - currentDow + targetDow).distinct().sorted()
                        }
                        existing.copy(days = updatedDays, start = clampedStart)
                    }
                    "month" -> existing.copy(dom = targetDate.dayOfMonth, start = clampedStart)
                    else -> existing
                }
            }
            state.copy(items = updatedItems)
        }
    }

    fun updateBaseRoutine(baseRoutine: BaseRoutine) {
        updatePlanner { it.copy(base = baseRoutine) }
        showBanner("기본 하루 시간표를 바꿨어요.")
    }

    fun updateCareConfig(careConfig: CareConfig) {
        updatePlanner { it.copy(care = careConfig) }
        showBanner("오늘 챙기기 목표를 바꿨어요.")
    }

    private fun updateDailyLog(date: LocalDate, transform: (DailyCareLog) -> DailyCareLog) {
        val key = date.toString()
        updatePlanner { state ->
            val current = state.log[key] ?: DailyCareLog()
            val next = transform(current)
            state.copy(log = state.log + (key to next))
        }
    }

    fun adjustWater(date: LocalDate, delta: Int) {
        updateDailyLog(date) { log ->
            log.copy(water = (log.water + delta).coerceIn(0, 30))
        }
    }

    fun toggleSupplement(date: LocalDate, index: Int) {
        val pillCount = _uiState.value.planner.care.pills.size
        updateDailyLog(date) { log ->
            val list = MutableList(pillCount) { idx -> log.pill.getOrElse(idx) { false } }
            if (index in list.indices) {
                list[index] = !list[index]
            }
            log.copy(pill = list)
        }
    }

    fun selectMood(date: LocalDate, moodKey: String?) {
        updateDailyLog(date) { log ->
            val toggled = if (log.mood == moodKey) null else moodKey
            log.copy(mood = toggled)
        }
    }

    fun updateOneLiner(date: LocalDate, text: String) {
        val trimmed = text.take(60)
        updateDailyLog(date) { log -> log.copy(line = trimmed) }
    }

    fun updateSleepHours(date: LocalDate, hours: Float) {
        val rounded = (kotlin.math.round(hours * 2f) / 2f).coerceIn(0f, 12f)
        updateDailyLog(date) { log -> log.copy(sleep = rounded) }
    }

    fun adjustReadingPages(date: LocalDate, delta: Int) {
        updateDailyLog(date) { log ->
            log.copy(read = (log.read + delta).coerceIn(0, 2000))
        }
    }

    fun adjustGoalProgress(goalId: String, delta: Int) {
        updatePlanner { state ->
            state.copy(
                goals = state.goals.map { g ->
                    if (g.id == goalId) g.copy(current = (g.current + delta).coerceAtLeast(0)) else g
                }
            )
        }
    }

    fun upsertGoal(goal: GoalItem) {
        val finalGoal = if (goal.id.isBlank()) goal.copy(id = newId()) else goal
        updatePlanner { state ->
            val idx = state.goals.indexOfFirst { it.id == finalGoal.id }
            val next = if (idx >= 0) {
                state.goals.toMutableList().also { it[idx] = finalGoal }
            } else {
                state.goals + finalGoal
            }
            state.copy(goals = next)
        }
    }

    fun deleteGoal(goalId: String) {
        updatePlanner { state ->
            state.copy(goals = state.goals.filterNot { it.id == goalId })
        }
    }

    fun updateTopTen(index: Int, text: String? = null, done: Boolean? = null) {
        if (index !in 0..9) return
        updatePlanner { state ->
            val list = state.ten.toMutableList()
            val cur = list.getOrElse(index) { TopTenEntry() }
            list[index] = cur.copy(
                text = text ?: cur.text,
                done = done ?: cur.done
            )
            state.copy(ten = list)
        }
    }

    fun upsertPreciousPerson(person: PreciousPerson) {
        val finalPerson = if (person.id.isBlank()) person.copy(id = newId()) else person
        updatePlanner { state ->
            val idx = state.folk.indexOfFirst { it.id == finalPerson.id }
            val next = if (idx >= 0) {
                state.folk.toMutableList().also { it[idx] = finalPerson }
            } else {
                state.folk + finalPerson
            }
            state.copy(folk = next)
        }
    }

    fun markPersonContactedToday(personId: String, date: LocalDate = _uiState.value.selectedDate) {
        updatePlanner { state ->
            state.copy(
                folk = state.folk.map { p ->
                    if (p.id == personId) {
                        val toggled = if (p.lastContactDate == date.toString()) null else date.toString()
                        p.copy(lastContactDate = toggled)
                    } else p
                }
            )
        }
    }

    fun deletePreciousPerson(personId: String) {
        updatePlanner { state ->
            state.copy(folk = state.folk.filterNot { it.id == personId })
        }
    }

    fun setMonthlyReportGrade(month: Int, subject: String, gradeLabel: String) {
        val monthKey = "%02d".format(month.coerceIn(1, 12))
        updatePlanner { state ->
            val monthMap = (state.grade[monthKey] ?: emptyMap()).toMutableMap()
            if (monthMap[subject] == gradeLabel) {
                monthMap.remove(subject)
            } else {
                monthMap[subject] = gradeLabel
            }
            state.copy(grade = state.grade + (monthKey to monthMap))
        }
    }

    fun exportBase64Code(): String = PlannerCodec.exportBase64(_uiState.value.planner)

    fun importBase64Code(rawCode: String): Boolean {
        val decoded = PlannerCodec.importBase64(rawCode)
        return decoded.fold(
            onSuccess = { newState ->
                storage.save(newState)
                _uiState.value = _uiState.value.copy(
                    planner = newState,
                    lastParsedSummary = emptyList(),
                    canUndoParse = false,
                    statusBanner = "다른 기기에서 플래너 데이터를 불러왔어요."
                )
                true
            },
            onFailure = { err ->
                showBanner("코드 형식이 올바르지 않아요: ${err.message ?: "오류"}")
                false
            }
        )
    }

    fun showBanner(message: String?) {
        _uiState.value = _uiState.value.copy(statusBanner = message)
    }

    private fun newId(): String = UUID.randomUUID().toString().take(8)
}
