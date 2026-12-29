package kr.planner2027.ondevice.ui.screens

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kr.planner2027.ondevice.domain.KoreanHolidays2027
import kr.planner2027.ondevice.model.ScheduleItem
import kr.planner2027.ondevice.ui.PlannerUiState
import kr.planner2027.ondevice.ui.PlannerViewModel
import kr.planner2027.ondevice.ui.components.EditorialSectionCard
import kr.planner2027.ondevice.ui.components.PlannerInkButton
import kr.planner2027.ondevice.ui.components.PlannerOutlineButton
import kr.planner2027.ondevice.ui.components.ScheduleEditorDialog
import kr.planner2027.ondevice.ui.theme.Ink
import kr.planner2027.ondevice.ui.theme.MutedInk
import kr.planner2027.ondevice.ui.theme.PaperBg
import kr.planner2027.ondevice.ui.theme.PlannerCategory
import kr.planner2027.ondevice.ui.theme.SaturdayBlue
import kr.planner2027.ondevice.ui.theme.SheetBg
import kr.planner2027.ondevice.ui.theme.SoftLine
import kr.planner2027.ondevice.ui.theme.StampRed
import kr.planner2027.ondevice.ui.theme.StrongLine
import kr.planner2027.ondevice.ui.theme.WarmYellow
import java.time.LocalDate

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun WeekScreen(
    uiState: PlannerUiState,
    viewModel: PlannerViewModel,
    modifier: Modifier = Modifier
) {
    val selectedDate = uiState.selectedDate
    val monday = remember(selectedDate) { KoreanHolidays2027.startOfWeekMonday(selectedDate) }
    val weekDates = remember(monday) { (0L..6L).map { monday.plusDays(it) } }
    val sunday = weekDates.last()

    var editingItem by remember { mutableStateOf<ScheduleItem?>(null) }
    var addDialogSlot by remember { mutableStateOf<Pair<LocalDate, Int?>?>(null) }
    var movingItem by remember { mutableStateOf<ScheduleItem?>(null) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        EditorialSectionCard(
            title = "${monday.monthValue}/${monday.dayOfMonth} ~ ${sunday.monthValue}/${sunday.dayOfMonth}",
            subtitle = "빈 칸을 누르면 추가 · 일정을 길게 누르면 시간/요일 옮기기",
            headerAction = {
                PlannerOutlineButton(text = "‹", onClick = { viewModel.shiftDateDays(-7) })
                PlannerOutlineButton(text = "오늘", onClick = { viewModel.jumpToToday() })
                PlannerOutlineButton(text = "›", onClick = { viewModel.shiftDateDays(7) })
            }
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${selectedDate.year}년 주간 시간표 (07~23시)",
                    fontSize = 12.sp,
                    color = MutedInk
                )
                PlannerInkButton(
                    text = "+ 일정 넣기",
                    onClick = { addDialogSlot = selectedDate to 540 }
                )
            }

            if (movingItem != null) {
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .background(WarmYellow.copy(alpha = 0.35f))
                        .border(1.5.dp, StrongLine, RoundedCornerShape(8.dp))
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "'${movingItem!!.title}' 옮길 칸을 눌러 주세요",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = Ink,
                        modifier = Modifier.weight(1f)
                    )
                    PlannerOutlineButton(
                        text = "취소",
                        onClick = { movingItem = null }
                    )
                }
            }
        }

        // Timetable Sheet
        Surface(
            modifier = Modifier.fillMaxWidth(),
            color = SheetBg,
            shape = RoundedCornerShape(10.dp),
            border = androidx.compose.foundation.BorderStroke(1.5.dp, StrongLine)
        ) {
            Column(modifier = Modifier.padding(8.dp)) {
                // Day header row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Spacer(modifier = Modifier.width(34.dp))
                    weekDates.forEachIndexed { idx, d ->
                        val isSelected = d == selectedDate
                        val isHoliday = KoreanHolidays2027.isHoliday(d)
                        val dayColor = when {
                            idx == 6 || isHoliday -> StampRed
                            idx == 5 -> SaturdayBlue
                            else -> Ink
                        }
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(6.dp))
                                .background(if (isSelected) PaperBg else Color.Transparent)
                                .border(
                                    width = if (isSelected) 1.5.dp else 0.dp,
                                    color = if (isSelected) StrongLine else Color.Transparent,
                                    shape = RoundedCornerShape(6.dp)
                                )
                                .clickable { viewModel.selectDate(d) }
                                .padding(vertical = 6.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = KoreanHolidays2027.dayLabels[idx],
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = dayColor
                            )
                            Text(
                                text = d.dayOfMonth.toString(),
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Black,
                                color = dayColor
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))

                // All-day strip ("종일")
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(PaperBg, RoundedCornerShape(6.dp))
                        .border(1.dp, SoftLine, RoundedCornerShape(6.dp))
                        .padding(vertical = 4.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Text(
                        text = "종일",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = MutedInk,
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .width(34.dp)
                            .padding(top = 4.dp)
                    )
                    weekDates.forEach { d ->
                        val allDayItems = uiState.planner.items.filter {
                            it.start == null && it.occursOn(d)
                        }
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .defaultMinSize(minHeight = 26.dp)
                                .clickable {
                                    if (d.year == 2027) addDialogSlot = d to null
                                }
                                .padding(horizontal = 1.5.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            allDayItems.forEach { item ->
                                val cat = PlannerCategory.fromKey(item.cat)
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(4.dp))
                                        .background(cat.color)
                                        .clickable { editingItem = item }
                                        .padding(horizontal = 3.dp, vertical = 2.dp)
                                ) {
                                    Text(
                                        text = item.title,
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = cat.textOnColor,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(4.dp))

                // Hourly grid: 07:00 .. 23:00
                for (hour in 7..23) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(0.5.dp, SoftLine)
                            .defaultMinSize(minHeight = 44.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .width(34.dp)
                                .padding(top = 4.dp),
                            contentAlignment = Alignment.TopCenter
                        ) {
                            Text(
                                text = hour.toString(),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = MutedInk
                            )
                        }

                        weekDates.forEach { d ->
                            val slotItems = uiState.planner.items.filter { item ->
                                val st = item.start ?: return@filter false
                                val itemHour = (st / 60).coerceIn(7, 23)
                                itemHour == hour && item.occursOn(d)
                            }

                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .defaultMinSize(minHeight = 44.dp)
                                    .border(0.5.dp, SoftLine)
                                    .clickable {
                                        val pendingMove = movingItem
                                        if (pendingMove != null) {
                                            viewModel.selectDate(d)
                                            viewModel.moveScheduleItemInWeek(
                                                item = pendingMove,
                                                targetDate = d,
                                                newStartMinutes = hour * 60
                                            )
                                            movingItem = null
                                        } else {
                                            addDialogSlot = d to (hour * 60)
                                        }
                                    }
                                    .padding(1.5.dp),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                slotItems.forEach { item ->
                                    val cat = PlannerCategory.fromKey(item.cat)
                                    val isLifted = movingItem?.id == item.id
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(4.dp))
                                            .background(cat.color)
                                            .border(
                                                width = if (isLifted) 2.dp else 0.dp,
                                                color = if (isLifted) StrongLine else Color.Transparent,
                                                shape = RoundedCornerShape(4.dp)
                                            )
                                            .combinedClickable(
                                                onClick = {
                                                    if (movingItem != null) {
                                                        movingItem = null
                                                    } else {
                                                        editingItem = item
                                                    }
                                                },
                                                onLongClick = {
                                                    viewModel.selectDate(d)
                                                    movingItem = item
                                                }
                                            )
                                            .padding(horizontal = 3.dp, vertical = 3.dp)
                                    ) {
                                        Text(
                                            text = item.title,
                                            fontSize = 10.sp,
                                            lineHeight = 12.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = cat.textOnColor,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        if (item.dur != 60) {
                                            Text(
                                                text = "${item.dur}분",
                                                fontSize = 8.sp,
                                                color = cat.textOnColor.copy(alpha = 0.85f)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    addDialogSlot?.let { (slotDate, slotStart) ->
        ScheduleEditorDialog(
            initialItem = null,
            defaultDate = slotDate,
            defaultStartMinutes = slotStart,
            onDismiss = { addDialogSlot = null },
            onSave = { viewModel.upsertScheduleItem(it) }
        )
    }

    editingItem?.let { target ->
        ScheduleEditorDialog(
            initialItem = target,
            defaultDate = selectedDate,
            onDismiss = { editingItem = null },
            onSave = { viewModel.upsertScheduleItem(it) },
            onDelete = { viewModel.deleteScheduleItem(it) }
        )
    }
}
