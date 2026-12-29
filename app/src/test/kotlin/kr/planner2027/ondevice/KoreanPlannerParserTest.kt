package kr.planner2027.ondevice

import kr.planner2027.ondevice.data.PlannerCodec
import kr.planner2027.ondevice.domain.KoreanHolidays2027
import kr.planner2027.ondevice.domain.KoreanPlannerParser
import kr.planner2027.ondevice.model.DDayExtractor
import kr.planner2027.ondevice.model.DailyCareLog
import kr.planner2027.ondevice.model.PlannerState
import kr.planner2027.ondevice.model.PreciousPerson
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class KoreanPlannerParserTest {

    @Test
    fun parsesWeeklyRecurringRoutinesAccurately() {
        val result = KoreanPlannerParser.parse(
            "화목 아침 7시에 러닝하고, 토요일 오전 10시 영어 공부 2시간"
        )
        assertEquals(2, result.addedItems.size)

        val run = result.addedItems[0]
        assertEquals("week", run.type)
        assertEquals("move", run.cat)
        assertEquals(listOf(1, 3), run.days)
        assertEquals(420, run.start)
        assertEquals(60, run.dur)
        assertTrue(run.title.contains("러닝"))

        val study = result.addedItems[1]
        assertEquals("week", study.type)
        assertEquals("brain", study.cat)
        assertEquals(listOf(5), study.days)
        assertEquals(600, study.start)
        assertEquals(120, study.dur)
    }

    @Test
    fun decomposesTripIntoSaturdayDdayAndThreePrepSubtasks() {
        val result = KoreanPlannerParser.parse("3월에 제주도 가고 싶어")
        // 1 main trip item + 3 prep subtasks (교통편 알아보기, 숙소 잡기, 짐 싸기)
        assertEquals(4, result.addedItems.size)

        val mainTrip = result.addedItems.first { it.dday }
        assertEquals("2027-03-06", mainTrip.date)
        assertEquals("rest", mainTrip.cat)
        assertEquals("제주도 가기", mainTrip.title)

        val subTitles = result.addedItems.filter { it.parentId == mainTrip.id }.map { it.title }
        assertEquals(listOf("교통편 알아보기", "숙소 잡기", "짐 싸기"), subTitles)
    }

    @Test
    fun decomposesHealthCheckupWithTwoWeeksAdvanceReservation() {
        val result = KoreanPlannerParser.parse("10월 15일 건강검진")
        assertEquals(2, result.addedItems.size)
        val main = result.addedItems.first { it.dday }
        assertEquals("2027-10-15", main.date)

        val prep = result.addedItems.first { it.parentId == main.id }
        assertEquals("예약하기", prep.title)
        assertEquals("2027-10-01", prep.date)
    }

    @Test
    fun parsesNumericYearlyGoalsAndAutoActions() {
        val result = KoreanPlannerParser.parse("책 24권 읽기, 500만 원 모으기, 토익 900점 넘기")
        assertEquals(2, result.addedGoals.size)

        val bookGoal = result.addedGoals.first { it.unit == "권" }
        assertEquals(24, bookGoal.target)
        assertEquals("한 달에 2권이면 돼요", bookGoal.monthlyPaceText())

        val moneyGoal = result.addedGoals.first { it.unit == "만 원" }
        assertEquals(500, moneyGoal.target)
        assertEquals(10, moneyGoal.step)
        assertEquals("한 달에 42만 원이면 돼요", moneyGoal.monthlyPaceText())

        val monthlySave = result.addedItems.firstOrNull { it.type == "month" }
        assertNotNull(monthlySave)
        assertEquals(25, monthlySave!!.dom)
        assertEquals("42만 원 옮겨 두기", monthlySave.title)

        // "토익 900점 넘기" falls back to Tue/Thu 21:30 study schedule
        val toeic = result.addedItems.firstOrNull { it.title.contains("토익") }
        assertNotNull(toeic)
        assertEquals(listOf(1, 3), toeic!!.days)
        assertEquals(21 * 60 + 30, toeic.start)
    }

    @Test
    fun extractsDDayFromPreciousPersonMemoAndRoundTripsBase64() {
        val parsed = KoreanPlannerParser.parse("3월에 제주도 가고 싶어")
        val initial = PlannerState(
            items = parsed.addedItems,
            folk = listOf(
                PreciousPerson(id = "p1", name = "엄마", memo = "5월 21일 생신")
            ),
            log = mapOf(
                "2027-01-01" to DailyCareLog(water = 6, mood = "best", line = "새해 첫날!", read = 25)
            )
        )

        val ddays = DDayExtractor.computeDDays(initial, LocalDate.of(2027, 1, 1))
        assertEquals(2, ddays.size)
        assertTrue(ddays.any { it.title == "제주도 가기" && it.badgeText == "D-64" })
        assertTrue(ddays.any { it.title == "엄마 생신" && it.cat == "folk" })

        val base64 = PlannerCodec.exportBase64(initial)
        val restored = PlannerCodec.importBase64(base64).getOrThrow()
        assertEquals(initial.items.size, restored.items.size)
        assertEquals("엄마", restored.folk.first().name)
        assertEquals("best", restored.log["2027-01-01"]?.mood)
        assertEquals("새해 첫날", KoreanHolidays2027.holidayName(LocalDate.of(2027, 1, 1)))
    }
}
